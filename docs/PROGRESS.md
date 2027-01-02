# Progress

## M8 release preparation · 2027-01-02

Prepared version 1.0.0 (code 2) with an unsigned, non-debuggable release configuration. Added a release checker, offline third-party notices and runtime inventory, public documentation, issue forms, read-only CI and real emulator screenshots. See the [release-readiness report](RELEASE_READINESS.md) for output paths, checksum, open checks and owner decisions.

- Clean offline build, both APK variants, instrumentation APK and 37 JVM tests passed. Each lint variant reported zero errors and one offline version notice.
- All 18 instrumentation tests passed on API 36.1 with zero ignored. A separate cold start showed an app ANR and System UI also hung. The app rendered on restart. Investigate on physical devices before release.
- Local release inspection, YAML parsing and local Markdown link checks passed. Hosted CI and F-Droid were not run. The release remains unsigned and unpublished. No project license was finalized.

## M7 engineering audit · 2027-01-01

See the [audit](AUDIT.md) for findings, remediation, emulator measurements and residual risks. The [physical-device matrix](DEVICE_CHECKLIST.md#m7-physical-device-matrix) covers Android API 26–37 and vendor-specific checks. Physical validation remains outstanding.

- Updated the checksum-pinned Gradle wrapper, bounded VPN update coalescing, guarded shutdown and permission loss, retired observed expired timers, handled network query failures, removed the automatic downloadable font request and reused unfiltered catalogs. Kept the selective discard VPN.
- All 37 JVM tests passed, including sustained churn, network flapping, UID changes, authorization failure and retry, rule combinations and 3,000 synthetic applications. Debug, unsigned release and test APKs built. Debug and release lint reported zero errors and 11 version notices each. Lint initially could not resolve the AndroidX Startup provider referenced by the manifest. Declaring the same previously transitive Apache 2.0 dependency directly resolved it. Release APK inspection confirmed the permission list, backup exclusion and missing emoji initializer.
- The first Gradle connected run passed 17 of 18 tests. The Wi-Fi edit timed out with a System UI hang. A retry hit a package installation timeout. The emulator also showed system service failures and Android killed several instrumented launches for slow startup. These incidents remain a cold-start check on physical hardware.
- A fresh four-core API 36.1 emulator eventually ran the unchanged APKs via AndroidJUnitRunner in airplane mode. All 18 tests passed with zero ignored, including the earlier Wi-Fi edit failure. Both pipe samples showed 117 process descriptors before and after 50 cycles. See the audit for the limits of these observations.
- No new end-to-end traffic or battery test was performed. The prior packet evidence is recorded under M2 and M3. Real IPv6, Private DNS, QUIC, existing sockets, sustained traffic, idle power, OEM restrictions and UI profiling remain open.

## M6 complete · 2027-01-01

Added first-run VPN guidance, About and privacy, dynamic palettes, a service-backed status card, adaptive app controls, confirmation for bulk edits, and separate profile and schedule views. No new dependencies or permissions. The debug APK permission list was checked with aapt.

- Debug, unsigned release and Android test APKs built. All 29 JVM tests passed. Both lint reports have zero errors and ten version notices each. The final checks included a modifier default cleanup and plural resources for bulk confirmation. Connected tests ran before those two lint fixes.
- All 11 Android tests passed on an API 36.1 emulator, including six Compose tests. After final icon and row spacing adjustments, the app-editing test passed again on the rebuilt APK.
- The emulator System UI initially stopped responding and recovered. Visual checks covered light onboarding and Home at 720 × 1600, the revised dark Home at the same size, and dark Profiles, empty Schedules, Settings and About at 480 × 960.
- Physical-device review remains for live firewall states, populated schedules, editor dialogs, large fonts, TalkBack, keyboard interaction, older Android palettes and larger screens. See the [M6 checklist](DEVICE_CHECKLIST.md#m6-visual-and-accessibility-review).


## M5 complete · 2027-01-01

Added editable starter profiles, one active profile, weekly schedules, per-app block and allow timers, and a Quick Settings control. Automation shares the existing discard VPN and runs within a user-enabled session.

- Debug and release builds and all 29 JVM tests passed. The eight automation tests cover overnight windows, timezone and daylight-saving behavior, rule precedence, timer replacement and profile management. Debug and release lint reported zero errors and ten version notices each.
- All eight connected Android tests passed on an API 36.1 emulator, including persistence of profiles, overnight schedules and temporary overrides.
- A ninth connected test, run separately, observed the shared policy restore a manual denial when a temporary allow expired with the emulator awake.
- A Quick Settings tile tap opened Android VPN consent, started the foreground session, and let the Wi-Fi denial route the expected test UID. Emulator system services restarted during the manual timer check. The full timer UI-to-tunnel path and the tile Stop action still need device verification.
- Scheduling uses one inexact alarm while protection is enabled. Check timing under device idle, boot restoration and OEM battery restrictions using the [device checklist](DEVICE_CHECKLIST.md#m5-profiles-schedules-and-timers).

## M4 complete · 2026-12-30

Theme and reboot opt-in persist separately from Wi-Fi and mobile rules. The service owns live enforcement state. A saved session request lets Android attempt recreation and permits opted-in boot restoration after unlock. Stop and revocation clear that request. Home reports an interrupted session as inactive and warns about visible VPN conflicts.

- Debug and release builds and 21 JVM tests passed. Lint reported zero errors and ten version notices per variant. APK inspection confirmed RECEIVE_BOOT_COMPLETED plus the existing network-state, foreground and notification permissions.
- All seven connected Android tests passed. Coverage includes on-disk configuration reopening, activity recreation, inactive status with saved session intent, and TUN descriptor cleanup.
- On the API 36.1 emulator, killing the firewall process caused Android to restart it under a new PID. A new tunnel applied the same blocked UID before Home reopened.
- With reboot restoration enabled, a real emulator reboot restored the foreground service and the same blocked UID before Home reopened. Android queued the boot broadcast after unlock and delivered it later. Uninstalling the target app removed its route. Reinstalling it under a different UID restored the saved block.
- Tapping the ongoing notification opened MainActivity. Its expanded Stop action removed the VPN route.
- Always-on is opted out and lockdown is incompatible with the intended direct path for apps outside the tunnel. Cross-profile VPN visibility, OEM startup restrictions and behavior across supported OS releases remain device checks. See the [physical-device checklist](DEVICE_CHECKLIST.md).

## M3 complete · 2026-12-30

The Wi-Fi and mobile denials apply independently to Android’s default network for the NetSwitch UID. Unknown, unsupported and offline states retain only both-network denials. The foreground session waits without a tunnel when no saved rule can be routed. Home shows the current default and actual routed membership.

- `build lintDebug lintRelease test` passed. Debug and unsigned release APKs assembled. All 20 JVM tests passed. Lint reported zero errors and ten version notices per variant. APK inspection confirmed ACCESS_NETWORK_STATE and the existing foreground and notification permissions.
- All five connected Android tests passed on rerun. The initial run encountered an emulator System UI hang and a saved-rule test timeout. The test now allows up to 30 seconds for storage and names the edit if it times out.
- On the API 36.1 emulator, two disposable apps used opposite partial rules. Android diagnostics assigned only the Wi-Fi-denied UID on Wi-Fi and only the mobile-denied UID after Wi-Fi was disabled. With airplane mode on and both transports unavailable, the VPN disappeared and Home showed Waiting. Restoring Wi-Fi while airplane mode remained enabled reinstated only the Wi-Fi-denied UID. Repeated diagnostics showed the same VPN network ID on steady Wi-Fi and cellular. These checks inspected routing and UI state.
- The first emulator run exposed repeated replacements when VPN-related callbacks were interpreted directly as transport changes. Reading the current default after callbacks return resolved the repeated replacements in the retest.
- Physical radio handovers, secondary-network binding and packet delivery during a transition require device testing. Default-network selection does not guarantee strict per-interface filtering or a leak-free handover. See the [physical-device checklist](DEVICE_CHECKLIST.md).

## M2 complete · 2026-12-30

Added explicit VPN consent, foreground service and stop notification, dual-stack per-app discard routing, live membership and skipped counts, package reconciliation and serialized tunnel replacement. Only full rules are enforced. The old global preference is ignored. A session never starts automatically from stored rules.

### Automated checks

- Gradle build, test, lintDebug and lintRelease passed. Debug and unsigned release APKs assembled. Sixteen JVM tests passed, including seven engine tests with fake builders. No skips or failures.
- Five connected tests passed on the API 36.1 emulator. Two used Android pipes to verify reader cancellation, descriptor closure, repeated close and disconnect reporting. These are separate from network probes.
- Lint reported zero errors and ten version notices per variant after documenting a service-specific ForegroundServicePermission exception. Android reported an ongoing foreground notification and systemExempted type 0x400. The APK has no exact-alarm, internet or broad package inventory permission.

### Controlled emulator observations

Three disposable clients in separate UIDs contacted a host-loopback test listener at the emulator alias 10.0.2.2. These were ad hoc checks, not an external internet test. Temporary listener and emulator stopped after use. Android showed the IPv4 and IPv6 default routes, both DNS destinations and per-UID routing. The emulator had an initial System UI hang during startup.

| Scenario | Results |
| --- | --- |
| Consent | Cancel showed Permission required. Approval started the VPN. Disconnect through Android Settings removed the VPN and restored client replies |
| Final baseline | All three clients received TCP and UDP echoes and a direct DNS response for probe.test |
| Client 1 blocked | Client 1 timed out on all three. Clients 2 and 3 received all replies |
| Clients 1 and 2 blocked | Both timed out on all three. Client 3 received all replies |
| Client 2 changed to Partial | Fresh TCP, UDP and direct DNS all succeeded. A six-second TCP control exchange completed |
| Stop and empty list | Home stop restored client traffic. Clearing the last full rule and uninstalling the last eligible app each removed the VPN and service |

An earlier short-timeout echo listener produced intermittent missing TCP replies in bypass and VPN-off controls. The final comparison used a concurrent listener with a longer server timeout. A TCP test spanning reconfiguration reported SocketException. It did not establish the exact time of interruption. No immediate termination guarantee is made.

### Outstanding verification

See [physical-device checklist](DEVICE_CHECKLIST.md). No physical device test, YouTube/Instagram comparison, external IPv6 traffic, Android resolver, Private DNS, QUIC, actual transport handover, sustained resource profile or notification Stop interaction was verified. Burst tests used simulated plans. M3 has not started.

## M1 complete · 2026-12-30

M1 added visible applications with icons, package IDs, system and shared UID indicators, search, five filters, independent network preferences, multi-selection and bulk edits. It saved preferences only. M2 supersedes the global preference with live service state.

### Verification

- Gradle build, test, lintDebug and lintRelease passed. Debug and unsigned release APKs assembled. Nine JVM tests passed, including bulk edits for 750 IDs. Lint reported zero errors and ten version notices per variant. Package visibility lint is locally suppressed at the scan because filtered results are intentional. Initial assembly packaged AndroidX graphics and DataStore native libraries without stripping symbols.
- Three connected tests passed with no skips on the temporary API 36.1 emulator. The rule test exercised a visible package, individual Wi-Fi change, bulk denial and DataStore readback. An initial keyboard action failure prompted an explicit Search action. A separate rapid-input check passed after making text edits synchronous.
- ADB checks with a disposable launcher APK verified installation, changed label after replacement, removal, retained partial preferences after reinstall and the global switch after force-stop. Visible counts changed from 113 to 114 and back. A transient emulator System UI hang was dismissed. Final standalone cold launch and empty search results passed.
- The debug APK declared only the AndroidX app-specific signature permission. No internet or broad inventory permission was present.
- Physical devices, profile and vendor visibility differences, API 26 and 37 runtime, accessibility, and scrolling and memory measurements with hundreds of installed apps remain unverified.

## M0 complete · 2026-12-30

Extended the original single-screen scaffold with a Gradle version catalog, Navigation Compose, Home, Profiles and Settings, session theme overrides, reusable screen layout, and automated navigation tests. Package guides mark future feature boundaries without adding runtime services.

### Verification

- Windows 11, Android Studio JBR 21.0.8, Gradle 9.5.0, SDK Platform 37.0 and Build Tools 36.0.0. The shell used a session override for the stale global JAVA_HOME.
- Final Gradle build, test, lintDebug and lintRelease passed. Both debug and unsigned release APKs assembled. Gradle packaged libandroidx.graphics.path.so unchanged after a symbol stripping warning.
- JVM suite passed three tests with zero failures, errors or skips. Lint reported zero errors and eight tool or dependency update notices per variant.
- Both connected Compose tests passed on the API 36.1 emulator with zero skips. Verified tab selection, Back to Home, preserved Home details, all three theme selections and activity recreation. The initial input injection failure was resolved by pinning test-only Espresso 3.7.0.
- The first standalone launch timed out with an emulator System UI error during the build. A separate ADB cold launch and both Home disclosure transitions passed afterward. The APK declared only the AndroidX app-specific receiver permission.
- No physical device was connected. API 26 and 37 runtime checks, system theme changes, visual contrast, large fonts, accessibility and physical connectivity remain manual checks. M0 has no packet filtering to verify.

Theme choices reset on process death. Durable preferences belong to M4. Confirm the application ID and select an open-source license before distribution.
