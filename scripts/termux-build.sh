#!/data/data/com.termux/files/usr/bin/bash
set -euo pipefail

# Best-effort native Termux build bootstrap for supported Termux repositories.
# The GitHub Actions workflow remains the fallback if a package or SDK tool is
# unavailable on a particular phone/architecture.

if [[ -z "${PREFIX:-}" || ! -d "$PREFIX" ]]; then
  echo "Run this script inside the Termux app."
  exit 1
fi

pkg update
pkg install -y openjdk-21 android-sdk android-tools aapt2 d8 apksigner zipalign curl unzip

export JAVA_HOME="${JAVA_HOME:-$PREFIX/lib/jvm/java-21-openjdk}"
export ANDROID_HOME="${ANDROID_HOME:-$PREFIX/opt/android-sdk}"
export ANDROID_SDK_ROOT="$ANDROID_HOME"
export PATH="$ANDROID_HOME/platform-tools:$ANDROID_HOME/build-tools/36.1.0:$PREFIX/bin:$PATH"

if [[ ! -d "$ANDROID_HOME/platforms/android-36" ]]; then
  SDKMANAGER="$(find "$ANDROID_HOME/cmdline-tools" -type f -name sdkmanager 2>/dev/null | head -n 1 || true)"
  if [[ -z "$SDKMANAGER" ]]; then
    echo "Could not find sdkmanager under $ANDROID_HOME/cmdline-tools. Install the Termux android-sdk package or use GitHub Actions."
    exit 1
  fi
  command -v termux-fix-shebang >/dev/null 2>&1 && termux-fix-shebang "$SDKMANAGER" || true
  yes | "$SDKMANAGER" --sdk_root="$ANDROID_HOME" --licenses || true
  yes | "$SDKMANAGER" --sdk_root="$ANDROID_HOME" "platforms;android-36" "build-tools;36.1.0" || true
  if [[ ! -d "$ANDROID_HOME/platforms/android-36" ]]; then
    echo "Android API 36 did not install; use the GitHub Actions build path."
    exit 1
  fi
fi

# The Maven AAPT2 binary is generally built for desktop Linux/glibc. Point AGP
# at Termux's native Bionic-linked AAPT2 instead.
if command -v aapt2 >/dev/null 2>&1; then
  mkdir -p "$HOME/.gradle"
  touch "$HOME/.gradle/gradle.properties"
  grep -v '^android.aapt2FromMavenOverride=' "$HOME/.gradle/gradle.properties" > "$HOME/.gradle/gradle.properties.tmp" || true
  mv "$HOME/.gradle/gradle.properties.tmp" "$HOME/.gradle/gradle.properties"
  printf '\nandroid.aapt2FromMavenOverride=%s\n' "$(command -v aapt2)" >> "$HOME/.gradle/gradle.properties"
else
  echo "Termux aapt2 binary is missing. Install the Termux aapt2 package."
  exit 1
fi

# Keep the SDK tool directory discoverable by Android Gradle Plugin.
mkdir -p "$ANDROID_HOME/build-tools/36.1.0"
for tool in aapt2 d8 apksigner zipalign; do
  if command -v "$tool" >/dev/null 2>&1; then
    ln -sf "$(command -v "$tool")" "$ANDROID_HOME/build-tools/36.1.0/$tool"
  fi
done

java -version
echo "Building PULSIX on-device with the Termux toolchain..."
./gradlew --no-daemon assembleDebug
echo "Build complete: app/build/outputs/apk/debug/app-debug.apk"
