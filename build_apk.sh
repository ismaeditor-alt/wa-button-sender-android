#!/usr/bin/env bash
set -euo pipefail

ANDROID_SDK=/opt/android-sdk
BUILD_TOOLS="$ANDROID_SDK/build-tools/35.0.0"
PLATFORM_JAR="$ANDROID_SDK/platforms/android-35/android.jar"

PROJECT_DIR="$(cd "$(dirname "$0")" && pwd)"
APP_SRC="$PROJECT_DIR/app/src/main"
OUT_DIR="$PROJECT_DIR/build_native"

rm -rf "$OUT_DIR"
mkdir -p "$OUT_DIR/res_compiled" "$OUT_DIR/gen" "$OUT_DIR/classes" "$OUT_DIR/dex"

echo "1. Compiling resources with aapt2..."
"$BUILD_TOOLS/aapt2" compile --dir "$APP_SRC/res" -o "$OUT_DIR/res_compiled/res.zip"

echo "2. Linking resources & generating R.java..."
"$BUILD_TOOLS/aapt2" link \
    -I "$PLATFORM_JAR" \
    --manifest "$APP_SRC/AndroidManifest.xml" \
    --min-sdk-version 24 \
    --target-sdk-version 35 \
    --version-code 1 \
    --version-name "1.0" \
    --java "$OUT_DIR/gen" \
    -o "$OUT_DIR/unsigned.apk" \
    "$OUT_DIR/res_compiled/res.zip"

echo "3. Compiling Java sources..."
javac --release 11 \
    -classpath "$PLATFORM_JAR" \
    -d "$OUT_DIR/classes" \
    "$OUT_DIR/gen/com/wa/buttonsender/R.java" \
    "$APP_SRC/java/com/wa/buttonsender/WhatsAppApiClient.java" \
    "$APP_SRC/java/com/wa/buttonsender/MainActivity.java"

echo "4. Converting classes to DEX with d8..."
"$BUILD_TOOLS/d8" \
    --lib "$PLATFORM_JAR" \
    --min-api 24 \
    --output "$OUT_DIR/dex" \
    $(find "$OUT_DIR/classes" -name "*.class")

echo "5. Adding classes.dex into APK..."
(cd "$OUT_DIR/dex" && zip -q "$OUT_DIR/unsigned.apk" classes.dex)

echo "6. Aligning APK..."
"$BUILD_TOOLS/zipalign" -f 4 "$OUT_DIR/unsigned.apk" "$OUT_DIR/aligned.apk"

KEYSTORE="$PROJECT_DIR/debug.keystore"
if [ ! -f "$KEYSTORE" ]; then
    echo "7. Generating debug signing keystore..."
    keytool -genkeypair -v \
        -keystore "$KEYSTORE" \
        -storepass android \
        -alias androiddebugkey \
        -keypass android \
        -keyalg RSA \
        -keysize 2048 \
        -validity 10000 \
        -dname "CN=WA Button Sender,O=Android,C=MY"
fi

echo "8. Signing APK with apksigner..."
FINAL_APK="$PROJECT_DIR/WA-Button-Sender.apk"
"$BUILD_TOOLS/apksigner" sign \
    --ks "$KEYSTORE" \
    --ks-pass pass:android \
    --key-pass pass:android \
    --out "$FINAL_APK" \
    "$OUT_DIR/aligned.apk"

echo "9. Verifying APK signature..."
"$BUILD_TOOLS/apksigner" verify --verbose "$FINAL_APK"

ls -lh "$FINAL_APK"
echo "BUILD SUCCESS: $FINAL_APK"
