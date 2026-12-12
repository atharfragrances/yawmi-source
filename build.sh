#!/bin/bash
set -euo pipefail
export JAVA_HOME=/downloads/sdk/jdk-17.0.21.1+2
export PATH="$JAVA_HOME/bin:$PATH"
BT=/downloads/sdk/android-15
PLATFORM=/downloads/sdk/android-35/android.jar
P=/downloads/yawmi-build
KS=$P/keystore/yawmi.jks
PASSFILE=${KS_PASS_FILE:-$P/keystore/.pass}
KEYPASSFILE=${KEY_PASS_FILE:-$PASSFILE}
VC=${VC:-44}
VN=${VN:-44.0}
OUT=${OUT:-$P/yawmi-$VN.apk}
cd "$P"

echo "== clean"
rm -rf build && mkdir -p build/classes build/dex build/gen

echo "== aapt2 compile"
"$BT/aapt2" compile --dir res -o build/res.zip

echo "== aapt2 link"
"$BT/aapt2" link -o build/base.apk \
  -I "$PLATFORM" \
  --manifest AndroidManifest.xml \
  -R build/res.zip \
  -A assets \
  --java build/gen \
  --min-sdk-version 24 --target-sdk-version 35 \
  --version-code $VC --version-name $VN \
  --auto-add-overlay

echo "== javac"
javac -source 8 -target 8 -bootclasspath "$PLATFORM" -classpath "$PLATFORM" \
  -encoding UTF-8 -Xlint:-options -nowarn -d build/classes \
  $(find src -name '*.java') $(find build/gen -name '*.java')

echo "== d8"
"$BT/d8" --release --min-api 24 --lib "$PLATFORM" \
  --output build/dex $(find build/classes -name '*.class')

echo "== package"
cp build/base.apk build/unaligned.apk
zip -q -j build/unaligned.apk build/dex/classes.dex
"$BT/zipalign" -f -p 4 build/unaligned.apk build/aligned.apk

echo "== sign"
if [ -f "$PASSFILE" ]; then
"$BT/apksigner" sign \
  --ks "$KS" --ks-key-alias yawmi \
  --ks-pass "file:$PASSFILE" --key-pass "file:$KEYPASSFILE" \
  --v2-signing-enabled true --v3-signing-enabled true \
  --out "$OUT" build/aligned.apk
echo "== verify"
"$BT/apksigner" verify --min-sdk-version 24 "$OUT" && echo "SIGNATURE OK"
"$BT/apksigner" verify --print-certs "$OUT" | head -8
else
  cp build/aligned.apk "$OUT"
  echo "NO PASS: unsigned build at $OUT"
fi
ls -l "$OUT"
