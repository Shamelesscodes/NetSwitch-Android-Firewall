# Architecture

## M0 runtime

One Android application module. MainActivity applies the selected palette and system bar contrast. It observes ThemeViewModel using lifecycle-aware StateFlow collection. The activity owns the theme selection so changing destinations preserves it. System default follows the device. Explicit Light and Dark choices last for the session.

The Compose NavHost in `ui.navigation` is the source of truth for the selected bottom tab. Home is the root. Selecting another tab pops back to Home and restores that tab’s saved state. Repeated taps do nothing. Back from either sibling returns to Home.

The Home destination owns HomeViewModel. HomeScreen renders immutable HomeUiState and sends disclosure taps upstream. The expanded state survives activity recreation and resets after process death. Profiles has no state yet. Settings sends theme changes to the activity. No background work or persistent storage is needed. The inactive label is static until service status exists.

## Package map

Under `org.netswitch.app`, `ui` contains shared layout, `navigation`, `theme`, `home`, `profiles` and `settings`. The following sibling directories contain design notes only. Add implementations in their respective milestones.

| Package | Responsibility |
| --- | --- |
| discovery | Installed app identities and visibility |
| rules | User choices and effective blocked sets |
| firewall | Routing decisions independent of service lifetime |
| vpn | Android consent integration, tunnel ownership and packet drain |
| network | Underlying transport and capability monitoring |
| data | Local persistence |
| scheduling | Timed profile changes |

## Planned boundaries

- M1 isolates PackageManager access behind an app catalog. Load off the main thread and avoid retaining full-size icons. Distinguish package identity from labels. Account for visibility limits, shared UIDs and Android user profiles.
- M2 separates desired selections from observed service status. Obtain system VPN consent in the activity. A foreground VpnService owns the tunnel descriptor and a cancellable reader. Surface consent denial, revocation and setup failure. Never infer protection from a saved preference.
- M3 combines the selection with underlying network capabilities from ConnectivityManager. Serialize reconfiguration and ignore stale callbacks.
- M4 stores configuration in private Preferences DataStore. Reconcile restored selections with installed packages. Do not persist traffic or destinations.

## Planned M2 routing contract

1. Resolve the effective blocked packages. If empty, close any active tunnel and stay off.
2. Build a fresh interface with IPv4 and IPv6 addresses, default routes for both families and VPN DNS addresses inside the discarded routes. Add only blocked packages using [addAllowedApplication](https://developer.android.com/reference/android/net/VpnService.Builder#addAllowedApplication(java.lang.String)). Android’s allowlist here means membership in the tunnel.
3. Count successful additions. Packages can disappear between discovery and setup. **Never call establish with zero successful additions** because Android would include all apps. Report unresolved selections and never claim full coverage on partial failure.
4. On success drain packets using blocking reads and a reusable buffer. Discard without parsing, logging, forwarding or decrypting. Default routes cover local IP destinations too. Verify DNS, TCP, UDP and QUIC on devices.
5. Release the descriptor and reader on replacement, stop, error or revocation. Avoid busy loops. Validate replacement gaps and existing sockets before making isolation claims.

## Planned service lifecycle and limits

Start from an explicit user action. Check [VpnService.prepare](https://developer.android.com/develop/connectivity/vpn) before starting. Denial leaves the service off. Protect the service with BIND_VPN_SERVICE. After authorization, start it in the foreground with a visible status notification and a stop action. Only a valid established descriptor with a running reader counts as active.

Serialize updates to rules and network state. Establish a replacement before retiring the previous reader when possible. On failure report which configuration remains active. On revocation, stop, reader failure or empty selection, close the interface, unblock and join the reader, clear the notification and stop the service. Cleanup must tolerate repeated calls. After process loss, recheck consent and effective rules before any restart.

Android permits one active VPN per user. Explain replacement before consent. Lockdown can prevent bypass and shared UIDs can couple apps. The VPN cannot control requests delegated to a different UID. While the service is down, normal connectivity may resume. Verify existing sockets, DNS behavior, IPv6, handovers and vendor power restrictions on devices. No forwarding engine is planned.
