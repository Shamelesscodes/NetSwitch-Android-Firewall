# Contributing to NetSwitch

Start with the [roadmap](docs/ROADMAP.md), [architecture](docs/ARCHITECTURE.md) and [build guide](docs/BUILD.md). Bug reports, accessibility feedback and redacted device results are welcome. The owner has not selected a project license. Please wait for approved contribution terms before submitting code or assets for redistribution.

## Report a problem

Search existing issues first. Include Android version, device model, installation source, NetSwitch version, network type, displayed service state, anonymized rules and repeatable steps. Check fresh requests with an allowed control app. Label emulator and physical results separately. Use [private reporting](SECURITY.md) for suspected vulnerabilities.

## Change workflow after license approval

1. Branch from the current main branch. Keep changes focused. Discuss new permissions, dependencies or changes to VPN design before implementation.
2. Keep routing selective. Never establish a VPN with zero successful package additions. Preserve IPv4 and IPv6, cancellation and descriptor cleanup. Keep traffic handling offline and avoid payload logging.
3. Use Kotlin, immutable Compose state and lifecycle-aware flows. Keep UI strings in resources and Android calls at the platform boundary. Add regression tests, including cancellation and error paths where relevant.
4. Follow [testing instructions](docs/TESTING.md). Run builds, JVM tests and both lint variants. Run connected tests on a disposable device for Android changes. List checks you could not run and include redacted screenshots for visual changes.
5. Update the changelog, affected guides and dependency notices. Explain the problem, scope, privacy impact, verification and remaining limitations in the pull request.

Never include local SDK settings, certificates, signing files, device identifiers, raw traffic, private logs or generated APKs. Review staged changes and run `git diff --cached --check` before committing.
