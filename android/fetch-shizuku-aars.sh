#!/bin/sh
# Descarga los AAR oficiales de Shizuku para compilar SIN internet en AIDE PLUS.
set -e
cd "$(dirname "$0")/app/libs"
BASE=https://repo1.maven.org/maven2
for A in api/13.1.5/api-13.1.5.aar provider/13.1.5/provider-13.1.5.aar aidl/13.1.5/aidl-13.1.5.aar shared/13.1.5/shared-13.1.5.aar; do
  curl -fL -O "$BASE/dev/rikka/shizuku/$A"
done
curl -fL -O "https://dl.google.com/dl/android/maven2/androidx/annotation/annotation/1.3.0/annotation-1.3.0.jar"
echo "AARs listos. En AIDE PLUS: Importar proyecto -> android/ -> Build -> APK"
