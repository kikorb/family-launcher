# Family Launcher

A family dashboard that replaces the Google TV home screen on a Chromecast with Google TV (or any Android TV). It shows the clock, weather, a rolling 7-day calendar strip, favourite apps, and your family's shared Notion lists, all driven from the remote.

- **Home**: clock, weather, today + 6 days with events and birthdays, a dock with up to 5 favourite apps.
- **Up**: month calendar. Days with events or tasks due are marked; press OK on a day to add an event by voice or keyboard, edit existing ones, or see the tasks due that day.
- **Right**: family tasks and shopping list, synced with Notion. Add by voice (🎤 Dictar) or keyboard (⌨ Añadir), pick *Quién* / *Tipo* from your Notion options, set an optional due date (*Fecha límite*), and edit existing items (✎ Editar).
- **Down**: all apps. The ★ Favoritas button picks which 5 appear on the home dock.
- **Left**: films and TV shows to watch, synced with Notion. Add by voice or keyboard, pick the right match with poster, year and rating from TMDB, tag who recommended it (*Quién*), and tick it off once seen.
- **Apps drawer → ⚙ Ajustes**: light/dark mode, wallpapers (built-in and searchable gallery) and the TV's system settings.

Every list screen uses the same pattern: **✎ Editar** turns edit mode on (OK on an item opens its form), otherwise OK does the item's main action (tick, launch, add). Back leaves edit mode, then the screen.

Spanish UI. Voice input uses the TV's built-in Google speech recognition (es-ES).

