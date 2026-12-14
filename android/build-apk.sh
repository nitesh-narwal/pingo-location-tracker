#!/usr/bin/env bash
# Builds the Pingo app as a signed APK you can install on an Android phone.
#
#   ./build-apk.sh                              the app asks for your server address the first time
#   ./build-apk.sh https://pingo.example.com    the address is built in, nothing to type on the phone
#
# The result is dist/pingo.apk. Needs a JDK (17 or newer) and the Android SDK (platform 34, build-tools 34.0.0):
# set ANDROID_HOME to the SDK folder. See ../README.md for installing the SDK.
set -euo pipefail
cd "$(dirname "$0")"

server="${1:-}"
if [ -n "$server" ] && ! printf '%s' "$server" | grep -Eq '^[A-Za-z0-9.:/_\[\]-]+$'; then
  echo "That server address has characters that are not allowed. Example: https://pingo.example.com" >&2
  exit 1
fi

export ANDROID_HOME="${ANDROID_HOME:-${ANDROID_SDK_ROOT:-}}"
if [ -z "$ANDROID_HOME" ] || [ ! -d "$ANDROID_HOME" ]; then
  echo "Set ANDROID_HOME to your Android SDK folder (it needs platforms/android-34 and build-tools/34.0.0)." >&2
  exit 1
fi
printf 'sdk.dir=%s\n' "$ANDROID_HOME" > local.properties

# The signing key is made once and never committed. Keep a copy: an update of the app must use the same key.
if [ ! -f keystore/signing.properties ]; then
  command -v keytool >/dev/null || { echo "keytool not found: install a JDK, version 17 or newer." >&2; exit 1; }
  mkdir -p keystore
  pass="$(head -c 48 /dev/urandom | base64 | tr -dc 'A-Za-z0-9' | head -c 24)"
  keytool -genkeypair -keystore keystore/pingo.p12 -storetype PKCS12 -alias pingo \
    -keyalg RSA -keysize 3072 -validity 10000 -dname "CN=Pingo" -storepass "$pass" -keypass "$pass"
  printf 'storeFile=pingo.p12\nstorePassword=%s\nkeyAlias=pingo\nkeyPassword=%s\n' "$pass" "$pass" > keystore/signing.properties
  chmod 600 keystore/signing.properties keystore/pingo.p12
  echo "Made a signing key in android/keystore. Back that folder up."
fi

./gradlew --console=plain -PpingoServer="$server" assembleRelease

mkdir -p dist
cp app/build/outputs/apk/release/app-release.apk dist/pingo.apk
echo
echo "Done: $(pwd)/dist/pingo.apk"
