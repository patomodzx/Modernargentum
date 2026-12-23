#!/usr/bin/env bash
# Compila el motor táctil para Android (arm64 + armv7) y lo deja como libargtouch.so en jniLibs.
# Requiere el NDK:  sdkmanager "ndk;26.3.11579264"     Uso: ./build-native.sh
set -e
NDK="${ANDROID_NDK:-${ANDROID_HOME:-$HOME/Android/Sdk}/ndk/26.3.11579264}"
BIN="$NDK/toolchains/llvm/prebuilt/linux-x86_64/bin"
HERE="$(cd "$(dirname "$0")" && pwd)"
OUT="$HERE/../app/src/main/jniLibs"
for pair in "arm64-v8a:aarch64-linux-android23" "armeabi-v7a:armv7a-linux-androideabi23"; do
  abi="${pair%%:*}"; tgt="${pair##*:}"; mkdir -p "$OUT/$abi"
  "$BIN/${tgt}-clang" -O2 -fPIE -pie -Wall -Wno-misleading-indentation -o "$OUT/$abi/libargtouch.so" "$HERE/argtouch.c" "$HERE/argtouch_core.c" -lm
  "$BIN/llvm-strip" "$OUT/$abi/libargtouch.so"
  echo "$abi → $(stat -c%s "$OUT/$abi/libargtouch.so") bytes"
done
