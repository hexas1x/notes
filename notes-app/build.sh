#!/usr/bin/env bash
# Сборка RELEASE-APK. Никакого debug-режима и debug-подписи.
#
# Подпись release-keystore'ом. Ключ НЕ коммитится (см. .gitignore).
# Параметры можно переопределить переменными окружения:
#   ANDROID_JAR          путь к android.jar (по умолчанию ../android-sdk/...)
#   RELEASE_KEYSTORE     путь к release-keystore (по умолчанию notes-app/release.keystore;
#                        если файла нет, он создаётся автоматически и НЕ коммитится)
#   RELEASE_STORE_PASS   пароль keystore
#   RELEASE_KEY_ALIAS    alias ключа (по умолчанию notes)
#   RELEASE_KEY_PASS     пароль ключа (по умолчанию = RELEASE_STORE_PASS)
#
# Для боевого релиза на GitHub НЕ коммить keystore, задай пароли через env/secrets.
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
APK_UNSIGNED="$BUILD/notes-release-unsigned.apk"
APK_ALIGNED="$BUILD/notes-release-aligned.apk"
APK_FINAL="$ROOT/Notes.apk"

KS="${RELEASE_KEYSTORE:-$ROOT/release.keystore}"
KS_PASS="${RELEASE_STORE_PASS:-android}"
KEY_ALIAS="${RELEASE_KEY_ALIAS:-notes}"
KEY_PASS="${RELEASE_KEY_PASS:-$KS_PASS}"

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
  -d "$BUILD/classes" "${SOURCES[@]}" "$BUILD/gen/com/hexas1x/notes/R.java"

echo "[4/6] DEX (release)..."
mapfile -t CLASSES < <(find "$BUILD/classes" -name '*.class' | sort)
d8 --release --min-api 24 --lib "$ANDROID_JAR" \
  --output "$BUILD/dex" "${CLASSES[@]}"

echo "[5/6] Упаковка..."
aapt package -f -M "$ROOT/AndroidManifest.xml" -S "$ROOT/res" \
  -I "$ANDROID_JAR" -F "$APK_UNSIGNED"
(cd "$BUILD/dex" && aapt add "$APK_UNSIGNED" classes.dex >/dev/null)
zipalign -f 4 "$APK_UNSIGNED" "$APK_ALIGNED"

echo "[6/6] Подпись release..."
if [ ! -f "$KS" ]; then
  keytool -genkeypair -keystore "$KS" -storetype PKCS12 -alias "$KEY_ALIAS" \
    -storepass "$KS_PASS" -keypass "$KEY_PASS" -keyalg RSA -keysize 2048 -validity 10000 \
    -dname "CN=Notes, OU=Notes, O=Notes, C=US" >/dev/null 2>&1
fi
apksigner sign --ks "$KS" --ks-key-alias "$KEY_ALIAS" \
  --ks-pass "pass:$KS_PASS" --key-pass "pass:$KEY_PASS" \
  --out "$APK_FINAL" "$APK_ALIGNED"

apksigner verify --verbose "$APK_FINAL"
echo
ls -lh "$APK_FINAL"
