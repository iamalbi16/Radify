# Radify streaming add-ons

Open **Settings > Playback & Audio > Sources**. Choose **Add an add-on**, paste a trusted HTTPS server address, a manifest.json link, or a compatible encoded BitChord link. Check the displayed hostname. Tap **Check server**, select a FLAC quality option when offered, then tap **Add**. Arrows change priority. Manage checks the server again and can replace the private link or change the requested quality.

Direct source stream allows Radify to try enabled servers before normal online playback. Wi-Fi covers unmetered networks. Mobile data covers metered networks, including metered Wi-Fi. A new installation allows unmetered use only and has no add-ons. Use a fresh play after changing settings because a playing or buffered song keeps the same stream until it is reloaded. The add-on plays tracks already in the queue. It does not add new search results to the main catalogue.

An enabled server receives the song title, primary artist and its declared settings. It may return a different HTTPS media host. Use an address from a server you trust. Radify stores the private path in app-private storage outside its backup and preference exports. No YouTube credentials are sent. A link with a secret in its path acts as a password. Never post that link or log it.

## Try your own library

The included optional server is a small Python 3 example for your own FLAC recordings. No hosting service, public endpoint or music catalogue is bundled.

1. Put a UTF-8 file named catalog.json next to your FLAC files. For example, for a 178-second recording named song.flac, use the following format. Match the title, main artist and duration in the Radify queue.
   
       [{"file":"song.flac","artist":"My Artist","title":"My Song","album":"My Album","duration":178}]

2. From this folder run `python server.py /path/to/catalog.json`. The example binds to loopback on port 8765. It prints a new private path each time it starts. Stop it with Ctrl+C.
3. To use the Android app, put the loopback server behind your own private HTTPS reverse proxy with a certificate trusted by Android. Forward the original request path and Range header and disable access logging of private paths. Keep the service restricted to your own devices. The loopback address on your laptop is unreachable from your phone.
4. Combine your HTTPS origin and the printed path. Paste that full link into **Add an add-on**. If you restart the example, replace the link under **Manage**.
5. Queue the matching song while online. When Media3 selects a FLAC audio track, Now Playing shows the FLAC format and available sample rate. Check **Sources > Last source check** for the most recent resolution attempt, which can include a preloaded track.

## Interface

- GET /manifest.json returns an object with an id, name, optional resources including search, and optional settings. Quality options use value and label. Defaults for other simple settings are sent with search and stream requests.
- GET /search takes q, title, artist and quality. Return a tracks array with id, title, artist, duration in seconds and optionally album or streamURL.
- GET /stream/{id} returns an object containing url, which points to a direct HTTPS FLAC file. Support byte ranges for efficient seeking. The player checks the native FLAC marker and STREAMINFO, and compares timing when known.
- Keep manifest and search responses under 512 KiB. Server path tokens are supported. Query-based configuration links, script modules, app-exclusive authentication, output attestation, DRM, adaptive playlists and other lossless containers are outside this build's scope.

Missing tracks, incompatible responses and unavailable servers fall through to the next enabled add-on, then ordinary playback. After playback starts, a seek or retry uses the same encoding. A server outage mid-track can require restarting playback. FLAC indicates the delivered encoding. It cannot establish how the recording was mastered or guarantee a bit-perfect Bluetooth or Android output path.
