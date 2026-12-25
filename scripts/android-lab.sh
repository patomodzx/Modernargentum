#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."
: "${ANDROID_HOME:?Configura ANDROID_HOME con SDK 34 y build-tools 34.0.0}"
export ANDROID_NDK_HOME="${ANDROID_NDK_HOME:-$ANDROID_HOME/ndk/26.3.11579264}"
tmpdir=$(mktemp -d)
trap 'rm -rf "$tmpdir"' EXIT
node --experimental-strip-types --test tests/*.test.mjs
node --experimental-strip-types scripts/pack-android.mjs
gcc -Wall -Werror -O2 -o "$tmpdir/core" android/native/test_core.c android/native/argtouch_core.c -lm
"$tmpdir/core"
bash android/native/build-native.sh
(cd android && bash gradlew --no-daemon --max-workers=2 -Pkotlin.compiler.execution.strategy=in-process :app:testDebugUnitTest :app:lintDebug :app:assembleLab)
apk=android/app/build/outputs/apk/lab/app-lab.apk
tools="$ANDROID_HOME/build-tools/34.0.0"
"$tools/apksigner" verify "$apk"
"$tools/zipalign" -c 4 "$apk"
mkdir -p public/downloads
cp "$apk" public/downloads/ARGENTUM-1.4.apk
printf 'APK verificada: public/downloads/ARGENTUM-1.4.apk\n'
