# NetSwitch

NetSwitch is a no-root Android firewall. A local VPN drops packets from selected apps on the device. Other apps use the normal network. There is no remote VPN endpoint, forwarding engine, HTTPS inspection, account, telemetry or app internet permission.

## Using M2

1. Search visible apps by label or package name. Turn both switches off for an app, or select multiple apps and choose **Edit rules → Block both**.
2. Turn on **Local firewall**. Starting may replace another VPN in the current Android profile. Accept the Android VPN prompt. Notification access makes the ongoing Stop action visible.
3. Check the Active count and each **In VPN** label. Blocked filters describe saved rules. A block rule alone does not confirm routing. Missing and shared-UID packages are skipped.
4. Turn either switch back on to remove an app from the tunnel. Stop with the main switch or notification. Removing the last eligible rule stops the service. A new start requires user action.

**Only full blocks apply in M2.** A Partial selection is saved but allows traffic on all networks until M3. A full block covers Wi-Fi, mobile and local IP destinations. Existing sockets, DNS caches and application retries can delay visible changes. Service loss can restore connectivity. Always-on and lockdown are unsupported.

Rules persist locally by package ID, including across reinstallation. Home excludes NetSwitch and can only list [visible packages](docs/ARCHITECTURE.md#package-visibility-and-distribution). Android controls consent and notification visibility. Profiles is a placeholder. Settings changes the session theme.

See [test evidence and limitations](docs/PROGRESS.md) and the [physical-device checklist](docs/DEVICE_CHECKLIST.md).

## Build

Use JDK 17 or 21, Android SDK Platform 37.0 and Build Tools 36.0.0. Set JAVA_HOME and ANDROID_HOME in your environment, or open this directory in an Android Studio version compatible with AGP 9.3.3. The first build needs internet access for build dependencies.

```powershell
.\gradlew.bat :app:assembleDebug
```

On macOS or Linux use `./gradlew :app:assembleDebug`. Find the debug APK at `app/build/outputs/apk/debug/app-debug.apk`. Minimum Android version is 8.0 (API 26).

The [version catalog](gradle/libs.versions.toml) pins plugin and library versions. The Compose BOM coordinates Material 3 and Compose test dependencies. Repository declarations live in settings.gradle.kts.

Read the [architecture](docs/ARCHITECTURE.md), [decisions](docs/DECISIONS.md), [roadmap](docs/ROADMAP.md), [testing guide](docs/TESTING.md) and [progress](docs/PROGRESS.md). Contributors should start with [AGENTS.md](AGENTS.md).

## Licensing

An open-source release is planned. The owner has yet to select a project license. No distribution license is granted by this scaffold.
