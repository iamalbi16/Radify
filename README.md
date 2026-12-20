<div align="center">
<img src="app/src/main/res/mipmap-xxxhdpi/ic_launcher.png" width="108" alt="Radify icon">

# Radify Compact

**An Android music player for local collections, streaming and offline listening.**

[Download v0.14.3](https://github.com/iamalbi16/Radify/releases/download/v0.14.3/Radify-0.14.3-Compact.apk) · [Release notes](https://github.com/iamalbi16/Radify/releases/tag/v0.14.3) · [Build guide](START-HERE.md) · [License](LICENSE)

Android 7.0+ · Kotlin · Jetpack Compose · Media3 · GPL-3.0
</div>

## Radify 0.14.3

**Radify 0.14.3 brings a profile menu, a dedicated Search tab and a new Most Played layout.** Listen to your local library, stream music and save supported tracks for offline listening. The Volt theme pairs a pure black background with lime controls and a violet mini-player.

### Install Radify

1. Download [Radify-0.14.3-Compact.apk](https://github.com/iamalbi16/Radify/releases/download/v0.14.3/Radify-0.14.3-Compact.apk) on a device running Android 7.0 or later.
2. Open the APK and tap **Install**.
3. Launch Radify and follow the welcome screens to choose your theme and set up your library.

## Get updates in Radify

If you have [0.14.0, the first official build](https://github.com/iamalbi16/Radify/releases/tag/v0.14.0), install 0.14.3 from the link above once. Keep the existing app installed.

On 0.14.2 and later, tap your profile icon and choose **Your Updates**. On 0.14.1, open **Settings → Check for updates**. Tap **Check for updates**. Radify checks the latest stable release from **iamalbi16/Radify** by default. No GitHub account is needed. If a newer version is available, tap **Download update**. Keep this screen open while downloading. After verification, tap **Install update** and confirm in Android. If Android asks for permission, allow installation from Radify, return and tap **Install update** again.

## Explore Radify

These Volt design previews use sample data. Tap a section to open the full image. Some labels and controls differ from the shipped build.

| Welcome and setup | Home, search and library |
|---|---|
| [![Welcome and setup](docs/previews/Welcome.png)](docs/previews/Welcome.png) | [![Home, search, playlists and library](docs/previews/Music.png)](docs/previews/Music.png) |
| **Now Playing, lyrics and queue** | **Playback, storage and settings** |
| [![Now Playing, lyrics and queue](docs/previews/Player.png)](docs/previews/Player.png) | [![Settings and audio controls](docs/previews/Settings.png)](docs/previews/Settings.png) |

[Download the four-feature walkthrough](https://github.com/iamalbi16/Radify/releases/download/v0.14.0/Radify-0.14.0-Preview.html) and open it in a browser. The examples illustrate these features with mock data.

## Feature highlights

| Area | How it works |
|---|---|
| Battery Saver | Starting the player in Saver limits forward buffering to 60 seconds. Saver also skips the optional startup script request. |
| Streaming | Discovery allows three seconds per add-on and five seconds overall. An interrupted FLAC stream with a known length gets one retry per open when the server supports byte ranges. |
| Album transitions | Multi-track queues require gapless-capable hardware for audio offload. Otherwise Media3 can use software decoding. |
| Playlist import | Plain M3U paths and extended entries can share a playlist. Order and duplicates are preserved. Ambiguous and unmatched tracks are listed for review. |

## Listening features

| Section | Controls and behaviour |
|---|---|
| Home | A time-based greeting, six Most Played cards, **See All** and personalized recommendations. |
| Profile | Add a photo on this device, view listening stats and recents, or open settings. Account and sync controls are under **View profile**. |
| Search | Tap the second tab to see matching songs as you type. |
| Library | Browse local songs, albums, artists and playlists. Import M3U files and export extended M3U. |
| Queue | Play next, append, reorder, remove and restore saved queues. Shuffle plays each unique media ID before intentional duplicates. |
| Playback | Background listening, notification and lock-screen controls, audio focus and a compact rectangular mini-player. Radify inserts no ads of its own. |
| Transitions | Gapless playback for compatible recordings and optional 1–12 second crossfade, off by default. Same-album tracks keep standard transitions. |
| Lyrics | Follow synchronized lyrics when available or read plain text. |
| Sound | Equalizer presets, manual bands, quality selection, playback source, codec, sample rate and bitrate when reported. |
| Sleep timer | Stop after a duration or at the end of a song, album or queue, with optional fade-out. |
| Offline | Download supported tracks, monitor progress, manage cache and storage, and delete downloads. |
| Appearance | Material 3, compact navigation, pure black and charcoal backgrounds, Volt, Fig, Moss, Plum, Dusk, Ember and System colours. |
| Updates | Check official GitHub releases, download a verified APK or check a local file. **Change source** lets you restore the official source or select a custom repository. |

## Sources and privacy

Local files and downloads take priority. To configure an optional compatible HTTPS provider, go to **Settings → Playback & Audio → Sources**. No external add-on is configured by default. Enabled providers can receive track and artist names. Mobile data is a separate choice. See the [example server and protocol](addon-example/README.md).

Availability depends on provider terms and network access. Use recordings you have permission to play or download. FLAC metadata describes the stream and cannot prove the recording's original quality.

## Build from source

```sh
git clone --recurse-submodules https://github.com/iamalbi16/Radify.git
cd Radify
```

On Windows run **Build-APK.cmd**. For JDK 21, Android SDK 36, native tools and command-line builds, see [START-HERE.md](START-HERE.md). A plain GitHub source ZIP omits submodules. Use a recursive clone or run `git submodule update --init --recursive` in a Git checkout.

The release build, signature, package identity, alignment and archive checks passed. Local tests covered interrupted FLAC recovery, playlist parsing, database matching, update checks and gapless routing. Device power use and audible transitions have not been measured.

## Contributors

- **[@iamalbi16](https://github.com/iamalbi16)** — Project owner, feature planning and design direction.
- **ChatGPT and Codex (OpenAI)** — AI assistance with Android development, testing, documentation and release preparation.

## Credits and license

Radify is an independent project based on [InterTune](https://github.com/ItzSkyeYT/InterTune/tree/c6480deedefadfeb2a8c5af103b164a5e227c58e) and OuterTune. The upstream notices and contributor credits are preserved in the [acknowledgements](docs/Upstream-README.md). Distributed under [GPL v3](LICENSE). Third-party components retain their respective licenses.
