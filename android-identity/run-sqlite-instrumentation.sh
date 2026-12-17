#!/usr/bin/env bash
set -euo pipefail
sdk="${ANDROID_HOME:?Android SDK required}"
export ANDROID_SDK_ROOT="$sdk"
adb="$sdk/platform-tools/adb"
emulator="$sdk/emulator/emulator"
manager="$sdk/cmdline-tools/latest/bin/sdkmanager"
avd="$sdk/cmdline-tools/latest/bin/avdmanager"
image='system-images;android-35;google_apis;x86_64'
test -x "$adb"
test -x "$emulator"
test -x "$manager"
test -x "$avd"
test -c /dev/kvm
# Standard public hosted runner only. No paid runner, accounts or remote services.
if [[ ! -r /dev/kvm || ! -w /dev/kvm ]]; then sudo chmod a+rw /dev/kvm; fi
if [[ ! -f "$sdk/system-images/android-35/google_apis/x86_64/source.properties" ]]; then
  "$manager" --sdk_root="$sdk" "$image"
fi
tmp="$(mktemp -d)"
export ANDROID_AVD_HOME="$tmp/avd"
mkdir -p "$ANDROID_AVD_HOME"
name=cp_sqlite_ci
port=5560
serial="emulator-$port"
pid=''
cleanup() {
  if [[ -n "$pid" ]]; then "$adb" -s "$serial" emu kill >/dev/null 2>&1 || true; kill "$pid" 2>/dev/null || true; fi
  rm -rf -- "$tmp"
}
trap cleanup EXIT
printf 'no\n' | "$avd" create avd -n "$name" -k "$image" --force
"$emulator" -avd "$name" -port "$port" -no-window -no-audio -no-boot-anim -no-snapshot -gpu swiftshader_indirect -memory 2048 >"$tmp/emulator.log" 2>&1 &
pid=$!
timeout 240 "$adb" -s "$serial" wait-for-device
boot=0
for i in $(seq 1 90); do
  kill -0 "$pid"
  if [[ "$("$adb" -s "$serial" shell getprop sys.boot_completed 2>/dev/null | tr -d '\r')" == 1 ]]; then boot=1; break; fi
  sleep 2
done
if [[ "$boot" != 1 ]]; then tail -60 "$tmp/emulator.log"; exit 1; fi
apk="$(find android-identity/build/outputs/apk/androidTest/debug -maxdepth 1 -name '*.apk' -type f -print -quit)"
test -n "$apk"
"$adb" -s "$serial" install "$apk"
# The library test APK is self-instrumenting. Resolve exact component from package manager.
component="$("$adb" -s "$serial" shell pm list instrumentation | tr -d '\r' | sed -n 's/^instrumentation:\([^ ]*\/app\.centralprojetos\.identity\.NativeStoreInstrumentation\) .*/\1/p')"
test -n "$component"
timeout 120 "$adb" -s "$serial" shell am instrument -w -r "$component" | tee "$tmp/result"
grep -Eq 'CP_SQLITE_PASS=[0-9]+' "$tmp/result"
grep -Eq 'INSTRUMENTATION_CODE: -1' "$tmp/result"
! grep -Eq 'CP_SQLITE_FAIL|INSTRUMENTATION_FAILED' "$tmp/result"
