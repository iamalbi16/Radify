"""Check a personal Compact release using Python 3 and Android SDK build-tools 36."""
import argparse
import hashlib
import os
from pathlib import Path
import subprocess
from zipfile import BadZipFile, ZipFile


def check_apk(apk, sdk):
    """Reject a reference APK, a debug variant, or an incomplete release."""
    tools = sdk / "build-tools" / "36.0.0"
    aapt = tools / ("aapt.exe" if os.name == "nt" else "aapt")
    java = "java.exe" if os.name == "nt" else "java"
    if os.getenv("JAVA_HOME"):
        java = Path(os.environ["JAVA_HOME"]) / "bin" / java
    badging = subprocess.check_output([aapt, "dump", "badging", apk], encoding="utf-8")
    required = (
        "package: name='dev.radify.android.compact' versionCode='114' versionName='0.14.3'",
        "application-label:'Radify'",
        "launchable-activity: name='com.dd3boh.outertune.MainActivity'",
        "sdkVersion:'24'",
        "targetSdkVersion:'36'",
    )
    lines = badging.splitlines()
    for expected in required:
        if not any(line.startswith(expected) for line in lines):
            raise ValueError(f"Expected {expected}")
    if any(line.startswith("application-debuggable") for line in lines):
        raise ValueError("The release must not be debuggable")

    with ZipFile(apk) as archive:
        files = ["classes.dex", "assets/dexopt/baseline.prof", "assets/art-profile/baseline.prof"]
        for abi in ("arm64-v8a", "armeabi-v7a", "x86", "x86_64"):
            files.append(f"lib/{abi}/libtaglib.so")
        for name in files:
            if archive.getinfo(name).file_size == 0:
                raise ValueError(f"Empty entry {name}")
        damaged = archive.testzip()
        if damaged:
            raise ValueError(f"Corrupt entry {damaged}")

    subprocess.run([java, "-jar", tools / "lib" / "apksigner.jar", "verify",
                    "--verbose", "--print-certs", apk], check=True)
    print("Verified Radify 0.14.3 Compact (114), min SDK 24, target SDK 36, four ABIs and both baseline profiles.")
    print(hashlib.sha256(apk.read_bytes()).hexdigest(), apk.name)


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("apk", type=Path)
    parser.add_argument("--sdk", type=Path, default=os.getenv("ANDROID_HOME") or os.getenv("ANDROID_SDK_ROOT"))
    args = parser.parse_args()
    if not args.sdk:
        parser.error("Set ANDROID_HOME or pass --sdk")
    try:
        check_apk(args.apk.resolve(), args.sdk)
    except (BadZipFile, ValueError, KeyError, OSError, subprocess.CalledProcessError) as error:
        parser.exit(1, f"Compact APK check failed. {error}\n")
