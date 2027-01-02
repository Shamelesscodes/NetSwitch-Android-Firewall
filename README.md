# NetSwitch

Choose which Android apps can use Wi-Fi or mobile data. NetSwitch uses Android's local VPN interface to drop packets from selected apps on your device. Other apps keep their normal connection.

**Android 8.0+ · No root · No remote VPN server · No account or analytics**

See [GitHub Releases](https://github.com/Shamelesscodes/NetSwitch-Android-Firewall/releases) for APK availability and [release readiness](docs/RELEASE_READINESS.md) for verification and open checks.

<p>
  <img src="docs/screenshots/welcome.png" width="30%" alt="Onboarding explains VPN consent and local processing">
  <img src="docs/screenshots/home.png" width="30%" alt="Home showing per-app Wi-Fi and mobile controls with the firewall off">
  <img src="docs/screenshots/profiles.png" width="30%" alt="Profiles with editable starter groups and the Schedules tab">
</p>

*Actual 1.0.0 development build on an Android 16 emulator in airplane mode.*

## Get started

1. Install a [local development build](#build-from-source) or follow the [installation guide](docs/INSTALL.md) when a signed release is available.
2. Tap **Choose apps**, search for an app and turn off **Wi-Fi**, **Mobile data** or both. Each switch controls permission to connect.
3. Enable **Local firewall**. Approve Android's VPN request if you are comfortable replacing any existing VPN. Notification permission makes the Stop action visible.
4. Check **Blocked now** and **Currently blocked** for live routing. Saved rules alone cannot block traffic.

## Features

- Search visible apps by name or package, filter by saved access or system status and edit multiple rules at once.
- Activate a profile or schedule rules by weekday and local time.
- Temporarily allow or block an app for 15 minutes, 30 minutes, an hour or a custom duration.
- Control the firewall from Quick Settings, opt into restoration after reboot and choose light, dark or system appearance.

See the [feature guide](docs/FEATURES.md) for examples, rule priority and recovery.

## Before relying on a block

Rules follow the default network seen by NetSwitch. An app can use a different interface. Traffic can pass during handovers, VPN replacement or service loss. Existing connections can survive a change. A selected app can also lose local network access. Android limits package visibility and shared UIDs are skipped.

Android normally allows one VPN per user. Always-on and lockdown are unsupported. NetSwitch does not hide your IP address or encrypt traffic for you. It has no Android internet permission. Read the [privacy policy](PRIVACY.md), [routing limitations](docs/ARCHITECTURE.md#routing-limitations) and [audit](docs/AUDIT.md).

## Build from source

Install JDK 21, Android SDK Platform 37.0 and Build Tools 36.0.0. Set `JAVA_HOME` and `ANDROID_HOME`, then run the wrapper from the checkout root.

```sh
./gradlew :app:assembleDebug
```

On Windows use `.\gradlew.bat :app:assembleDebug`. Install with `adb install -r app/build/outputs/apk/debug/app-debug.apk` on a dedicated test device. See [full build instructions](docs/BUILD.md) for setup, checks and unsigned builds.

## Project resources

[Architecture](docs/ARCHITECTURE.md) · [Testing](docs/TESTING.md) · [Device matrix](docs/DEVICE_CHECKLIST.md) · [Roadmap](docs/ROADMAP.md) · [Changelog](CHANGELOG.md)

[Contributing](CONTRIBUTING.md) · [Security reporting](SECURITY.md) · [Release procedure](docs/RELEASE.md) · [Third-party notices](THIRD_PARTY_NOTICES.md)

## Licensing

NetSwitch is licensed under the GNU General Public License version 3 only (GPL-3.0-only). You may use, modify and redistribute it under those terms. Third-party components retain their applicable licenses. [Project license](LICENSE) · [Third-party notices](THIRD_PARTY_NOTICES.md)
