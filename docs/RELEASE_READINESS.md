# NetSwitch 1.0.0 release readiness

**Decision on 2 January 2027 — hold public distribution.** Local preparation is complete. A project license, release signing identity and publication approval are outstanding. No release was signed, tagged, uploaded or pushed during M8.

## Candidate

| Field | Value |
| --- | --- |
| Application | org.netswitch.app |
| Version | 1.0.0, code 2, following development code 1 |
| Android | API 26 minimum, compile and target 37 |
| Build | Gradle 9.9.4, AGP 9.3.3, JDK 21, Build Tools 36.0.0 |
| Unsigned APK | `app/build/outputs/apk/release/app-release-unsigned.apk` |
| Local size | 8,506,954 bytes |
| Local SHA-256 | `30140fac9b4de333e0e54f7ae48509e8ba3f23c82beba596580630ad67802065` |
| Development APK | `app/build/outputs/apk/debug/app-debug.apk` |
| Test harness | `app/build/outputs/apk/androidTest/debug/app-debug-androidTest.apk` |

The hash identifies the unsigned working-tree artifact built during preparation. Recompute it on the approved revision and publish only the checksum of the final signed file. Build outputs are ignored by Git. Debug artifacts use Android's ordinary development signing mechanism. They are unsuitable for distribution.

## What is included

The local VPN discards packets from selected app UIDs with IPv4 and IPv6 default routes. Manual Wi-Fi and mobile choices combine with profiles, scheduled windows and temporary overrides. The app includes search and bulk editing, live service status, onboarding, notification and Quick Settings controls, optional reboot restoration, appearance settings and local storage. See the [feature guide](FEATURES.md) and [architecture](ARCHITECTURE.md).

## Evidence

- A clean offline wrapper build with populated caches completed for debug, unsigned release and Android test APKs. All 37 JVM tests passed with zero skipped. Both lint variants reported zero errors and one AndroidX Startup update notice each. Offline version notices are not a current vulnerability scan. Gradle reported deprecated features to review before moving to Gradle 10.
- All 18 Android tests passed with zero ignored via AndroidJUnitRunner on an API 36.1 emulator in airplane mode. The development APK reported versionName 1.0.0. Coverage includes Compose, service consent, persistence, installed components, permissions and pipe cleanup. This does not exercise a signed production installation.
- The release check script passed locally. Build Tools confirmed the expected package and API levels, no debuggable or test-only manifest flag, disabled backup and 16 KiB ZIP alignment. apksigner rejected the unsigned file as expected. No signing block, JAR signature files, test runner or test diagnostic markers were found. The APK contains the third-party notice files and 73 resolved runtime artifact module entries.
- The permission list contains network state, foreground service, its configured VPN service type, notification and boot permissions plus AndroidX's signature-only receiver permission. No INTERNET, broad package inventory, exact alarm or battery exemption permission was added. No analytics, remote collection or release signing code was introduced.
- Gradle could not strip two AndroidX native libraries and packaged them as supplied. Inspection of all eight ABI files found no .debug_info or .debug_line markers. All 64-bit ELF LOAD segments showed 16 KiB alignment. This is a static check.
- Workflow and issue form YAML were parsed locally. The pinned wrapper checksum and local APK checks were verified. No hosted Actions, independent clean-host byte-for-byte rebuild, F-Droid build or signed install was performed.

The debug build displayed a cold-launch ANR on the API 36.1 emulator. Android System UI also became unresponsive. After restarting the app, onboarding, Home and Profiles rendered. The [screenshots](../README.md) come from that development build. The cause of the initial stall is unresolved. Check a fresh signed installation on a physical device before distribution.

## Remaining validation

An enabled session without eligible apps has no tunnel. Revocation or service loss can restore connectivity. Default-network rules cannot guarantee per-interface isolation. Shared UIDs, other profiles, system exceptions, delegated requests, alternate networks and existing connections can limit enforcement. Local IP traffic can also be dropped. Android can delay timers or restoration. Lockdown and always-on VPN are unsupported.

Use the [physical matrix](DEVICE_CHECKLIST.md#m7-physical-device-matrix). Check first install and same-key updates of the actual signed APK, launch and consent under memory pressure, network handovers, IPv6-only and dual-stack paths, Private DNS, QUIC, previously open sockets and secondary networks. Cover reboot, revocation, idle timing, OEM restrictions, sustained packet load, battery, memory, TalkBack and large text. The [M7 audit](AUDIT.md) distinguishes historical probes from synthetic measurements. No new physical or internet-enforcement evidence is claimed.

## Decisions and release order

1. Confirm code, assets and naming rights. Approve a [project license](LICENSING.md), copyright and contribution terms. Apache-2.0 is recommended. Verify attribution and private vulnerability reporting.
2. Confirm the package identity, version history and intended distribution channels. Approve the signing key custodian, backup and recovery plan, certificate fingerprint publication and cross-channel update strategy.
3. Review outstanding tests and risks. Finalize notes and rebuild the approved commit using the [build guide](BUILD.md). Verify hosted CI when authorized. Sign externally and test the signed bytes.
4. Only after separate approval, tag the exact commit and follow the [GitHub release and F-Droid procedure](RELEASE.md). F-Droid submission requires the license and separate packaging and build review.
