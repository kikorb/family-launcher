# AGENTS.md

Repo-level notes for agents working on Family Launcher. See `README.md` for the product and usage.

## Build and test

- The SDK lives at `~/Library/Android/sdk` (emulator 36.6.11). `sdkmanager`, `avdmanager` and Gradle need `JAVA_HOME` set to Android Studio's JBR 21: `/Applications/Android Studio.app/Contents/jbr/Contents/Home`. The system JDK 27 breaks AGP 8.7 and `openjdk@17` is no longer installed.
- Secrets live in the repo-root `.env` (git-ignored, never committed): `PERSONAL_NOTION=<ntn_ token>` and `TMDB_API_KEY=<key>`. `app/build.gradle.kts` reads it as a fallback, so env vars win and `.env` is the default.
- The app's Notion token is the **family** integration `ntn_1232260435…` (it sees the five family databases: TODO, Shopping list, Calendario, Películas, Series). The `ntn_4606…` tokens in the history belong to the ProFinda work integration and 404 on the family DBs, which is why earlier builds showed "sin conexión". The TMDB key is `5ad61f00…` (32-char hex).
- Build without exporting anything: `./gradlew :app:assembleRelease`. To override for one build, export the vars first: `export JAVA_HOME="/Applications/Android Studio.app/Contents/jbr/Contents/Home"` then build. The release APK lands at `app/build/outputs/apk/release/app-release.apk`.
- Unit tests: `./gradlew :app:testDebugUnitTest`.
- Real tokens also live in 1Password, but `op`/`op-agent` can time out on Touch ID (`op whoami` said "account is not signed in" in Dec 2026); `.env` removes that dependency.

## Android TV emulator (AVD `family_tv`)

- Image `system-images;android-34;android-tv;arm64-v8a`, device profile `tv_1080p` (1920x1080).
- Host GPU is unstable: `-gpu host` (Vulkan via MoltenVK on the Apple M5 Pro) SIGSEGVs after roughly five minutes, then hangs on a leftover crash dialog. Launch with `-gpu guest` for software rendering (lavapipe/swangle); that path is stable.
- After a crash, delete `/tmp/android-kikorb/emu-crash-*.db` before relaunching, or the emulator blocks on "Showing crashdialog to get consent."
- `-ports 5554` fails to parse ("Could not parse first port") but is non-fatal; the emulator falls back to 5554. Docker also holds 5555.
- Boot takes roughly 20 to 70 seconds under software rendering.
- Install and promote to HOME: `scripts/tv-home.sh install`, then `scripts/tv-home.sh enable` (adds the HOME role, disables the stock launcher, suppresses the daydream, presses HOME). `status` and `recover` inspect and undo it.
- The stock launcher differs per device: `com.google.android.tvlauncher` on this emulator image, `com.google.android.apps.tv.launcherx` on the Chromecast. `scripts/tv-home.sh` auto-detects it and picks the first online adb device when `TV_ADB_TARGET` is unset.
- `dumpsys dreams` shows no daydream component on this AOSP image, so the screensaver suppression is a no-op on the emulator.

## Testing on the emulator

- The agent model cannot view images, so verification is textual: `uiautomator dump` hierarchy text plus `input keyevent` D-pad keys. `uiautomator` never exposes the screensaver layer; use screenshots and pixel checks for that.
- Test report from Dec 2026 (branch `feature/screensaver`): 7 PASS, 2 PARTIAL, 1 N/A across the 10 features. Screenshots and the full report live in the OpenCode temp folder `emulator-test/`.

## Known findings

Fixed in PR #18 (Dec 2026):

- ~~DPAD_DOWN did not move focus in entry forms~~: `EntryFormOverlay` now intercepts D-pad keys with `onPreviewKeyEvent` and moves focus across the text field, the optional event time field, the option chips, the repeat toggle and the action buttons.
- ~~✎ edit was a silent no-op on `local_` items~~: edit forms open prefilled for unsynced items and save in place; the Notion push is skipped for `local_` ids.

Still open:

- Change badges need a real Notion token; the placeholder token 401s every sync.
- BACK from YouTube TV does not return to the launcher; HOME does. Likely a YouTube TV or emulator quirk, not observed as a launcher bug.
- The screensaver suppression has not been confirmed against a real device yet: run `adb shell dumpsys daydream` on the Chromecast to pin the daydream component for PR #15's best-effort suppression.