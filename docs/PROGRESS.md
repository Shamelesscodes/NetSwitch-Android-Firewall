# Progress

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
