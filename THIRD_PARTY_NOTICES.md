# Third-party notices

These terms concern dependencies only. The [NetSwitch license decision](docs/LICENSING.md) remains with the owner.

## Packaged runtime

The APK includes [attributions](app/src/main/assets/third-party/NOTICES.txt), an [inventory of resolved artifact modules](app/src/main/assets/third-party/modules.txt) and the [Apache 2.0 license](app/src/main/assets/third-party/Apache-2.0.txt) under `assets/third-party/`. The list covers AndroidX including Compose, Material 3, lifecycle, navigation, DataStore, Startup and native support libraries, Guava ListenableFuture, Okio, Kotlin, kotlinx libraries, JetBrains annotations and JSpecify. It excludes constraint-only BOM entries and metadata aliases. Embedded license files remain in the package.

## Development and tests

Gradle and its wrapper, Android Gradle Plugin, Kotlin compiler plugins, AndroidX Test, Compose test tooling and coroutines-test are build or test inputs under Apache 2.0. The Gradle distribution also has its own notices. JUnit 4.13.2 uses [EPL 1.0](https://github.com/junit-team/junit4/blob/main/LICENSE-junit.txt). Android SDK and JDK installations are developer prerequisites and are not redistributed in the APK.

## Maintenance

Run `./gradlew :app:dependencies --configuration releaseRuntimeClasspath` and compare selected artifacts with the inventory whenever versions change. Check direct and transitive licenses, embedded notices, native code and attribution requirements before redistribution. Preserve all required notices. The inventory records module versions and does not certify legal compliance.
