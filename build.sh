#!/bin/bash
set -eu
cd "$(dirname "$0")"
: "${JAVA_HOME:?JDK 17 required}"
: "${ANDROID_SDK_ROOT:?Android SDK required}"
sdk="$ANDROID_SDK_ROOT"
bt="$sdk/build-tools/${BUILD_TOOLS:-36.0.0}"
export PATH="$JAVA_HOME/bin:$bt:$PATH"
J="$sdk/platforms/android-35/android.jar"
K="${GTVPM_SIGNING_DIR:-$PWD/protected-signing}"
if test "${UNSIGNED:-0}" != 1; then
test -s "$K/gtvpm.p12" && test -s "$K/pass" || { echo "Missing signing files." >&2; exit 1; }
fi
out=$(mktemp -d "$PWD/build.XXXXXX")
mkdir "$out/assets"
revision=${GTVPM_REVISION:-$(git rev-parse --short=12 HEAD 2>/dev/null || echo dev)}
[[ "$revision" = dev || "$revision" =~ ^[0-9a-f]{12,40}$ ]] || exit 1
printf '%s' "$revision" > "$out/assets/revision.txt"
unzip -q "$bt/lib/apksigner.jar" 'com/android/apksig/*' -d "$out/lib"
jar cf "$out/apksig.jar" -C "$out/lib" .
compile(){
 local m=$1
 shift
 mkdir -p "$out/$m/classes" "$out/$m/dex"
 javac -encoding UTF-8 -source 8 -target 8 -Xlint:-options -classpath "$J:$out/apksig.jar" -d "$out/$m/classes" "$m"/*.java
 (cd "$out/$m/classes"; jar cf ../code.jar .)
 d8 --min-api 26 --lib "$J" --output "$out/$m/dex" "$out/$m/code.jar" "$@"
}
compile helper
aapt2 link -I "$J" --manifest helper/AndroidManifest.xml -o "$out/template.apk"
unzip -p "$out/template.apk" AndroidManifest.xml > "$out/assets/manifest.bin"
cp "$out/helper/dex/classes.dex" "$out/assets/helper.bin"
if test "${TEMPLATE_ONLY:-}" = 1; then echo "$out"; exit 0; fi
compile manager "$out/apksig.jar"
aapt2 compile --dir manager/res -o "$out/res.zip"
aapt2 link -I "$J" --manifest manager/AndroidManifest.xml -A "$out/assets" -o "$out/raw.apk" "$out/res.zip"
zip -qj "$out/raw.apk" "$out/manager/dex/classes.dex"
zipalign -P 16 4 "$out/raw.apk" "$out/aligned.apk"
if test "${UNSIGNED:-0}" = 1; then echo "$out/aligned.apk"; exit 0; fi
apksigner sign --ks "$K/gtvpm.p12" --ks-pass "file:$K/pass" --out "$out/GTVPM.apk" "$out/aligned.apk"
apksigner verify "$out/GTVPM.apk"
echo "$out/GTVPM.apk"
