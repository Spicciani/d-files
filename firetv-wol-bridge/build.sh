#!/usr/bin/env bash
# Compila WoL Bridge senza Gradle né Android Studio.
# Requisiti (Debian/Ubuntu): apt install aapt apksigner zipalign dalvik-exchange openjdk-17-jdk
# e un android.jar (API 30), es. dall'SDK: $ANDROID_HOME/platforms/android-30/android.jar
set -euo pipefail
cd "$(dirname "$0")"

ANDROID_JAR="${ANDROID_JAR:?imposta ANDROID_JAR al percorso di android.jar (API 30)}"
DX="$(command -v dalvik-exchange || command -v dx)"
VERSION_CODE=1
VERSION_NAME=1.0

rm -rf build && mkdir -p build/gen build/classes build/dex

echo "== risorse"
aapt2 compile --dir res -o build/res.zip
aapt2 link -o build/app.unsigned.apk -I "$ANDROID_JAR" \
  --manifest AndroidManifest.xml --java build/gen \
  --min-sdk-version 22 --target-sdk-version 30 \
  --version-code "$VERSION_CODE" --version-name "$VERSION_NAME" \
  build/res.zip

echo "== java"
javac -encoding UTF-8 -source 8 -target 8 -nowarn -Xlint:-options \
  -bootclasspath "$ANDROID_JAR" -d build/classes \
  $(find src build/gen -name '*.java')

echo "== dex"
"$DX" --dex --min-sdk-version=22 --output=build/dex/classes.dex build/classes
(cd build/dex && zip -q -j ../app.unsigned.apk classes.dex)

echo "== firma"
zipalign -f -p 4 build/app.unsigned.apk build/app.aligned.apk
KEYSTORE="${KEYSTORE:-wolbridge.keystore}"
if [ ! -f "$KEYSTORE" ]; then
  keytool -genkeypair -keystore "$KEYSTORE" -storepass wolbridge -keypass wolbridge \
    -alias wolbridge -keyalg RSA -keysize 2048 -validity 10000 -dname "CN=WoL Bridge" >/dev/null
fi
apksigner sign --ks "$KEYSTORE" --ks-pass pass:wolbridge --key-pass pass:wolbridge \
  --out build/wol-bridge.apk build/app.aligned.apk
apksigner verify build/wol-bridge.apk
echo "OK -> build/wol-bridge.apk"
