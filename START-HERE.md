# Radify 0.14.0 Compact

The separate Radify Icon Edition APK uses the original Core interface and a different package. This project contains the redesigned interface, display changes and 3D launcher artwork. A Compact build will have separate app data. Publisher services may be unavailable. Room shares in the source use the app link.

This project is based on InterTune Core build 106. The personal Compact APK is built from this directory and has its own package ID.

## What changed in 0.14.0

- MusicService.kt applies a 60-second maximum forward buffer when the service starts in Saver, down from 300 seconds. It skips the delayed network script warm-up in Saver. The limit is time ahead, not a measured memory or battery saving.
- AddonWire.kt and SourcePlayback.kt cap initial discovery at three seconds per add-on and five seconds overall. A truncated FLAC response with a known length gets one retry per open from the next byte. The server must return the matching range. A different URL, total size or previously reported ETag stops recovery. Normal playback is still available when initial discovery fails.
- PlayerExt.kt and MusicService.kt require offload with gapless support when hardware offload is enabled and the queue has more than one item. Otherwise Media3 can use its normal decoder. Re-evaluate this policy on timeline changes. Audible transitions depend on track metadata, the output route and device.
- M3u.kt, SongsDao.kt and ImportM3uDialog.kt accept plain and mixed playlists, including filenames, paths, file URIs and supported YouTube links already in the library. Relative paths are compared by suffix. Ambiguous files and unmatched entries appear for review. Parent traversal is unsupported. Existing extended M3U export is unchanged.
- No new app dependency, permission, migration, palette or layout. The discovery and recovery test used a local HTTPS server that deliberately truncated its FLAC response. Recovery matched the original bytes. Five gapless policy cases and fourteen parser and database cases passed. Phone testing was skipped. Check actual memory, power and continuous playback on your device.

## Playback changes in 0.13.9

- Settings > Playback & Audio > Crossfade enables overlapping transitions between compatible tracks. Choose 1–12 seconds. It starts off and defaults to six seconds when enabled. The older fade switch yields to crossfade. The mixing editor and automatic beat matching stay in debug builds.
- Same-album pairs, repeated tracks, short songs, casting, sleep timers and incompatible playback configurations retain standard transitions. An opening that is unavailable in time can also prevent overlap. Gapless playback still depends on the audio and device.
- Shuffle prioritizes one occurrence of each media ID while preserving intentional duplicates for the end. Adding songs, reshuffling or starting a different queue can change the order. Different IDs for the same recording remain separate.
- Now Playing shows the playback route and selected codec with reported sample rate and average bitrate where available. For matching FLAC add-ons it shows the server name and FLAC stream information. These values describe the stream and do not measure headphone output.
- Recommendations put tracks from the first eight Most Played positions later while retaining each original feedback slot. Unreachable or timed-out add-ons pause for 45 seconds. The player skips redundant YouTube SABR prefetch on networks where an add-on is active.
- No data migration or new permission is required. Existing Volt choices, welcome flow and local source configuration remain in place.

### Validation

Crossfade tests use synthetic audio at all twelve lengths and cover automatic fallback. checks/Compact139.java exercises 1,000 shuffle permutations with repeated entries and both current-song modes. These checks run on the JVM. Verify audible transitions, lock screen, sleep timer, queue restoration, playback latency, data, memory and battery on physical hardware. No on-device performance gain is claimed.

## Sources in 0.13.8

**Settings > Playback & Audio > Sources > Add an add-on** accepts a compatible HTTPS server link, manifest.json URL or encoded BitChord link. Check the hostname, tap **Check server**, select a lossless option and tap **Add**. No external provider is configured. See [the example and protocol](addon-example/README.md) for the self-hosted option.

- Reorder, disable, edit or remove up to six providers. The player tries matching FLAC recordings in order. YouTube Music stays available as the final streaming fallback. Existing local tracks and downloads retain priority. Offline playback, downloads and exports use Radify's existing paths.
- Direct source streaming starts enabled for unmetered networks only. Turn on Mobile data separately for metered networks. A provider can receive the track title and artist when enabled. Private links stay out of preferences and backup exports. Users must re-add providers after moving to another device.
- A server must supply a native unencrypted FLAC recording. Radify checks the container and duration and shows the selected FLAC track in Now Playing. It cannot convert a lossy source back to the original recording. App-exclusive authentication, modules that execute code, DRM, output attestation, DASH and HLS are unsupported. A new stream can fall back before it starts. Failure partway through a track can require restarting it.

