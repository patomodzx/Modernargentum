#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")"
: "${ANDROID_NDK_HOME:?Configura ANDROID_NDK_HOME, por ejemplo NDK 26.3.11579264}"
tools="$ANDROID_NDK_HOME/toolchains/llvm/prebuilt/${NDK_HOST:-linux-x86_64}/bin"
for pair in arm64-v8a:aarch64-linux-android23 armeabi-v7a:armv7a-linux-androideabi23; do
  abi=${pair%%:*}
  dest="../app/src/main/jniLibs/$abi/libargtouch.so"
  mkdir -p "$(dirname "$dest")"
  "$tools/${pair##*:}-clang" -O2 -Wall -Werror -fPIE -pie -Wl,-z,max-page-size=16384 -Wl,-z,relro,-z,now -s -o "$dest" argtouch.c argtouch_core.c -lm
  "$tools/llvm-readelf" -h "$dest" | grep -E 'Class:|Machine:'
done
