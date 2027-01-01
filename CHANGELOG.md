# Changelog

All notable changes to the **SumanMovies** Android application project are documented in this file.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.1.0/),
and this project adheres to [Semantic Versioning](https://semver.org/spec/v2.0.0.html).

---

## [1.3.4] - 2027-01-01

### What's New
- **Manga & Comic Readers (BaeToon, MangaDex, ComicLand)**: Read manga and manhwa inside a shared vertical reader with genre/provider filters, `2:3` poster artwork, list/grid chapter switching, offline chapter downloads, and Library Favorites under the new **Manga** filter (`ComicLand` is gated behind Explicit Content and excluded from Watch Tracker).
- **GoodShort Short-Drama Provider**: Browse 9 home sections with See All grids, 29 categories, search, fresh signed HLS stream playback, full episode lists, and Continue Watching with per-item removal.
- **AI Video Generator**: Added Text-to-Video and Image-to-Video generation inside **MediaDownloader** with reference image upload, live queue progress, audio-enabled preview, and local MP4 saving.
- **Timed 18+ Explicit Content Gating**: Explicit Content access now uses a 30-minute auto-expiring session with a live countdown in **Settings**, a theme/AMOLED-aware age-verification modal, and direct navigation to **SumanMovies Providers** with `18+` pre-selected.

### UI & Experience Improvements
- **Player Episodes List/Grid Toggle**: Switch between List and compact Grid episode pickers inside the player, with backdrop/poster fallback when per-episode stills are unavailable.
- **Seamless Top Header Blur & Drawer Polish**: Eliminated the hard clip seam on the blur-and-glass top header, widened the Quality & Servers source column, and smoothly auto-scrolled vertical player controls so key actions stay reachable.
- **Library Manga Bookmarks & About Update Feedback**: Added `All` / `Anime` / `Manga` filters in Library Favorites and visible progress/update dialogs when tapping **Check for Updates** on the About screen.

### Streaming & Playback
- **Anime Server Visibility & Dramachi Filters**: Kept `SumanAnime`, `Xanime`, and `AnimeXin` selectable in the Main Player server list, restored the missing fullscreen toggle in SumanAnime, and fixed Dramachi category filtering.

### Performance & Stability
- **Manga Reader Stability**: Restored system brightness cleanly when exiting chapters (`BRIGHTNESS_OVERRIDE_NONE`) and stabilized vertical reader scrolling with cached page aspect ratios and dynamic `Referer`/`Origin` headers.

### Bug Fixes
- **GoodShort & BaeToon Fixes**: Fixed `GoodShort` episodes falling back to placeholder lists, stripped `Poster`/`Cover` noise from GoodShort titles, and fixed the `BaeToonViewModel` startup crash and `BaeToon` chapter numbering (`C. 353`).

---

## [1.3.3] - 2026-12-28

### What's New
- **GoojaM Provider**: Browse and stream movies and series with genre/year filters, skeleton loading, Continue Watching, series episode switching, A-Z index search, and on-device CDN stream resolution.
- **Opt-In 18+ Providers (MMSBunny, Xmela, Kantotero, HentaiMama)**: Added four explicit-content-gated providers (disabled by default behind **Settings → Explicit Content**), including MMSBunny preview banners, Xmela categories & paginated actors, Kantotero HLS resolution, and HentaiMama multi-quality `1080p`/`720p`/`480p` direct MP4 streams.
- **In-App Feedback & User Guide**: Added **Report an Issue** and **Request a Feature** modals plus an in-app **User Guide** viewer under **Profile → App & support**.
- **Startup Notification Check**: Checks system notification permission and channel status on launch so you never miss download, episode, or app update alerts.
- **AnimeXin Episode Tools**: Added 50-episode chunk tabs, newest-first sorting, release dates, `SUB`/`DUB` badges, and jump-to-episode search for long-running series.

### UI & Experience Improvements
- **Redesigned About Project Screen**: Added downloader highlights, quick tips, and a bordered Legal Disclaimer modal.
- **18+ Watch History & Tracker Privacy**: Automatically excluded all 18+ providers and Media Downloader items from Watch History, Continue Watching, and the Watch Tracker.
- **WhatsApp Status Export Choice**: Save WhatsApp video statuses as original MP4s or upscaled 100%-quality JPEG still frames.

### Streaming & Playback
- **Hardened MovieBox Streams & Subtitles**: Improved MovieBox host fallback, `1080p` H5 playback and subtitle fetching, 16-connection pooling, and tuned ExoPlayer startup and lookahead buffers, while prioritizing full-length servers over preview-only sources.
- **Xanime Subtitles & Live Stream Probing**: Added WebVTT subtitle support for Xanime episodes and real-time filename/size probing across all direct-file providers in Stream Links.

### Performance & Stability
- **Faster Two-Stage Content Details**: Split TMDB loading into a fast core/logo fetch and background cast/trailers/recommendations fetch with in-memory caching and a single auto-retry for transient offline errors.
- **Dynamic Backend Domains**: Migrated Dramachi and all new providers to live backend domain lookup via `ProviderDomainManager`.

### Bug Fixes
- **Premature "No Streams Found" Fix**: Fixed player server pre-fetch state tracking so active background searches no longer flash premature empty errors.

---

## [1.3.2] - 2026-12-26

### What's New
- **Xanime Provider & SumanAnime Server**: Added **Xanime** as a dedicated direct-play anime provider with search, sort, status, and genre/year bottom-sheet filters, plus a live Xanime server tab inside SumanAnime with real-time English Dub vs. Japanese Sub detection.
- **Redesigned AnimeXin & Multi-Quality Dailymotion HLS**: Added dedicated AnimeXin details and download views with Dailymotion multi-quality HLS master-playlist resolution (supporting both muxed MPEG-TS and separate-audio fMP4 streams in Media3 ExoPlayer), deduplicated resolution buckets, and host-priority sorting.
- **Automatic Download Recovery After Reinstall**: SumanMovies now scans its public and app-specific download folders (plus MediaStore on Android 10+) on startup to recover previously saved movies, episodes, and audio files after reinstalling or clearing app data.
- **System Audio Player Integration**: Added the `Audio Player by SumanMovies` handler so audio files opened from external file managers launch straight into the built-in Music Player without waiting for the splash screen.
- **WhatsApp Status JPEG/MP4 Export**: Save video statuses as 100%-quality upscaled JPEGs or original MP4 files.

### UI & Experience Improvements
- **Adaptive Theme & Contrast Across Palettes**: Resolved all seven accent palettes adaptively across Light, Dark, and AMOLED Black modes with luminance-aware foreground ink (`contrastInk`) and `LocalPlayerAccent` in always-dark player and gesture overlays, plus a quick AMOLED-disable toast when switching to Light mode.
- **Preserved Provider Filters & Edge-to-Edge Modals**: Preserved search/filter state on Streaming Providers across navigation, switched long source names in the Quality & Servers drawer to marquee text, aligned Settings' Download folder path display, and standardized edge-to-edge Stream Links and Download Links overlays.

### Streaming & Playback
- **Faster Episode Picker & Xanime Playback**: Switched player episode picker thumbnails to `w300` for faster loading, fixed Xanime catalog/poster and `.m3u8` extraction, and enabled automatic domain sync on empty cache for newly added providers.

### Performance & Stability
- **Duplicate-Safe Download Scanning**: Uses deterministic IDs and path/URI deduplication during startup storage scans while skipping update APKs and incomplete files.

---

## [1.3.1] - 2026-12-25

### What's New
- **Independent Movie, Series & Anime Tracker**: Track, rate, and organize movies, series, and anime in a dedicated offline-first Tracker with swipeable **Movies / Series / Anime** tabs, **My List**, **Discover**, **Airing Calendar**, **Statistics & Streaks**, and independent TMDB & AniList catalog search—isolated from Watch History and Downloads so clearing history never wipes your tracker progress.
- **Two-Way AniList & Cloud Sync**: Connect your AniList account with Android Keystore AES-256-GCM encrypted token storage, sync watch progress automatically during playback, and back up tracker entries to Cloud Firestore.
- **Playlists & Library File Manager Access**: Organize library items with custom Playlists and jump directly to any downloaded file's parent folder with **Open inside file manager**.
- **Rich Tracker Release Notifications**: Episode and release alerts now include full poster and `BigPictureStyle` backdrop artwork with category subtext.

### UI & Experience Improvements
- **Revamped Settings & Appearance**: Rebuilt Settings and Customization screens with grouped AMOLED/light-theme-aware cards, animated pill switches, live inline search in Settings, bottom-sheet radio pickers, and multi-language appearance labels.
- **Edge-to-Edge Full-Screen Overlays**: Standardized modal presentation and display-cutout handling across `StreamLinksModal`, downloads, customization, and player sheets so underlying content no longer peeks through on HyperOS and Android 13–15.
- **Top 10 Trending Portrait Posters**: Fixed cropped Top 10 Trending Movies cards by switching to full `2:3` portrait posters with proportionally scaled rank numerals.

### Streaming & Playback
- **Refined AllMoviesHub & Player Alignment**: Updated `AllMoviesHub` stream extraction and unified overlay/source display behavior across modern and classic players.

### Performance & Stability
- **Faster Image & Backdrop Loading**: Increased OkHttp dispatcher concurrency (`64` total / `24` per host), added a warm connection pool, configured a `250 MB` Coil disk cache and `25%` memory cache, and switched TMDB backdrops from `original` to `w780`.
- **Backend Endpoint Alignment**: Switched API routing to `api.sumanmovies.sumanonline.com`.

### Bug Fixes
- **SumanAnime Startup & Player Stability**: Fixed a startup `NullPointerException` in `ReAnimeDetailsViewModel` and resolved a Compose/D8 `VerifyError` in `EmbeddedAnimePlayer`.

---

## [1.3.0] - 2026-12-23

### What's New
- **Media Downloader Suite**: Added a dedicated Media Downloader hub with category filters and platform-specific downloaders for **YouTube**, **YouTube Shorts**, **Instagram**, **Facebook**, **X/Twitter**, and **LinkedIn**, featuring live link previews, Best quality defaults, custom audio/video mixing, real-time progress, and structured `MediaDownloader` storage folders.
- **Share Sheet Integration**: Share links directly from YouTube, Instagram, Facebook, X/Twitter, LinkedIn, or browsers into **Media Downloader SumanOnline** via the Android Share Sheet without cluttering your app launcher.
- **Spotify & YouTube Music Downloader**: Search songs with 30-second artwork previews and a neon mini-player, download Best-quality MP3s, and automatically embed studio album metadata, HD cover art (up to 1400px), and time-synced + romanized lyrics (`.lrc` sidecars and ID3 `SYLT`/`USLT` tags).
- **Offline Music Player & Synced Lyrics**: Audio downloads open in a dedicated Poweramp-style offline Music Player with artwork-tinted backgrounds, interactive waveform seeking, speed/sleep/repeat/shuffle controls, and a full-screen synced lyrics view with tap-to-seek.
- **WhatsApp Status Downloader**: Save photos and videos from WhatsApp and WhatsApp Business with an animated brand toggle, 3-column Recent/Saved grid, and full-screen in-window preview supporting Android 11+ SAF and legacy storage.

### UI & Experience Improvements
- **Audio-Aware Library & File Manager Integration**: Download cards now distinguish offline audio tracks with format badges, `"Open inside file manager"` shortcuts, a live device storage summary card with auto-delete toggle, a Delete Download confirmation modal, and real filenames in download notifications.
- **Redesigned Library, Favorites & Activity Screens**: Refreshed layouts with theme-aware `BrandFooterWatermark`, fixed Profile header status-bar overlap, and marquee subtitles on Media Downloader cards.
- **Provider Directory & Naming Polish**: Renamed **ReAnime** to **SumanAnime** and **KissJAV** to **KoreaJAV**, pinned Streaming Providers filters, and excluded 18+ providers from the All tab.

### Streaming & Playback
- **SumanAnime Player Parity**: Aligned the SumanAnime player with the main player, adding 4-mode resize feedback, curved seek arcs, neon initial loader, audio language flags, Seasons vs. Related tabs, list/grid toggle, external anime servers, and matching skeleton loaders.
- **YoTurkish & KoreaJAV Playback Improvements**: Improved YoTurkish search with Turkish-character ASCII normalization and best-match scoring, and fixed KoreaJAV `tubegifs`/`get_file` stream playback.

### Performance & Stability
- **Disk-Safe Social Downloads**: Added UTF-8 byte-safe filename truncation so long social captions never fail when saving to device storage.

### Bug Fixes
- **SumanAnime Fullscreen Auto-Advance**: Fixed fullscreen auto-advance to the next anime episode.
- **Audio Preview Mini-Player Cleanup**: Fixed the 30-second preview mini-player staying visible after playback completes.

---

## [1.2.9] - 2026-12-20

### What's New
- **YoTurkish Provider**: Browse and stream Turkish drama series with English subtitles, actor profiles, episode lists, and genre/year filters.
- **VegaMovies9 & AllMoviesHub**: Added two new movie and web series hubs with shared genre/year filtering, multi-audio support, and fast direct mirror resolution (Google Direct, PixelDrain, R2, and transfer.it).
- **Short MicroTV Stories**: Added vertical short-form drama stories with live search, 20-item incremental pagination, saved scroll position, and portrait-locked playback.
- **Real-Time IMDb Ratings & Redesigned Details**: Content details now show verified IMDb ratings alongside TMDB scores, a clean single-line metadata row (year, content rating, runtime/seasons), dedicated genre lines, TMDB Network logo cards, and collapsible Trailers & Teasers that open directly in the YouTube app.
- **In-App Changelog Viewer**: View release notes directly from the About screen.

### UI & Experience Improvements
- **Refined Seek & Resize Overlays**: Replaced the heavy white semicircle seek wash with a subtle curved edge arc and minimal floating seconds indicator, and replaced the boxed resize HUD with clean MX-style aspect-ratio icons and centered mode labels (`FIT TO SCREEN`, `STRETCH`, `CROP`, `100%`).
- **Redesigned Provider Continue Watching**: Landscape Continue Watching cards now display time-left pills, bottom-overlay progress indicators, and one-tap removal synced across local storage and cloud sync.
- **Cleaner Stream Links & Provider Discovery**: Stripped embedded release and domain watermarks from server source titles, placed quality/mirror badges above titles, added sticky genre headers with sorting, and ranked streaming providers by your usage.
- **Monochrome Notification Icon**: Updated media, cast, and download notifications to use a clean monochrome status bar icon.

### Streaming & Playback
- **Direct-Play on VegaMovies9 & Hardened HiStream**: VegaMovies9 now resolves GDFlix direct mirrors directly into the native player instead of browser-only link sheets, and HiStream 1080p stream extraction has been hardened.
- **Portrait MicroTV Playback**: Short vertical stories lock cleanly to portrait orientation with auto-scrolled bottom player controls.

### Performance & Stability
- **Safe Details Loading**: Added a full-screen skeleton loader on Details that reliably exits on network errors without leaving the screen stuck.
- **Platform-Safe Update Detection**: Strengthened `AppUpdateManager` to prioritize signed Android Mobile release APKs when checking GitHub Releases.

### Bug Fixes
- **Auto-Play Next Episode Reliability**: Fixed next-episode auto-play failing near the end of an episode by snapshotting playback position, advancing immediately to prefetched episodes, and clearing stale seek/error states on completion.
- **MovieBox Short Drama Episodes**: Fixed MovieBox short drama series (`subjectType 7`) always playing Episode 1 by preserving season and episode parameters during details loading and stream resolution.

---

## [1.2.8] - 2026-12-19

### Overview
Brings **in-player OpenSubtitles search & instant download**, **Dialogue Boost** for clearer speech at lower volumes, **rich deep-link sharing** with WhatsApp/Telegram/browser previews and verified Android App Links, **provider-scoped Continue Watching** rows, **shimmer skeleton loaders** across all provider catalogs and Live TV, **in-place HLS quality switching**, and a streamlined provider lineup backed strictly by live backend domain configuration.

### Added
- **In-Player OpenSubtitles Search & Instant Apply**: Search OpenSubtitles directly inside the player's Subtitles drawer, filter results by language, and download & apply `.srt`/`.vtt` tracks mid-playback without interrupting your stream.
- **Dialogue Boost Audio Enhancement**: Added a **Dialogue Boost** toggle in the Audio drawer powered by `LoudnessEnhancer` to enhance vocal clarity during quiet scenes.
- **Rich Deep-Link Sharing & Android App Links**: Share any movie, series, or episode as a rich `https://sumanmovies.sumanonline.com/share` link with OpenGraph artwork previews on social/chat apps, verified App Links opening directly in SumanMovies, and an interactive web fallback page.
- **Provider-Scoped Continue Watching (`ProviderContinueWatchingSection`)**: Each streaming provider hub now surfaces your in-progress titles from that provider right at the top for instant one-tap resume.
- **Shimmer Skeleton Loaders (`ProviderSkeletonLoaders`)**: Replaced plain loading spinners with layout-matched shimmer skeletons across provider grids, home sections, pagination rows, and Live TV channel lists.
- **Live Audio & Subtitle Badges**: Bottom player bar now displays the active audio language code (e.g., `HIN`, `ENG`) and active subtitle language badge at a glance.

### Changed
- **Instant In-Place HLS Quality Switching**: Switching qualities on the same HLS manifest now updates tracks in-place without restarting playback or showing a full-screen reload.
- **MovieBox Language Filtering & H5 Caption/Download Fallback**: Added language filtering on MovieBox along with H5 token-backed download/caption fallback and HLS master variant expansion.
- **HiStream & Play4U Direct Link Priority**: Improved R2, Google Direct, and PixelDrain extraction and preferred quality selection across HiStream and Play4U.
- **Cinematic Splash Polish**: Refined splash reveal timing with smooth fade/scale transitions and tap-to-skip support.
- **Streamlined Provider Lineup & Backend-Only Domains**: Retired legacy providers (**MoviesLeech**, **MoviesMod**, **UHDMovies**) and removed hardcoded fallback domains from `Backend-Project` so provider routing relies exclusively on live backend environment configuration.

### Fixed
- **Subtitle & Audio Track Sync**: Kept selected OpenSubtitles tracks and active audio language badges synchronized across track switches and fullscreen transitions.
- **Share & Catalog Layout Responsiveness**: Improved catalog grid spacing, search triggers, and share link metadata handling across mobile screens.

---

## [1.2.7] - 2026-12-19

### Overview
Delivers **aspect-ratio-aware fullscreen orientation**, **buffered-progress seek bars** across all players, **FlixCloud mid-play resilience** (`ResolvingDataSource` transparent URL refresh, `HTTP 429` cooldown & TTL caching, same-server `HLS ↔ Direct` recovery, and automatic WebView fallback with auto-fading controls & landscape rotation), **Anikoto Dub → Sub → ReAnime recovery**, **slidable portrait player controls**, a **minimal seek buffering spinner**, the **ReAnime Donghua filter with full state persistence**, **real-data-only Skip Intro/Credits**, and opt-in **Japan JAV** & **KissJAV** providers.

### Added
- **Buffered Progress Seek Bars (`BufferedSeekBar`)**: Distinct played, buffered, and unbuffered tracks across Modern, Classic, ReAnime, and main player seek bars, safely handling unknown duration, dragging, seeking, and hiding remote buffer state while casting.
- **Aspect-Ratio-Aware Fullscreen Orientation (`VideoOrientationHelper`)**: Uses Media3 video-size callbacks (accounting for rotation metadata and pixel aspect ratio) to automatically select portrait fullscreen for vertical videos and landscape for horizontal videos, preserving position, tracks, subtitles, and manual overrides.
- **FlixCloud Mid-Play URL Refresh (`ReAnimeFlixResolvingDataSourceFactory`)**: Transparently refreshes expiring signed FlixCloud direct URLs on uncached network requests inside the ReAnime player without reloading ExoPlayer or breaking disk caching.
- **ReAnime Donghua Filter**: Added the **Donghua** filter tab backed by the verified `country=CN` catalog query.
- **WebView Fullscreen & Auto-Fade Controls**: Added `WebChromeClient` (`onShowCustomView`/`onHideCustomView`), third-party cookie support, iframe permissions, `onRelease` cleanup, landscape auto-rotation on fullscreen, and a 4.5-second auto-hiding top-right control bar that reappears on touch.
- **Opt-In Japan JAV & KissJAV Providers**: Added explicit-content-gated providers (hidden by default behind **Settings → Explicit Content**) featuring modern 2-column grid filter sheets and artwork details.

### Changed
- **Slidable Portrait Player Controls**: Converted the bottom controls row in `PlayerScreenModern` to a horizontally scrollable bar on compact/portrait screens, anchored cleanly at the bottom with `maxLines = 1, softWrap = false` to prevent label wrapping and seek-bar displacement.
- **Minimal Seek Buffering Spinner**: Updated `ModernPlayerLoader` to show the full backdrop/logo card only during initial loading, server resolution, or recovery—displaying only a subtle centered spinner over the video during forward/rewind seeks and mid-play rebuffering.
- **Real-Data-Only Skip Intro / Credits**: Removed hardcoded estimated demo windows (`0:00–1:25` intro, last `90s`/`120s` credits) from both players so skip buttons appear strictly when real `TheIntroDB` API timestamps are returned.
- **Streaming Providers Order**: Promoted **ReAnime** to the `#2` position right after **Play4U**.

### Fixed
- **FlixCloud HTTP 429 Rate-Limit Protection**: Added TTL caches for metadata (`90s`) and direct URLs (`60s`), `HTTP 429` `Retry-After` cooldown tracking, sequential download-option resolution, fixed `Retry-After` header read-before-close in `AppDownloadManager`, exponential retry backoff, and prevented redundant URL refreshes on persistent `429` errors.
- **Smart ReAnime Server Recovery**: Fixed FlixCloud failing straight to another server by trying `HLS ↔ Direct` first, refreshing direct URLs once, and automatically falling back to FlixCloud WebView mode. Added **Anikoto Dub → Anikoto Sub → ReAnime (FlixCloud)** fallback across both ExoPlayer and WebView modes (detecting HTTP `404`/`5xx` and `"Oops! Something went wrong"`).
- **ReAnime State & Scroll Persistence**: Scoped `ReAnimeViewModel` to the `NavBackStackEntry` and guarded `gridState.scrollToItem(0)` with `rememberSaveable` filter tracking so selected filters, loaded pages, and scroll position persist when pressing Back from anime details.

---

## [1.2.6] - 2026-12-16

### Overview
Delivers **UHDMovies** and **VegaMovies** providers with top-priority R2 playback, **Dynamic Provider Domain Sync** via Cloudflare Workers, **Chromecast Pro Controls** (live artwork notification, TV audio track switching, aspect ratio, volume & double-tap seek sync, and consistent R2/1080p auto-next), **AniList-powered Anime Discovery**, **Play4U scrub thumbnail previews**, **Direct Player / Direct Download** provider dropdowns in Settings, and true **AMOLED Black** across the entire app.

### Added
- **UHDMovies & VegaMovies Providers**: Added dedicated catalog screens, genre/quality filters, season & episode parsing, and optimized R2 / Google Direct / PixelDrain stream resolution.
- **Dynamic Provider Domain Sync (`ProviderDomainManager`)**: Syncs live provider URLs from the backend API with 6-hour local caching so domain changes take effect without rebuilding the app.
- **Live Chromecast Artwork Notification & Player Restore**: Persistent Cast notification displaying movie/series artwork, live playback timer, Pause/Play & Stop Cast actions, and tap-to-open player controls.
- **Chromecast TV Controls Sync**: Synced mobile aspect ratio changes, volume up/down gestures, double-tap forward/backward seeks, and real-time audio track switching directly with the TV.
- **AniList Anime Discovery & Play4U Scrub Previews**: Added Top 10 Trending, Studio Spotlight, Seasonal Anime, Latest Released Anime, infinite scroll catalog pagination, and Play4U seekbar preview thumbnails.
- **Direct Player & Direct Download Dropdowns + Play4U Filters**: Moved Direct Player to Settings with provider dropdown selection, added Direct Download provider selection, and added Platform/Language/Genre filters to Play4U.

### Changed
- **R2 Top Priority**: Prioritized R2 Cloud sources on VegaMovies and HiStream across initial playback, episode auto-advance, and Cast fallback.
- **AMOLED Pure Black Mode**: Enforced true `#000000` OLED background across all screens, modals, cards, and bottom sheets when AMOLED Black is enabled.
- **Cinematic Splash & Provider Pre-Selection**: Added animated Suman Online Web Services splash transition and automatic provider pre-selection when opening Details from a provider page.

### Fixed
- **Chromecast Series Auto-Next, Unlock & Video Switching**: Preserved quality (`1080p`) and mirror (`R2`) on auto-next, fixed Episode 2 starting at Episode 1's timestamp while screen-locked, synced TV episode/position on phone unlock, and stopped previous TV playback cleanly when switching to a new video.
- **UHDMovies, Play4U & ReAnime Availability**: Fixed `en.thenaukriadda.in` 3-argument `sc()` / multi-hop unwrapping on UHDMovies, repaired Play4U server resolution, and restored ReAnime server visibility for anime titles.
- **Cast Disconnect Resume & Picker Alignment**: Resumed local playback from the exact TV timestamp on disconnect and centered the Cast device picker dialog on open.

---

## [1.2.5] - 2026-12-10

### Overview
Delivers **Chromecast** streaming across both the main player and ReAnime player with screen-off foreground service survival, an **in-app APK update downloader & installer** inside the Download Manager, **TMDB artwork & episode enrichment for HiStream**, **direct R2 playback on XPrimeHub**, and **Linked Devices deduplication**.

### Added
- **Chromecast Support (Main & ReAnime Players)**: Added a Cast button before the Episodes icon, a centered landscape-safe device picker with TV volume control, `CastForegroundService` (WakeLock + WifiLock) for uninterrupted screen-off casting, and automatic Cast-compatible stream fallback.
- **In-App Update Download Manager & Installer**: Clicking **Download now** on a new GitHub release downloads the APK directly inside `AppDownloadManager` with live progress, pause/resume, notifications, and one-tap **Install** from both the dialog and **Library → Downloads**.

### Changed
- **Segmented Control Default**: Set **Segmented control** as the default Home Category Tabs layout for fresh installs.
- **HiStream Artwork & R2 Priority**: Enriched HiStream Details with fast TMDB backdrops, episode thumbnails, trailers, and cast (with instant cached poster fallback) and prioritized R2 servers.
- **XPrimeHub Direct Play & Clean Source Badges**: Updated XPrimeHub Details **Play Now** to launch directly with R2 priority, and hid the domain badge on MovieBox sources in **Quality & Servers**.

### Fixed
- **ReAnime Auto-Next Episode**: Increased ReAnime resolution timeout to 30s, added `forceRefresh` retry + automatic fallback in `playEpisode()`, and allowed empty servers to reload in the drawer.
- **XPrimeHub & HiStream State Preservation**: Scoped `XPrimeHubViewModel` and `HiStreamViewModel` to `NavBackStackEntry` so filters, loaded pages, and scroll position persist when returning from Details.
- **Linked Devices Deduplication**: Removed duplicate `tv_<sessionId>` writes on TV login approval and automatically deduplicated/cleaned stale device records in Firestore.
- **Cloud Sync Permissions**: Updated `firestore.rules` to allow `showPlayerBackdrop`, `explicitContentEnabled`, `providerName`, and `providerDataType`.

---

## [1.2.4] - 2026-12-08

### Overview
Introduces a shimmering **Home Screen Skeleton Loader**, redesigned gradient **Play Now** action buttons tailored to Hero and Details views, a new **XPrimeHub** streaming provider with an **Explicit Content** toggle in Settings, slideable **Screenshots** with fullscreen zoom preview on Details, and **R2 server priority** for faster direct playback.

### Added
- **Home Screen Shimmer Skeleton**: Displays a layout-matched skeleton loader for the top bar, hero banner, category tabs, and poster shelves while Home content loads.
- **Position-Styled Play Now Buttons**: Upgraded **Play Now** with a Cinema Crimson-Coral gradient on the Home hero banner and a Royal Sapphire-Indigo gradient on the Details screen with tactile press feedback.
- **XPrimeHub Provider & Explicit Content Toggle**: Added XPrimeHub catalog browsing, dynamic filters, pagination, and an **Explicit Content** visibility toggle in Settings.
- **Slideable Screenshots & Fullscreen Viewer**: Displays preview screenshots with horizontal swiping and tap-to-zoom fullscreen viewing on supported Details pages.

### Changed
- **R2 Server Priority**: Prioritizes Cloudflare R2 direct servers first when resolving and playing streams on XPrimeHub.
- **Clean Provider Titles & Privacy**: Strips release tags (`720p`, `HDRip`, file sizes, site names, `Short Film`) from XPrimeHub titles and excludes explicit-provider history from Home Continue Watching.

---

## [1.2.3] - 2026-12-08

### Overview
Brings **Anikoto (MegaPlay)** streaming with automatic **English Dub → Sub → FlixCloud** fallback to the ReAnime player, replaces Home hero titles with official movie & series logos, remembers your active provider in **Continue Watching**, and upgrades the player loading card with a **Backdrop Image** toggle, title logo, and clockwise 4-edge neon perimeter chase animation.

### Added
- **Anikoto Playback Server on ReAnime**: Stream directly from Anikoto with English Dub prioritized by default and automatic fallback to Japanese Sub and FlixCloud.
- **Home Hero Title Logos**: Displays official movie and series logos on the Home hero carousel with automatic text fallback.
- **Backdrop Image Player Setting**: Toggle **Backdrop Image** in Player Settings to display the title's backdrop poster while loading instead of a black screen.
- **Neon Edge Buffer Card & Title Logo**: Replaced the round spinner in the buffering card with the movie/series logo and a clockwise 4-edge neon perimeter chase loader.
- **Continue Watching Provider Memory**: Clicking any item in Continue Watching resumes from the exact streaming server and audio preference you were previously watching.
- **Top-Right Episode Selector**: Added an Episodes shortcut icon before the External Player button in the top-right bar for series, anime, and dramas.

### Changed
- **Grouped ReAnime Server Modal**: Shows the **Currently Playing** server at the top alongside grouped **HD-1**, **HD-2**, and **Anikoto** (`Dub` / `Sub`) sections.
- **Clean Anime Subtitles**: Styled ReAnime subtitles with crisp white bold text and a black outline without dark background boxes.

### Fixed
- Fixed **FlixCloud** returning a `404` page by properly framing embed requests.
- Fixed **ReAnime** episode lists showing a single fallback banner instead of per-episode thumbnails.

---

## [1.2.2 + TV 1.0.0] - 2026-12-05

### Overview
Introduces the dedicated **SumanMovies Android TV & Google TV** app (`v1.0.0`), adds **Linked Devices** management on Android mobile, upgrades the TV player with a Prime Video–style interface and side settings panel, and eliminates Play4U and ReAnime buffering on TV.

### Added
- **Dedicated Android TV & Google TV App**: Built for large screens and D-pad remotes with a Prime Video–style hero showcase, dynamic title logos, and `a SumanOnline Project.` sidebar branding.
- **Redesigned TV Player & Controls**: Clean Prime Video–inspired controls featuring an episode strip, skip intro/recap/outro, active server indicator next to Mute, Screen **Fit / Zoom / Stretch** toggle, and a sleek right-side panel for Audio, Subtitles, Quality, Server, and Speed.
- **Linked Devices & Remote Sign-Out (Mobile)**: View your current active session and all linked Android TVs from Profile → **View Linked Devices**, and remove access from any device at any time.
- **QR Deep-Link & Voice Search Improvements**: Added `sumanmovies://tv-login` deep-link support on mobile and Google Assistant remote microphone routing with listening animations on TV.
- **KMDL Filters & Artwork**: Added **Movies**, **Series**, and **Ongoing** filters plus automatic poster artwork enrichment.
- **Exit Confirmation on TV**: Prompts **Yes / No** before closing the app when pressing Back from the TV home screen.

### Changed
- **Smart Server Availability on TV**: Automatically checks all available servers in the background on the Details page and displays **Online**, **Checking**, **Unavailable**, or **Offline** status with quick server switching.
- **Smooth TV Streaming**: Hardware-first decoding and TV-tuned buffering for Play4U (`HLS`) and ReAnime (`MKV`/`MP4`) playback.

### Fixed
- Fixed top headers and hero banners staying half-scrolled when pressing Up on the TV remote.
- Fixed KMDL details pages displaying raw IDs instead of full titles, artwork, and descriptions.
- Fixed Play4U and ReAnime periodic buffering on Android TV.
- Fixed hidden player controls jumping straight into drawers on Up/Down remote presses—any D-pad key now reveals controls first.

---

## [1.2.2] - 2026-12-04

### Overview
SumanMovies `v1.2.2` (Build `5`) introduces dedicated live catalogs with genre/category filtering for **HDHub4u**, **4KHDHub**, and **Dramachi**, adds **MX Player / VLC-style vertical swipe brightness & volume gesture controls**, debuts a **YouTube-style ambient home navbar**, and fixes ReAnime inline player tap-to-show-controls and gesture indicator auto-fade.

### Added
- **Live Provider Catalogs (HDHub4u, 4KHDHub, Dramachi)**:
  - Added dedicated browsable screens (`HDHub4uScreen`, `FourKHdHubScreen`, `DramachiScreen`) backed by reusable `ProviderCatalogScreenContent` and `BaseProviderCatalogViewModel`.
  - Integrated live Pingora category facets for HDHub4u, `/category/<slug>/` filtering for 4KHDHub, Dramachi JSON API content/genre filters, search, and infinite-scroll pagination.
- **Vertical Swipe Brightness & Volume Gesture Controls**:
  - Added left-50% window-level screen brightness control (with safe minimum & original brightness restoration) and right-50% native `AudioManager` `STREAM_MUSIC` volume control with live percentage/icon feedback overlays.
- **YouTube-Style Ambient Home Navbar**:
  - Updated the Android home top navbar to dynamically adapt its rounded container color to the active hero backdrop with guaranteed brand/icon contrast.

### Changed
- **Streaming & Playback Reliability**: Improved stream health validation, HDHub4u & Nxsha stream resolution, playback fallback handling, and `TopMinimalBar` vertical alignment.

### Fixed
- **ReAnime Inline Player Tap Controls**: Decoupled single-tap/double-tap gestures from fullscreen-only vertical swipe gestures in `PlayerGestureController.kt` and `ReAnimeDetailsScreen.kt` so tapping the inline portrait player reliably toggles controls.
- **Gesture Indicator Auto-Fade**: Fixed left-side brightness and right-side volume overlays remaining visible instead of automatically fading out after a brief delay.

---

## [1.2.1] - 2026-12-03

### Overview
SumanMovies `v1.2.1` (Build `4`) delivers a major ReAnime UI & player upgrade matching the Main Player experience, expands ReAnime discovery with Dub filtering, anime-specific Genre filtering, and full paginated catalog loading, and resolves a critical startup crash on anime details screens.

### Added
- **ReAnime Dub & Anime Genre Filters**: Added dedicated `Dub` chip filtering and an anime-specific `Genre` selector modal in `ReAnimeScreen.kt`, alongside full catalog pagination beyond the initial 32 items.
- **Unified ReAnime Player Overlays & Drawers (`ReAnimePlayerOverlays.kt`)**:
  - Redesigned inline and fullscreen ReAnime player controls to match the Main Player (`PlayerScreenModern.kt`).
  - Added slide-out fullscreen drawers and portrait modal sheets for **Episodes**, **Audio Tracks**, **Subtitles**, **Video Quality**, **Playback Speed**, and **Offline Downloads**.
- **Track Disambiguation**: Added intelligent qualifier extraction (`extractTrackQualifier`) to distinguish multiple audio and subtitle streams sharing the same language (e.g., `Signs & Songs`, `Dubtitle AI`, `Option 1/2/3`).

### Fixed
- **Critical Anime Details Crash (`VerifyError`)**: Extracted player controls, drawers, and modal sheets from `EmbeddedAnimePlayer` into `ReAnimePlayerOverlays.kt`, reducing `EmbeddedAnimePlayer` bytecode size well below ART's verifier register/instruction limits.
- **Android ICU4C Regex Safety**: Replaced `Regex("[()\\[\\]{}]")` in `extractTrackQualifier` with pure character/token filtering to prevent `PatternSyntaxException` on Android, and hoisted nested track data classes out of `@Composable` scope.
- **Subtitle View Layout Guard**: Guarded `PlayerView.subtitleView` bottom padding updates via `tag` tracking to prevent unnecessary layout invalidations during recomposition.

---

## [1.2.0] - 2026-12-02

### Overview
SumanMovies `v1.2.0` upgrades both the Main Player and ReAnime Inline Player with smart intro/recap/outro skipping, automatic next-episode playback, and significantly faster, more resilient anime stream resolution and playback recovery.

### Added
- **Auto-Skip Intro, Recap & Outro**: Integrated **TheIntroDB** segment detection with configurable auto-skip toggles across both the Main Player and ReAnime Inline Player.
- **Auto-Play Next Episode**: Added automatic episode and sequel season transitions across both players when playback completes or credits skip triggers.
- **ReAnime Custom Brand Logo**: Updated `AboutProjectScreen.kt` with the official launcher brand icon.

### Changed
- **ReAnime Inline Player Performance Overhaul**:
  - Decoupled skip-segment resolution from video startup and extracted `tmdbId` directly from ReAnime metadata.
  - Added concurrent initial anime details + episode playback resolution when `anilistId` and `slug` are available.
  - Added staggered cancellable mirror racing (`reanime.wtf`, `reindex.to`, `reanime.cz`), parallel backup server probing, and `Range: bytes=0-0` redirect probes.
  - Upgraded ReAnime's `ExoPlayer` instance to use `PlaybackNetworkConfig` (pooled OkHttp + stream-specific headers), `PlayerCacheManager` disk caching, `DefaultRenderersFactory` with Jellyfin FFmpeg fallback, `DefaultTrackSelector`, and fast-start `DefaultLoadControl`.
- **ReAnime Episode Navigation**: Improved Next/Previous episode and prequel/sequel season switching in the inline player header and controls.

### Fixed
- Fixed silent `00:00 / 00:00` freeze in `ReAnimeDetailsScreen.kt` by implementing `onPlayerError` with automatic untried-server fallback, WebEmbed fallback, buffering status text, and visible Retry controls.
- Fixed auto-skip intro/recap/outro detection edge cases on the Main Player and ReAnime Player.

---

## [1.1.0] - 2026-11-24

### Overview
SumanMovies `v1.1.0` is a major feature and reliability release introducing live IPTV streaming, dedicated anime providers (AnimeXin, ReAnime), a modern in-player stream and quality selection drawer, a high-performance segmented HLS stream downloader with MP4 remuxing, complete MovieBox stream and dub resolution fixes, Room database v5 migration, and an in-app About Project screen.

### Added
- **Live TV & IPTV Channel Streaming**:
  - Full Live TV screen and catalog with categorized channel grids (Entertainment, Movies, Sports, News, Music).
  - Curated IPTV playlist parser with resilient M3U8 playback.
  - Direct playback via Media3 ExoPlayer with adaptive HLS live window recovery (`ERROR_CODE_BEHIND_LIVE_WINDOW`).
- **Dedicated Anime Providers**:
  - **AnimeXin**: Full catalog browsing, episodic resolution, and multi-source streaming.
  - **ReAnime**: Server aggregation with episode scraping and multi-quality HLS streams.
- **In-Player Stream & Quality Drawer (`PlayerScreenModern.kt`)**:
  - Slide-out bottom/side drawer for instant streaming server switching without exiting the player.
  - Quality selection (1080p FHD, 720p HD, 480p SD, Auto) with active bitrate indicators.
  - In-drawer direct stream downloading trigger.
  - Active audio track and subtitle language switcher.
- **Segmented HLS Downloader with MP4 Remuxing**:
  - Multi-threaded HLS TS segment downloader (`HlsSegmentDownloader.kt`).
  - Native MP4 container remuxer (`MediaRemuxer.kt`) outputting standard seekable MP4 files for downloaded HLS streams.
  - Foreground download service with notification actions (Pause, Resume, Cancel).
- **Dedicated About Project Screen (`AboutProjectScreen.kt`)**:
  - Comprehensive in-app about page with branding, version information (`v1.1.0`, Build 2), release channel, and package metadata.
  - Architectural highlights, open-source licenses, interactive changelog dialog, and legal disclaimer.
  - Direct links to the GitHub repository and the official web portal.
- **Automated APK Copy Tasks**:
  - Added Gradle tasks `:app:copyReleaseApk`, `:app:copyDebugApk`, and `:app:copyAllApks` targeting root `apk/` directory.

### Changed
- **Version Management**:
  - Promoted application to `versionName = "1.1.0"`, `versionCode = 2`.
  - Replaced hardcoded version strings across `SettingsScreen.kt`, `ProfileScreen.kt`, `SettingsViewModel.kt`, `ProfileViewModel.kt`, and `AppUpdateManager.kt` with dynamic `BuildConfig.VERSION_NAME` and `BuildConfig.VERSION_CODE`.
- **MovieBox Provider Reliability & Full Stream Parsing**:
  - Resolved 15-minute preview stream limitation by filtering preview tracks and prioritizing full-length DASH/HLS manifests.
  - Improved multilingual dub and subtitle track matching across visitor login, token rotation, and subject detail API calls.
  - Extended API resolution timeout to 30 seconds for MovieBox to accommodate multi-step token and manifest resolution.
  - Resilient host pool pruning and request signing algorithm updates.
- **Room Database Schema Migration (v5)**:
  - Added `backdropUrl` and `stillUrl` column persistence to `WatchHistoryEntity`.
  - Safe automatic migration ensuring zero watch history data loss.
- **Player Recovery Engine**:
  - Implemented jittered exponential backoff for network reconnections.
  - Added URI-independent cache key generation (`PlayerCacheManager.generateCacheKey`) for reliable video segment caching across ephemeral query tokens.

### Fixed
- Fixed MovieBox series episode and season number parsing from raw title strings.
- Fixed `NumberFormatException` crash during media rating and score parsing.
- Fixed 4K stream source selection on non-HEVC capable hardware devices, automatically falling back to 1080p FHD.
- Fixed subtitle styling and text alignment contrast across light and dark system themes.
- Fixed JVM unit test execution for `PlaybackEngineUnitTest.kt` and `PlayerCacheManager.kt`.

---

## [1.0.0] - 2026-11-19

### Overview
Initial stable release of SumanMovies Android application.

### Features
- **Multi-Provider Media Streaming Engine**:
  - Integration with Play4U, MovieBox, HDHub4U, 4KHub4U, KMDL, and MoviesLeech.
  - Server availability health checks with dynamic fallback.
- **Media3 ExoPlayer Video Engine**:
  - Hardware-accelerated HLS and DASH stream playback.
  - Gesture controls for volume, brightness, and seeking.
  - Dynamic aspect ratio adjustment (Fit, Zoom, Stretch, 16:9, 21:9).
- **Download Manager**:
  - Foreground download service with persistent notification progress.
  - Offline media playback via Android `FileProvider`.
- **Local Persistence & Room Database**:
  - Watch history tracking with playback resumption timestamps.
  - Favorites and bookmarks storage.
- **Design & Theming**:
  - Modern Jetpack Compose UI adhering to Emil Kowalski design engineering principles.
  - 7 selectable accent color palettes and dark/light/system appearance modes.
  - Official web companion integration with `https://v1.cinema.sumanonline.com/`.
