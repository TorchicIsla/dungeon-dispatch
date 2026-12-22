#!/usr/bin/env bash
# Builds the APK. Needs: Linux or macOS, JDK 17, Android SDK 36, NDK 28.2.13676358, CMake 3.22.1, Ninja, zsh, .NET SDK 10,
# and Python 3.14 with lz4, capstone and fonttools. The GitHub workflow installs all of it.
# Usage: scripts/build.sh    -> out/DungeonDispatch-<version>.apk
set -euo pipefail
cd "$(dirname "$0")/.."
ROOT=$PWD; source upstream.env
: "${ANDROID_NDK_HOME:?Set ANDROID_NDK_HOME to NDK 28.2.13676358}"
SRC=$ROOT/work/source; STAGE=${STAGE_DIR:-$ROOT/work/ondevice}
[ -f "$SRC/android/app/build.gradle" ] || scripts/prepare.sh
# The tools that convert the game on the device (Python, the shader translator, SPIR-V checker). Slow, so a finished set is kept.
if [ ! -f "$STAGE/.done-$UPSTREAM_COMMIT" ]; then
  rm -rf "$STAGE"; mkdir -p "$STAGE"
  # A home folder of its own: the runtime's script stops if a library names the builder's home folder, and on GitHub the source lies inside it.
  mkdir -p "$ROOT/work/home"
  HOME="$ROOT/work/home" zsh "$SRC/peanuts/scripts/ondevice-stage.sh" "$STAGE" all
  touch "$STAGE/.done-$UPSTREAM_COMMIT"
fi
# The runtime's own version is kept inside the app: its converted-game checks compare against it.
RUNTIME_VERSION=$(tr -d '[:space:]' < "$SRC/peanuts/VERSION")
cd "$SRC/android/app"
./gradlew apk --stacktrace \
  -PnxGames="$TITLE_ID" -PnxApp=peanuts -PnxAppId="$APP_ID" -PnxLabel="$APP_NAME" \
  -PnxVersion="$RUNTIME_VERSION" -PnxPackStage="$STAGE/stage"
mkdir -p "$ROOT/out"
cp out/nxnative-android-peanuts.apk "$ROOT/out/DungeonDispatch-$APP_VERSION.apk"
(cd "$ROOT/out" && sha256sum "DungeonDispatch-$APP_VERSION.apk" | tee "DungeonDispatch-$APP_VERSION.apk.sha256")
