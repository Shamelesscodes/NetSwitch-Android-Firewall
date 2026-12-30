# Architecture

## M3 runtime

One Android application module. MainActivity applies the selected palette and system bar contrast. It observes ThemeViewModel using lifecycle-aware StateFlow collection. The activity owns the theme selection so changing destinations preserves it. System default follows the device. Explicit Light and Dark choices last for the session.

The Compose NavHost in `ui.navigation` is the source of truth for the selected bottom tab. Home is the root. Selecting another tab pops back to Home and restores that tab’s saved state. Repeated taps do nothing. Back from either sibling returns to Home.

The Home destination owns HomeViewModel. It combines AppCatalog and RuleRepository flows with search, filter and selection state. HomeScreen observes immutable snapshots while started. Selection applies only to the displayed results. Search and filter changes clear it. Profiles has no state yet. Settings sends theme changes to the activity.

AndroidAppCatalog registers a package receiver before the initial scan. Add, removal, replacement and change events trigger conflated rescans. Collection ends with the screen and a new subscription rescans after missed events. PackageManager reads, label loading and locale-aware sorting run off the main thread. Equal names sort by package ID. System and updated system flags identify system apps. Shared UID labels reflect visible siblings only.

The keyed LazyColumn requests icons for composed rows. AppIcons limits concurrent loads to three and caches up to 4 MiB of scaled bitmaps. Each scan changes the cache key generation so replaced apps cannot display stale cached icons. Unavailable labels fall back to IDs and missing icons to initials.

PreferenceRules performs atomic Preferences DataStore edits on the latest snapshot. It stores two denied ID sets. An absent ID means allowed. A bulk edit is one transaction. Filtering never rescans packages. A read failure offers retry and a failed write leaves observed preferences unchanged.

## Package visibility and distribution

