#!/data/data/com.termux/files/usr/bin/bash
# Bash, termux_preflight.sh — Termux environment diagnostics for BEXA PUBG BOOSTER.
set -u

echo "=== DEVICE / ABI ==="
uname -m
getprop ro.product.cpu.abi 2>/dev/null || true
getprop ro.product.cpu.abilist 2>/dev/null || true
dpkg --print-architecture 2>/dev/null || true

echo "=== JAVA ==="
java -version 2>&1 | head -n 3 || true

echo "=== GRADLE ==="
if command -v gradle >/dev/null 2>&1; then gradle --version | sed -n '1,8p'; else echo "Gradle not found on PATH"; fi

echo "=== ANDROID SDK ==="
sdk_root="${ANDROID_SDK_ROOT:-${ANDROID_HOME:-}}"
if [ -z "$sdk_root" ]; then
  echo "ANDROID_SDK_ROOT / ANDROID_HOME is not set"
else
  echo "SDK root: $sdk_root"
  [ -s "$sdk_root/platforms/android-35/android.jar" ] && echo "Platform 35: present" || echo "Platform 35: MISSING"
  [ -d "$sdk_root/build-tools/35.0.0" ] && echo "Build Tools 35.0.0: present" || echo "Build Tools 35.0.0: MISSING"
fi

echo "=== TERMUX AAPT2 (DIAGNOSTIC ONLY) ==="
if command -v aapt2 >/dev/null 2>&1; then aapt2 version 2>&1 || true; else echo "Termux aapt2 package not installed"; fi
