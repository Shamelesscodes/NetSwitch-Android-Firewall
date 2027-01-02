# Build from a checkout

The Android application is in `app/`. Use the repository root containing `gradlew`. To reproduce a candidate, check out the exact reviewed commit and record `git rev-parse HEAD` and `git status --short`. A moving main branch is not a release identifier.

## Toolchain

| Input | Version |
| --- | --- |
| JDK | 21, with Java source and target compatibility 17 |
| SDK | Platform 37.0, Build Tools 36.0.0, platform-tools |
| Android Gradle Plugin | 9.3.3 |
| Gradle wrapper | 9.9.4 with a pinned distribution checksum |
| Kotlin Compose plugin | 2.2.10 |
| App | org.netswitch.app, min SDK 26, target SDK 37 |

Install SDK packages with Android Studio's SDK Manager or the [command-line SDK manager](https://developer.android.com/tools/sdkmanager). Review and accept the Android SDK terms yourself. A first build needs access to the Gradle distribution and configured Maven repositories.

```sh
sdkmanager "platforms;android-37.0" "build-tools;36.0.0" "platform-tools"
```

Use the bundled wrapper. Its JAR SHA-256 for 9.9.4 is `621008afc4f5d59357fcf06ffa644dd5aade5e091bdc363742710445f73cdaf8`. Compare it and the distribution checksum in [wrapper properties](../gradle/wrapper/gradle-wrapper.properties) against [upstream](https://gradle.org/release-checksums/).

## Linux or macOS

Set JAVA_HOME to the JDK 21 installation and ANDROID_HOME to your SDK root before running these commands.

```sh
export PATH="$JAVA_HOME/bin:$ANDROID_HOME/platform-tools:$ANDROID_HOME/build-tools/36.0.0:$PATH"
./gradlew --version
./gradlew clean build test lintDebug lintRelease assembleDebugAndroidTest --max-workers=2
./gradlew :app:assembleRelease
```

## Windows PowerShell

Adjust the paths if your installation differs. Confirm the JDK version in the wrapper output.

```powershell
$env:JAVA_HOME = "C:\Program Files\Android\Android Studio\jbr"
$env:ANDROID_HOME = "$env:LOCALAPPDATA\Android\Sdk"
$env:Path = "$env:JAVA_HOME\bin;$env:ANDROID_HOME\platform-tools;$env:ANDROID_HOME\build-tools\36.0.0;$env:Path"
.\gradlew.bat --version
.\gradlew.bat clean build test lintDebug lintRelease assembleDebugAndroidTest --max-workers=2
.\gradlew.bat :app:assembleRelease
```

Run `python3 tools/check_release.py` (or `python tools/check_release.py` on Windows) with Python 3.10+ and ANDROID_HOME set. This offline check verifies package metadata, the permission list, ZIP alignment and integrity, packaged notices and common signing and test markers. Update the expected metadata with each version change. Use apksigner separately before and after owner signing.

With a populated dependency cache, add `--offline`. Building from a clean checkout and reproducing identical APK bytes on independent hosts are separate checks. The latter remains unverified. Keep SDK paths and keys outside source control.

## Outputs

| Path under app/build | Purpose |
| --- | --- |
| outputs/apk/debug/app-debug.apk | Locally debug-signed development app |
| outputs/apk/androidTest/debug/app-debug-androidTest.apk | Device test harness |
| outputs/apk/release/app-release-unsigned.apk | Unsigned production candidate |
| reports/tests/testDebugUnitTest/ | JVM test report |
| reports/lint-results-debug.html and reports/lint-results-release.html | Lint findings |

To test the UI, use a disposable emulator with a fresh profile and no existing VPN grant. Run `./gradlew connectedDebugAndroidTest` or `.\gradlew.bat connectedDebugAndroidTest`. The runner can remove installed test apps. See [testing](TESTING.md) and [installation](INSTALL.md). The debug and release variants share a package ID but use different signing arrangements.
