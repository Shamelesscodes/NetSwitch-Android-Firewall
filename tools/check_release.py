"""Verify the unsigned NetSwitch candidate using only Python and Android Build Tools."""
import hashlib
import os
from pathlib import Path
import re
import subprocess
import sys
import zipfile

ROOT = Path(__file__).resolve().parents[1]
APK = ROOT / "app/build/outputs/apk/release/app-release-unsigned.apk"
TOOLS = Path(os.environ["ANDROID_HOME"]) / "build-tools/36.0.0"
PACKAGE = "org.netswitch.app"


def require(condition, message):
    if not condition:
        sys.exit(message)


def run(program, *args):
    binary = TOOLS / (program + (".exe" if os.name == "nt" else ""))
    return subprocess.check_output([binary, *args], encoding="utf-8", errors="replace")


run("zipalign", "-c", "-P", "16", "4", APK)
badging = run("aapt", "dump", "badging", APK)
require(f"package: name='{PACKAGE}' versionCode='2' versionName='1.0.0'" in badging,
        "Review version and application ID")
require("sdkVersion:'26'" in badging and "targetSdkVersion:'37'" in badging,
        "Review supported Android versions")
manifest = run("aapt", "dump", "xmltree", APK, "AndroidManifest.xml")
for marker in ("application-debuggable", "android:testOnly", "EmojiCompatInitializer"):
    require(marker not in badging + manifest, f"Unexpected manifest marker {marker}")

permissions = run("aapt", "dump", "permissions", APK)
actual = set(re.findall(r"uses-permission[^:]*: name='([^']+)'", permissions))
expected = {
    "android.permission.ACCESS_NETWORK_STATE",
    "android.permission.FOREGROUND_SERVICE",
    "android.permission.FOREGROUND_SERVICE_SYSTEM_EXEMPTED",
    "android.permission.POST_NOTIFICATIONS",
    "android.permission.RECEIVE_BOOT_COMPLETED",
    PACKAGE + ".DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION",
}
require(actual == expected, f"Review changed permissions {actual ^ expected}")

raw = APK.read_bytes()
require(b"APK Sig Block 42" not in raw, "Unexpected APK signing block")
with zipfile.ZipFile(APK) as archive:
    require(archive.testzip() is None, "Bad APK entry")
    require(archive.read("assets/GPL-3.0.txt").decode().splitlines()
            == (ROOT / "LICENSE").read_text(encoding="utf-8").splitlines(),
            "Packaged GPLv3 text differs from the project license")
    for name in archive.namelist():
        require(not name.upper().endswith((".RSA", ".DSA", ".EC", ".SF")), "Signature file present")
        if name.endswith(".dex"):
            dex = archive.read(name)
            for marker in (b"Lorg/junit/Test;", b"NetSwitchAudit", b"Landroidx/test/runner/AndroidJUnitRunner;"):
                require(marker not in dex, f"Instrumentation marker in {name}")
    for name in ("modules.txt", "NOTICES.txt", "Apache-2.0.txt"):
        path = "assets/third-party/" + name
        require(archive.read(path) == (ROOT / "app/src/main" / path).read_bytes(),
                f"Missing or stale dependency notice {name}")
print(hashlib.sha256(raw).hexdigest(), APK.name)
