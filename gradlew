#!/usr/bin/env sh
# Lightweight Gradle launcher for this repository. It uses an installed Gradle
# when available, otherwise downloads the pinned distribution on first run.
set -eu
VERSION="8.13"
if command -v gradle >/dev/null 2>&1; then
  if gradle --version 2>/dev/null | grep -q "Gradle $VERSION"; then
    exec gradle "$@"
  fi
fi
GH="${GRADLE_USER_HOME:-$HOME/.gradle}"
DIST="$GH/pulsix-wrapper/gradle-$VERSION"
if [ ! -x "$DIST/bin/gradle" ]; then
  mkdir -p "$GH/pulsix-wrapper"
  ZIP="$GH/pulsix-wrapper/gradle-$VERSION-bin.zip"
  echo "Gradle $VERSION is not installed; downloading it now..."
  if command -v curl >/dev/null 2>&1; then
    curl -fL "https://services.gradle.org/distributions/gradle-$VERSION-bin.zip" -o "$ZIP"
  elif command -v wget >/dev/null 2>&1; then
    wget -O "$ZIP" "https://services.gradle.org/distributions/gradle-$VERSION-bin.zip"
  else
    echo "Install curl or wget, then run this command again." >&2
    exit 1
  fi
  unzip -q -o "$ZIP" -d "$GH/pulsix-wrapper"
  rm -f "$ZIP"
fi
exec "$DIST/bin/gradle" "$@"
