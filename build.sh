#!/usr/bin/env bash
set -eu
cd "$(dirname "$0")"
TOOLS="${TOOLS:-../sdk/android-15}"
ANDROID="${ANDROID:-../sdk/android-35/android.jar}"
OUT="${OUT:-../output}"
mkdir -p "$OUT"
work=$(mktemp -d "$OUT/job.XXXXXXXX")
mkdir "$work/classes"
"$TOOLS/aapt2" compile --dir res -o "$work/res.zip"
"$TOOLS/aapt2" link -I "$ANDROID" --manifest AndroidManifest.xml --java "$work" -o "$work/app.apk" "$work/res.zip"
java com.sun.tools.javac.Main -source 8 -target 8 -encoding UTF-8 -bootclasspath "$ANDROID:$TOOLS/core-lambda-stubs.jar" -d "$work/classes" "$work"/cn/local/cube/*.java src/cn/local/cube/*.java
"$TOOLS/d8" --min-api 30 --lib "$ANDROID" --output "$work" "$work"/classes/cn/local/cube/*.class
zip -qj "$work/app.apk" "$work/classes.dex"
"$TOOLS/zipalign" -f -P 16 4 "$work/app.apk" "$work/aligned.apk"
if [ ! -f "$OUT/local.p12" ]; then
 keytool -genkeypair -alias local -keystore "$OUT/local.p12" -keyalg RSA -keysize 3072 -validity 7300 -storepass "$SIGN_PASS" -dname "CN=Cube Local"
fi
"$TOOLS/apksigner" sign --ks "$OUT/local.p12" --ks-pass env:SIGN_PASS --out "$OUT/Cube.apk" "$work/aligned.apk"
"$TOOLS/apksigner" verify --verbose "$OUT/Cube.apk"
