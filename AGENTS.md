# AGENTS.md

Repo-level notes for agents working on Family Launcher. See `README.md` for the product and usage.

## Build and test

- The SDK lives at `~/Library/Android/sdk` (emulator 36.6.11). `sdkmanager`, `avdmanager` and Gradle need `JAVA_HOME` set to Android Studio's JBR 21: `/Applications/Android Studio.app/Contents/jbr/Contents/Home`. The system JDK 27 breaks AGP 8.7 and `openjdk@17` is no longer installed.
- Secrets live in the repo-root `.env` (git-ignored, never committed): `TMDB_API_KEY=<key>` (and `WATCHMODE_API_KEY`). `app/build.gradle.kts` reads it as a fallback, so env vars win and `.env` is the default. `PERSONAL_NOTION` is no longer a build input: both apps take the Notion token from their own preferences (the TV since 1.6.0).
- The app's Notion token is the **family** integration `ntn_1232260435…` (it sees the five family databases: TODO, Shopping list, Calendario, Películas, Series). The `ntn_4606…` tokens in the history belong to the ProFinda work integration and 404 on the family DBs, which is why earlier builds showed "sin conexión". The TMDB key is `5ad61f00…` (32-char hex).
- Build without exporting anything: `./gradlew :app:assembleRelease`. To override for one build, export the vars first: `export JAVA_HOME="/Applications/Android Studio.app/Contents/jbr/Contents/Home"` then build. The release APK lands at `app/build/outputs/apk/release/app-release.apk`.
- Signing: both apps sign their release with the committed `keystore/debug.keystore` (alias `androiddebugkey`, store and key password `android`). It is committed on purpose so local and CI builds share one signature and APK updates install over each other; regenerating it per machine or per runner is what made earlier releases fail to update ("App not installed"). The Play Store builds use the `play` build type, signed with the committed `keystore/upload.keystore` (alias `upload`, password `familyboard`); that key is only the upload key (Play App Signing re-signs), so the GitHub Release APKs keep the debug cert.
- Unit tests: `./gradlew testDebugUnitTest` (runs the `:core`, `:app` and `:phone` suites).
- Compile/target SDK 36 (Play requires 36 since Aug 2026). AGP 8.7.2 resolves it; Robolectric was bumped to 4.18.1 because 4.13 has no SDK 36 jars. targetSdk 35+ enforces edge-to-edge and 36 turns on predictive back by default: the TV intercepts BACK in `dispatchKeyEvent` and the phone uses Compose `BackHandler`, both re-verified on the emulators. The `:baselineprofile` module stays on the API 34 managed device (profile generation is on-demand, not in CI); `:phonebaselineprofile` mirrors it for the phone app (`./gradlew :phone:generateBaselineProfile`).
- CI (`.github/workflows/ci.yml`) runs tests + `:app:assembleRelease` + `:phone:assembleRelease` on push to `main` and PRs; `release.yml` builds both apps and publishes four assets (`family-board-tv.{apk,aab}`, `family-board-phone.{apk,aab}`) to a GitHub Release on `v*` tags. Both need the repo secrets `TMDB_API_KEY`, `WATCHMODE_API_KEY` (already set; the TV app reads both, the phone app reads none). `PERSONAL_NOTION` is no longer read by any build; the secret may stay in the repo settings. See README "Continuous integration and releases".
- Real tokens also live in 1Password, but `op`/`op-agent` can time out on Touch ID (`op whoami` said "account is not signed in" in Dec 2026); `.env` removes that dependency.

## Data layer

