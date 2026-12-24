<p align="center">
  <img src="art/sonicfetch-logo.jpg" alt="SonicFetch Logo" width="96" />
</p>

# SonicFetch

**Download your favorite music for offline listening — no ads, no subscriptions, no tracking.**

SonicFetch lets you paste a link from **Spotify**, **YouTube**, **YouTube Music**, **JioSaavn**, or **SoundCloud** and save songs, albums, or entire playlists directly to your phone or computer with album art and song tags included.

<p align="center">
  <img src="art/cover-android.jpg" alt="SonicFetch Android" width="48%" />
  <img src="art/cover-desktop.jpg" alt="SonicFetch Desktop" width="48%" />
</p>

## Why SonicFetch?

- **Paste & Download**: Works with single tracks, full albums, and playlists.
- **No API Keys Needed**: Works right out of the box.
- **Album Art & Tags Included**: Automatically embeds song title, artist, album, and cover art.
- **100% Free & Private**: No ads, no accounts, and no analytics or tracking.

---

## Easy Install

Download the latest version from the [**Releases Page**](https://github.com/gskumar-lab/sonicfetch/releases/latest):

### Android
1. Download **`SonicFetch-android.apk`** from the [latest release](https://github.com/gskumar-lab/sonicfetch/releases/latest).
2. Tap the downloaded file to install (if asked, allow *"Install unknown apps"* in your browser/file manager).
3. Open **SonicFetch**, paste any music link, and tap **Download**.

### Windows
1. Download **`SonicFetch-4.0.0.exe`** (or `.msi`) from the [latest release](https://github.com/gskumar-lab/sonicfetch/releases/latest).
2. Double-click the installer and follow the setup wizard (no Java needed).
3. Launch **SonicFetch** from your Start Menu or Desktop shortcut.

### Linux (All Distros — Recommended)
Run this single command in your terminal (works on **Ubuntu, Debian, Mint, Arch, Omarchy, Fedora, openSUSE**):
```bash
curl -fsSL https://raw.githubusercontent.com/gskumar-lab/sonicfetch/main/scripts/install-linux.sh | bash
```
This automatically installs `ffmpeg` and `yt-dlp`, downloads SonicFetch, and adds it to your app menu.

<details>
<summary>Other Linux install options (.deb / portable)</summary>

- **Debian / Ubuntu (`.deb`)**: Download `SonicFetch-*.deb` from the [latest release](https://github.com/gskumar-lab/sonicfetch/releases/latest) and run:
  ```bash
  sudo apt install ./SonicFetch-*.deb
  ```
- **Portable (`.tar.gz`)**: Download `SonicFetch-linux-x64-portable.tar.gz`, extract it, and run `./bin/SonicFetch` (make sure `ffmpeg` and `yt-dlp` are installed).

</details>

---

## Supported Platforms

| Platform | Metadata | Audio Source | Status |
|---|---|---|---|
| **Spotify** | Web API (optional user credentials) + automatic Embed fallback | Matched via YouTube Music / JioSaavn | Working |
| **YouTube / YouTube Music** | InnerTube Search (`WEB_REMIX`) | `yt-dlp` (Desktop) / `NewPipeExtractor` (Android) | Working |
| **JioSaavn** | JioSaavn API | Direct M4A (160 / 320 kbps) | Working |
| **SoundCloud** | SoundCloud v2 API (dynamic `client_id`) | HLS / Progressive streams | Working |
| **Gaana** | Gaana API | Direct streams (region/API availability varies) | Experimental |

---

## For Developers (Building from Source)

### Requirements
- **JDK 21** (e.g. Temurin 21)
- **Android**: Android SDK (API 34, Build Tools 34.0.0) configured via `ANDROID_HOME` or `local.properties` (`sdk.dir=...`)
- **Desktop**: `yt-dlp` and `ffmpeg` on `PATH`

### Commands
```bash
# Run Desktop app
./gradlew :desktop:run

# Compile Desktop & common modules
./gradlew :desktop:compileKotlinJvm

# Build Android Debug / Release APK
./gradlew :android:assembleDebug
./gradlew :android:assembleRelease

# Run provider integration tests
./gradlew :common:providers:desktopTest
```

### Android Permissions
- **Network** (`INTERNET`, `ACCESS_NETWORK_STATE`, `ACCESS_WIFI_STATE`): Fetch metadata and download audio.
- **Media & Storage** (`READ_MEDIA_AUDIO` on Android 13+, `READ_EXTERNAL_STORAGE` / `WRITE_EXTERNAL_STORAGE` on older versions): Save downloaded music files.
- **Notifications** (`POST_NOTIFICATIONS` on Android 13+): Show download progress notifications.
- **Foreground Service & Wake Lock** (`FOREGROUND_SERVICE`, `FOREGROUND_SERVICE_DATA_SYNC`, `WAKE_LOCK`, `REQUEST_IGNORE_BATTERY_OPTIMIZATIONS`): Keep downloads running reliably in the background.

## Contributing
Contributions, bug reports, and pull requests are welcome. See [CONTRIBUTING.md](CONTRIBUTING.md) for guidelines.

## Credits
- Originally forked from [SpotiFlyer](https://github.com/Shabinder/SpotiFlyer) by Shabinder Singh.

## License
Licensed under the **GNU General Public License v3.0 (GPL-3.0)**. See [LICENSE](LICENSE) for details.

## Disclaimer
Downloading copyrighted content may be illegal in your jurisdiction. This software is provided for educational and personal archival purposes only. Please support artists by purchasing their music.
