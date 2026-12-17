#!/usr/bin/env bash
# Offline preview build with official SDK tools already installed. No Gradle/Maven.
set -euo pipefail
root="$(cd "$(dirname "$0")" && pwd)"
src="$root/app/src/main"
sdk="${ANDROID_HOME:-${ANDROID_SDK_ROOT:-/usr/local/lib/android/sdk}}"
tools="$sdk/build-tools/35.0.0"
platform="$sdk/platforms/android-36/android.jar"
out="$root/build/sdk-offline"
for tool in aapt2 d8 zipalign apksigner; do test -x "$tools/$tool"; done
test -f "$platform"
command -v javac
command -v keytool
command -v zip
tmp="$(mktemp -d)"
trap 'rm -rf -- "$tmp"' EXIT
mkdir -p "$tmp/classes" "$tmp/dex" "$out"
# Generated manifest only; the Gradle variant retains namespace in build.gradle.
sed 's/<manifest xmlns:android=/<manifest package="app.centralprojetos.offlinepreview" xmlns:android=/' "$src/AndroidManifest.xml" > "$tmp/AndroidManifest.xml"
"$tools/aapt2" link -o "$tmp/unsigned.apk" -I "$platform" --manifest "$tmp/AndroidManifest.xml" --min-sdk-version 30 --target-sdk-version 35 --version-code 1 --version-name 0.2.0-offline --debug-mode
javac --release 8 -classpath "$platform" -d "$tmp/classes" "$src/java/app/centralprojetos/identity/OfflineProjectsActivity.java" "$src/java/app/centralprojetos/identity/TestProjects.java" "$root/../android-identity/src/main/java/app/centralprojetos/identity/BindingPayload.java" "$root/../android-identity/src/main/java/app/centralprojetos/identity/RevisionCrypto.java" "$root/../android-identity/src/main/java/app/centralprojetos/identity/NativeRevisionStore.java" "$root/../android-identity/src/main/java/app/centralprojetos/identity/LocalStorageStatus.java"
mapfile -d '' classes < <(find "$tmp/classes" -type f -name '*.class' -print0)
test "${#classes[@]}" -gt 0
"$tools/d8" --debug --min-api 30 --lib "$platform" --output "$tmp/dex" "${classes[@]}"
test -s "$tmp/dex/classes.dex"
zip -j -q "$tmp/unsigned.apk" "$tmp/dex/classes.dex"
"$tools/zipalign" -f 4 "$tmp/unsigned.apk" "$tmp/aligned.apk"
# Ephemeral DEBUG-only key, never uploaded or reused for production.
keytool -genkeypair -noprompt -keystore "$tmp/lab-debug.p12" -storetype PKCS12 -storepass android -keypass android -alias androiddebugkey -keyalg RSA -keysize 2048 -validity 30 -dname "CN=Central Native Offline Preview Debug"
"$tools/apksigner" sign --ks "$tmp/lab-debug.p12" --ks-pass pass:android --key-pass pass:android --out "$tmp/app-debug.apk" "$tmp/aligned.apk"
"$tools/apksigner" verify --verbose --print-certs "$tmp/app-debug.apk"
"$tools/zipalign" -c 4 "$tmp/app-debug.apk"
"$tools/aapt2" dump badging "$tmp/app-debug.apk" | tee "$tmp/badging.txt"
grep -F "package: name='app.centralprojetos.offlinepreview' versionCode='1' versionName='0.2.0-offline'" "$tmp/badging.txt"
grep -Ex "(minSdkVersion|sdkVersion):'30'" "$tmp/badging.txt"
grep -Fx "targetSdkVersion:'35'" "$tmp/badging.txt"
grep -F "launchable-activity: name='app.centralprojetos.identity.OfflineProjectsActivity'" "$tmp/badging.txt"
"$tools/aapt2" dump permissions "$tmp/app-debug.apk" > "$tmp/permissions.txt"
grep -Fx "uses-permission: name='android.permission.USE_BIOMETRIC'" "$tmp/permissions.txt"
test "$(grep -c '^uses-permission' "$tmp/permissions.txt")" -eq 1
cp "$tmp/app-debug.apk" "$out/app-debug.apk"
(cd "$out" && sha256sum app-debug.apk > app-debug.apk.sha256 && sha256sum -c app-debug.apk.sha256)
