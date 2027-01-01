# NetSwitch

NetSwitch is a no-root Android firewall. A local VPN drops packets from selected apps on the device. Other apps use the normal network. There is no remote VPN endpoint, forwarding engine, HTTPS inspection, account, telemetry or app internet permission.

## Using NetSwitch

On first launch, read the local VPN explanation and tap **Choose apps**. This opens Home without requesting permission. Revisit the explanation under **Settings → About and privacy**. Android 12 and later use system dynamic colors. Choose System default, Light or Dark under Appearance.

1. Search visible apps by label or package name. Turn off Wi-Fi, mobile data or both for an app. To edit several apps, select them and choose **Edit rules**.
2. Turn on **Local firewall**. Starting may replace another VPN in the current Android profile. Accept the Android VPN prompt. Notification access makes the ongoing Stop action visible.
3. Check **Blocked now** for the total number of packages currently routed into the tunnel, independent of search and filters. Check the default network and each app’s routing label. **Currently blocked** means the app is routed into the discard tunnel. Filters describe saved rules. Missing and shared-UID packages are skipped.
4. Stop with the main switch or notification. If the current network has no eligible blocks, NetSwitch waits without a tunnel and resumes when a rule matches. If there are no existing or future blocks, the service stops.

Use **Profiles** to activate, rename, edit, duplicate or delete a rule set. The four starter profiles are empty so you can pick apps from your own device. Under **Profiles → Schedules**, schedule selected apps or a profile by local time and weekday. If the end is earlier than the start, the schedule ends the following day.

Tap the clock icon beside an app to block or allow both networks for 15 minutes, 30 minutes, one hour or a custom number of minutes. **Profiles** shows running timers and offers **End now**. Add **Local firewall** from Quick Settings to stop the session or start from Home, where Android can request VPN consent.

Schedules and timers work within an enabled firewall session. Android can delay background boundaries. When a timer expires, the rules that apply at that moment take over. [Precedence and timing](docs/ARCHITECTURE.md#profiles-schedules-and-temporary-rules)

Rules follow Android’s default network for NetSwitch, even when both Wi-Fi and cellular are available. During offline periods or on an unsupported or unknown transport, only rules that block both apply. Selected apps enter a UID-wide discard tunnel that also covers local IP destinations. Apps explicitly using another network may see different results from their saved preference for that transport. Traffic may pass during handover before routes update. Always-on and lockdown are unsupported.

Rules persist locally by package ID, including across reinstallation. Settings saves the theme and offers optional firewall restoration after reboot. Restoration requires an enabled session at shutdown, user unlock, existing VPN consent and Android allowing the service to start. Home shows whether protection is active or was interrupted. Android controls notification visibility and VPN consent. [Lifecycle and recovery](docs/ARCHITECTURE.md#local-vpn-lifecycle)

See the [security and performance audit](docs/AUDIT.md), [test evidence and limitations](docs/PROGRESS.md) and the [physical-device checklist](docs/DEVICE_CHECKLIST.md).

## Build

Use JDK 17 or 21, Android SDK Platform 37.0 and Build Tools 36.0.0. Set JAVA_HOME and ANDROID_HOME in your environment, or open this directory in an Android Studio version compatible with AGP 9.3.3. The first build needs internet access for build dependencies.

```powershell
.\gradlew.bat :app:assembleDebug
```

On macOS or Linux use `./gradlew :app:assembleDebug`. Find the debug APK at `app/build/outputs/apk/debug/app-debug.apk`. Minimum Android version is 8.0 (API 26).

The [version catalog](gradle/libs.versions.toml) pins plugin and library versions. The Compose BOM coordinates Material 3 and Compose test dependencies. Repository declarations live in settings.gradle.kts.

Read the [architecture](docs/ARCHITECTURE.md), [decisions](docs/DECISIONS.md), [roadmap](docs/ROADMAP.md), [testing guide](docs/TESTING.md) and [progress](docs/PROGRESS.md).

## Licensing

An open-source release is planned. The owner has yet to select a project license. No distribution license is granted by this scaffold.
