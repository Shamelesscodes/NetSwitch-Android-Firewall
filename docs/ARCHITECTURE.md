# Architecture

## M0 runtime

One Android application module. MainActivity owns edge-to-edge setup, theme and lifecycle-aware StateFlow collection. HomeScreen renders an immutable HomeUiState and reports disclosure taps. HomeViewModel updates the flow atomically. The expanded state survives activity recreation and resets after process death. No background work, persistent data or permissions are needed. The inactive label is static until service status exists.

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

Android permits one active VPN per user. Explain replacement before consent. Lockdown can prevent bypass and shared UIDs can couple apps. Test these limitations explicitly. No forwarding engine is planned.
