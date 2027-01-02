# Security policy

NetSwitch 1.0.0 is in preparation. No production support period or response deadline has been announced. Reports against the current main branch and the latest published build, when available, are useful.

## Report privately

Use [GitHub private vulnerability reporting](https://github.com/Shamelesscodes/NetSwitch-Android-Firewall/security/advisories/new) if the repository offers **Report a vulnerability**. If unavailable, open a public issue asking only for a private security contact. Do not include vulnerability details there. Wait for a verified maintainer channel before sending evidence.

Include the affected version or commit, Android version, reproducible steps on a device you control, expected and actual behavior, and impact. Distinguish live tunnel membership from saved rules. Use disposable apps, controlled destinations and fictional identifiers. Exclude credentials, signing keys, user data, packet captures and unredacted device logs.

Maintainers should reproduce privately, assess affected versions, prepare a regression test and fix, then coordinate disclosure and update guidance with the reporter. Verify the private reporting channel before public release.

## Security boundary

NetSwitch is a selective local firewall. It cannot guarantee immediate socket termination, strict per-interface enforcement, or continuous isolation after consent loss or process death. Review the [audit](docs/AUDIT.md) before relying on a rule. Unexpected routing outside these documented boundaries warrants investigation.

If an installation looks suspicious, stop using it, revoke VPN access in Android Settings and verify its signing certificate through a trusted channel. Stopping the VPN can restore normal network access. Disconnect the device first if continued isolation is essential.