## Previous changes in 0.13.7

- Volt starts with a pure black background (#000000), lime controls (#D0FF00), a violet mini-player (#8116E0) and off-white text (#FEFFFC). Settings → Appearance → Colour theme also offers Fig, Moss, Plum, Dusk, Ember and System. Use dark mode for the six Radify palettes. Turn off Pure black for a softer charcoal base.
- The first upgrade from a pre-Volt build sets dark mode, pure black and Volt, turns off artwork-driven colours and liquid glass, and makes the player follow the theme. The migration leaves the music database and sign-in information alone. Later launches keep the theme you select.
- The three Material 3 welcome screens offer backup restore, playlist import, optional YouTube Music sign-in, a pure black switch and a listening history switch. Choose Skip setup to go straight to the app. Existing users can open Settings → About Radify → Welcome setup.
- Settings uses 12 compact rows. Check for updates is directly above About Radify. The old automatic updater, usage counters, polls and announcements are turned off. The About page keeps the open-source credits.
- Settings → Check for updates can check a local APK against the installed Android package, signing certificate and version code. For online checks, enter a trusted public GitHub owner/repository. No release repository is configured by default. Use a stable tag like v0.14.0, 0.14.0 or Radify-0.14.0-Compact with an attached Radify-0.14.0-Compact.apk. Online checks compare release numbers and look for a Compact asset. Use Check an APK to verify a downloaded file. Installation is manual.

## Build on Windows

1. Clone with `git clone --recurse-submodules https://github.com/iamalbi16/Radify.git` into a short path and open the Radify directory.
2. Run **Build-APK.cmd** on a 64-bit Windows PC with internet access and PowerShell 7. The first run needs several GB of free disk space. Review Android SDK licence prompts in the window. The helper downloads missing tools and checks the downloaded archives. It uses a working Git and JDK 21 when available.
3. After a successful build, find **Radify-0.14.0-Compact.apk** beside the launcher. The helper checks the signature and package name before copying the APK there. It does not connect to or install anything on a phone.

If Windows restricts scripts, use a permitted PowerShell 7 session or the manual build below. Keep your local Android debug keystore if you want to install future updates over the same custom build. The release variant uses R8, resource shrinking and the existing baseline profile. The launcher signs it with the local Android debug certificate for personal testing. This is not a publisher release.

The Windows helper stores tools under `%LOCALAPPDATA%\RadifyCompact`. If it detects an existing Android SDK with current command-line tools, it uses that SDK and requests the required components there. Otherwise it prepares an SDK under the cache folder. Run `./build-support/Build-Compact.ps1 -CheckOnly` in PowerShell for a quick JDK and module check. A recursive clone includes all three dependency modules and the nested TagLib sources. The helper skips the Git download when these are present.

## Manual build

With JDK 21 and Android command-line tools on PATH, set `ANDROID_HOME` to your SDK and run the following from this directory in a Unix shell. The first build needs network access for any missing SDK and Gradle dependencies.

```sh
set -eu
sdkmanager --channel=3 'platforms;android-36' 'build-tools;35.0.0' 'build-tools;36.0.0' 'ndk;29.0.13113456' 'cmake;3.31.6'
chmod +x gradlew
python3 checks/home_sql.py
./gradlew :app:assembleCoreRelease -PcompactLocal=true -PreleaseAppSuffix=.compact --no-configuration-cache --max-workers=3
python3 checks/compact_apk.py app/build/outputs/apk/core/release/Radify-0.14.0-core-release-111.apk
```

To enable optional manual builds, copy `build-support/compact.yml.example` to `.github/workflows/compact.yml` in your own fork. A fresh hosted runner generates a new test certificate. For updates over an existing personal installation, use the same local signing key.

## Restoring a partial checkout

Skip this step for the complete transfer. If a different checkout lacks submodule files, restore just the missing files from the pinned revision. Leave the edited project in place.

```sh
set -eu
deps=$(mktemp -d)
git -C "$deps" init
git -C "$deps" fetch --depth=1 https://github.com/ItzSkyeYT/InterTune.git c6480deedefadfeb2a8c5af103b164a5e227c58e
git -C "$deps" checkout --detach FETCH_HEAD
git -C "$deps" submodule update --init --recursive
for part in taglib innertubex ffMetadataEx; do
    mkdir -p "$part"
    rsync -a --ignore-existing --exclude=.git "$deps/$part/" "$part/"
done
```

## Changes

- The existing phone navigation now has 20 dp inactive outline icons, small labels, active colour and weight changes, and no selection pill. The existing choice to hide labels remains available. The navigation rail, configured tabs, search, filters and tab actions stay in place.
- The mini-player is a 56 dp strip with a softly rounded rectangular surface, 40 dp artwork, two lines of metadata and an optional 1.5 dp progress line. The progress indicator reads the player position at draw time. Invalid or unknown durations hide the line.
- Home omits the floating random-play button, topic tabs and five shortcut tiles. Most Played is the first music section. Find History and Stats under Library & Recommendations, Account under Account & Sync, and the listening room under Playback & Audio. Local player settings are under Library & Recommendations. Room availability still follows the base app.
- Most Played shows up to 20 songs ordered by count of eligible recorded plays, then by recency. It includes online songs and local files recorded by InterTune. Sessions marked private or excluded from learning do not seed the list. There is no new account-wide YouTube play-count integration.
- Both Home queries skip local tracks with missing or blank paths and local tracks removed from the library. This check reads database values only. It does not scan the filesystem or change stored songs.
- Recommended for You reuses the selected YouTube Music, library or local engine source. Related songs and matches from liked or frequently played artists help small libraries. Optional unheard tracks share the grid, with duplicate IDs removed. Each card keeps its original feedback slot. Empty libraries get guidance. No proprietary YouTube ranking is reproduced.
- Now Playing keeps the existing layout, artwork treatment, queue, lyrics, room restrictions, gestures and playback actions. The visible controls are smaller. The 3 dp seek track has a round 10 dp thumb and drag geometry that follows its size.
- Settings → Advanced includes Maximum refresh rate. Settings → Appearance includes Larger control icons, Mini-player progress and Bolder progress bars. Existing DataStore keys for navigation, the recommendation source and discovery are retained. No database migration or reset is needed. The new labels default to English.
- Maximum refresh rate defaults on and requests the fastest compatible mode at the current resolution while the activity is resumed. Saver takes priority. The request is released on pause. Android, device power limits and display support determine the effective refresh rate. An app cannot guarantee sustained FPS.
- The Home screen observes ranking only while in use, with a short grace period between visits. Both recommendation feeds share a visibility observer. Smaller artwork requests and shared icon preferences reduce redundant work. No measured speedup is claimed.

## Install and data

Install the separate Radify-0.14.0-Compact.apk over 0.13.9 Compact. Select Update and keep the previous installation in place. Save a backup before upgrading. If Android reports a signing conflict, keep your existing copy and check its package and signing key before continuing.

Build 111 uses dev.radify.android.compact and the same personal signing certificate as build 110. Other packages, including Icon Edition, keep separate data. Publisher-only integrations such as the bundled Last.fm credentials may be unavailable.

## Verification status

The Windows build produced **Radify-0.14.0-Compact.apk** on December 19, 2026. The APK is delivered separately.

| Check | Result |
| --- | --- |
| Release identity | Radify 0.14.0 (111), `dev.radify.android.compact`, Core release, minimum API 24, target API 36 |
| Packaging | Android signature verified, ZIP integrity checked, 16 KB zip alignment verified |
| Native support | TagLib for arm64-v8a, armeabi-v7a, x86 and x86_64 |
| Performance profiles | Both the dexopt and embedded ART baseline profiles are packaged |
| SHA-256 of this APK | `2ef671e14def168b331a216f72c7360ac7be0e1668bb93e1bc2be65d81745218` |

The local Android debug certificate is for personal testing. Set ANDROID_USER_HOME to the directory containing that same private keystore when rebuilding. No private signing key is in the ZIP.

The new source checks used a generated three-second 24-bit 44.1 kHz FLAC tone. checks/SourcesCheck.java ran against the compiled client with an isolated OkHttp interceptor. It exercised URL normalization, manifest validation, quality negotiation, matching, server priority preferences, metered controls, range requests and rejection of a mislabeled stream. checks/SourcePlaybackCheck.java exercised the Media3 data source and FLAC extractor, byte-for-byte comparison, URI redaction and the ordinary fallback. The client also ran against addon-example/server.py over local HTTPS with a temporary certificate trusted only by the test JVM. A missing first provider fell through to the second, which delivered the fixture. Range resume, extraction, replay and no-match fallback passed.

To repeat the JVM checks, compile the two Java check files with JDK 21, a directory of compiled Core release classes, the release dependencies (including Media3, OkHttp, Okio, AndroidX and Kotlin), org.json:json:20250517 and Android stubs. Compile checks/jvm-stubs/android/net/Uri.java into a temporary test directory only. Put it and the JSON library before android.jar on the host test classpath. Run each check with java -ea and pass checks/source-fixture.flac as the only argument. The stub never enters the APK.

The Home SQL checks passed on the Room v27 schema. The JVM smoke test in checks/RadifyCheck.java passed against the compiled Core release Kotlin classes. It exercised new and existing preferences, preservation of sample account and history settings, palette values, six pure black and charcoal Material 3 colour schemes, subsequent theme changes, and repository and release tag parsing. Run it with JDK 21, assertions enabled (-ea), the compiled release classes, Android stubs, Kotlin standard library and AndroidX DataStore on the classpath. checks/UpdateCheck.java passed seven simulated GitHub responses, including HTTP 404, an unsupported tag and a missing APK. Run it separately with the compiled BuildConfig class and org.json:json:20250517 before the Android stubs on the classpath.

The full upstream suite was not run. The preceding 0.13.6 test report recorded a Windows file replacement failure in KeptQuickPicksTest. That cache logic is unchanged. Check cache refresh after restarting on Android.

No Android phone or emulator was used. Live GitHub release checks, Android's package picker, playback, sign-in, backup restore and visual layout still need device testing. New setup and updater copy is in English. Some existing translations can still use the upstream name.

## Android acceptance checks still required

On a phone, verify the Sources screen, select a compatible live server and play a recording that the server holds. Check FLAC in Now Playing, a seek, a missing recording, mobile restrictions, provider reordering, persistence, removal, offline downloads and ordinary playback. New add-on labels are in English.


1. On a test phone with 0.13.9 Compact, back up first, then upgrade in place. Check the account, library and history. Replay Welcome setup under About Radify. Change the colour theme and restart. Test Check for updates with matching and unrelated APKs and a trusted GitHub release.
2. On a fresh install, test Skip setup, optional sign-in, import and restore paths, then toggle Pure black and Listening history. Start with an empty profile. Confirm that Home has no topic tabs or floating dice button and verify the online prompt “Discover your next favorite?”, then open History, Stats, Account, scanning and a listening room from Settings.
3. Play two different songs and repeat one. Verify ordering and playback from each row, song menus, likes, private listening and offline playback.
4. Check collapse, expand, seek, previous, next, shuffle, repeat, share, favourite, queue, lyrics, timer, overflow and room controls. Rotate the device and try large text and TalkBack.
5. Change all four new appearance switches plus the existing theme, colours, tab order and labels. Force-stop and reopen the app to confirm persistence.
6. On a high-refresh display, check the Android refresh-rate overlay during scrolling, while Saver is active, and after leaving the app. Compare frame timing against the original build on the same device.
7. Check Favorites in the local and online library. Switch themes, check the heart cover, and verify that a custom playlist named Favorites keeps its own cover.
8. Start playback and check the monochrome R in Quick Settings. Drag the bar to both ends with normal and bold progress styles, then verify centered alignment and shuffle.

The original project licence and attribution files remain included.
