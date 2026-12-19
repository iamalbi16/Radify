# Radify Icon Edition

The supplied original InterTune 0.13.5 Core release, version code 106, provides the app code for this edition. The independent Radify personal build has a different package ID, names, shortcuts, provider authorities and launcher artwork. The original bytecode and native libraries are unchanged. Publisher services may be unavailable. Original room links, some in-app credits, share cards and storage names can still refer to InterTune. The Compact source in the parent folder is a separate edition.

Rebuild the Icon Edition in this folder with JDK 21, Python 3.10 or later and Android SDK build tools 36 on PATH. Use your own signing keystore. The APK in the last step will have a different certificate from the supplied personal build. Keep your signing key for future updates.

    java IconAssets.java
    python icon_edition.py /path/to/InterTune-0.13.5-core-release-106.apk
    zipalign -P 16 -f 4 unsigned.apk aligned.apk
    apksigner sign --ks /path/to/your.keystore --out Radify-0.13.5-Icon-Edition.apk aligned.apk
    apksigner verify --verbose Radify-0.13.5-Icon-Edition.apk

Built on InterTune and OuterTune. The exact input APK is checked by SHA-256. The upstream source revision is c6480deedefadfeb2a8c5af103b164a5e227c58e. Retain copyright and GPL-3.0 notices. This personal copy has not been prepared for public distribution.
