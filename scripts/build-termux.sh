#!/data/data/com.termux/files/usr/bin/bash
set -euo pipefail
cd "$(dirname "$0")/.."

for tool in gradle cargo rustup; do
  command -v "$tool" >/dev/null 2>&1 || {
    echo "Ferramenta ausente: $tool"
    echo "Instale/configure Android SDK + NDK, OpenJDK 17, Gradle e Rust antes de continuar."
    exit 1
  }
done

if [[ -z "${ANDROID_HOME:-}" && -z "${ANDROID_SDK_ROOT:-}" ]]; then
  echo "ANDROID_HOME/ANDROID_SDK_ROOT não definido. O Termux precisa de um Android SDK configurado."
  exit 1
fi

SDK="${ANDROID_HOME:-$ANDROID_SDK_ROOT}"
export ANDROID_HOME="$SDK"
export ANDROID_SDK_ROOT="$SDK"
if [[ -z "${ANDROID_NDK_HOME:-}" ]]; then
  NDK_VERSION="27.2.12479018"
  if [[ -d "$SDK/ndk/$NDK_VERSION" ]]; then
    export ANDROID_NDK_HOME="$SDK/ndk/$NDK_VERSION"
  else
    echo "NDK $NDK_VERSION não encontrado em $SDK/ndk."
    exit 1
  fi
fi

rustup target add armv7-linux-androideabi aarch64-linux-android
if ! command -v cargo-ndk >/dev/null 2>&1; then
  cargo install cargo-ndk
fi

cargo ndk --platform 26 -t armeabi-v7a -t arm64-v8a -o app/src/main/jniLibs build --manifest-path rust-core/Cargo.toml --release
gradle --no-daemon --stacktrace clean assembleDebug

test -f app/build/outputs/apk/debug/app-armeabi-v7a-debug.apk
test -f app/build/outputs/apk/debug/app-arm64-v8a-debug.apk
echo "Build concluído:"
echo " - app/build/outputs/apk/debug/app-armeabi-v7a-debug.apk"
echo " - app/build/outputs/apk/debug/app-arm64-v8a-debug.apk"
