#!/bin/bash
# Build without Gradle: aapt2 -> javac -> d8 -> zipalign -> apksigner (debug key).
# ./build.sh          build build/am-lich.apk
# ./build.sh install  build and install
# ./build.sh tg       build and send to Telegram
set -euo pipefail
cd "$(dirname "$0")"

SDK="${ANDROID_HOME:-$HOME/Library/Android/sdk}"
BT="$SDK/build-tools/35.0.1"
JAR="$SDK/platforms/android-35/android.jar"
OUT=build

rm -rf "$OUT" && mkdir -p "$OUT/res" "$OUT/gen" "$OUT/classes" "$OUT/dex"

"$BT/aapt2" compile --dir src/main/res -o "$OUT/res/res.zip"
"$BT/aapt2" link -I "$JAR" --manifest src/main/AndroidManifest.xml \
    --java "$OUT/gen" -o "$OUT/unsigned.apk" "$OUT/res/res.zip"

javac --release 11 -classpath "$JAR" -d "$OUT/classes" \
    $(find src/main/java "$OUT/gen" -name '*.java')

"$BT/d8" --min-api 26 --lib "$JAR" --output "$OUT/dex" $(find "$OUT/classes" -name '*.class')
(cd "$OUT/dex" && zip -q ../unsigned.apk classes.dex)

"$BT/zipalign" -f 4 "$OUT/unsigned.apk" "$OUT/aligned.apk"
"$BT/apksigner" sign --ks "$HOME/.android/debug.keystore" --ks-pass pass:android \
    --out "$OUT/am-lich.apk" "$OUT/aligned.apk"
echo "Built $OUT/am-lich.apk"

if [[ "${1:-}" == install ]]; then
    adb install -r "$OUT/am-lich.apk"
    echo "Installed"
fi

# ./build.sh tg  build and send the APK to Telegram Saved Messages (tdl, see
# pokemon-unbound/frontend/scripts/push-apk.sh for setup)
if [[ "${1:-}" == tg ]]; then
    tdl up -p "$OUT/am-lich.apk" --caption "\"<code>\"+FileName+\"</code> · $(date '+%Y-%m-%d %H:%M:%S')\""
fi
