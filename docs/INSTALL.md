# Installing and updating

Use the signed APK if one is listed on GitHub Releases. An unsigned APK is provided for build verification and requires signing before it can be installed. You can also [build from source](BUILD.md).

## Signed GitHub APK

1. Open [NetSwitch releases](https://github.com/Shamelesscodes/NetSwitch-Android-Firewall/releases). Download the signed APK attached to a published version. Avoid mirrors and source archives.
2. Verify SHA-256 against the release notes with `sha256sum NetSwitch-1.0.0.apk` on Linux, `shasum -a 256 NetSwitch-1.0.0.apk` on macOS or `Get-FileHash .\NetSwitch-1.0.0.apk -Algorithm SHA256` in PowerShell. Check `apksigner verify --verbose --print-certs NetSwitch-1.0.0.apk` against an independently trusted owner certificate fingerprint. Stop on any mismatch.
3. Open the APK on Android 8 or later. If prompted, allow installation for that file manager temporarily, then revoke that access. Alternatively use `adb -d install -r NetSwitch-1.0.0.apk` with one authorized USB device. Disable USB debugging when finished.
4. Follow [first-run instructions](FEATURES.md). VPN consent is requested when starting the firewall. You can decline and still edit rules.

## Updates and removal

Keep the same channel and signing identity. Android may reject updates signed with another key, including debug or separately signed F-Droid builds. Uninstalling erases local settings. There is no account or rule export. Record important choices privately before changing channels.

To remove NetSwitch, stop the firewall, uninstall through Android Settings and reconnect any previous VPN if needed.
