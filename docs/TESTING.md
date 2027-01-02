# Verification

## 1.0.0 release gate

Use [build instructions](BUILD.md) and [release checks](RELEASE.md) on the exact reviewed revision. The [GitHub Actions workflow](../.github/workflows/android.yml) compiles the instrumentation APK, runs JVM tests and both lint variants, and checks the unsigned APK. Connected tests still require Android. Check version code, signing identity and release behavior again after authorized signing. Record unresolved physical cases in the [readiness report](RELEASE_READINESS.md).

If the Gradle connected harness fails during installation on a disposable emulator, install both debug APKs using adb and run the same instrumentation directly. Use a fresh Android profile without a VPN grant and verify the runner reports all cases. A zero adb exit code alone is insufficient.

```sh
adb install -r app/build/outputs/apk/debug/app-debug.apk
adb install -r app/build/outputs/apk/androidTest/debug/app-debug-androidTest.apk
adb shell am instrument -w org.netswitch.app.test/androidx.test.runner.AndroidJUnitRunner
```

## M7 audit reproduction

Use the [audit](AUDIT.md) and [device matrix](DEVICE_CHECKLIST.md#m7-physical-device-matrix). Run the commands below on a disposable AVD with fresh app data and no existing VPN grant. The unapproved-service case skips if a firewall is running or consent already exists. Check skipped counts in the XML.

- FirewallTest uses virtual time and fake builders. It covers 40 ms continuous changes, a cancellation before handoff, removal, new identities, authorization failure and retry. It does not measure Android route latency.
- AutomationTest enumerates overlapping transport choices and checks expiry after deleting a scheduled profile. AutomationStoreTest checks pruning across a reload. RuleListTest includes 3,000 synthetic records.
- ComponentSecurityTest checks installed binding permissions, component visibility, the font startup provider and unnecessary permissions. NavigationTest requests a service start without consent in the foreground and checks cleanup.
- DiscardTunnelTest feeds a pipe, records whole-process CPU and PSS, and checks closure over 50 reader cycles. Search connected test logs for NetSwitchAudit. A pipe coalesces writes. It does not approximate packet-per-read cost, system networking or battery consumption. Process descriptor counts can include unrelated instrumentation resources.
- Inspect the release APK with aapt dump permissions and aapt dump xmltree on AndroidManifest.xml. Check both default routes, synthetic DNS destinations and UID selection separately in VpnRoutes. Use the M2 procedure for packet probes.
- Resolve the shipping graph with `./gradlew :app:dependencies --configuration releaseRuntimeClasspath`. Check for failed resolution, exclude constraint-only rows, follow version substitutions, deduplicate Maven group, artifact and version, and compare against current advisories. Review build tools separately. Check Gradle distribution and wrapper JAR hashes after any upgrade.

## Automated checks

Run from the project root with the SDK and JDK configured as in the README.

```powershell
.\gradlew.bat build lintDebug lintRelease test
```

The build assembles debug and unsigned release APKs. Inspect variant lint reports under `app/build/reports` and JVM results under `app/build/test-results`. FirewallTest checks the empty guard, serialized replacement, burst changes, cancellation and simulated cellular, Wi-Fi and offline transitions. DefaultTransportTest covers effective denials and capability classification. RuleListTest covers sorting, filters, search and bulk changes across 750 IDs. HomeViewModelTest uses a fake catalog and store to cover app changes, errors, retry and edits. ThemeModeTest covers the system default and overrides. Gradle exposes the debug JVM test task only.

With a disposable emulator running, execute the connected Compose tests. Gradle installs the app and test APKs and may uninstall them afterward.

```powershell
.\gradlew.bat connectedDebugAndroidTest
```

DiscardTunnelTest exercises wakeup, repeated close and unexpected disconnect using Android pipe descriptors. NavigationTest exercises all tabs, reselection, Back, Home state retention, theme changes and activity recreation. Its rule test needs a visible app other than NetSwitch. It searches a real package ID, changes Wi-Fi and applies a bulk rule, reads back DataStore and restores the original rules. Inspect `app/build/reports/androidTests/connected`. Check actual colors, contrast and accessibility separately.

Inspect the packaged manifest too. Expect network state, foreground service, systemExempted and notification permissions, plus an AndroidX app-specific signature permission. BIND_VPN_SERVICE protects the service. Verify no internet, exact-alarm or broad package inventory permission is present.

M4 adds `RecoveryPolicyTest` for the user, system-restart and reboot gates. The connected `ConfigurationPersistenceTest` reopens both DataStore files in new coroutine scopes to check durable settings, rules and Stop intent. `NavigationTest` verifies that a persisted request alone shows an interrupted session after recreation. The boot receiver requires RECEIVE_BOOT_COMPLETED. See the [device checklist](DEVICE_CHECKLIST.md#m4-restoration) for lifecycle behavior that requires an Android reboot or a second VPN.

M5 adds `AutomationTest` for overnight and weekday behavior, DST and timezone changes, rule precedence, expiry and profile editing. The connected `AutomationStoreTest` checks the persisted profile, schedule and timer record and observes the shared policy at an awake timer expiry. For live VPN boundary tests, use a disposable app, enable the firewall with a future rule, and inspect actual UID routing before and after the next boundary. Compare tile status with the same routing state. See the [M5 device checklist](DEVICE_CHECKLIST.md#m5-profiles-schedules-and-timers).

```powershell
& "$env:ANDROID_HOME\build-tools\36.0.0\aapt.exe" dump permissions app/build/outputs/apk/debug/app-debug.apk
```

## Home checks

Use a disposable emulator or a designated test device. Record API level and whether the target was virtual or physical.

1. On a fresh install read the welcome screen, choose apps and confirm no system consent prompt appears. Reopen the app and check that Home opens directly. Launch NetSwitch and check that the switch is disabled before any saved denial. Expect no permission prompt until a start request.
2. Tap “How it works” and check the explanation. Rotate with details open and verify the state survives. Tap “Hide details” and confirm it collapses.
3. Open Profiles, then Settings. Tap Settings again. Verify Back returns directly to Home. Check the four editable starter profiles, open Schedules and cancel an edit. Check Settings → About and privacy.
4. Verify System default follows the device. Switch to Light and Dark and check contrast, including the system bars. Rotate and switch tabs. A fresh process should remember the chosen mode.
5. Check large fonts, screen reader order, landscape and system bar insets. Check API 26 and API 37.
6. Compare visible launcher apps and automatically visible system apps with the device. Do not require a complete inventory. Search by label and package, including mixed case. Check empty results, system badges and shared UID labels where available.
7. Install, replace with a changed label or icon and remove a disposable launcher app while Home is open. Repeat while backgrounded. Confirm the list updates, selections target visible IDs only and update preferences survive.
8. Change both switches independently. Check Allowed, Partial and Blocked filters. Select all in a filtered list and edit a single network. Confirm unrelated rules remain unchanged. Force-stop, relaunch and verify individual choices persist and the firewall reports an inactive or interrupted session.
9. On a device with hundreds of apps, profile search, scrolling, icon churn and memory. A bulk unit test is not a rendering benchmark.

## M6 interface checks

NavigationTest enters Home through the welcome screen when present. It checks the inactive count and privacy page, cancels profile deletion and schedule creation, and exercises navigation, theme persistence and rule editing. ConfigurationPersistenceTest reopens the welcome flag. See the device checklist for visual and accessibility checks.

## M2 emulator comparison

Use a disposable AVD. Do not replace a user's active VPN. Install three disposable launcher apps with distinct UIDs and network permission. Use a test-only host listener bound to loopback, reachable from the emulator at 10.0.2.2. These fixtures are independent of NetSwitch and are not needed for product operation.

1. Verify fresh one-byte TCP and UDP echoes on port 39425 and a direct UDP DNS request for probe.test on port 53 returning 192.0.2.77. Measure all three clients before activation.
2. Reject then accept Android VPN consent. Check the ongoing notification. Inspect `adb shell dumpsys connectivity` for the VPN UID ranges, IP addresses, DNS and both default routes. Inspect `adb shell dumpsys activity services org.netswitch.app` for foreground status.
3. Block one client, then two. Compare fresh requests with the remaining allowed client each time. Change one blocked client to Partial and retest. Confirm the third client stays outside the VPN.
4. Separately stop from Home, disconnect through Android VPN settings, clear the last rule and uninstall the last routed client. Check service and network disappearance. Stop all test listeners.

Direct DNS queries do not exercise the Android system resolver. A route listing does not prove end-to-end IPv6 or QUIC behavior. These ad hoc probes are separate from Gradle tests. Record inconclusive baselines or timeouts explicitly. See [physical-device checklist](DEVICE_CHECKLIST.md) for remaining coverage.
