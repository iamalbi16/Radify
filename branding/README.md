# Launcher artwork and internal testing

The Icon Edition scripts in this folder were used for an internal artwork test based on InterTune Core. For the first official Radify build, use the [0.14.0 Compact release](https://github.com/iamalbi16/Radify/releases/tag/v0.14.0).

Rebuild the Icon Edition in this folder with JDK 21, Python 3.10 or later and Android SDK build tools 36 on PATH. Use your own signing keystore. Keep this test APK separate from release builds.

    java IconAssets.java
    python icon_edition.py /path/to/InterTune-0.13.5-core-release-106.apk
    zipalign -P 16 -f 4 unsigned.apk aligned.apk
    apksigner sign --ks /path/to/your.keystore --out Radify-Icon-Test.apk aligned.apk
    apksigner verify --verbose Radify-Icon-Test.apk

Built on InterTune and OuterTune. The exact input APK is checked by SHA-256. The upstream source revision is c6480deedefadfeb2a8c5af103b164a5e227c58e. Retain copyright and GPL-3.0 notices. The test APK is for internal use only.
