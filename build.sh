#!/usr/bin/env bash
# Build YouTube Details APK without Gradle: aapt2 + javac + d8 + zipalign + apksigner.
# Needs: JDK 17 (JAVA_HOME or java on PATH) and Android SDK (ANDROID_HOME /
# ANDROID_SDK_ROOT) with platforms;android-34 and build-tools;34.0.0.
set -euo pipefail
cd "$(dirname "$0")"
VERSION="2026.12.30.1"
SDK="${ANDROID_HOME:-${ANDROID_SDK_ROOT:-$HOME/workspace/tools/android/sdk}}"
BT="$SDK/build-tools/34.0.0"
JAR="$SDK/platforms/android-34/android.jar"
JAVA_BIN="${JAVA_HOME:+$JAVA_HOME/bin/}java"
JAVAC_BIN="${JAVA_HOME:+$JAVA_HOME/bin/}javac"
KEYTOOL_BIN="${JAVA_HOME:+$JAVA_HOME/bin/}keytool"
[ -n "${JAVA_HOME:-}" ] && export PATH="$JAVA_HOME/bin:$PATH"
for f in "$BT/aapt2" "$BT/d8" "$BT/zipalign" "$BT/apksigner" "$JAR"; do
  [ -e "$f" ] || { echo "Missing $f — install Android SDK platform 34 + build-tools 34.0.0"; exit 1; }
done
rm -rf build && mkdir -p build/classes build/gen build/dex dist
"$BT/aapt2" compile --dir app/src/main/res -o build/res.zip
"$BT/aapt2" link -o build/unsigned.apk -I "$JAR" \
  --manifest app/src/main/AndroidManifest.xml \
  -A app/src/main/assets \
  --java build/gen \
  --version-code 2026123001 --version-name "$VERSION" \
  build/res.zip
find app/src/main/java build/gen -name '*.java' > build/sources.txt
"$JAVAC_BIN" -source 17 -target 17 -cp "$JAR" -d build/classes @build/sources.txt
"$BT/d8" --lib "$JAR" --min-api 26 --output build/dex $(find build/classes -name '*.class')
cd build && zip -q unsigned.apk -j dex/classes.dex && cd ..
"$BT/zipalign" -f 4 build/unsigned.apk build/aligned.apk
# Signing: use keystore from env if provided, else a local debug keystore (sideloadable).
KS="${KEYSTORE_PATH:-build/debug.keystore}"
if [ ! -f "$KS" ]; then
  "$KEYTOOL_BIN" -genkeypair -keystore "$KS" -alias androiddebugkey \
    -keyalg RSA -keysize 2048 -validity 10000 \
    -storepass android -keypass android \
    -dname "CN=Android Debug,O=YouTube Details,C=BD" >/dev/null 2>&1
fi
"$BT/apksigner" sign --ks "$KS" \
  --ks-pass "pass:${KEYSTORE_PASS:-android}" \
  --key-pass "pass:${KEY_PASS:-android}" \
  --ks-key-alias "${KEY_ALIAS:-androiddebugkey}" \
  --out "dist/YouTube-Details-v$VERSION.apk" build/aligned.apk
"$BT/apksigner" verify --verbose "dist/YouTube-Details-v$VERSION.apk" | head -5
ls -lh "dist/YouTube-Details-v$VERSION.apk"
echo "APK ready: dist/YouTube-Details-v$VERSION.apk"
