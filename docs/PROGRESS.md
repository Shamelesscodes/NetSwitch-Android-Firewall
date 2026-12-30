# Progress

## M0 complete · 2026-12-30

Initialized the NetSwitch repository and Gradle wrapper, configured API 26–37, and added an inactive Material 3 screen, lifecycle-aware ViewModel, unit test, launcher resources and backup exclusions. Recorded contributor instructions, architecture, decisions, milestones and verification steps. M1 has not started.

### Verification

- Windows 11, Android Studio JBR 21.0.8, Gradle 9.5.0. Installed SDK Platform 37.0 and Build Tools 36.0.0. Global JAVA_HOME was stale, so builds used a session override.
- Clean offline build and final online build, test, lintDebug and lintRelease succeeded. Debug and unsigned release APKs assembled. Gradle packaged libandroidx.graphics.path.so unchanged after a symbol stripping warning.
- Debug JVM suite passed one test with zero failures, errors or skips. Final lint reported zero errors and five dependency update notices per variant (Compose BOM, Activity, two Lifecycle artifacts and coroutines).
- APK metadata confirmed minimum 26 and target 37. Only the AndroidX app-specific receiver permission appeared.
- Automated ADB smoke checks on a temporary API 36.1 emulator passed cold launch, inactive status, expansion, rotation with details retained and collapse. Launch and toggles were repeated after icon and backup changes. The final legacy backup flag was build-checked only.
- No physical device was connected. API 26 and 37 runtime, accessibility, dark mode and physical connectivity checks remain pending. No packet filtering exists to test.

Next assigned scope would be M1. Confirm the application ID and choose an open-source license before distribution.
