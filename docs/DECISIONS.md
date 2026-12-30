# Decisions

- **M1 storage** — The expanded M1 scope brings rule persistence forward. AndroidX Preferences DataStore 1.1.7 stores only the global preference and package identifiers denied on each transport. DataStore and the JVM-only coroutines-test dependency use Apache 2.0. M4 retains service recovery work.
- **Discovery** — Prefer a launcher query over broad package visibility. Include visible system packages in All and label them individually. Keep package preferences through disappearance since visibility changes can resemble uninstall. Before enforcement, address package identity reuse and UID sharing.
- **Rule semantics** — Allowed requires both networks, Blocked requires neither, Partial covers either mixed choice. These describe saved preferences even while the global switch is off.

- **Navigation** — Use AndroidX Navigation Compose with a single Home root and two sibling destinations. Selecting a sibling replaces the previous sibling. Back returns to Home. Keep navigation state in the controller.
- **Theme** — Use the system setting on each fresh launch. An activity-scoped ViewModel keeps a session override through navigation and configuration changes. Defer durable preferences to M4.
- **Build management** — All external plugin and library coordinates live in gradle/libs.versions.toml. Use the same Compose BOM for production and instrumented tests. Pin Espresso 3.7.0 for instrumented tests because the transitive 3.5.0 version failed input injection on API 36.1.
- **Build** — Use the Gradle 9.5.0 wrapper with a distribution checksum, [AGP 9.3.3](https://developer.android.com/build/releases/agp-9-3-0-release-notes), built-in Kotlin and matching Compose compiler 2.2.10. Compile and target stable API 37 with JVM 17 bytecode. Keep API 26 as the floor.
- **Identity** — Use org.netswitch.app for development. Confirm ownership and final application ID before publishing.
- **Scope** — Keep the UI and ViewModel in one module. Add repositories and platform adapters when their first consumers exist. Prefer Preferences DataStore for small rule sets. Revisit Room only for relational queries. Reserve WorkManager for deferrable work.
- **Privacy** — Disable backup and request no permissions in M0. Avoid app inventory and network access until their milestones. No analytics or crash reporting SDK.
- **Dependencies** — Direct AndroidX, Kotlin and coroutines libraries use Apache 2.0. JUnit 4 uses EPL 1.0 and is confined to tests. Review resolved dependencies and notices before release. Keep the project license open for owner selection before distribution.
