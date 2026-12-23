#!/usr/bin/env bash
# Recompila el motor táctil. Solo hace falta si cambias argtouch.c: el resultado ya está en assets/engine.
# Se guarda en base64 para que el proyecto no lleve binarios (GitHub web, AIDE y ZIP los tratan como texto).
# Uso: ANDROID_NDK=/ruta/ndk ./build.sh
set -euo pipefail
cd "$(dirname "$0")"
NDK="${ANDROID_NDK:?Define ANDROID_NDK con la ruta del NDK}"
BIN="$NDK/toolchains/llvm/prebuilt/linux-x86_64/bin"
OUT=../app/src/main/assets/engine
CFLAGS="-O2 -Wall -Wextra -Werror -fPIE -pie -ffunction-sections -fdata-sections -Wl,--gc-sections -Wl,-z,max-page-size=16384 -s"
mkdir -p "$OUT"
build() {
  "$BIN/$2" $CFLAGS argtouch.c -o "/tmp/argtouch-$1" -lm
  base64 -w 76 "/tmp/argtouch-$1" > "$OUT/$1.txt"
  echo "$1: $(stat -c %s "/tmp/argtouch-$1") bytes"
}
build arm64-v8a   aarch64-linux-android30-clang
build armeabi-v7a armv7a-linux-androideabi30-clang
build x86_64      x86_64-linux-android30-clang
