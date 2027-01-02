# Architecture

## 1.0.0 runtime

One Android application module owns three independent sources of information. DataStore records what the user wants. Android reports the default network and visible installed apps. The service reports what it is actually routing. Only the last of these determines the live block count.

```mermaid
flowchart TD
    UI[Compose screens] --> VM[ViewModels]
    VM --> DB[Local preferences and rules]
    DB --> Policy[Policy and clock]
    Network[Default network] --> Plan[Effective denied packages]
    Policy --> Plan
    Plan --> Eligible[Resolve unique UIDs]
    Catalog[Package changes] --> Eligible
    Eligible -->|None| Idle[Wait or stop without a tunnel]
    Idle --> Status
    Eligible -->|Eligible packages| Service[Foreground VPN service]
    Service --> Tunnel[Per-app IPv4 and IPv6 routes]
    Tunnel --> Reader[Local discard reader]
    Service --> Status[Live state]
    Status --> UI
    Status --> Controls[Notification and tile]
```

The diagram shows policy data flow within an authorized session. Stored rules never grant VPN permission. The app does not forward packets to a backend. Unselected applications keep their normal Android network path.

The service rechecks consent at startup and clears restart intent if that check fails. Stop prevents late active-state publication. Entering Waiting invalidates callbacks from the previous reader. A transport lookup failure falls back to Other and later callbacks can retry. When evaluating timers, apply the current policy first, then remove observed expired overrides transactionally. A failed cleanup write leaves the effective policy in place. Absolute wall-clock timers remain sensitive to clock changes before cleanup.

MainActivity observes SettingsViewModel and waits for DataStore before deciding whether to show the welcome screen. The completion flag is independent of VPN consent and session intent. The first-run explanation and Settings share the same privacy notes. Theme choices persist across launches. Android 12+ uses the dynamic light or dark palette. Older devices use the bundled palettes. System bars follow the selected appearance.

Home derives its count from FirewallState.routed, independently of the filtered app list. Manual switches and filters still reflect stored rules. Live routing labels reflect service state even when a timer or schedule overrides a manual rule.

The Compose NavHost in `ui.navigation` is the source of truth for the selected bottom tab. Home is the root. Selecting another tab pops back to Home and restores that tab’s saved state. Repeated taps do nothing. Back from either sibling returns to Home.

The Home destination owns HomeViewModel. It combines AppCatalog, manual and resolved rule flows with search, filter and selection state. HomeScreen observes immutable snapshots while started. Selection applies only to displayed results. Search and filter changes clear it. Profiles edits persisted automation configuration. Settings sends theme changes to the activity.

AndroidAppCatalog registers a package receiver before the initial scan. Add, removal, replacement and change events trigger conflated rescans. Collection ends with the screen and a new subscription rescans after missed events. PackageManager reads, label loading and locale-aware sorting run off the main thread. Equal names sort by package ID. System and updated system flags identify system apps. Shared UID labels reflect visible siblings only.

The keyed LazyColumn requests icons for composed rows. AppIcons limits concurrent loads to three and caches up to 4 MiB of scaled bitmaps. Each scan changes the cache key generation so replaced apps cannot display stale cached icons. Unavailable labels fall back to IDs and missing icons to initials.

PreferenceRules performs atomic Preferences DataStore edits on the latest snapshot. It stores two denied ID sets. An absent ID means allowed. A bulk edit is one transaction. Filtering never rescans packages. A read failure offers retry and a failed write leaves observed preferences unchanged.

## Package visibility and distribution

