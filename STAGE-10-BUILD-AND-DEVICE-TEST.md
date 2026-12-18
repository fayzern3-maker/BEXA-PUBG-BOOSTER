# Stage 10 — Release build and Redmi 9C verification

## What this stage adds
- A repeatable debug-APK build workflow for GitHub Actions.
- Local build scripts for Linux/macOS and Windows.
- A device acceptance checklist for the Redmi 9C / Android 11 target.
- Explicit separation between a source-package validation and a real APK/device test.

## Required toolchain
- JDK 17 or 21
- Gradle 8.7
- Android SDK Platform 35
- Android SDK Build Tools 35.0.0
- Internet access for the first Gradle dependency resolution

The project uses Android Gradle Plugin 8.6.1 and Kotlin Gradle Plugin 2.0.21. JDK 17 and 21 are supported by the included local build scripts.
Do not substitute Gradle 9.x for this project without a deliberate plugin upgrade.

## Build locally

### Android Studio (recommended)
1. Open the `BEXA-PUBG-BOOSTER` folder as a project.
2. Set Gradle JDK to JDK 17.
3. Install Android SDK Platform 35 and Build Tools 35.0.0 from SDK Manager.
4. Ensure Gradle 8.7 is selected.
5. Run `clean`, then `:app:assembleDebug`.
6. Find the APK at `app/build/outputs/apk/debug/app-debug.apk`.

### Linux / macOS
Run `chmod +x build_debug.sh` once, then `./build_debug.sh`.
The script intentionally stops if JDK 17/21, Gradle 8.7, Android SDK Platform 35, or Build Tools 35.0.0 are missing.

### Windows
Run `build_debug.bat` from Command Prompt after configuring JDK 17, Gradle 8.7,
and Android SDK environment variables.

## GitHub Actions build
Push this folder to a GitHub repository. The workflow
`.github/workflows/android-debug.yml` builds the debug APK on pushes to `main`/`master`,
pull requests, and manual dispatch. Download the artifact named
`bexa-pubg-booster-debug-apk` from the completed workflow run.

## Redmi 9C / Android 11 acceptance test
1. Install the generated APK. If Android blocks installation, allow installation from
   the selected file manager only; do not disable device-wide security protections.
2. Launch BEXA and verify that the dashboard opens without a crash.
3. Confirm RAM, battery temperature, thermal status, and Battery Saver fields render.
   A missing thermal or battery sensor value must show as unavailable, not as a fabricated value.
4. Select the installed PUBG Mobile Flash package from the app picker.
5. Select STABLE profile and verify it remains selected after closing/reopening BEXA.
6. Complete and reset the four pre-game checklist items; verify the progress counter updates.
7. Launch PUBG from BEXA. Return to BEXA and verify that one approximate session entry appears.
8. Clear session history and verify it is empty after reopening the history screen.
9. Repeat launch with mobile data/Wi-Fi disabled. BEXA should still open; it has no network permission.
10. Use the phone normally for at least 20 minutes, then inspect for crashes, freezes, and abnormal battery drain.

## Acceptance limits
- This app does not unlock a 60 FPS mode, change PUBG's FPS cap, overclock the Helio G35,
  or force-close background apps. It provides device-state readings and user-controlled
  recommendations only.
- Session duration is approximate time between launch and returning to BEXA; it is not
  PUBG's verified foreground gameplay time.
- A successful Gradle build does not equal a successful Redmi 9C runtime test.
- Record Android version, PUBG package/version, selected profile, observed crash details,
  and screenshots when reporting a failure. Never send account passwords or private tokens.

## Current verification record
- Source archive integrity: checked during Stage 10 packaging.
- Manifest XML: parsed successfully.
- Build workflow and scripts: source-level checks completed.
- Gradle compilation: NOT run in this environment (Gradle and Android SDK are unavailable).
- APK installation / Redmi 9C runtime test: NOT run; requires the physical device.


## Termux / 32-bit ARM note
The source package does not require the standalone Termux `aapt2` command to run as a separate pre-build step. The Android Gradle Plugin resolves and invokes its own AAPT2 artifact. Therefore, a linker error from `$PREFIX/bin/aapt2` is a Termux package/library problem and does not by itself prove that the project source is broken.

This device reports a 32-bit ARM userspace (`armv8l`, `armeabi-v7a`). The official Android SDK host tools are not generally published for 32-bit ARM Linux. The build script reports this limitation, but the actual Gradle build must be attempted with a complete compatible SDK before an APK can be claimed.
