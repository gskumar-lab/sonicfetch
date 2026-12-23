# SonicFetch

A **Kotlin Multiplatform** music downloader for **Android** and **Desktop** (Linux, Windows), forked from [SpotiFlyer](https://github.com/Shabinder/SpotiFlyer) and modernized for current toolchains and streaming endpoints.

## Features

- **Albums, Tracks & Playlists**: Paste a share link to fetch metadata and download audio tracks with embedded tags and cover art.
- **No Ads, No Telemetry**: Legacy third-party analytics and auto-updaters have been removed.
- **Multi-Platform**: Built with Kotlin Multiplatform and Compose Multiplatform (`:android`, `:desktop`, `:common/*`).

## Download & Install

Grab the latest installer for your device from the [**Releases Page**](https://github.com/gskumar-lab/sonicfetch/releases/latest):

| Platform | Installer | How to Install |
|---|---|---|
| **Android** | `SonicFetch-android.apk` | Download and tap to install (enable *"Install unknown apps"* if prompted). |
| **Windows** | `SonicFetch-*.exe` / `.msi` | Double-click to run the installer. Creates a Start Menu & Desktop shortcut. **No Java required.** |
| **Linux (All Distros)** | `install-linux.sh` | Run `curl -fsSL https://raw.githubusercontent.com/gskumar-lab/sonicfetch/main/scripts/install-linux.sh \| bash` (auto-installs `ffmpeg`, `yt-dlp`, app & desktop entry). |
| **Linux (Debian/Ubuntu)** | `SonicFetch-*.deb` | Double-click in your software center or run `sudo apt install ./SonicFetch-*.deb`. |
| **Linux (Portable)** | `SonicFetch-linux-x64-portable.tar.gz` | Extract and run `./bin/SonicFetch`. |

> **Desktop Note**: Install [`yt-dlp`](https://github.com/yt-dlp/yt-dlp) and [`ffmpeg`](https://ffmpeg.org/) on your `PATH` so Desktop downloads and audio tagging work seamlessly.

## Supported Platforms

| Platform | Metadata | Audio Extraction | Status |
|---|---|---|---|
| **Spotify** | Web API (optional user credentials) + automatic Embed fallback | Matched via YouTube Music / JioSaavn | Working |
| **YouTube / YouTube Music** | InnerTube Search (`WEB_REMIX`) | `yt-dlp` (Desktop) / `NewPipeExtractor` (Android) | Working |
| **JioSaavn** | JioSaavn API | Direct M4A (160 / 320 kbps) | Working |
| **SoundCloud** | SoundCloud v2 API (dynamic `client_id`) | HLS / Progressive streams | Working |
| **Gaana** | Gaana API | Direct streams (region/API availability varies) | Experimental |

## Requirements

- **JDK 21** (e.g. Temurin 21)
- **Android**: Android SDK (API 34, Build Tools 34.0.0) configured via `ANDROID_HOME` or `local.properties` (`sdk.dir=...`)
- **Desktop**: `yt-dlp` and `ffmpeg` available on `PATH` (for YouTube extraction and audio conversion/tagging)

## Building & Running

### Desktop

```bash
# Run the Desktop app
./gradlew :desktop:run

# Compile Desktop & common modules
./gradlew :desktop:compileKotlinJvm
```

### Android

```bash
# Build Debug APK
./gradlew :android:assembleDebug
```

### Tests

```bash
# Run provider integration/audit tests
./gradlew :common:providers:desktopTest
```

## Android Permissions

- **Network** (`INTERNET`, `ACCESS_NETWORK_STATE`, `ACCESS_WIFI_STATE`): Fetch track metadata and download audio.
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