- `:core` (android-library, namespace `com.familyboard.tv.core`) is the shared data layer: Room (FamilyDatabase, entities, DAOs), FamilyRepository + SyncMerge, the Notion sync adapter (NotionApi, NotionClient, NotionConfig), the TMDB client (TmdbClient, shared by both apps) and the domain models with their pure helpers. Both the TV app (`:app`) and the phone app (`:phone`) depend on it; the TV-only clients (Watchmode, Wallpaper, Weather) stay in `:app`. The kind helpers shared by both onboarding flows (`DatabaseKind.idIn`/`withId`, `createDatabasesUnder`) live in `NotionKinds.kt`; `labelRes()` stays phone-side.
- `:app` (TV, namespace `com.familyboard.tv`) has its own per-install Notion onboarding since 1.6.0, mirroring the phone's: `ui/onboarding/NotionOnboardingController` (plain class, injected `NotionApi`/`SharedPreferences`/`CoroutineScope`, testable without Android) + `NotionOnboardingOverlay` (D-pad only). `notionToken()` reads prefs only (the `PERSONAL_NOTION_TOKEN` BuildConfig field and its preBuild guard are gone) and `notion.dbIds = NotionDbIds.fromPrefs(prefs, fallback = null)`; the gate is token non-blank && (`notion_onboarded` flag || any db id mapped), so existing installs with a token and ids upgrade silently. The author's Chromecast path is to paste the token once in the overlay. `NotionDbIds.DEFAULT` remains a core fallback constant.
- `:phone` (android-application, namespace `com.familyboard.phone`, label "Family Board") is the Material 3 companion app: the same four lists (Tareas, Compra, Calendario, Ver) plus a month calendar grid, for adding things from a phone. It reuses `:core`'s FamilyRepository + Notion sync against the same Room DB (offline-first) and has its own Compose UI (no Watchmode client; TMDB poster search is reused from `:core`). minSdk 28, R8-minified + resource-shrunk release, es/en resources. On the phone the Notion token and the five database ids are per-install, never baked in: first-launch onboarding (`ui/onboarding/`) runs `NotionApi.searchDatabases` + `searchPages`, preselects each list by name (`defaultIdsFor` in `NotionConfig.kt`) and, for any list still unmapped, can create the missing databases nested under a shared page (`createDatabase` + `databaseSchema` in `DatabaseSchema.kt`, mirroring the writers' property names per `DatabaseKind`); Ajustes offers the same page picker on save. `NotionDbIds.DEFAULT` is a TV-only fallback. The phone builds with no secrets at all. Its unit tests duplicate a minimal `FakeNotionApi` (core's is test-only, not exported) and give each ViewModel a `CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)` cancelled in `@After`: `stateIn(WhileSubscribed(5_000))`'s command coroutine parks in `delay(Long.MAX_VALUE)` once the last subscriber leaves, so reusing the `runBlocking` scope hangs the test.
- Room is the source of truth (`core/src/main/java/com/familyboard/tv/data/local/`): `FamilyDatabase` with one table per kind (tasks, groceries, events, watch). Every UI mutation writes locally first (`dirty = true`) and `FamilyRepository.pushDirty` pushes it to Notion; `sync()` pushes dirty rows, pulls, and merges via `SyncMerge` (dirty local rows win, clean local rows missing remotely are dropped).
- Task due dates: `FamilyTask.dueDate` / `TaskEntity.dueDate` (ISO `yyyy-MM-dd`, null = none) shipped with Room migration v2 (`FamilyDatabase.MIGRATION_1_2` does `ALTER TABLE TaskEntity ADD COLUMN dueDate TEXT`; the real table name is `TaskEntity`, the entity has no `@Entity(tableName)`). Notion's `Fecha límite` is a date property the client auto-creates and reads/writes via `start` (clearing sends `{"date": null}`). Pure helpers in `Domain.kt` (`dueOn`, `dayHasAnything`, `isOverdue`, `normalizeDueDate`, `formatDueDate`) drive both calendars: the TV month grid marks and chips days with due tasks and the day overlay lists them read-only; the phone marks `DayCell`s and lists due tasks with a "Tarea" chip in the day panel. The TV entry form has an optional due-date text field (no voice parsing of the date); the phone uses an M3 `DatePickerDialog`.
- Notion is one sync adapter behind `NotionApi` (implemented by `NotionClient`). A future backend only implements that interface. An id prefixed `local_` means "not created remotely yet"; a successful create renames the row to the Notion page id.
- `NotionCache` (the old JSON snapshot) is gone; the DB is the offline cache. `staleDataState` still drives the stale badge, set from `repository.hasData()` plus sync results.
- Robolectric tests cover the repository against an in-memory DB and a `FakeNotionApi`; the merge rules are pure (`SyncMergeTest`).

## Android TV emulator (AVD `family_tv`)

- Image `system-images;android-34;android-tv;arm64-v8a`, device profile `tv_1080p` (1920x1080).
- Host GPU is unstable: `-gpu host` (Vulkan via MoltenVK on the Apple M5 Pro) SIGSEGVs after roughly five minutes, then hangs on a leftover crash dialog. Launch with `-gpu guest` for software rendering (lavapipe/swangle); that path is stable.
- After a crash, delete `/tmp/android-kikorb/emu-crash-*.db` before relaunching, or the emulator blocks on "Showing crashdialog to get consent."
- `-ports 5554` fails to parse ("Could not parse first port") but is non-fatal; the emulator falls back to 5554. Docker also holds 5555.
- Boot takes roughly 20 to 70 seconds under software rendering.
- Install and promote to HOME: `scripts/tv-home.sh install`, then `scripts/tv-home.sh enable` (adds the HOME role, disables the stock launcher, suppresses the daydream, presses HOME). `status` and `recover` inspect and undo it.
- The stock launcher differs per device: `com.google.android.tvlauncher` on this emulator image, `com.google.android.apps.tv.launcherx` on the Chromecast. `scripts/tv-home.sh` auto-detects it and picks the first online adb device when `TV_ADB_TARGET` is unset.
- `dumpsys dreams` shows no daydream component on this AOSP image, so the screensaver suppression is a no-op on the emulator.

## Chromecast (real device)

- Android 14, `armeabi-v7a` (32-bit ARM); the release APK ships both ABIs, so it installs fine.
- One-time pairing: enable ADB debugging (Settings > Device > About), then `adb pair <ip>:<pairing-port>` with the on-screen code. The device then appears as `adb-<guid>._adb-tls-connect._tcp`; that mdns serial is stable per pairing and is what `TV_ADB_TARGET` accepts. The plain `ip:5555` port refuses connections.
- Stock launcher is `com.google.android.apps.tv.launcherx`; `scripts/tv-home.sh enable` disables it and promotes the app to HOME. `status`/`recover` work the same as on the emulator.
- No daydream service at all (`dumpsys daydream` fails), so the screensaver suppression is a no-op here too.
- Dec 2026: paired at 192.168.1.231, production release build installed, family Notion data (calendar, tasks, shopping) and weather sync live.

## Testing on the emulator

- The agent model cannot view images, so verification is textual: `uiautomator dump` hierarchy text plus `input keyevent` D-pad keys. `uiautomator` never exposes the screensaver layer; use screenshots and pixel checks for that.
- Test report from Dec 2026 (branch `feature/screensaver`): 7 PASS, 2 PARTIAL, 1 N/A across the 10 features. Screenshots and the full report live in the OpenCode temp folder `emulator-test/`.

## Known findings

Fixed in PR #18 (Dec 2026):

- ~~DPAD_DOWN did not move focus in entry forms~~: `EntryFormOverlay` now intercepts D-pad keys with `onPreviewKeyEvent` and moves focus across the text field, the optional event time field, the option chips, the repeat toggle and the action buttons.
- ~~✎ edit was a silent no-op on `local_` items~~: edit forms open prefilled for unsynced items and save in place; the Notion push is skipped for `local_` ids.

Still open:

- Change badges (PR #11) still need a visual pass: the logic is unit-tested (`diffSync`, `label`, encode/decode) but a Dec 29 pass on the family_tv emulator showed no badge delta after adding a task from the TV form, so the render path is unconfirmed on an install with all five dbs mapped. Confirm on the Chromecast (or re-onboard the emulator) once it is online.
- The screensaver suppression is a no-op on both devices: the emulator shows no daydream component, and the Chromecast answers `dumpsys daydream` with "Can't find service: daydream". There is no Google TV daydream to suppress on either.

Verified on the emulators (Dec 29):

- Entry-form D-pad navigation works while the soft keyboard is showing: the first DOWN moves focus from the text field to the option chips and the IME hides once focus leaves the field (it stays visible ~1-2s after that). The old "first press swallowed, press BACK first" note did not reproduce.
- BACK from YouTube TV does not return to the launcher because YouTube TV swallows BACK at its own task root (BACK x3 stays inside); HOME returns to the launcher. YouTube-side behavior, not a launcher bug.