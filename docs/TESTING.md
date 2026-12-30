# Verification

## Automated checks

Run from the project root with the SDK and JDK configured as in the README.

```powershell
.\gradlew.bat build lintDebug lintRelease test
```

The build assembles debug and unsigned release APKs. Inspect variant lint reports under `app/build/reports` and JVM results under `app/build/test-results`. HomeViewModelTest covers initial disclosure state, both transitions and immutability. ThemeViewModelTest covers the system default, explicit overrides and switching back. Gradle exposes the debug JVM test task only.

With a disposable emulator running, execute the connected Compose tests. Gradle installs the app and test APKs and may uninstall them afterward.

```powershell
.\gradlew.bat connectedDebugAndroidTest
```

NavigationTest exercises all tabs, reselection, Back, Home state retention, theme changes and activity recreation. Inspect `app/build/reports/androidTests/connected`. These checks cover selection and interaction. Inspect actual colors, contrast and accessibility separately.

Inspect the packaged manifest too. AndroidX may contribute an app-specific signature permission. Check for unexpected network, inventory or VPN access.

```powershell
& "$env:ANDROID_HOME\build-tools\36.0.0\aapt.exe" dump permissions app/build/outputs/apk/debug/app-debug.apk
```

## M0 device checklist

Use a disposable emulator or a designated test device. Record API level and whether the target was virtual or physical.

1. Install the debug APK and launch NetSwitch. Confirm “Firewall off” appears without any permission or VPN prompt.
2. Tap “How will it work?” and check the explanation. Rotate with details open and verify the state survives. Tap “Hide details” and confirm it collapses.
3. Open Profiles, then Settings. Tap Settings again. Verify Back returns directly to Home. Check that Profiles displays an empty state.
4. Verify System default follows the device. Switch to Light and Dark and check contrast, including the system bars. Rotate and switch tabs. A fresh process should default to the device setting.
5. Check large fonts, screen reader order, landscape and system bar insets. Check API 26 and API 37.
6. Confirm normal connectivity remains unchanged. M0 cannot verify blocking.

## Future firewall gate

Before claiming enforcement, exercise real devices on Wi-Fi and cellular with IPv4, IPv6 and dual stack. Compare selected and unselected apps for DNS, private DNS, TCP, UDP, QUIC, existing connections and LAN access. Include empty, stale, shared-UID and removed packages, VPN conflicts, consent denial, lockdown, revocation, network transitions and process restart. Record observed behavior and measure idle and busy power and memory usage separately.
