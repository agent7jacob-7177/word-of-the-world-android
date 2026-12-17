#!/usr/bin/env bash
# Builds the iOS app for the simulator, runs it on this runner's own simulator (kept between runs, see
# scripts/ios-sim.sh) and screenshots every main screen.
# Runs on a Mac (mac-build, the ios.yml CI job). Usage: scripts/ios-screenshots.sh [out-dir] [device-type]
# IOS_SKIP_BUILD=1 reuses the app already built into build/dd (CI builds it in its own step).
# Fails when the build fails, a screen does not come up, or the app logs a crash.
set -euo pipefail

ROOT="$(cd "$(dirname "$0")/.." && pwd)"
OUT="$(mkdir -p "${1:-$ROOT/mac-build-out}" && cd "${1:-$ROOT/mac-build-out}" && pwd)"
DEVICE_TYPE="${2:-iPhone 18 Pro}"
BUNDLE_ID="com.code7.wordoftheworld"
DERIVED="$ROOT/build/dd"
APP="$DERIVED/Build/Products/Debug-iphonesimulator/iosApp.app"
# A word unlocked on every date (day 1 of the schedule) for the word page and the quiz.
WORD_ID="komorebi-jpn"
SCREENS=(today explore "explore:$WORD_ID" atlas passport settings "word:$WORD_ID" "quiz:$WORD_ID:REPLAY")

if [ -z "${IOS_SKIP_BUILD:-}" ]; then
  cd "$ROOT/iosApp"
  xcodegen
  xcodebuild -project iosApp.xcodeproj -scheme iosApp -configuration Debug \
    -destination "generic/platform=iOS Simulator" -derivedDataPath "$DERIVED" \
    CODE_SIGNING_ALLOWED=NO build > "$OUT/xcodebuild.log" 2>&1 || { tail -60 "$OUT/xcodebuild.log"; exit 1; }
  grep -E "BUILD SUCCEEDED" "$OUT/xcodebuild.log"
fi
[ -d "$APP" ] || { echo "FAIL: no app at $APP" >&2; exit 1; }

# This runner's own simulator of DEVICE_TYPE, kept between runs: a new simulator downloads about 650 MB of
# Siri assets on its first boot (task 1475). One per runner, so parallel jobs and other repos on the same Mac
# still never share a device. See scripts/ios-sim.sh.
# shellcheck source=scripts/ios-sim.sh
. "$ROOT/scripts/ios-sim.sh"
UDID="$(ios_sim_reuse wotw "$DEVICE_TYPE")" || { echo "FAIL: no '$DEVICE_TYPE' simulator" >&2; exit 1; }
START="$(date '+%Y-%m-%d %H:%M:%S')"
collect_logs() {
  xcrun simctl spawn "$UDID" log show --start "$START" --predicate 'process == "iosApp"' --style compact \
    > "$OUT/ios-log.txt" 2>&1 || true
  find ~/Library/Logs/DiagnosticReports -name 'iosApp*.ips' -newermt "$START" -exec cp {} "$OUT/" \; 2>/dev/null || true
}
cleanup() {
  local rc=$?
  if [ "$rc" -ne 0 ]; then
    collect_logs
    echo "--- last app log lines ---" >&2; tail -40 "$OUT/ios-log.txt" >&2 || true
    for report in "$OUT"/iosApp*.ips; do [ -e "$report" ] && { echo "--- $report ---" >&2; head -c 6000 "$report" >&2; }; done
  fi
  ios_sim_release "$UDID"
  return "$rc"
}
trap cleanup EXIT
xcrun simctl boot "$UDID"
xcrun simctl bootstatus "$UDID" -b >/dev/null
xcrun simctl status_bar "$UDID" override --time 9:41 --batteryState charged --batteryLevel 100 \
  --cellularBars 4 --wifiBars 3 || true
# Fresh install every run: the simulator is reused, so remove the last run's app and its data first.
xcrun simctl uninstall "$UDID" "$BUNDLE_ID" >/dev/null 2>&1 || true
xcrun simctl install "$UDID" "$APP"

shoot() { # <name> [launch args...]
  local name="$1"; shift
  xcrun simctl terminate "$UDID" "$BUNDLE_ID" >/dev/null 2>&1 || true
  local pid
  # Prints "<bundle id>: <pid>"; simulator apps are processes on the Mac itself.
  pid="$(xcrun simctl launch "$UDID" "$BUNDLE_ID" "$@" | awk '{print $NF}')"
  sleep 10
  if ! kill -0 "$pid" 2>/dev/null; then
    echo "FAIL: app not running after launching $name" >&2
    return 1
  fi
  xcrun simctl io "$UDID" screenshot "$OUT/ios-$name.png" >/dev/null
  echo "screenshot: ios-$name.png"
}

# First launch shows the welcome; the others skip it through the launch argument.
shoot welcome
for screen in "${SCREENS[@]}"; do
  case "$screen" in
    explore:*) name="explore-word" ;;
    *) name="${screen%%:*}" ;;
  esac
  shoot "$name" -wotwScreen "$screen"
done

collect_logs
if grep -E "Uncaught Kotlin exception|Terminating app due to|EXC_BAD_ACCESS|EXC_CRASH|Fatal error" "$OUT/ios-log.txt"; then
  echo "FAIL: crash in the app log ($OUT/ios-log.txt)" >&2
  exit 1
fi
if ls "$OUT"/iosApp*.ips >/dev/null 2>&1; then
  echo "FAIL: crash report for iosApp: $(ls "$OUT"/iosApp*.ips)" >&2
  exit 1
fi
echo "OK: $(ls "$OUT"/ios-*.png | wc -l | tr -d ' ') screenshots in $OUT, no crash"
