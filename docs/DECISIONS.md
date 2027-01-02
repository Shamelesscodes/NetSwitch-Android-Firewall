# Decisions

- **Project license** — The owner selected GPL-3.0-only for NetSwitch. Ship the license text in the APK and identify the corresponding source revision with each public download. Preserve the third-party license notices.

- **M8 versioning** — Set versionName to 1.0.0 and increment versionCode from 1 to 2. Retain the package ID and API range. Keep release non-debuggable and unsigned. Keep shrinking off to preserve the tested runtime until separate shrinker verification.
- **M8 distribution** — Recommend Apache-2.0 for owner review. Keep all project licensing undecided, preserve third-party terms separately and ship the resolved runtime notices as offline assets. Prefer a signed GitHub release after approval, then assess F-Droid signing compatibility. See the [release procedure](RELEASE.md).
- **M8 automation** — Use a read-only workflow with pinned action commits and an offline release inspection script. Build and inspect locally on the runner. Do not sign releases or upload artifacts. Keep physical checks and connected tests separate from hosted JVM checks.

- **M7 build security** — Upgrade the wrapper to Gradle 9.9.4 and verify both checksums against the [official release list](https://gradle.org/release-checksums/). Gradle 9.5.0 falls within the affected range for [GHSA-xwqc-3h47-hg64](https://github.com/gradle/gradle/security/advisories/GHSA-xwqc-3h47-hg64).
- **M7 enforcement** — Bound the wait for a pending route plan during continuous edits. Keep one collector and one pending plan. Remove observed expired overrides from storage to avoid reactivation after clock rollback. Retain the selective discard architecture and document its limits in the [audit](AUDIT.md).

- **M6** — Show one scrollable introduction before entering Home. Only an explicit firewall start can initiate VPN consent. Keep the explanation accessible through Settings. Confirm multi-app edits and deletion of profiles and schedules. Keep single-app switches immediately reversible.

- **M5 precedence** — Keep the global switch authoritative. Temporary overrides win over scheduled rules, followed by the active profile and manual rules. Concurrent schedules combine denials. Apply the current lower-priority rule at timer expiry.
- **M5 scheduling** — Use weekly wall time and one inexact wakeup alarm for the next boundary during a live session. Timer expiry uses an absolute timestamp. Boot restoration follows the M4 opt-in.
- **M5 Quick Settings** — Stop uses the live service. Start enters Home through a private activity because VPN consent and a foreground service start may require visible UI.

- **M4 configuration** — Keep the existing rule file and add separate user settings for theme, reboot opt-in and session intent. Only the service publishes live enforcement. Normal stop or a terminal service error clears session intent.
- **M4 restoration** — Allow Android to recreate an interrupted session. Offer a separate opt-in for ordinary boot completion after unlock. Both recovery paths require existing VPN consent. Keep the Always-on opt-out because lockdown would prevent unselected apps from bypassing the discard tunnel.

- **M3 default transport** — Classify the default network observed by the NetSwitch UID. Follow Android’s selection when both Wi-Fi and mobile data are available. Use the intersection of denials for offline or unsupported connections. Leave strict per-interface enforcement outside this routing design.
- **M3 waiting state** — Keep the explicitly enabled foreground session alive when there are saved denials but no eligible matches. Close the tunnel and retain the Stop action. Coalesce route plans for 150 ms before reconciling. Remove all saved denials to end the session.

- **M2 scope** — Route the intersection of Wi-Fi and mobile denials. Preserve partial preferences for M3. Shared UID packages are skipped to protect siblings that should bypass. Do not read the legacy global preference. The start switch reflects the process-local service state and requires an explicit request each session.
- **Foreground type** — Android lists configured VPNs under [systemExempted](https://developer.android.com/develop/background-work/services/fgs/service-types#system-exempted). Declare FOREGROUND_SERVICE and FOREGROUND_SERVICE_SYSTEM_EXEMPTED. Lint 9.3.3 expects unrelated alarm permissions, so the manifest documents a service-only suppression. An API 36.1 emulator reported foreground type 0x400. Check other OS versions before release. POST_NOTIFICATIONS is requested to expose the notification controls. No internet permission is needed for the discard path.
- **Handoff and stop** — One collector owns tunnel changes. Replace before retiring and invalidate stale reader callbacks. Coalesce transient empty plans for 150 ms. A final guard immediately before establish still requires successful additions. If replacement fails, close the previous descriptor and report the failure. Never leave unexpected restrictions running.
- **Reader** — Wait in poll on a nonblocking TUN and a cancellation pipe. This permits deterministic wakeup without a timer or closing a descriptor under a blocked read. One reusable buffer serves the lifetime of the reader.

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
