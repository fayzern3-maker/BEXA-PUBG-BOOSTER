#!/usr/bin/env bash
# Bash, build_debug.sh — Linux/Termux; JDK 17 or 21; Gradle 8.7; Android SDK 35.
set -Eeuo pipefail

fail() { echo "ERROR: $*" >&2; exit 1; }

command -v java >/dev/null 2>&1 || fail "Java is not installed or not on PATH."
command -v gradle >/dev/null 2>&1 || fail "Gradle is not installed or not on PATH. Required: 8.7."

java_version="$(java -version 2>&1 | sed -n '1p')"
java_major="$(printf '%s\n' "$java_version" | sed -E 's/.*version "([0-9]+).*/\1/')"
[[ "$java_major" =~ ^[0-9]+$ ]] || fail "Cannot detect Java version: $java_version"
(( java_major >= 17 && java_major <= 21 )) || fail "Use JDK 17 or 21. Detected: $java_version"

gradle_version="$(gradle --version | awk '/^Gradle / && !seen {print $2; seen=1}')"
[[ "$gradle_version" == "8.7" ]] || fail "Expected Gradle 8.7, detected ${gradle_version:-unknown}."

sdk_root="${ANDROID_SDK_ROOT:-${ANDROID_HOME:-}}"
[[ -n "$sdk_root" ]] || fail "Set ANDROID_SDK_ROOT to the Android SDK directory (or ANDROID_HOME)."
[[ -s "$sdk_root/platforms/android-35/android.jar" ]] || fail "Android SDK Platform 35 missing: $sdk_root/platforms/android-35/android.jar"
[[ -d "$sdk_root/build-tools/35.0.0" ]] || fail "Android SDK Build Tools 35.0.0 missing: $sdk_root/build-tools/35.0.0"

echo "Java: $java_version"
echo "Gradle: $gradle_version"
echo "Android SDK: $sdk_root"
echo "Host architecture: $(uname -m) / $(getconf LONG_BIT 2>/dev/null || echo unknown)-bit"
if [[ "$(uname -m)" == "armv8l" ]]; then
  echo "WARNING: This is a 32-bit ARM userspace. Google Android SDK host tools are generally distributed for x86_64 Linux; a native Termux build may stop at an unsupported host-tool binary." >&2
fi

gradle --no-daemon --max-workers=1 clean :app:assembleDebug
apk="app/build/outputs/apk/debug/app-debug.apk"
[[ -s "$apk" ]] || fail "Gradle finished but APK output is missing: $apk"
echo "APK created: $apk"
