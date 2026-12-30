# Verification

## Automated checks

Run from the project root with the SDK and JDK configured as in the README.

```powershell
.\gradlew.bat build lintDebug lintRelease test
```

The build assembles debug and unsigned release APKs. Inspect variant lint reports under `app/build/reports` and JVM results under `app/build/test-results`. RuleListTest covers sorting, filters, search and bulk changes across 750 IDs. HomeViewModelTest uses a reactive fake catalog and store to cover incremental app changes, errors, retry, selection and rule updates. ThemeViewModelTest covers the system default and overrides. Gradle exposes the debug JVM test task only.

With a disposable emulator running, execute the connected Compose tests. Gradle installs the app and test APKs and may uninstall them afterward.

```powershell
.\gradlew.bat connectedDebugAndroidTest
```

NavigationTest exercises all tabs, reselection, Back, Home state retention, theme changes and activity recreation. Its rule test needs a visible app other than NetSwitch. It searches a real package ID, changes Wi-Fi and applies a bulk rule, reads back DataStore and restores the original rules. Inspect `app/build/reports/androidTests/connected`. Check actual colors, contrast and accessibility separately.

Inspect the packaged manifest too. AndroidX may contribute an app-specific signature permission. Check for unexpected network, inventory or VPN access.

```powershell
& "$env:ANDROID_HOME\build-tools\36.0.0\aapt.exe" dump permissions app/build/outputs/apk/debug/app-debug.apk
```

## M1 device checklist

Use a disposable emulator or a designated test device. Record API level and whether the target was virtual or physical.

1. Launch NetSwitch and confirm a preview notice without a permission or VPN prompt. Confirm the global switch defaults off on a clean install.
2. Tap “How will it work?” and check the explanation. Rotate with details open and verify the state survives. Tap “Hide details” and confirm it collapses.
3. Open Profiles, then Settings. Tap Settings again. Verify Back returns directly to Home. Check that Profiles displays an empty state.
4. Verify System default follows the device. Switch to Light and Dark and check contrast, including the system bars. Rotate and switch tabs. A fresh process should default to the device setting.
5. Check large fonts, screen reader order, landscape and system bar insets. Check API 26 and API 37.
6. Compare visible launcher apps and automatically visible system apps with the device. Do not require a complete inventory. Search by label and package, including mixed case. Check empty results, system badges and shared UID labels where available.
7. Install, replace with a changed label or icon and remove a disposable launcher app while Home is open. Repeat while backgrounded. Confirm the list updates, selections target visible IDs only and update preferences survive.
8. Change both switches independently. Check Allowed, Partial and Blocked filters. Select all in a filtered list and edit a single network. Confirm unrelated rules remain unchanged. Force-stop, relaunch and verify global and individual choices.
9. On a device with hundreds of apps, profile search, scrolling, icon churn and memory. A bulk unit test is not a rendering benchmark.
10. Confirm normal connectivity remains unchanged. M1 cannot verify blocking.

## Future firewall gate

Before claiming enforcement, exercise real devices on Wi-Fi and cellular with IPv4, IPv6 and dual stack. Compare selected and unselected apps for DNS, private DNS, TCP, UDP, QUIC, existing connections and LAN access. Include empty, stale, shared-UID and removed packages, VPN conflicts, consent denial, lockdown, revocation, network transitions and process restart. Record observed behavior and measure idle and busy power and memory usage separately.
