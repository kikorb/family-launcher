#!/usr/bin/env bash
set -euo pipefail

ADB="${ADB:-$HOME/Library/Android/sdk/platform-tools/adb}"
TARGET="${TV_ADB_TARGET:-}"
PKG=com.familyboard.tv
APK="$(dirname "$0")/../app/build/outputs/apk/release/app-release.apk"

resolve_serial() {
  if [ -n "$TARGET" ]; then printf '%s\n' "$TARGET"; return 0; fi
  "$ADB" devices | awk 'NR > 1 && $2 == "device" { print $1; exit }'
}

adb_tv() {
  local serial
  serial="$(resolve_serial)"
  if [ -n "$serial" ]; then "$ADB" -s "$serial" "$@"; else "$ADB" "$@"; fi
}

detect_home_launcher() {
  local pkg out
  for pkg in com.google.android.apps.tv.launcherx com.google.android.tvlauncher; do
    out="$(adb_tv shell pm path "$pkg" 2>/dev/null || true)"
    case "$out" in *package:*) echo "$pkg"; return 0 ;; esac
  done
  out="$(adb_tv shell pm list packages 2>/dev/null | grep -i launcher | grep -v "$PKG" | head -1 || true)"
  case "$out" in package:*) echo "${out#package:}"; return 0 ;; esac
  return 1
}

# The built-in Google TV daydream runs on top of any home app, so it competes
# with our ambient screensaver. Best-effort suppression: the exact setting and
# component still need confirming against `adb shell dumpsys daydream` once a
# TV is connected (see README).
suppress_daydream() {
  adb_tv shell settings put system daydream_enabled 0 || true
  adb_tv shell settings put secure daydream_enabled 0 || true
  adb_tv shell settings put global daydream_enabled 0 || true
  adb_tv shell settings put system daydream_components "" || true
  adb_tv shell settings put secure daydream_components "null" || true
}

case "${1:-}" in
  install)
    adb_tv install -r "$APK"
    adb_tv shell cmd package compile -m speed -f "$PKG"
    ;;
  enable)
    adb_tv shell pm path "$PKG" >/dev/null
    HOME_LAUNCHER="$(detect_home_launcher || true)"
    if [ -z "$HOME_LAUNCHER" ]; then echo "no stock launcher found" >&2; exit 1; fi
    adb_tv shell cmd role add-role-holder android.app.role.HOME "$PKG"
    adb_tv shell pm disable-user --user 0 "$HOME_LAUNCHER"
    suppress_daydream
    adb_tv shell input keyevent KEYCODE_HOME
    ;;
  recover)
    HOME_LAUNCHER="$(detect_home_launcher || true)"
    if [ -n "$HOME_LAUNCHER" ]; then adb_tv shell pm enable "$HOME_LAUNCHER"; fi
    adb_tv shell cmd role remove-role-holder android.app.role.HOME "$PKG" || true
    adb_tv shell input keyevent KEYCODE_HOME
    ;;
  status)
    adb_tv shell cmd role get-role-holders android.app.role.HOME
    adb_tv shell pm list packages -d | grep -E "launcher|familyboard" || echo "no launcher packages disabled"
    adb_tv shell dumpsys activity activities | grep ResumedActivity
    adb_tv shell dumpsys daydream | head -30 || true
    ;;
  *)
    echo "usage: TV_ADB_TARGET=<ip:port> $0 install|enable|recover|status" >&2
    exit 1
    ;;
esac
