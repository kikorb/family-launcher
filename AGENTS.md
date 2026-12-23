# AGENTS.md

Repo-level notes for agents working on Family Launcher. See `README.md` for the product and usage.

## Build and test

- The SDK lives at `~/Library/Android/sdk` (emulator 36.6.11). `sdkmanager`, `avdmanager` and Gradle need `JAVA_HOME` set to Android Studio's JBR 21: `/Applications/Android Studio.app/Contents/jbr/Contents/Home`. The system JDK 27 breaks AGP 8.7 and `openjdk@17` is no longer installed.
- Build with placeholder tokens when the real ones are not handy: `export JAVA_HOME="/Applications/Android Studio.app/Contents/jbr/Contents/Home" PERSONAL_NOTION=placeholder TMDB_API_KEY=placeholder` then `./gradlew :app:assembleRelease`. The release APK lands at `app/build/outputs/apk/release/app-release.apk`.
- Unit tests: `./gradlew :app:testDebugUnitTest`.
- Real tokens come from 1Password, but `op`/`op-agent` can time out on Touch ID; placeholders keep the build green.

## Android TV emulator (AVD `family_tv`)

- Image `system-images;android-34;android-tv;arm64-v8a`, device profile `tv_1080p` (1920x1080).
- Host GPU is unstable: `-gpu host` (Vulkan via MoltenVK on the Apple M5 Pro) SIGSEGVs after roughly five minutes, then hangs on a leftover crash dialog. Launch with `-gpu guest` for software rendering (lavapipe/swangle); that path is stable.
- After a crash, delete `/tmp/android-kikorb/emu-crash-*.db` before relaunching, or the emulator blocks on "Showing crashdialog to get consent."
- `-ports 5554` fails to parse ("Could not parse first port") but is non-fatal; the emulator falls back to 5554. Docker also holds 5555.
- Boot takes roughly 20 to 70 seconds under software rendering.
- Install and promote to HOME: `scripts/tv-home.sh install`, then `adb shell cmd role add-role-holder android.app.role.HOME com.familyboard.tv`, `adb shell pm disable-user --user 0 com.google.android.tvlauncher`, `adb shell input keyevent KEYCODE_HOME`.
- This image's stock launcher is `com.google.android.tvlauncher`; the Chromecast's is `com.google.android.apps.tv.launcherx`, which `scripts/tv-home.sh` hardcodes.
- `dumpsys dreams` shows no daydream component on this AOSP image, so the screensaver suppression is a no-op on the emulator.

## Testing on the emulator

- The agent model cannot view images, so verification is textual: `uiautomator dump` hierarchy text plus `input keyevent` D-pad keys. `uiautomator` never exposes the screensaver layer; use screenshots and pixel checks for that.
- Test report from Dec 2026 (branch `feature/screensaver`): 7 PASS, 2 PARTIAL, 1 N/A across the 10 features. Screenshots and the full report live in the OpenCode temp folder `emulator-test/`.

## Known findings (not yet fixed)

- DPAD_DOWN does not move focus in entry forms (list add, calendar event); focus sticks on the EditText until the confirm button or BACK.
- The ✎ edit action is a silent no-op on `local_` items (`editTask` early-returns), but the toolbar shows ✎ on every row.
- Change badges need a real Notion token; the placeholder token 401s every sync.
- BACK from YouTube TV does not return to the launcher; HOME does.