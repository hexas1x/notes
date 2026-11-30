#!/usr/bin/env bash
set -euo pipefail

ROOT="$(cd "$(dirname "$0")" && pwd)"
if [ -z "${ANDROID_JAR:-}" ]; then
  for candidate in \
      "$ROOT/../android-sdk/platforms/android-36/android.jar" \
      "$HOME/projects/test/android-sdk/platforms/android-36/android.jar"; do
    if [ -f "$candidate" ]; then
      ANDROID_JAR="$candidate"
      break
    fi
  done
fi
BUILD="$ROOT/build"
APK_UNSIGNED="$BUILD/notes-unsigned.apk"
APK_ALIGNED="$BUILD/notes-aligned.apk"
APK_FINAL="$ROOT/Notes.apk"
KS="$ROOT/debug.keystore"

if [ ! -f "$ANDROID_JAR" ]; then
  echo "Не найден android.jar: $ANDROID_JAR" >&2
  exit 1
fi

rm -rf "$BUILD"
mkdir -p "$BUILD/classes" "$BUILD/dex" "$BUILD/gen" "$BUILD/tools"

echo "[1/6] Иконки..."
javac -d "$BUILD/tools" "$ROOT/tools/IconGen.java"
java -Djava.awt.headless=true -cp "$BUILD/tools" IconGen \
  "$ROOT/res/drawable" "$ROOT/res/mipmap-xxxhdpi"

echo "[2/6] R.java..."
aapt package -f -m -J "$BUILD/gen" -M "$ROOT/AndroidManifest.xml" \
  -S "$ROOT/res" -I "$ANDROID_JAR"

echo "[3/6] Компиляция Java..."
mapfile -t SOURCES < <(find "$ROOT/src" -name '*.java' | sort)
javac --release 8 -classpath "$ANDROID_JAR" \
  -d "$BUILD/classes" "${SOURCES[@]}" "$BUILD/gen/ru/example/notes/R.java"

echo "[4/6] DEX..."
mapfile -t CLASSES < <(find "$BUILD/classes" -name '*.class' | sort)
d8 --release --min-api 24 --lib "$ANDROID_JAR" \
  --output "$BUILD/dex" "${CLASSES[@]}"

echo "[5/6] Упаковка..."
aapt package -f -M "$ROOT/AndroidManifest.xml" -S "$ROOT/res" \
  -I "$ANDROID_JAR" -F "$APK_UNSIGNED"
(cd "$BUILD/dex" && aapt add "$APK_UNSIGNED" classes.dex >/dev/null)
zipalign -f 4 "$APK_UNSIGNED" "$APK_ALIGNED"

echo "[6/6] Подпись..."
if [ ! -f "$KS" ]; then
  keytool -genkeypair -keystore "$KS" -storetype PKCS12 -alias androiddebugkey \
    -storepass android -keypass android -keyalg RSA -keysize 2048 -validity 10000 \
    -dname "CN=Android Debug,O=Android,C=US" >/dev/null 2>&1
fi
apksigner sign --ks "$KS" --ks-pass pass:android --key-pass pass:android \
  --out "$APK_FINAL" "$APK_ALIGNED"

apksigner verify --verbose "$APK_FINAL"
echo
ls -lh "$APK_FINAL"
