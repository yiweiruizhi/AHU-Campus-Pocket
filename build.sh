#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")"
: "${ANDROID_JAR:?Set ANDROID_JAR to the platform android.jar}"
: "${BUILD_TOOLS:?Set BUILD_TOOLS to Android build-tools directory}"

: "${R8_JAR:?Set R8_JAR to R8 jar}"
rm -rf build/classes
mkdir -p build/classes signing release
umask 077
javac -source 8 -target 8 -encoding UTF-8 -g:none -bootclasspath "$ANDROID_JAR:$BUILD_TOOLS/core-lambda-stubs.jar" -d build/classes app/src/cn/campus/pocket/*.java
python3 - <<'PY'
from pathlib import Path
import zipfile
with zipfile.ZipFile('build/classes.jar','w') as z:
 for p in Path('build/classes').rglob('*.class'):z.write(p,str(p.relative_to('build/classes')))
PY
java -cp "$R8_JAR" com.android.tools.r8.D8 --min-api 26 --lib "$ANDROID_JAR" --output build build/classes.jar
"$BUILD_TOOLS/aapt" package -f -M app/AndroidManifest.xml -S app/res -A app/assets -I "$ANDROID_JAR" -F build/unsigned.apk
python3 - <<'PY'
import zipfile
with zipfile.ZipFile('build/unsigned.apk','a',compression=zipfile.ZIP_DEFLATED) as z:z.write('build/classes.dex','classes.dex')
PY
"$BUILD_TOOLS/zipalign" -f -p 4 build/unsigned.apk build/aligned.apk
# Independent development identity, never the production key.
if [[ ! -f signing/debug.p12 ]]; then
  keytool -genkeypair -storetype PKCS12 -keystore signing/debug.p12 -alias androiddebugkey \
    -storepass android -keypass android -keyalg RSA -keysize 2048 -validity 10000 -dname "CN=Android Debug"
fi
java -jar "$BUILD_TOOLS/lib/apksigner.jar" sign --ks signing/debug.p12 --ks-pass pass:android --ks-key-alias androiddebugkey --out release/ahu-debug.apk build/aligned.apk
java -jar "$BUILD_TOOLS/lib/apksigner.jar" verify --verbose release/ahu-debug.apk
