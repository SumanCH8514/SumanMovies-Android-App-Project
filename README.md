<div align="center">

<img src="https://cdn.photos.sumanonline.com/R29vZ2xl/AVvXsEjOBsZegZgVmfO_IywlUkERPXNlTllsNJUY3YiOACh7O8_5mMkJ6a98DdwvROninbaPBP6P-S0IZKBt_B8f5L8ITG85me3nvVEj4nAiz84QWnFGo-1sgwodJM3W-3ssn7szcItCHV6f7CMXxPtuWbkT3wMK1fQsiNrv60chhOu8HZNgu2AyHxYRSp6LBCk/s400/SumanMovies%20Cinematic%20App%20Icon.png" alt="SumanMovies" width="116" height="116" />

# SumanMovies

**Multi-Platform Streaming, Chromecast, Live IPTV & Offline Download Ecosystem**

Built by **SumanOnline Web Services** with Jetpack Compose, AndroidX Media3 ExoPlayer, Kotlin Coroutines, Firebase, Cloudflare Workers, and Next.js.

[![Platform](https://img.shields.io/badge/Platform-Android_8.0+_(API_26+)-3DDC84?style=flat-square&logo=android&logoColor=white)](https://developer.android.com)
[![Target SDK](https://img.shields.io/badge/Target_SDK-35_(Android_15)-0284C7?style=flat-square&logo=android&logoColor=white)](https://developer.android.com/about/versions/15)
[![Mobile Release](https://img.shields.io/badge/Android-v1.3.4_(Build_18)-E50914?style=flat-square&logo=github&logoColor=white)](https://github.com/SumanCH8514/SumanMovies-Android-App-Project/releases)
[![TV Release](https://img.shields.io/badge/Android_TV-v1.0.0_(Build_1)-6366F1?style=flat-square&logo=android&logoColor=white)](https://github.com/SumanCH8514/SumanMovies-Android-App-Project/releases)
[![Kotlin](https://img.shields.io/badge/Kotlin-2.0.21-7F52FF?style=flat-square&logo=kotlin&logoColor=white)](https://kotlinlang.org/)
[![Media3](https://img.shields.io/badge/Media3-1.5.0-FF4081?style=flat-square&logo=youtube&logoColor=white)](https://developer.android.com/guide/topics/media/media3)
[![Backend](https://img.shields.io/badge/Backend-Cloudflare_Workers-F38020?style=flat-square&logo=cloudflare&logoColor=white)](Backend-Project/)
[![Website](https://img.shields.io/badge/Website-Next.js_15-000000?style=flat-square&logo=nextdotjs&logoColor=white)](Website-Project/)

[Downloads](#-downloads) · [Ecosystem](#-repository-ecosystem) · [Features](#-key-features) · [Providers](#-streaming-providers) · [Architecture](#-architecture) · [Build & Setup](#-development--build-guide) · [Website](https://sumanmoviesapp.sumanonline.com) · [Changelog](#-releases--changelog)

</div>

---

## Overview

**SumanMovies** is a production-grade media streaming platform designed for fast, resilient playback and offline management across Android phones, tablets, and Android TV / Google TV devices. It combines multi-provider stream resolution, hardware-accelerated Media3 playback with FFmpeg software audio fallback, Chromecast casting with screen-off survival, segmented HLS downloading with MP4 remuxing, and cloud-synced watch history via Firebase.

All upstream API keys, domain configurations, and proxy logic are isolated behind a serverless Cloudflare Workers API ([`Backend-Project/`](Backend-Project/)) so no credentials are stored in client binaries.

---

## Downloads

| Platform | Variant | Version | Architecture | Min OS | Artifact |
| :--- | :--- | :--- | :--- | :--- | :--- |
| **Android Mobile** | Signed Release (R8) | `v1.3.4` (Build `18`) | `arm64-v8a`, `armeabi-v7a`, `x86_64` | Android 8.0 (API 26) | [`SumanMovies-v1.3.4-Android.apk`](https://github.com/SumanCH8514/SumanMovies-Android-App-Project/releases/download/v1.3.4/SumanMovies-v1.3.4-Android.apk) |
| **Android TV / Google TV** | Debug | `v1.0.0` (Build `1`) | `arm64-v8a`, `armeabi-v7a`, `x86_64` | Android 8.0 (API 26) | [`SumanMovies-TV-v1.0.0-debug.apk`](apk/SumanMovies-TV-v1.0.0-debug.apk) |

Release artifacts are also archived in [`apk/`](apk/) and distributed via [GitHub Releases](https://github.com/SumanCH8514/SumanMovies-Android-App-Project/releases) and the [official SumanMovies website](https://sumanmoviesapp.sumanonline.com). The Android app automatically checks for new releases on startup and supports in-app APK download and installation via the Download Manager.

> **Signing Note:** Production release APKs are compiled with R8 code shrinking, resource shrinking, and v1/v2/v3 APK signing. Signing keystores and passwords are stored strictly outside version control.

---

## Repository Ecosystem

| Directory | Stack | Purpose |
| :--- | :--- | :--- |
| [`Android-Project/`](Android-Project/) | Kotlin, Jetpack Compose, Material 3, Media3, Room, Firebase | Primary Android mobile streaming, Chromecast, Live TV, and offline download application |
| [`AndroidTV-Project/`](AndroidTV-Project/) | Kotlin, Compose for TV, Media3, D-pad UX | Dedicated Android TV & Google TV client with QR login pairing and remote-first player controls |
| [`Backend-Project/`](Backend-Project/) | TypeScript, Hono, Cloudflare Workers | Serverless proxy API, token/metadata resolution, edge caching, and dynamic provider domain sync |
| [`Website-Project/`](Website-Project/) | Next.js 15, React 19, Tailwind CSS, Framer Motion, Zod | Official promotional site, changelog hub, documentation, and release distribution portal |
| [`apk/`](apk/) | Android APK Artifacts | Versioned mobile and TV build outputs |
| [`firestore.rules`](firestore.rules) / [`firestore.indexes.json`](firestore.indexes.json) | Cloud Firestore | Security rules and query indexes for Cloud Sync and Linked Devices |

---

## Key Features

### Playback Engine (Media3 ExoPlayer + FFmpeg)
- **Adaptive & Direct Streaming:** Plays HLS (`.m3u8`), DASH (`.mpd`), MP4, and MKV streams with hardware-first decoding, Jellyfin FFmpeg (`1.5.0+1`) audio fallback (AC3, EAC3, TrueHD, DTS), and instant in-place HLS quality switching.
- **In-Player OpenSubtitles & Dialogue Boost:** Search and filter OpenSubtitles by language and apply subtitles mid-playback without leaving the video, toggle **Dialogue Boost** (`LoudnessEnhancer`) for clearer speech, and view active audio/subtitle badges right on the player bar.
- **Aspect-Ratio-Aware Fullscreen Orientation:** `VideoOrientationHelper` inspects Media3 video dimensions, rotation metadata, and pixel aspect ratio to enter portrait fullscreen for vertical videos and landscape for horizontal videos—while preserving position, state, subtitles, selected tracks, and manual orientation overrides until a new video loads.
- **Buffered Seek Bar & Thumbnail Previews:** Displays distinct played, buffered, and unbuffered tracks across modern, classic, and ReAnime seek bars (automatically hiding remote buffer indicators while casting), plus Play4U scrub preview thumbnails.
- **Responsive Compact/Portrait Controls:** Horizontally slidable bottom controls bar anchored cleanly at the bottom edge on narrow screens so no control is clipped or wrapped.
- **Smart Buffering UX:** Shows the full backdrop and neon-perimeter loading card only during initial load/server resolution; switches to a minimal centered spinner directly over the video frame during seeks and mid-play rebuffering.
- **Touch Gestures & Clean Overlays:** Double-tap seek (±10s) with subtle edge-arc indicators, vertical edge swipes for brightness and media volume, MX-style aspect-ratio resize HUD, playback speed control, Picture-in-Picture (PiP), external player handoff, audio/subtitle track selectors, and skip intro/outro segments.
- **Mirror & Source Priority:** Prioritizes fast Cloudflare R2 sources on supported providers (e.g., VegaMoviez, HiStream, XPrimeHub) with automatic fallback across mirrors and servers.

### FlixCloud & ReAnime Resilience
- **Transparent Mid-Play URL Refresh:** ReAnime player wraps FlixCloud direct streams in a `ResolvingDataSource` (`ReAnimeFlixResolvingDataSourceFactory`) layered beneath `PlayerCacheManager`, refreshing expiring signed URLs automatically on cache misses without reloading the player or losing cached segments.
- **Rate-Limit Protection & TTL Caching:** `FlixCloudHlsResolver` caches metadata (`90s`), direct URLs (`60s` with `exp` freshness check), and HLS manifests (`2m`), honors `HTTP 429` `Retry-After` cooldown windows, and resolves download options sequentially to prevent request bursts.
- **Multi-Stage Recovery Order:** HLS cache invalidation → one-time direct URL refresh → alternate stream on the same FlixCloud server (`HLS` ↔ `Direct`) → next available server (e.g., Anikoto) → backup WebEmbed.

### Chromecast Support
- **Screen-Off Survival:** Dedicated `CastForegroundService` with WakeLock and WifiLock keeps casting stable when the phone locks.
- **Live Notification & Player Restore:** Persistent media notification with artwork, live timer, Play/Pause, Stop Cast, and tap-to-open player controls.
- **Full Remote Sync:** Syncs aspect ratio changes, volume gestures, double-tap seeks, and real-time audio track switching directly with the TV.
- **Consistent Auto-Next & Disconnect Resume:** Preserves preferred quality and mirror (e.g., `1080p` R2) across episodes, resets Episode 2 timestamp cleanly while locked, syncs TV episode/position on phone unlock, cleanly stops previous media on video switch, and resumes local playback from the exact TV timestamp on disconnect.

### Media Downloader, Music & Offline Manager
- **Social, Video & AI Downloader Hub:** Download videos, reels, shorts, posts, and audio directly from **YouTube**, **YouTube Shorts**, **Instagram**, **Facebook**, **X/Twitter**, and **LinkedIn** (including direct Android Share Sheet routing via **Media Downloader SumanOnline**), or generate Text-to-Video / Image-to-Video MP4s via the built-in **AI Video Generator**.
- **Spotify & YouTube Music Downloader:** Search tracks with 30-second previews, download Best-quality MP3s, and automatically embed studio album ID3v2.3 tags, HD cover art, and time-synced + romanized lyrics (`.lrc` + `SYLT`/`USLT`).
- **Offline Music Player & System Intent:** Play downloaded audio in a dedicated Poweramp-style player with artwork-tinted ambient UI, waveform seeking, speed/sleep timers, tap-to-seek full-screen lyrics, and direct `Audio Player by SumanMovies` launching from file managers.
- **WhatsApp Status Downloader:** Save WhatsApp & WhatsApp Business statuses via Android 11+ SAF or legacy storage (including 100%-quality JPEG or original MP4 video export) with an in-window full-screen preview.
- **Segmented HLS, Recovery & Direct Downloads:** Concurrent M3U8 TS chunk downloader (`HlsSegmentDownloader`) with TS-to-MP4 remuxing (`MediaRemuxer`), automatic startup download recovery after reinstall/data clear, live device storage summary, and `DownloadForegroundService` notifications showing real filenames.

### Cloud Sync, Tracker & Linked Devices
- **Independent Movie, Series & Anime Tracker:** Dedicated Room-backed Tracker (`My List`, `Discover`, `Calendar`, `Statistics`) with automatic playback tracking, two-way **AniList** sync (AES-256-GCM Keystore token encryption), Firestore cloud backup, and rich artwork release notifications.
- **Google Sign-In & Firebase Sync:** Credential Manager + Firebase Auth + Cloud Firestore sync watch progress, favorites, playlists, server/audio preferences, and app settings across devices.
- **Linked Devices & Android TV Pairing:** Scan QR codes (`sumanmovies://tv-login`) from mobile to sign in on Android TV, manage active linked sessions, and remotely revoke access.

### UI, Theming & Discovery
- **Revamped Settings, Appearance & AMOLED Mode:** Spacious grouped cards, animated pill switches, live inline Settings search, bottom-sheet radio pickers, 7 accent palettes, and `#000000` OLED backgrounds.
- **Fast Image Pipeline & Edge-to-Edge Overlays:** High-concurrency OkHttp + 250 MB Coil disk cache, `w780` TMDB backdrops, `2:3` Top 10 Trending portrait posters, and unified `FullScreenOverlay` cutout handling.
- **Redesigned Details & IMDb Ratings:** Real-time IMDb and TMDB ratings, compact metadata rows, TMDB Network logo cards, collapsible YouTube trailers, and full-screen skeleton loading.
- **Provider Continue Watching & Shimmer Skeletons:** Landscape Continue Watching cards with time-left pills and one-tap removal at the top of provider hubs, paired with layout-matched shimmer skeletons across catalogs and Live TV lists.
- **Deep-Link Sharing & Android App Links:** Share movies, series, and episodes with rich OpenGraph link previews (`sumanmovies.sumanonline.com/share`) that open directly inside the app via verified Android App Links or fall back to an interactive web preview.
- **Dynamic Provider Domain Sync:** `ProviderDomainManager` syncs updated provider domains from the backend API with 6-hour caching—no app rebuild required when provider domains rotate.
- **In-App Update Checker:** Automatically checks GitHub Releases on launch and downloads/installs updates directly inside **Library → Downloads**.

---

## Streaming Providers

| Category | Providers | Notes |
| :--- | :--- | :--- |
| **Movies, Series & Micro-Dramas** | Play4U, MovieBox, GoojaM, VegaMovies9, AllMoviesHub, HiStream, VegaMoviez, HDHub4U, 4KHDHub, Dramachi, YoTurkish, KMDL, Short MicroTV Stories, GoodShort | Dynamic genre/platform/language/year filters, provider-scoped Continue Watching, R2 / G-Direct / PixelDrain resolution, live file size probing |
| **Anime & Manga Hub** | SumanAnime (FlixCloud, Anikoto & Xanime), Xanime, AnimeXin, BaeToon, MangaDex | AniList GraphQL enrichment, Dailymotion multi-quality HLS, vertical manga reader with offline chapter downloads & Library Manga bookmarks |
| **Live TV / IPTV** | Categorized M3U8 Channel Hub | Entertainment, Movies, Sports, News, and Music with live-window error recovery |
| **Opt-in 18+ (Timed 30-Min Gate)** | XPrimeHub, Japan JAV, KoreaJAV, MMSBunny, Xmela, Kantotero, HentaiMama, ComicLand | Auto-expiring 30-minute Explicit Content session with age-verification modal; excluded from Watch History, Continue Watching, Tracker & All tab |

---

## Architecture

SumanMovies follows **Clean Architecture** and **MVVM** with unidirectional `StateFlow` updates and strict separation between presentation, domain orchestration, local persistence, and remote resolvers.

```text
SumanMovies/
├── Android-Project/app/src/main/java/com/sumanonline/sumanmovies/
│   ├── cast/                          # CastManager, CastForegroundService, picker dialogs
│   ├── data/
│   │   ├── cache/                     # PlayerCacheManager (ephemeral-param-safe keys)
│   │   ├── download/                  # AppDownloadManager, DownloadForegroundService,
│   │   │   │                          #   Mp3MetadataTagger (ID3v2.3 + SYLT/USLT)
│   │   │   ├── hls/                   #   HlsPlaylistParser, HlsSegmentDownloader
│   │   │   └── remux/                 #   MediaRemuxer (TS -> MP4)
│   │   ├── local/                     # Room DB (AppDatabase), DAOs, Entities, Preferences
│   │   ├── models/                    # MediaItem, StreamSource, Episode, Segment models
│   │   ├── remote/                    # Provider & downloader clients (allmovieshub, anilist,
│   │   │                              #   animexin, backend, baetoon, comicland, downloader,
│   │   │                              #   dramachi, firebase, fourkhdhub, goodshort, goojam,
│   │   │                              #   hdhub4u, hentaimama, histream, japanjav, kantotero,
│   │   │                              #   kissjav, kmdl, mangadex, megaplay, microtv,
│   │   │                              #   mmsbunny, moviebox, nxsha, play4u, reanime,
│   │   │                              #   theintrodb, tmdb, update, vegamovies9, vegamoviez,
│   │   │                              #   xanime, xmela, xprimehub, yoturkish)
│   │   ├── subtitles/                 # OpenSubtitlesService (in-player search & download)
│   │   ├── tracker/                   # Independent Tracker, AniList & Firestore sync, ReleaseJob
│   │   └── repository/                # MediaRepository, sync & playback orchestration
│   ├── ui/
│   │   ├── components/                # BufferedSeekBar, FullScreenOverlay, BrandFooterWatermark
│   │   ├── navigation/                # Compose Navigation graph & routes
│   │   ├── screens/                   # Home, Details, Player (Modern/Classic), SumanAnime,
│   │   │                              #   Tracker, Catalog, Library (Playlists), LiveTV,
│   │   │                              #   Providers, Downloader, MusicPlayer, Settings, About
│   │   └── theme/                     # Material 3 schemes, AMOLED mode, accent palettes
│   └── util/                          # StreamHealthValidator, formatting & helpers
├── AndroidTV-Project/                 # Dedicated Compose for TV application
├── Backend-Project/                   # Cloudflare Workers (Hono + TypeScript) API
└── Website-Project/                   # Next.js 15 promotional & release distribution site
```

### Android Technology Stack

| Layer | Technology | Version |
| :--- | :--- | :--- |
| Language & JVM | Kotlin / Java | `2.0.21` / `17` |
| Build & Codegen | AGP / KSP | `8.7.2` / `2.0.21-1.0.27` |
| UI & Navigation | Jetpack Compose BOM / Navigation Compose | `2024.11.00` / `2.8.4` |
| Media & Casting | AndroidX Media3 / FFmpeg / MediaRouter / Cast | `1.5.0` / `1.5.0+1` / `1.7.0` / `21.5.0` |
| Persistence | Jetpack Room / Coroutines | `2.6.1` / `1.9.0` |
| Networking & Media | OkHttp / Retrofit / Gson / Coil | `4.12.0` / `2.11.0` / `2.11.0` / `2.7.0` |
| Auth & Cloud | Firebase BOM / Credential Manager / Google ID | `34.1.0` / `1.5.0` / `1.1.1` |
| QR Pairing | Play Services Code Scanner | `16.1.0` |

### System Requirements & Permissions
- **SDK Levels:** `minSdk 26` (Android 8.0), `targetSdk 35` (Android 15), `compileSdk 35`
- **ABIs:** `arm64-v8a`, `armeabi-v7a`, `x86_64`
- **Key Permissions:** `INTERNET`, `ACCESS_NETWORK_STATE`, `FOREGROUND_SERVICE`, `FOREGROUND_SERVICE_DATA_SYNC`, `POST_NOTIFICATIONS` (API 33+), `WAKE_LOCK`, legacy `WRITE_EXTERNAL_STORAGE` (`maxSdkVersion="28"`)

---

## Development & Build Guide

### Prerequisites
- **Android Studio** Ladybug (`2024.2.1`) or newer
- **JDK 17** and **Android SDK 35** (Build-Tools `35.0.0`)
- **Node.js 20+** (for `Backend-Project/` and `Website-Project/`)

### 1. Clone the Repository
```bash
git clone https://github.com/SumanCH8514/SumanMovies-Android-App-Project.git
cd SumanMovies-Android-App-Project
```

### 2. Android Mobile App
```bash
cd Android-Project
./gradlew assembleDebug
./gradlew assembleRelease
./gradlew copyAllApks
./gradlew testDebugUnitTest
```
On Windows PowerShell, replace `./gradlew` with `.\gradlew.bat`.

#### Release Signing Configuration
Create `Android-Project/keystore.properties` (git-ignored) or supply environment variables (`SIGNING_STORE_FILE`, `SIGNING_STORE_PASSWORD`, `SIGNING_KEY_ALIAS`, `SIGNING_KEY_PASSWORD`). Never commit `.jks` files or passwords.

```properties
storeFile=/absolute/path/to/sumanmovies-release.jks
storePassword=YOUR_STORE_PASSWORD
keyAlias=YOUR_KEY_ALIAS
keyPassword=YOUR_KEY_PASSWORD
```

### 3. Cloudflare Workers Backend (`Backend-Project/`)
```bash
cd Backend-Project
npm install
npm run dev
npm run deploy
```

### 4. Official Website (`Website-Project/`)
```bash
cd Website-Project
npm install
npm run dev
npm run typecheck
npm run test
npm run build
```

---

## Security & Privacy

- **Zero Hardcoded Secrets:** API keys, proxy credentials, and signing keystores are never bundled into frontend code or committed to Git. Backend secrets live in Cloudflare Workers environment bindings.
- **Scoped Firestore Access:** User preferences, watch history, favorites, and linked devices are protected by [`firestore.rules`](firestore.rules).
- **Isolated Local Storage:** Offline media and databases live in app-specific storage and are shared externally only via verified Android `FileProvider` authorities.
- **No Ad SDKs:** Zero advertising trackers or third-party ad networks.
- **Explicit Content Gate:** Adult providers are disabled by default, hidden behind an explicit user toggle in Settings, and excluded from Home recommendations and Continue Watching.

---

## Releases & Changelog

- **Latest Mobile Release:** [`v1.3.4` (Build `18`)](https://github.com/SumanCH8514/SumanMovies-Android-App-Project/releases) — Signed R8 release APK (`SumanMovies-v1.3.4-Android.apk`)
- **Android TV Release:** [`v1.0.0` (Build `1`)](https://github.com/SumanCH8514/SumanMovies-Android-App-Project/releases) — Dedicated Android TV / Google TV build
- **Full History:** See [`CHANGELOG.md`](CHANGELOG.md) for detailed release notes across every version.

---

## Contributing

1. Fork the repository and create a feature branch (`git checkout -b feat/your-feature`).
2. Keep changes focused, avoid committing credentials or local build files, and follow existing package conventions.
3. Run unit tests / typechecks relevant to the subproject you touched.
4. Open a pull request describing the change, affected modules, and verification performed.

---

## Legal Disclaimer

This project is developed and maintained for **personal research and educational purposes**.

- Metadata, artwork, and cast details are provided by third-party APIs (such as TMDB and AniList) and belong to their respective owners.
- SumanMovies does not host, store, or distribute video files on its own servers. All streams are resolved dynamically from external providers.
- Users are responsible for complying with applicable laws in their jurisdiction.

---

<div align="center">

**Maintained by [SumanOnline Web Services](https://github.com/SumanCH8514)** · [Repository](https://github.com/SumanCH8514/SumanMovies-Android-App-Project) · [Releases](https://github.com/SumanCH8514/SumanMovies-Android-App-Project/releases) · [Changelog](CHANGELOG.md)

</div>
