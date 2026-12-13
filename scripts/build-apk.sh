#!/usr/bin/env bash
# Manual APK build (no Gradle needed): aapt2 + javac + d8 + zipalign + apksigner.
# Requires: JDK 17 (JAVA_HOME) and Android SDK platform 34 + build-tools 34
# (ANDROID_HOME). Dependencies are downloaded from Google Maven into build/deps.
set -euo pipefail
cd "$(dirname "$0")/.."

JAVA_HOME="${JAVA_HOME:-$HOME/workspace/android-toolchain/jdk-17.0.21.1+2}"
ANDROID_HOME="${ANDROID_HOME:-$HOME/workspace/android-toolchain/sdk}"
export PATH="$JAVA_HOME/bin:$PATH"
KEYSTORE="${KEYSTORE:-$HOME/workspace/a4chand-login-saver-signing.keystore}"
OUT="${OUT:-$HOME/workspace/your_files/A4-Chand-Multiple-Logins-Saver.apk}"

BT="$ANDROID_HOME/build-tools/34.0.0"
ANDROID_JAR="$ANDROID_HOME/platforms/android-34/android.jar"
BUILD=build/manual
DEPS="$BUILD/deps"
mkdir -p "$BUILD/gen" "$BUILD/classes" "$BUILD/dex" "$DEPS" "$(dirname "$OUT")"

dl() { [ -f "$DEPS/$1" ] || curl -sL -o "$DEPS/$1" "$2"; }
GM=https://dl.google.com/dl/android/maven2
dl webkit-1.11.0.aar        $GM/androidx/webkit/webkit/1.11.0/webkit-1.11.0.aar
dl core-1.13.1.aar          $GM/androidx/core/core/1.13.1/core-1.13.1.aar
dl collection-1.4.2.jar     $GM/androidx/collection/collection/1.4.2/collection-1.4.2.jar
dl annotation-1.7.0.jar     $GM/androidx/annotation/annotation-jvm/1.7.0/annotation-jvm-1.7.0.jar
for a in webkit-1.11.0 core-1.13.1; do
  [ -f "$DEPS/$a-classes.jar" ] || { unzip -o -q "$DEPS/$a.aar" classes.jar -d "$DEPS/$a-x"; mv "$DEPS/$a-x/classes.jar" "$DEPS/$a-classes.jar"; }
done
CP="$ANDROID_JAR:$DEPS/webkit-1.11.0-classes.jar:$DEPS/core-1.13.1-classes.jar:$DEPS/collection-1.4.2.jar:$DEPS/annotation-1.7.0.jar"

# aapt2: compile + link resources (inject package attr for manual build)
"$BT/aapt2" compile --dir app/src/main/res -o "$BUILD/res.zip"
sed 's|<manifest |<manifest package="com.a4chand.loginsaver" |' \
  app/src/main/AndroidManifest.xml > "$BUILD/AndroidManifest.xml"
"$BT/aapt2" link -o "$BUILD/unsigned.apk" -I "$ANDROID_JAR" \
  --manifest "$BUILD/AndroidManifest.xml" --java "$BUILD/gen" \
  --min-sdk-version 26 --target-sdk-version 34 \
  --version-code 3 --version-name 2.1 "$BUILD/res.zip"

# javac
find app/src/main/java "$BUILD/gen" -name '*.java' > "$BUILD/sources.txt"
"$JAVA_HOME/bin/javac" -encoding UTF-8 -source 17 -target 17 -nowarn -classpath "$CP" \
  -d "$BUILD/classes" @"$BUILD/sources.txt"

# d8 -> classes.dex
"$BT/d8" --min-api 26 --lib "$ANDROID_JAR" --output "$BUILD/dex" \
  $(find "$BUILD/classes" -name '*.class') \
  "$DEPS/webkit-1.11.0-classes.jar" "$DEPS/core-1.13.1-classes.jar" \
  "$DEPS/collection-1.4.2.jar" "$DEPS/annotation-1.7.0.jar"

python3 - "$BUILD/unsigned.apk" "$BUILD/dex/classes.dex" <<'PY'
import sys, zipfile
apk, dex = sys.argv[1], sys.argv[2]
with zipfile.ZipFile(apk, "a", zipfile.ZIP_DEFLATED) as z:
    z.write(dex, "classes.dex")
PY

"$BT/zipalign" -f -p 4 "$BUILD/unsigned.apk" "$BUILD/aligned.apk"

if [ ! -f "$KEYSTORE" ]; then
  "$JAVA_HOME/bin/keytool" -genkeypair -keystore "$KEYSTORE" -storepass android \
    -keypass android -alias a4chand -keyalg RSA -keysize 2048 -validity 10000 \
    -dname "CN=A4CHAND, O=A4 Chand, C=PK"
fi
"$BT/apksigner" sign --ks "$KEYSTORE" --ks-pass pass:android --key-pass pass:android \
  --out "$OUT" "$BUILD/aligned.apk"
"$BT/apksigner" verify --verbose "$OUT" | head -5
"$BT/aapt2" dump badging "$OUT" | head -5
ls -lh "$OUT"
echo "APK built: $OUT"
