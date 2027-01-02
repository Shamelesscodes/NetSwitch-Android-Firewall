# Release procedure

**Draft only.** No release, tag, signing key or store submission is created by the build. The owner must approve the signing identity and distribution before publishing a signed release. See the [readiness report](RELEASE_READINESS.md).

## Prepare the source

1. Verify [GPLv3 source availability](LICENSING.md) and third-party notices. Confirm control of the package ID, signing key custody and private security contact. Decide whether to use a single developer signing identity across channels.
2. Confirm versionName 1.0.0 and versionCode 2 exceed any previously distributed version for this package. Increment the code for every subsequent update. Finalize release notes and version-specific limitations. Verify screenshots against a clean device.
3. Run the [clean build](BUILD.md) on the reviewed revision. Check the [test matrix](DEVICE_CHECKLIST.md), active tunnel evidence and upgrade behavior. Resolve material findings. Verify that CI succeeded on the exact candidate and record the commit and tool revisions.
4. Check the unsigned release with Build Tools on PATH. Review manifest exports and permissions against [privacy](../PRIVACY.md). Expect no debug flag or unexpected permissions. Before signing, verification must fail for lack of a signature. Stop if the artifact is corrupt or already signed.

```sh
apk=app/build/outputs/apk/release/app-release-unsigned.apk
aapt dump badging "$apk"
aapt dump permissions "$apk"
aapt dump xmltree "$apk" AndroidManifest.xml
zipalign -c -P 16 4 "$apk"
apksigner verify --verbose "$apk"
```

## Owner signing ceremony

Only an authorized key custodian should do this, in a trusted environment outside CI. Back up the keystore and recovery information separately with restricted access. Never store passwords in command history, project properties or the repository. Do not use debug keys. If alignment verification fails, investigate and correct the package before signing. Modifying the signed APK invalidates its signature.

The following is a future owner procedure using the same shell and a new output path. Supply an external keystore path and alias via environment variables. Let the tool prompt for passwords.

```sh
out="$HOME/NetSwitch-1.0.0.apk"
apksigner sign --ks "$NETSWITCH_KEYSTORE" --ks-key-alias "$NETSWITCH_ALIAS" --out "$out" "$apk"
apksigner verify --verbose --print-certs "$out"
sha256sum "$out"
```

Check each command succeeds. Compare the signer fingerprint with the owner record. Install and test that exact signed file, including upgrade from any prior same-key build. Keep the certificate SHA-256 distinct from the file SHA-256. The unsigned checksum cannot verify a signed download. [Android signing tool](https://developer.android.com/tools/apksigner)

## GitHub Releases

Recommended first channel once approved. A maintainer with release permissions should create a protected or signed annotated `v1.0.0` tag on the reviewed commit. After separate authorization to push, draft a [GitHub release](https://docs.github.com/en/repositories/releasing-projects-on-github/managing-releases-in-a-repository) against that tag. Attach only the verified signed APK and its checksum file. Include the certificate fingerprint, source revision, Android requirement, changelog, privacy link, known gaps and installation instructions. Verify the draft before publishing and recheck downloads afterward. Automatic source archives are not Android installers.

The CI workflow has read-only contents permission and no signing or upload step. A maintainer must independently authorize publication. For a faulty release, warn users and issue a fixed build with a higher version code using the same key. Do not silently replace a published binary or reuse its tag.

## F-Droid assessment

NetSwitch is licensed under GPL-3.0-only. F-Droid packaging and build validation remain open. The app has no proprietary runtime SDK, built-in updater, telemetry, remote service or proprietary network dependency identified in this review. This is a preliminary fit assessment. F-Droid makes the inclusion decision.

- Review the [inclusion policy](https://f-droid.org/en/docs/Inclusion_Policy/). Provide current public source, an approved free software license, redistributable artwork and acceptable dependencies from permitted sources. Check build plugins, the wrapper and any prebuilt libraries with F-Droid tooling. Review optional anti-features honestly.
- Follow the [submission guide](https://f-droid.org/docs/Submitting_to_F-Droid_Quick_Start_Guide/). Prepare localized descriptions, changelog, icon and real device screenshots. Submit a packaging request or a metadata merge request in fdroiddata for `org.netswitch.app`. Specify the license, source and issue URLs, source revision, app subdirectory, Gradle build, version name and code, and tag update strategy.
- Validate the metadata and a clean build in the F-Droid environment. Confirm that SDK 37.0, JDK 21, AGP 9.3.3 and Gradle 9.9.4 are supported there. No F-Droid build or acceptance is claimed.
- Standard F-Droid signing can prevent in-place updates from the GitHub build. To retain the upstream signature, investigate [reproducible builds](https://f-droid.org/en/docs/Reproducible_Builds/) with a stable signed APK URL, published signing certificate fingerprint and a verified independent rebuild. Do not send F-Droid the private key.
