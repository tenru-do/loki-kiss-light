#!/usr/bin/env bash
set -euo pipefail
ROOT="$(cd "$(dirname "$0")" && pwd)"
SDK_ROOT="${1:-${ANDROID_SDK_ROOT:-${ANDROID_HOME:-}}}"
JAVA_HOME_DIR="${2:-${JAVA_HOME:-}}"
if [[ -z "$SDK_ROOT" || -z "$JAVA_HOME_DIR" ]]; then
  echo "Usage: ./build.sh <SdkRoot> <JavaHome>" >&2
  exit 1
fi
TOOLS="$SDK_ROOT/build-tools/35.0.0"
ANDROID_JAR="$SDK_ROOT/platforms/android-36/android.jar"
export JAVA_HOME="$JAVA_HOME_DIR"
cd "$ROOT"
rm -rf build/classes build/dex build/flat build/base.apk build/aligned.apk
mkdir -p build/classes build/dex build/flat
"$JAVA_HOME/bin/javac" --release 8 -encoding UTF-8 -cp "$ANDROID_JAR" -d build/classes Encounter.java
mapfile -t CLASSES < <(find build/classes -name '*.class')
"$TOOLS/d8" --min-api 28 --lib "$ANDROID_JAR" --output build/dex "${CLASSES[@]}"
"$TOOLS/aapt2" compile --dir res -o build/compiled.zip
"$TOOLS/aapt2" link -I "$ANDROID_JAR" --manifest AndroidManifest.xml -A assets -o build/base.apk build/compiled.zip
jar uf build/base.apk -C build/dex classes.dex
"$TOOLS/zipalign" -f 4 build/base.apk build/aligned.apk
if [[ ! -f build/debug.keystore ]]; then
  "$JAVA_HOME/bin/keytool" -genkeypair -storetype PKCS12 -keystore build/debug.keystore -storepass android -alias androiddebugkey -keyalg RSA -keysize 2048 -validity 10000 -dname 'CN=Android Debug' -keypass android
fi
"$TOOLS/apksigner" sign --ks build/debug.keystore --ks-pass pass:android --v4-signing-enabled false --out build/loki-kiss-light.apk build/aligned.apk
"$TOOLS/apksigner" verify build/loki-kiss-light.apk
"$TOOLS/aapt" dump badging build/loki-kiss-light.apk | head -3
ls -lah build/loki-kiss-light.apk