On Android 11 and later, apps targeting API 30 or later receive filtered results. NetSwitch uses a [targeted manifest query](https://developer.android.com/training/package-visibility/declaring) for MAIN with LAUNCHER plus automatically visible packages. It excludes itself and does not cross user profiles. All means all visible results. Some services, system packages and other apps without launchers may be missing.

NetSwitch omits QUERY_ALL_PACKAGES. Full inventory beyond targeted visibility could require that permission. [Google Play policy](https://support.google.com/googleplay/android-developer/answer/10158779?hl=en) treats inventory as sensitive. Broad access would require an eligible core purpose, evidence that narrower queries are insufficient, compliance with disclosure and consent rules, and a Permissions Declaration Form in Play Console. Firewall functionality alone does not guarantee approval. Noncompliance risks removal.

Absence from a scan may mean visibility changed. Removed packages leave the list but preferences remain keyed by package ID, including across updates or reinstallation. The VPN resolves current UID and update time again before adding a package. Preferences follow package IDs, without pinning signing certificates. Review rules after reinstalling software.

## Package map

Under `org.netswitch.app`, `ui` contains shared layout, `navigation`, `theme`, `home`, `profiles` and `settings`. Scheduling is reserved for later work.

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

The user starts from Home with at least one saved denial. FirewallControl checks consent, handles Activity Result consent and requests notification access on Android 13+. Denial of VPN consent leaves Permission required. Notification denial can hide the drawer entry. FirewallRuntime checks consent again before requesting the foreground service. A saved preference never starts the VPN. [Android VPN developer guide](https://developer.android.com/develop/connectivity/vpn)

FirewallService is protected by BIND_VPN_SERVICE and runs in the UI process. It posts a low-importance ongoing notification with an immutable Stop action and starts a single cancellable worker. It uses START_NOT_STICKY and opts out of always-on mode. Foreground startup, routing and reader failures are surfaced. No automatic restart or boot receiver exists.

| State | Meaning |
| --- | --- |
| Disabled | No session, including after the last saved denial is cleared |
| Permission required | Consent requested, denied or revoked |
| Starting | Foreground start requested or first tunnel being constructed |
| Active | A non-null descriptor and discard reader were created. Membership is the successful package set |
| Waiting | Session enabled with a notification and no tunnel. A matching eligible rule can start routing automatically |
| Reconfiguring | Replacement underway. The last known set is shown during handoff |
| Stopping | Worker cancellation or cleanup in progress |
| Error | Start, routing or packet drain failed. Inspect settings and retry manually |

## Routing and ownership

1. Combine stored rules, default transport and package changes. Resolve current installed identities on an IO dispatcher. Skip NetSwitch, missing packages, shared UIDs and ambiguous UID mappings. Identical plans are deduplicated and changes settle for 150 ms before a replacement. Unchanged installed membership avoids unnecessary tunnel swaps.
2. Build a fresh nonblocking TUN with addresses 192.0.2.1/32 and 2001:db8::1/128, both default routes, and DNS destinations 192.0.2.2 and 2001:db8::2 inside those routes. The DNS addresses have no server. No bypass or excluded routes are requested.
3. Call [addAllowedApplication](https://developer.android.com/reference/android/net/VpnService.Builder#addAllowedApplication(java.lang.String)) only for eligible blocked packages whose identity still matches. **Never establish with zero successful additions.** The controller stops and the Android adapter independently checks the count. An empty Android allowlist would include every app.
4. Establish the replacement before closing the old descriptor. Android switches routing at establishment. One collector serializes transitions and conflates pending plans. A generation check rejects callbacks from retired readers. A failed replacement tears down the old session to avoid leaving stale restrictions.
5. A dedicated reader waits indefinitely in poll on the TUN and a shutdown pipe. Each read reuses one buffer. No packets are parsed, persisted, logged or forwarded. Closing the pipe writer wakes the reader. The worker joins it and closes the descriptors off the main thread.
6. An empty effective eligible set closes the tunnel. The foreground service continues monitoring if any denials remain saved. UI stop, notification stop, revocation, reader failure and removal of all saved denials end the session and remove its notification. M4 will address broader recovery.

## Default network policy

The shared ConnectivityManager callback starts while Home or the service is collecting. It uses ACCESS_NETWORK_STATE and unregisters when observers leave. Callbacks schedule a fresh read of the per-UID default on the same handler after returning. This avoids applying stale event payloads or treating a VPN callback as a physical handover. NetSwitch’s UID is excluded from its own VPN. Capabilities must identify a non-VPN transport. When Wi-Fi and cellular coexist, Android’s default for NetSwitch selects the rules. A VPN, ambiguous capabilities, Ethernet and other unsupported transports use the unknown policy. Airplane mode follows the same default-network events, including Wi-Fi manually restored while airplane mode is on. [ConnectivityManager reference](https://developer.android.com/reference/android/net/ConnectivityManager)

| Default transport | Effective denied package IDs |
| --- | --- |
| Wi-Fi | Wi-Fi denials |
| Mobile data | Mobile denials |
| Offline, unknown or unsupported | Intersection of Wi-Fi and mobile denials |

The fallback preserves explicit both-network denials and avoids expanding a one-network denial to an unrecognized transport. A partial rule can allow traffic until Android identifies the new default.

## Limits

Android supports one active VPN per user. Lockdown can prevent unselected apps from bypassing the VPN. Shared UIDs are skipped. Delegated operations from other UIDs, system exemptions and traffic outside this profile cannot be controlled reliably. A full block also captures local IP traffic. New IP routes apply independently of the transport protocol. Existing connections may survive a change or require reconnecting. Service loss and revocation can restore ordinary networking. Device-specific DNS, IPv6, QUIC, handovers and power behavior need the [device checklist](DEVICE_CHECKLIST.md).

This is default-network-based enforcement. An unselected app may explicitly use an available secondary network whose rules would deny it, while a selected UID can be blocked across both interfaces. Android delivers network callbacks after changes occur. The debounce, tunnel setup and existing connections can allow traffic during a transition or briefly preserve a previous block. Serial replacement and conflation limit stale work. They cannot make route changes atomic with Android’s network switch.
