# Progress

## M1 complete · 2026-12-30

Home lists visible applications with icons, package IDs, system and shared UID indicators, search, five filters, independent network preferences, multi-selection and bulk edits. The global switch and per-package choices persist in private Preferences DataStore. The preview notice stays visible while scrolling. **No VPN or traffic enforcement exists.**

### Verification

- Gradle build, test, lintDebug and lintRelease passed. Debug and unsigned release APKs assembled. Nine JVM tests passed, including bulk edits for 750 IDs. Lint reported zero errors and ten version notices per variant. Package visibility lint is locally suppressed at the scan because filtered results are intentional. Initial assembly packaged AndroidX graphics and DataStore native libraries without stripping symbols.
- Three connected tests passed with no skips on the temporary API 36.1 emulator. The rule test exercised a visible package, individual Wi-Fi change, bulk denial and DataStore readback. An initial keyboard action failure prompted an explicit Search action. A separate rapid-input check passed after making text edits synchronous.
- ADB checks with a disposable launcher APK verified installation, changed label after replacement, removal, retained partial preferences after reinstall and the global switch after force-stop. Visible counts changed from 113 to 114 and back. A transient emulator System UI hang was dismissed. Final standalone cold launch and empty search results passed.
- The debug APK declared only the AndroidX app-specific signature permission. No internet or broad inventory permission was present.
- Physical devices, profile and vendor visibility differences, API 26 and 37 runtime, accessibility, and scrolling and memory measurements with hundreds of installed apps remain unverified. M2 has not started.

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
