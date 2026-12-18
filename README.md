# BEXA PUBG BOOSTER — v1.9.6

Stage 10: Release build automation and device acceptance preparation.

## Fixes
- If Android rejects a game launch, the pending session is cancelled so a failed launch is not stored as gameplay.
- Pending session records older than 12 hours or with invalid clock order are discarded instead of being saved as implausibly long sessions.
- Session history remains capped at 20 completed records.
- Explicit clear-history action also clears any pending record.

## Security and privacy review
- No network permission, analytics SDK, advertising SDK, account system, or remote telemetry is present.
- Session history uses app-private SharedPreferences.
- Android backup is disabled in the manifest.
- The app only launches an app selected by the user through Android's launcher activity list.
- No root access, process injection, PUBG file modification, anti-cheat bypass, or CPU/GPU clock manipulation is implemented.
- The app has one exported launcher activity; no custom exported services or receivers are declared.

## Validation status
- ZIP integrity: checked.
- AndroidManifest XML parse: checked.
- Version metadata and required source symbols: checked.
- Source review: launch failure handling, pending-session expiry, bounded history, and local-only storage reviewed.
- Automated Android compilation and device runtime tests: NOT run in this environment because Gradle/Android SDK are unavailable. Do not treat source checks as an APK build.

## Build environment
- JDK 17 or 21
- Android Gradle Plugin 8.6.1
- Gradle 8.7
- Android SDK Platform 35

Open the project in Android Studio, sync Gradle, then Build > Build Bundle(s) / APK(s) > Build APK(s). For local command-line builds, see `STAGE-10-BUILD-AND-DEVICE-TEST.md`.
Debug APK output: `app/build/outputs/apk/debug/app-debug.apk`.

## Manual device test checklist
1. Install the debug APK on the target Android device.
2. Open BEXA and confirm RAM/thermal dashboard loads without crashing.
3. Select an installed game and launch it.
4. Return to BEXA; confirm one session appears in history.
5. Launch a game, force the launch to fail if safely reproducible, and confirm no false pending session remains.
6. Reopen history and clear it; confirm the list becomes empty.
7. Reopen BEXA and confirm selected game/profile preferences persist.


## Stage 10 — Build and device verification
- Added `.github/workflows/android-debug.yml` for reproducible CI debug-APK builds.
- Added `build_debug.sh` and `build_debug.bat` for local builds.
- Added `STAGE-10-BUILD-AND-DEVICE-TEST.md` with toolchain requirements and Redmi 9C acceptance tests.
- Gradle compilation and physical-device tests remain pending; no APK is claimed as built.


## v1.9.1 source-package corrections
- Local build scripts now accept JDK 17 or 21, including the JDK 21 toolchain already available in current Termux installations.
- Gradle memory use is capped for low-memory devices and Kotlin compilation runs in-process with one Gradle worker.
- Build scripts now validate Android SDK Platform 35 and Build Tools 35.0.0 before starting Gradle.
- These source changes do not repair a broken Termux system `aapt2` package; that is a separate host-package/library issue. Android Gradle Plugin resolves its own AAPT2 tool.
- Native build on 32-bit ARM Termux remains unverified because Android SDK host tools may not support that userspace.


## v1.9.2 source corrections
- Game picker no longer uses `MATCH_DEFAULT_ONLY`; it hid launcher apps whose launcher filter has no `CATEGORY_DEFAULT`, so the game could be missing from the list.
- The "last session recorded" message is no longer overwritten immediately by the status refresh.
- `catch (_: Exception)` replaced with a named parameter (underscore catch parameters are not valid in Kotlin 2.0.x).
- The "no serious warnings" recommendation is shown even when the battery-temperature sensor is unavailable.
- `buildToolsVersion = "35.0.0"` set explicitly so Gradle uses the same Build Tools the scripts and CI validate (AGP 8.6.1 defaults to 34.0.0).
- `build_debug.bat`: `call gradle ...` so the script continues to the APK check after Gradle finishes.
- `build_debug.sh`: version detection no longer risks a SIGPIPE failure under `pipefail`.
- Gradle compilation and device tests still NOT run in this environment.


## v1.9.3
- `targetSdk` raised from 30 to 34 (compileSdk stays 35).
- PUBG guide section/dialog titles are no longer tied to a single phone model; Redmi 9C stays as an example.
- Gradle wrapper is not included (its jar cannot be generated offline). Generate once with `gradle wrapper --gradle-version 8.7`, then use `./gradlew :app:assembleDebug`.
- Gradle compilation and device tests still NOT run in this environment.


## v1.9.4
- README title now matches the real version (it still said v1.9.2).
- `gradle.properties`: Metaspace cap raised 384m -> 512m and heap 1024m -> 1536m; AGP plus in-process Kotlin compilation commonly fails with "OutOfMemoryError: Metaspace" at 384m.
- `PerformanceEngine`: removed the needless private `IntentActions` wrapper, an unused `Locale` import and a one-line helper.
- `MainActivity`: all `startActivity` calls to Android settings are guarded (fallback to general settings could itself throw); an uninstalled selected game is detected on resume and shown as such, and the launch button looks disabled.
- `build_debug.bat`: `findstr /b /c:"Gradle "` so the version line is matched as one literal string; file normalised to CRLF.
- CI job has a 30-minute timeout.
- Gradle compilation and device tests still NOT run in this environment.


## v1.9.5
- Added a launcher icon: silver lightning bolt on a dark background.
- Adaptive icon (`mipmap-anydpi-v26`) for Android 8+; vector fallback (`mipmap-anydpi`) for Android 6-7 (minSdk 23). Square and round variants.
- `AndroidManifest.xml` now sets `android:icon` and `android:roundIcon`.
- Gradle compilation and device tests still NOT run in this environment.


## v1.9.6
- Dashboard/status now also reads battery percent, charging state and free internal storage (all public Android APIs, no new permissions).
- Android 11+ thermal headroom (`PowerManager.getThermalHeadroom`) gives an early throttling warning, also shown before launching the game.
- New recommendations: low storage (< 4 GB), low battery while unplugged, playing while charging, throttling expected.
- Still no root, no clock tuning, no force-closing apps; Gradle compilation and device tests NOT run here.
