# NetSwitch

NetSwitch is an Android project for controlling internet access per app without root. **M1 saves preferences only. It cannot block traffic.** There is no VPN, internet permission, account or telemetry.

Home lists other apps Android makes visible in the current profile. Search names or package IDs, then filter by access preference or system status. Both network switches default to allowed. Turning off one marks an app Partial. Turning off both marks it Blocked. The global preference defaults to off and never clears individual choices.

Use checkboxes or Select all to select the current results, then Edit rules to change either or both networks together. Changing search or filter clears the selection. Profiles previews future rule groups. Settings provides session theme controls.

Android can hide packages, especially background services. See [visibility and distribution](docs/ARCHITECTURE.md#package-visibility-and-distribution). Only the global preference and restricted package IDs are saved locally. An app reinstalled with the same ID inherits its saved preferences.

The planned firewall will use a local VPN to discard selected apps’ traffic on device. Other apps will use their normal connection. No remote server, packet inspection or HTTPS decryption is planned.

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