On Android 11 and later, apps targeting API 30 or later receive filtered results. NetSwitch uses a [targeted manifest query](https://developer.android.com/training/package-visibility/declaring) for MAIN with LAUNCHER plus automatically visible packages. It excludes itself and does not cross user profiles. All means all visible results. Some services, system packages and other apps without launchers may be missing.

NetSwitch omits QUERY_ALL_PACKAGES. Full inventory beyond targeted visibility could require that permission. [Google Play policy](https://support.google.com/googleplay/android-developer/answer/10158779?hl=en) treats inventory as sensitive. Broad access would require an eligible core purpose, evidence that narrower queries are insufficient, compliance with disclosure and consent rules, and a Permissions Declaration Form in Play Console. Firewall functionality alone does not guarantee approval. Noncompliance risks removal.

Absence from a scan may mean visibility changed. Removed packages leave the list but preferences remain keyed by package ID, including across updates or reinstallation. The VPN resolves current UID and update time again before adding a package. Preferences follow package IDs, without pinning signing certificates. Review rules after reinstalling software.

## Package map

Under `org.netswitch.app`, `ui` contains shared layout, `navigation`, `theme`, `home`, `profiles` and `settings`.

| Package | Responsibility |
| --- | --- |
| discovery | Installed app identities and visibility |
| rules | User choices and effective blocked sets |
| firewall | Routing decisions independent of service lifetime |
| vpn | Android consent integration, tunnel ownership and packet drain |
| network | Underlying transport and capability monitoring |
| data | Local persistence |
| scheduling | Timed profile changes |

## Local VPN lifecycle

The user starts from Home with at least one saved denial. FirewallControl checks consent, handles Activity Result consent and requests notification access on Android 13+. Denial leaves the firewall inactive. Notification denial can hide the drawer entry. The service checks permission again at start and uses Android revocation events to tear down its tunnel. [Android VPN developer guide](https://developer.android.com/develop/connectivity/vpn)

FirewallService is protected by BIND_VPN_SERVICE and runs in the UI process. It posts an ongoing notification that opens Home and provides Stop. A single worker owns routing and closes the tunnel during teardown. The process-local state reports live membership. DataStore separately stores the theme, reboot opt-in and a session request. A session request is intent to run. It never marks a tunnel active.

- **Process loss** — Android may recreate a started service through START_STICKY. A null restart intent requires a recorded session request and valid consent. Home can show Interrupted if the process comes back without a service. Force-stop, Android’s user-initiated app stop and device policy can prevent restoration.
- **After reboot** — A non-exported BOOT_COMPLETED receiver attempts restoration after unlock when opt-in and prior session intent are both present. It checks VPN authorization before requesting a foreground start. The service rechecks settings and permission. Delivery and background start exemptions vary with OS, battery restrictions and device policy. There are no direct-boot rules, periodic retries or battery exemptions. [Foreground service launch restrictions](https://developer.android.com/develop/background-work/services/fgs/restrictions-bg-start)
- **Stop and recovery** — UI and notification stop, revocation, terminal routing errors and removal of all saved denials end the session and clear the restart request. Saved rules remain. An explicit retry builds a new session. A late worker from a destroyed service cannot publish a new status.
- **VPN conflicts** — Home observes VPN networks visible to its UID while idle. When Android exposes one, Home warns that starting may replace it. Android’s consent check arbitrates VPN ownership. Automatic recovery never asks for consent, and a running session stops on revocation or when another visible VPN appears and consent has been lost. VPNs outside the current profile or hidden from the UID may be indistinguishable from missing consent.

NetSwitch opts out of Android Always-on VPN on API 27 and later. Android 8.0 can ignore that metadata. Starts outside NetSwitch’s supported entry points have no Always-on behavior. Lockdown blocks traffic outside the VPN, including the unselected apps that selective routing leaves on the regular network. The app does not enable lockdown. [VpnService Always-on support](https://developer.android.com/reference/android/net/VpnService)

| State | Meaning |
| --- | --- |
| Disabled | No session, including after the last saved denial is cleared |
| Interrupted | Prior session intent exists but there is no live VPN session |
| Permission required | Consent requested, denied or revoked |
| Starting | Foreground start requested or first tunnel being constructed |
| Active | A non-null descriptor and discard reader were created. Membership is the successful package set |
| Waiting | Session enabled with a notification and no tunnel. A matching eligible rule can start routing automatically |
| Reconfiguring | Replacement underway. The last known set is shown during handoff |
| Stopping | Worker cancellation or cleanup in progress |
| Error | Start, routing or packet drain failed. Inspect settings and retry manually |

## Routing and ownership

1. Combine stored rules, default transport and package changes. Resolve current installed identities on an IO dispatcher. Skip NetSwitch, missing packages, shared UIDs and ambiguous UID mappings. Identical plans are deduplicated. A 150 ms window starts at the first pending edit and retains only the newest plan. Later changes cannot continuously restart the wait. Unchanged installed membership avoids unnecessary tunnel swaps.
2. Build a fresh nonblocking TUN with addresses 192.0.2.1/32 and 2001:db8::1/128, both default routes, and DNS destinations 192.0.2.2 and 2001:db8::2 inside those routes. The DNS addresses have no server. No bypass or excluded routes are requested.
3. Call [addAllowedApplication](https://developer.android.com/reference/android/net/VpnService.Builder#addAllowedApplication(java.lang.String)) only for eligible blocked packages whose identity still matches. **Never establish with zero successful additions.** The controller stops and the Android adapter independently checks the count. An empty Android allowlist would include every app.
4. Establish the replacement before closing the old descriptor. Android switches routing at establishment. One collector serializes transitions and conflates pending plans. A generation check rejects callbacks from retired readers. A failed replacement tears down the old session to avoid leaving stale restrictions.
5. A dedicated reader waits indefinitely in poll on the TUN and a shutdown pipe. Each read reuses one buffer. No packets are parsed, persisted, logged or forwarded. Closing the pipe writer wakes the reader. The worker joins it and closes the descriptors off the main thread.
6. An empty effective eligible set closes the tunnel. The foreground service continues monitoring if any denials remain saved. Android package events trigger fresh UID lookups, so installed apps can rejoin their saved rules and removed apps leave routing. Rules follow package IDs across reinstalls.

## Default network policy

The shared ConnectivityManager callback starts while Home or the service is collecting. It uses ACCESS_NETWORK_STATE and unregisters when observers leave. Callbacks schedule a fresh read of the per-UID default on the same handler after returning. This avoids applying stale event payloads or treating a VPN callback as a physical handover. NetSwitch’s UID is excluded from its own VPN. Capabilities must identify a non-VPN transport. When Wi-Fi and cellular coexist, Android’s default for NetSwitch selects the rules. A VPN, ambiguous capabilities, Ethernet and other unsupported transports use the unknown policy. Airplane mode follows the same default-network events, including Wi-Fi manually restored while airplane mode is on. [ConnectivityManager reference](https://developer.android.com/reference/android/net/ConnectivityManager)

| Default transport | Effective denied package IDs |
| --- | --- |
| Wi-Fi | Wi-Fi denials |
| Mobile data | Mobile denials |
| Offline, unknown or unsupported | Intersection of Wi-Fi and mobile denials |

The fallback preserves explicit both-network denials and avoids expanding a one-network denial to an unrecognized transport. A partial rule can allow traffic until Android identifies the new default.

## Profiles, schedules and temporary rules

An independent DataStore record holds editable profiles, one active profile ID, weekly schedules, and a time-limited override per app. Starter profiles contain no package names. A profile entry specifies both transport choices and can explicitly allow both. Omitting an app inherits its manual rule. Deleting a profile clears its activation and removes schedules pointing to it. Duplicating a profile copies its rules.

| Priority | Rule |
| --- | --- |
| 1 | The global switch controls Android routing. Disabled means NetSwitch applies no block. |
| 2 | The app’s current temporary choice replaces both transport choices. A new timer replaces the old one. |
| 3 | Matching schedules replace the base choice for apps they name. Overlapping schedules combine denials per transport. A scheduled allow applies only if no other matching schedule denies that transport. |
| 4 | The active profile supplies rules for apps it names. |
| 5 | Manual application rules fill in the remaining apps. |

When temporary access ends, the policy is recomputed at the current time. A previously replaced temporary rule cannot return. Home’s switches still edit manual rules. Its routing label reflects actual tunnel membership.

Weekly schedules use the device time zone and local time. The start is inclusive and the end exclusive. For an overnight schedule, the weekday belongs to the start. Items with matching start and end times are rejected. Java time zone rules shift times in a daylight-saving gap forward and choose the earlier occurrence of a repeated wall time. A gap that collapses a window gives an empty window. Temporary durations store an absolute expiration instant that survives restarts and timezone changes. Manual clock changes can shift real elapsed duration.

The app recomputes on time and timezone changes, configuration changes, process recreation and reboot restoration. While observing policy, awake execution delays only until the next boundary. The foreground VPN also keeps one inexact wakeup alarm for that boundary. It cancels the alarm on stop. Sleeps, idle throttling and delayed alarm delivery can delay enforcement, particularly across short windows. A wakeup reapplies the rule for the current time and does not replay missed windows. Schedules never start a disabled firewall. [Android alarms guide](https://developer.android.com/develop/background-work/services/alarms/schedule)

The Quick Settings tile observes live service state while visible. Waiting represents an enabled session with no matching routes. Stop acts on that session directly. Start opens a private activity that forwards the request to Home, where Android consent and foreground start rules already apply. [Android TileService reference](https://developer.android.com/reference/android/service/quicksettings/TileService)

## Routing limitations

Android supports one active VPN per user. Lockdown can prevent unselected apps from bypassing the VPN. Shared UIDs are skipped. Delegated operations from other UIDs, system exemptions and traffic outside this profile cannot be controlled reliably. A full block also captures local IP traffic. New IP routes apply independently of the transport protocol. Existing connections may survive a change or require reconnecting. Service loss and revocation can restore ordinary networking. Device-specific DNS, IPv6, QUIC, handovers and power behavior need the [device checklist](DEVICE_CHECKLIST.md).

This is default-network-based enforcement. An unselected app may explicitly use an available secondary network whose rules would deny it, while a selected UID can be blocked across both interfaces. Android delivers network callbacks after changes occur. The coalescing window, tunnel setup and existing connections can allow traffic during a transition or briefly preserve a previous block. Serial replacement and conflation limit stale work. They cannot make route changes atomic with Android’s network switch.
