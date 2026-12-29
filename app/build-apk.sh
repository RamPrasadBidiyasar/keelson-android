#!/usr/bin/env bash
#
# Builds the Keelson APK with Maven and copies it to dist/Keelson.apk.
#
# Usage: ./build-apk.sh [--install] [--skip-tests] [--yes]
#   --install      install the APK on a connected phone with adb afterwards
#   --skip-tests   skip the unit tests
#   --yes          if the Android SDK is missing, install it without asking
#
# The APK is a release build (not debuggable), signed with a key created on first use in ~/.config/keelson.

set -euo pipefail
cd "$(dirname "$0")"

INSTALL=0
SKIP_TESTS=0
ASSUME_YES=0
for arg in "$@"; do
  case "$arg" in
    --install) INSTALL=1 ;;
    --skip-tests) SKIP_TESTS=1 ;;
    --yes|-y) ASSUME_YES=1 ;;
    -h|--help) sed -n '2,11p' "$0"; exit 0 ;;
    *) echo "Unknown option: $arg" >&2; exit 1 ;;
  esac
done

case "$(uname -s)" in
  Darwin)
    DEFAULT_SDK="$HOME/Library/Android/sdk"
    if [[ -d "/opt/homebrew/bin" ]]; then
      export PATH="/opt/homebrew/bin:$PATH"
    fi
    ;;
  *)      DEFAULT_SDK="$HOME/Android/Sdk" ;;
esac
export ANDROID_HOME="${ANDROID_HOME:-$DEFAULT_SDK}"
export ANDROID_SDK_ROOT="$ANDROID_HOME"

if [[ -z "${JAVA_HOME:-}" && -x /usr/libexec/java_home ]]; then
  export JAVA_HOME="$(/usr/libexec/java_home 2>/dev/null || true)"
fi

command -v java >/dev/null || { echo "Java (JDK 11+) is required." >&2; exit 1; }
command -v mvn >/dev/null || { echo "Maven is required (https://maven.apache.org)." >&2; exit 1; }

if [[ ! -d "$ANDROID_HOME/platforms/android-30" || ! -d "$ANDROID_HOME/build-tools/30.0.3" ]]; then
  echo "Android SDK pieces are missing in $ANDROID_HOME"
  exit 1
fi

PLATFORM=30
ANDROID_JAR="$ANDROID_HOME/platforms/android-$PLATFORM/android.jar"
LOCAL_COPY="$HOME/.m2/repository/com/google/android/android/$PLATFORM/android-$PLATFORM.jar"
if [[ ! -f "$LOCAL_COPY" ]]; then
  echo "==> Installing android.jar (platform $PLATFORM) into the local Maven repository"
  mvn -B -q install:install-file -Dfile="$ANDROID_JAR" -DgroupId=com.google.android \
    -DartifactId=android -Dversion="$PLATFORM" -Dpackaging=jar -DgeneratePom=true
fi

MVN_ARGS=(-B clean package)
[[ $SKIP_TESTS -eq 1 ]] && MVN_ARGS+=(-DskipTests)

echo "==> mvn ${MVN_ARGS[*]}"
mvn "${MVN_ARGS[@]}"

BUILD_TOOLS="$ANDROID_HOME/build-tools/30.0.3"
KEY_DIR="${KEELSON_KEY_DIR:-$HOME/.config/keelson}"
KEYSTORE="$KEY_DIR/keelson.keystore"
PASS_FILE="$KEY_DIR/keelson.password"
if [[ ! -f "$KEYSTORE" ]]; then
  echo "==> Creating your signing key in $KEY_DIR"
  mkdir -p "$KEY_DIR"
  chmod 700 "$KEY_DIR"
  openssl rand -hex 16 > "$PASS_FILE"
  chmod 600 "$PASS_FILE"
  keytool -genkeypair -keystore "$KEYSTORE" -storepass "$(cat "$PASS_FILE")" \
    -keypass "$(cat "$PASS_FILE")" -alias keelson -dname "CN=Keelson,O=Personal,C=US" \
    -keyalg RSA -keysize 2048 -validity 10000 >/dev/null
  chmod 600 "$KEYSTORE"
fi

echo "==> Aligning and signing APK"
UNALIGNED="target/keelson.apk"
ALIGNED="target/keelson-aligned.apk"
FINAL="dist/Keelson.apk"

mkdir -p dist
rm -f "$ALIGNED" "$FINAL"
"$BUILD_TOOLS/zipalign" -p 4 "$UNALIGNED" "$ALIGNED"
"$BUILD_TOOLS/apksigner" sign \
  --ks "$KEYSTORE" \
  --ks-pass "file:$PASS_FILE" \
  --ks-key-alias keelson \
  --out "$FINAL" \
  "$ALIGNED"

rm -f "$ALIGNED"
echo
echo "APK ready: $(pwd)/$FINAL ($(du -h "$FINAL" | cut -f1 | tr -d ' '))"

if [[ $INSTALL -eq 1 ]]; then
  echo "==> Installing on device"
  "$ANDROID_HOME/platform-tools/adb" install -r "$FINAL"
fi
