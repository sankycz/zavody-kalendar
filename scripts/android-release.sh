#!/bin/bash
# Release build Android appky (podepsané APK pro stažení z webu).
#   scripts/android-release.sh            jen build a kontrola podpisu
#   scripts/android-release.sh --upload   navíc nahraje APK do R2 (zavody-kalendar-downloads)
#   scripts/android-release.sh play       podepsané AAB pro Google Play
# Klíč: ~/zavody-kalendar-keys/zavodyaut-release.jks (ZÁLOHOVAT! bez něj nejde vydat aktualizaci),
# heslo: Klíčenka macOS, položka „zavodyaut-release-keystore“ (účet zavodyaut-android).
# První klíč: scripts/android-release.sh --create-key
# Výstup: android/app/build/outputs/apk/release/app-release.apk, nebo …/bundle/release/app-release.aab
set -euo pipefail
cd "$(dirname "$0")/.."

export ANDROID_HOME="${ANDROID_HOME:-$HOME/Library/Android/sdk}"
# AGP 9 potřebuje JDK 17+ (brew install openjdk@21).
export JAVA_HOME="${JAVA_HOME:-/opt/homebrew/opt/openjdk@21/libexec/openjdk.jdk/Contents/Home}"
export ZA_KEYSTORE_PATH="${ZA_KEYSTORE_PATH:-$HOME/zavody-kalendar-keys/zavodyaut-release.jks}"
export ZA_KEY_ALIAS="${ZA_KEY_ALIAS:-zavodyaut}"

if [[ "${1:-}" == "--create-key" ]]; then
  [[ -e "$ZA_KEYSTORE_PATH" ]] && { echo "Klíč už existuje: $ZA_KEYSTORE_PATH" >&2; exit 1; }
  mkdir -p "$(dirname "$ZA_KEYSTORE_PATH")"
  PASS="$(openssl rand -base64 24)"
  security add-generic-password -a zavodyaut-android -s zavodyaut-release-keystore -w "$PASS"
  "$JAVA_HOME/bin/keytool" -genkeypair -v -keystore "$ZA_KEYSTORE_PATH" -alias "$ZA_KEY_ALIAS" \
    -keyalg RSA -keysize 4096 -validity 36500 -storepass "$PASS" -keypass "$PASS" \
    -dname "CN=Zavody aut, C=CZ"
  "$JAVA_HOME/bin/keytool" -list -v -keystore "$ZA_KEYSTORE_PATH" -alias "$ZA_KEY_ALIAS" -storepass "$PASS" | grep "SHA256:"
  echo "Hotovo. Klíč zálohujte (spolu s heslem z Klíčenky) mimo tento počítač."
  exit 0
fi

ZA_KEYSTORE_PASSWORD="$(security find-generic-password -a zavodyaut-android -s zavodyaut-release-keystore -w)"
export ZA_KEYSTORE_PASSWORD

if [[ "${1:-}" == "play" ]]; then
  (cd android && ./gradlew bundleRelease --console=plain -q)
  AAB=android/app/build/outputs/bundle/release/app-release.aab
  "$JAVA_HOME/bin/keytool" -printcert -jarfile "$AAB" | grep -E "SHA256:"
  ls -lh "$AAB"
  exit 0
fi

(cd android && ./gradlew assembleRelease --console=plain -q)

APK=android/app/build/outputs/apk/release/app-release.apk
APKSIGNER="$(ls -d "$ANDROID_HOME"/build-tools/*/ | sort -V | tail -1)apksigner"
"$APKSIGNER" verify --print-certs "$APK" | grep -E "Signer #1 certificate (DN|SHA-256)"
ls -lh "$APK"

if [[ "${1:-}" == "--upload" ]]; then
  npx wrangler r2 object put zavody-kalendar-downloads/zavody-aut.apk --file "$APK" \
    --content-type application/vnd.android.package-archive --remote
fi
