#!/usr/bin/env bash
set -Eeuo pipefail
stage=preflight
trap 'rc=$?; printf "CP_SQLITE_ENV_OR_TEST_FAILURE stage=%s line=%s exit=%s\n" "$stage" "$LINENO" "$rc" >&2; exit "$rc"' ERR
fail(){ printf 'CP_SQLITE_FAILURE stage=%s: %s\n' "$stage" "$*" >&2; exit 1; }
sdk="${ANDROID_HOME:?Android SDK required}"
export ANDROID_SDK_ROOT="$sdk"
image='system-images;android-35;google_apis;x86_64'
echo "SQLite Android test: checking SDK, tools and acceleration"
manager="$sdk/cmdline-tools/latest/bin/sdkmanager"
if [[ ! -x "$manager" ]]; then
  manager="$(find "$sdk/cmdline-tools" -path '*/bin/sdkmanager' -type f -executable 2>/dev/null | sort -V | tail -1 || true)"
fi
[[ -n "$manager" && -x "$manager" ]] || fail "sdkmanager unavailable in Android SDK"
avd="$(dirname "$manager")/avdmanager"
[[ -x "$avd" ]] || fail "avdmanager unavailable"
adb="$sdk/platform-tools/adb"
emulator="$sdk/emulator/emulator"
packages=()
[[ -x "$adb" ]] || packages+=('platform-tools')
[[ -x "$emulator" ]] || packages+=('emulator')
[[ -f "$sdk/system-images/android-35/google_apis/x86_64/source.properties" ]] || packages+=("$image")
stage=sdk-install
if (( ${#packages[@]} )); then
  printf 'Installing missing official SDK packages: %s\n' "${packages[*]}"
  timeout 300 "$manager" --sdk_root="$sdk" "${packages[@]}"
fi
[[ -x "$adb" && -x "$emulator" ]] || fail "adb or emulator unavailable after SDK setup"
stage=acceleration
accel=off
if [[ -c /dev/kvm ]]; then
  if [[ ! -r /dev/kvm || ! -w /dev/kvm ]]; then
    sudo chown "$(id -u):$(id -g)" /dev/kvm || echo "KVM permission setup unavailable"
  fi
  if [[ -r /dev/kvm && -w /dev/kvm ]] && "$emulator" -accel-check; then accel=on; fi
fi
echo "Emulator acceleration: $accel (software fallback on standard runner if needed)"
tmp="$(mktemp -d)"
export ANDROID_AVD_HOME="$tmp/avd"
mkdir -p "$ANDROID_AVD_HOME"
name=cp_sqlite_ci
port=5560
serial="emulator-$port"
pid=''
cleanup() {
  rc=$?
  if [[ "$rc" != 0 && -f "$tmp/emulator.log" ]]; then tail -80 "$tmp/emulator.log" >&2 || true; fi
  if [[ -n "$pid" ]]; then "$adb" -s "$serial" emu kill >/dev/null 2>&1 || true; kill "$pid" 2>/dev/null || true; fi
  rm -rf -- "$tmp"
}
trap cleanup EXIT
stage=avd-create
printf 'no\n' | "$avd" create avd -n "$name" -k "$image" --force
stage=emulator-boot
"$emulator" -avd "$name" -port "$port" -no-window -no-audio -no-boot-anim -no-snapshot -gpu swiftshader_indirect -memory 2048 -accel "$accel" >"$tmp/emulator.log" 2>&1 &
pid=$!
deadline=$((SECONDS+420))
boot=0
while (( SECONDS < deadline )); do
  kill -0 "$pid" 2>/dev/null || fail "emulator exited during boot"
  if [[ "$(timeout 8 "$adb" -s "$serial" shell getprop sys.boot_completed 2>/dev/null | tr -d '\r' || true)" == 1 ]]; then boot=1; break; fi
  sleep 3
done
[[ "$boot" == 1 ]] || fail "emulator boot deadline exceeded"
stage=apk-install
apk="$(find android-identity/build/outputs/apk/androidTest/debug -maxdepth 1 -name '*.apk' -type f -print -quit)"
[[ -n "$apk" ]] || fail "instrumentation APK not found"
timeout 90 "$adb" -s "$serial" install "$apk"
stage=instrumentation-discovery
component="$("$adb" -s "$serial" shell pm list instrumentation | tr -d '\r' | sed -n 's/^instrumentation:\([^ ]*\/app\.centralprojetos\.identity\.NativeStoreInstrumentation\) .*/\1/p')"
[[ -n "$component" && "$component" != *$'\n'* ]] || fail "expected exactly one test instrumentation component"
stage=sqlite-tests
timeout 180 "$adb" -s "$serial" shell am instrument -w -r "$component" | tee "$tmp/result"
grep -Eq 'CP_SQLITE_PASS=69([[:space:]]|$)' "$tmp/result" || fail "expected total test count absent"
grep -Eq 'CP_QUEUE_PASS=26([[:space:]]|$)' "$tmp/result" || fail "threaded queue test marker absent"
grep -Eq 'CP_RETENTION_PASS=11([[:space:]]|$)' "$tmp/result" || fail "retention test marker absent"
grep -Eq 'INSTRUMENTATION_CODE: -1' "$tmp/result" || fail "instrumentation did not succeed"
if grep -Eq 'CP_SQLITE_FAIL|INSTRUMENTATION_FAILED' "$tmp/result"; then fail "instrumentation reported failure"; fi
echo "SQLite instrumentation verified"