There is also a **phone companion app** (`:phone`) for adding to the same lists from anywhere; see [Phone app](#phone-app) below.

## Notion setup

**First launch brings your own Notion.** Nothing is baked into the APK: on first launch the TV app walks you through connecting your own Notion integration. Paste your integration token, then map each list to a database (the app suggests matches by name, e.g. *Calendario*, *Tareas*, *Compra*, *Películas*, *Series*, and a list left without a match shows *Sin asignar*). If some lists still have no database, a parent-page row appears: pick one of the pages shared with your integration and press **Crear bases** and the app creates the missing databases inside that page, carrying the schema the app writes to. The token and the five database ids are stored per install in the app's preferences, so a friend who sideloades the APK sees their own data, not the author's. Ajustes keeps the manual token field and the five database-id fields for later tweaks.

| Database | Properties used |
| --- | --- |
| Tasks | `Qué` (title), `Quién` (select), `Status` (status: Not started / In progress / Done), `Fecha límite` (date, optional, created automatically) |
| Shopping | `Name` (title), `Type` (select), `Purchased` (checkbox) |
| Calendar | `Name` (title), `Date` (date), `Type` (select), `Repetir cada año` (checkbox, created automatically) |
| Films / TV shows (two databases) | `Name` (title), `Quién` (select), `Visto` (checkbox), `Año`, `Nota`, `TMDB ID` (numbers), `Póster`, `Enlace` (urls), `Sinopsis` (text) |

Film and show metadata comes from [TMDB](https://www.themoviedb.org/) (IMDb and FilmAffinity have no usable public API). Create a free key at themoviedb.org/settings/api.

The database ids are per install (preferences); `NotionDbIds.DEFAULT` in `core/src/main/java/com/familyboard/tv/data/NotionConfig.kt` is only a fallback constant. Select options are read from the databases at runtime and cached, so adding a person or a type in Notion makes it available on the TV.

## Build

Requires JDK 17 and the Android SDK.

```bash
export TMDB_API_KEY=your_tmdb_v3_api_key
./gradlew assembleRelease
```

The build fails with a clear message if `TMDB_API_KEY` is missing. It is compiled into the APK (`BuildConfig`), so do not publish built APKs. The Notion token is no longer a build-time input: both apps take it from their own preferences on first launch.

The release build is signed with the committed `keystore/debug.keystore`, so every build (your machine and CI) shares one signature and updates install over each other. Use the release build, not debug: a debuggable build runs several times slower on a Chromecast.

The shared data layer (Room, Notion sync, domain models, TMDB client) lives in the `:core` library module; `:app` keeps the TV UI and the Watchmode/Wallpaper/Weather clients. The phone app reuses the same `TmdbClient` from `:core` for poster search.

## Phone app

`:phone` is a Material 3 companion app (package `com.familyboard.phone`, label **Family Board**) for adding to the family's lists from anywhere. It shows the same four lists as the TV, Tareas, Compra, Calendario and Ver, in a bottom navigation bar, and the Calendario tab is a month grid where you pick a day and add or edit events; days with events or tasks due are marked, and a day's panel lists the tasks due that day after the events. It is offline-first on the shared `:core` Room database, so every change is written locally and pushed to Notion on the next sync. It is a capture device you use on the go, not the home screen.

**First launch brings your own Notion.** Nothing is baked into the APK: on first launch the app walks you through connecting your own Notion integration. Paste your integration token, then pick which database each list uses (the app suggests matches by name, e.g. *Calendario*, *TODO*, *Shopping list*, *Películas*, *Series*, and a list left without a match shows *Sin asignar*). If some lists still have no database, a page picker appears: pick one of the pages shared with your integration and the app creates the missing databases inside that page, carrying the schema the app writes to. Ajustes keeps the token field, the same five dropdowns, the same page picker and a **Volver a buscar** action that re-runs the lookup, so the missing ones can be created later too. The token and the five database ids are stored per install in the app's preferences, so a friend who sideloads the APK sees their own data, not the author's. The phone app needs no build-time secrets at all; without `TMDB_API_KEY` the Ver list simply has no poster search.

Build the debug APK and install it on a phone or emulator:

```bash
./gradlew :phone:assembleDebug
adb install -r phone/build/outputs/apk/debug/phone-debug.apk
```

The phone release build (`:phone:assembleRelease`) is R8-minified and resource-shrunk and signed with the same committed `keystore/debug.keystore`. In the Ver list, typing a title searches TMDB: pick a result to attach its poster, year and rating, or save manually for a placeholder poster.

## Continuous integration and releases

GitHub Actions lives in `.github/workflows/`:

- **CI** (`.github/workflows/ci.yml`) runs on every push to `main` and on pull requests: unit tests (`testDebugUnitTest`, across `:core`, `:app` and `:phone`) plus the release builds (`:app:assembleRelease` and `:phone:assembleRelease`). The signed APKs are uploaded as the `family-board-tv-release` and `family-board-phone-release` artifacts and the test reports as `test-results`.
- **Release** (`.github/workflows/release.yml`) runs when you push a `v*` tag. It runs the tests, builds both apps' signed APKs and AABs (`:app` and `:phone`, `assembleRelease` + `bundleRelease`), stages them renamed as `family-board-tv.{apk,aab}` and `family-board-phone.{apk,aab}`, and publishes the four assets to a GitHub Release with auto-generated notes.

To cut a release, bump `versionCode` and `versionName` in `app/build.gradle.kts` (and `phone/build.gradle.kts` if the phone app changed), commit on `main`, then tag and push:

```bash
git tag v1.3.0 && git push origin v1.3.0
```

The build needs two secrets, set once as repository secrets (they are compiled into the APK via `BuildConfig`): `TMDB_API_KEY` and `WATCHMODE_API_KEY`. Locally they come from the git-ignored `.env`. `PERSONAL_NOTION` is no longer read by any build; the repository secret can stay or go.

## Play Store

Two listings share the brand: `com.familyboard.tv` and `com.familyboard.phone`. The release build type stays signed with the committed `keystore/debug.keystore` so GitHub Release APKs keep updating existing installs; the Play Store builds use the `play` build type (`bundlePlay` / `assemblePlay`), signed with `keystore/upload.keystore` (the upload key: Play App Signing re-signs with its own key afterwards). Store copy, assets checklist and data-safety answers live in `play-store/listing.md`; the privacy policy is `docs/privacy.html`, published via GitHub Pages from the `docs/` folder.

## Baseline profile

The `:baselineprofile` module (androidx.baselineprofile plugin 1.3.4) generates `app/src/main/generated/baselineProfiles/baseline-prof.txt` and `startup-prof.txt`, which AGP compiles into `assets/dexopt/baseline.prof` in the release APK so ART precompiles the startup and first-render paths instead of JIT-ing them on the TV. The committed profile was generated headless on a Gradle Managed Device (Pixel 6, API 34). It captures cold start plus the first remote navigation (DPAD right ×8, then down), i.e. the home screen, the dock and the calendar strip.

Regenerate it after UI or startup changes (no device needed; the GMD image downloads on first run):

```bash
./gradlew :app:generateBaselineProfile
```

The phone app has its own `:phonebaselineprofile` module: same plugin and GMD setup, but the generator taps the bottom nav (Calendar, Watch, Tasks) after cold start and writes `phone/src/main/generated/baselineProfiles/`, which AGP compiles into the phone APK's `assets/dexopt/baseline.prof` the same way. Regenerate with `./gradlew :phone:generateBaselineProfile`.

To profile on a connected Chromecast instead, set `useConnectedDevices = true` and `managedDevices.clear()` in `baselineprofile/build.gradle.kts`.

## Install and make it the home screen

Enable *Developer options → Wireless debugging* on the TV, pair once (`adb pair ip:port`), then:

```bash
export TV_ADB_TARGET=<tv-ip>:<port>
scripts/tv-home.sh install   # installs the release APK and AOT-compiles it on the TV
scripts/tv-home.sh enable    # makes it the home app
scripts/tv-home.sh status
```

Android picks the highest-priority HOME activity before honouring the default-app setting, and Google's launcher outranks third-party apps. `enable` therefore disables `com.google.android.apps.tv.launcherx` for user 0. If the setup wizard's recovery screen then takes over Home, also run `adb shell pm disable-user --user 0 com.google.android.tungsten.setupwraith`.

**Recovery** if the TV ends up on a blank screen (needs wireless debugging on):

```bash
scripts/tv-home.sh recover
adb shell pm enable com.google.android.tungsten.setupwraith
```

Wireless debugging may turn itself off after a reboot. The launcher has an *Ajustes de TV* shortcut under ⚙ Ajustes in the apps drawer to get back to system settings.

## Wallpapers

Three wallpapers ship with the app so it looks right out of the box: the Fedora 37, 42 and 43 defaults (Fedora Project artwork, CC BY-SA 4.0).

Everyone at home can add more from the TV: **Apps drawer → ⚙ Ajustes → 🔎 Buscar** (or 🎤 Dictar, handy for kids). Type something like *pokemon* or *Érase una vez* and a gallery of thumbnails appears. OK on a picture downloads it, shrinks it to 1080p and puts it on the TV; you can pick several in a row, page through results with *Más ▶*, and remove your own with ✎ Editar. Up to 15 of your own are kept, oldest first out.

Images come from two sources, mixed together:

- [TMDB](https://www.themoviedb.org/) backdrops: official stills for films and shows (uses the same `TMDB_API_KEY`).
- [Wallhaven](https://wallhaven.cc/): fan art, games and anime. No key is needed for the safe-for-work search the app uses (`purity=100`, 16:9, at least 1920x1080).

This is meant for a private home TV: the app does not check image licences, so do not redistribute what it downloads.

## Ambient screensaver

The app draws its own screensaver instead of using the Google TV system daydream. After **5 minutes** with no key press (`ScreensaverIdle.IDLE_THRESHOLD_MS` in `data/Screensaver.kt`) it fades in over the home screen. The idle timer only fires when nothing is open: no edit form, onboarding, city picker, wallpaper search, dice, calendar choice, voice input, wallpaper edit mode, and no sync running.

The screensaver is a slideshow of **all wallpapers** (the built-in Fedora ones plus everything you downloaded), one per **30 seconds** (`SLIDESHOW_INTERVAL_MS` in `MainActivity.kt`), crossfading over 1.8 s. It starts on whatever wallpaper is currently set, then cycles. Decoding goes through Coil's memory cache and the downloaded files are already downscaled to 1920 px wide at download time, so at most two wallpaper bitmaps are resident at once.

A low-contrast strip at the bottom shows the clock and date, the weather for the selected city, and the next two upcoming events (same `nextUpcomingEvent` logic as the home banner). Any key press (DPAD, OK, back, home, menu) wakes the TV: the screensaver fades out in 0.8 s and you are back on the home screen where you left it.

### Replacing the built-in daydream

`scripts/tv-home.sh enable` also runs `suppress_daydream`, a best-effort attempt to stop the system daydream from running on top of us (`settings put` of `daydream_enabled` / `daydream_components` in the system, secure and global scopes). **Open question:** the exact component and setting need confirming against `adb shell dumpsys daydream` once a TV is connected; `tv-home.sh status` now prints that dump. Until then the suppression may be a no-op on some builds, and the system daydream can still appear.

## Notes

- The weather location is hardcoded in `WeatherClient.kt` (Open-Meteo, no key needed).
- Back on the home screen is intentionally swallowed so the launcher never drops to another app.

## License

The code is released under the [MIT License](LICENSE). The bundled Fedora wallpapers are Fedora Project artwork under CC BY-SA 4.0 and are not covered by the MIT license.
