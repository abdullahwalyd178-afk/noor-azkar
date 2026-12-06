#!/usr/bin/env bash
# Noor Azkar build script (plain SDK tools, no Gradle).
#
# Usage:   ANDROID_SDK_ROOT=/path/to/sdk ./build.sh <versionCode> <versionName>
# Env:     ANDROID_SDK_ROOT (or ANDROID_HOME)  required
#          JAVA_HOME                           optional (JDK 17 recommended; otherwise javac from PATH)
#          BUILD_TOOLS_VERSION                 optional (default: newest installed)
#          ANDROID_PLATFORM                    optional (default: android-34)
#          OUT_DIR                             optional (default: ./build)
#          BUILD_MODE                          debug (default) | unsigned | release
#          release mode needs: KEYSTORE (path to YOUR keystore), KS_PASS, KEY_ALIAS; optional KEY_PASS
# The script NEVER generates or replaces a release key. Debug mode uses a throw-away debug key in $OUT_DIR.
set -euo pipefail

ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
die() { echo "BUILD FAILED: $*" >&2; exit 1; }

VERSION_CODE="${1:-}"; VERSION_NAME="${2:-}"
[[ "$VERSION_CODE" =~ ^[0-9]+$ ]] || die "usage: build.sh <versionCode:int> <versionName>"
[[ "$VERSION_NAME" =~ ^[0-9A-Za-z._-]+$ ]] || die "invalid versionName '$VERSION_NAME'"

SDK="${ANDROID_SDK_ROOT:-${ANDROID_HOME:-}}"
[[ -n "$SDK" && -d "$SDK" ]] || die "set ANDROID_SDK_ROOT to an Android SDK directory"
BT_VER="${BUILD_TOOLS_VERSION:-$(ls "$SDK/build-tools" 2>/dev/null | sort -V | tail -1)}"
BT="$SDK/build-tools/$BT_VER"
[[ -x "$BT/aapt2" && -x "$BT/d8" && -x "$BT/apksigner" && -x "$BT/zipalign" ]] || die "build-tools '$BT_VER' incomplete under $SDK/build-tools"
PLATFORM="${ANDROID_PLATFORM:-android-34}"
AJ="$SDK/platforms/$PLATFORM/android.jar"
[[ -f "$AJ" ]] || die "missing $AJ (install platforms;$PLATFORM)"

if [[ -n "${JAVA_HOME:-}" ]]; then JAVAC="$JAVA_HOME/bin/javac"; KEYTOOL="$JAVA_HOME/bin/keytool"; else JAVAC="$(command -v javac || echo "")"; KEYTOOL="$(command -v keytool || echo "")"; fi
[[ -x "$JAVAC" ]] || die "javac not found (set JAVA_HOME to a JDK 17)"
command -v zip >/dev/null || die "zip not found"
command -v unzip >/dev/null || die "unzip not found"

MODE="${BUILD_MODE:-debug}"
OUT="${OUT_DIR:-$ROOT/build}"
case "$MODE" in debug|unsigned|release) ;; *) die "BUILD_MODE must be debug, unsigned or release";; esac
if [[ "$MODE" == release ]]; then
  [[ -n "${KEYSTORE:-}" && -f "${KEYSTORE:-}" ]] || die "release mode needs KEYSTORE=<existing keystore file>; this script never creates a release key"
  [[ -n "${KS_PASS:-}" && -n "${KEY_ALIAS:-}" ]] || die "release mode needs KS_PASS and KEY_ALIAS"
fi

LOGS="$OUT/logs"; WORK="$OUT/work"
rm -rf "$WORK"; mkdir -p "$LOGS" "$WORK/cls" "$WORK/gen" "$WORK/dex"
run() { local name="$1"; shift; echo "== $name"; if ! "$@" >"$LOGS/$name.log" 2>&1; then echo "---- $name failed, log:" >&2; cat "$LOGS/$name.log" >&2; die "$name failed (see $LOGS/$name.log)"; fi; }

SRC="$ROOT/app/src"
mapfile -t JAVA_FILES < <(find "$SRC" -name '*.java' | sort)
[[ ${#JAVA_FILES[@]} -gt 0 ]] || die "no Java sources under $SRC"

# Stage the Salatuk city database (218,034 cities) into the packaged assets.
# The repository keeps the gzipped copy under data/salatuk/database; the app reads it from
# assets/salatuk/SalatukDB.db.gz and gunzips it into internal storage on first search.
SAL_DB="$ROOT/data/salatuk/database/SalatukDB.db.gz"
[[ -f "$SAL_DB" ]] || die "missing $SAL_DB (the city database must be bundled; do not build without it)"
mkdir -p "$ROOT/app/assets/salatuk"
cp -f "$SAL_DB" "$ROOT/app/assets/salatuk/SalatukDB.db.gz"

# Stage the mushaf assets: the glyph database, the 604 page fonts (zipped) and the marker face.
WAHY="$ROOT/data/wahy"
[[ -f "$WAHY/quran_glyphs.db" ]] || die "missing $WAHY/quran_glyphs.db (the mushaf pages must be bundled)"
[[ -f "$WAHY/qcf4_fonts.zip" ]] || die "missing $WAHY/qcf4_fonts.zip (the mushaf page fonts must be bundled)"
mkdir -p "$ROOT/app/assets/wahy"
cp -f "$WAHY/quran_glyphs.db" "$ROOT/app/assets/wahy/quran_glyphs.db"
cp -f "$WAHY/qcf4_fonts.zip" "$ROOT/app/assets/wahy/qcf4_fonts.zip"
cp -f "$WAHY/qcf4_bsml.ttf" "$ROOT/app/assets/wahy/qcf4_bsml.ttf"

# Stage the Wahy Quran database for per-word recitation timings (TB_Word.<reciter>_timing).
# QuranWordInfo copies it into internal storage on first use and opens it read-only.
# TB_RecitationTimings and TB_Word_Info in this database are EMPTY (0 rows) and are not used.
[[ -f "$WAHY/The_Holy_Quran.db" ]] || die "missing $WAHY/The_Holy_Quran.db (word timings must be bundled)"
cp -f "$WAHY/The_Holy_Quran.db" "$ROOT/app/assets/wahy/The_Holy_Quran.db"

# Stage the TajweedMate course assets (the owner asked for the model and its audio to ship).
# The packaged copy under app/assets/tj is gitignored, so a clean clone used to build an APK with
# no lesson audio at all while ClipMap.java still pointed at tj/course/*.mp3 and tj/mem/*.m4a.
# Everything is staged here from files the repository actually tracks.
TJ="$ROOT/data/tajweed"
TJ_MODEL="$ROOT/app/src/main/assets/tajweedmate.tflite"
[[ -f "$TJ_MODEL" ]] || die "missing $TJ_MODEL (the TajweedMate model must be bundled)"
[[ -f "$TJ/texts/vocabulary.txt" ]] || die "missing $TJ/texts/vocabulary.txt (the model vocabulary must be bundled)"
mkdir -p "$ROOT/app/assets/tj/course" "$ROOT/app/assets/tj/mem" "$ROOT/app/assets/tj/model"
cp -f "$TJ_MODEL" "$ROOT/app/assets/tj/model/tajweedmate.tflite"
cp -f "$TJ/texts/vocabulary.txt" "$ROOT/app/assets/tj/model/vocabulary.txt"
if [[ -d "$TJ/audio" ]]; then
  find "$TJ/audio" -maxdepth 1 -name '*.mp3' -exec cp -f {} "$ROOT/app/assets/tj/course/" \;
  find "$TJ/audio" -maxdepth 1 -name '*.m4a' -exec cp -f {} "$ROOT/app/assets/tj/mem/" \;
else
  die "missing $TJ/audio (the lesson audio must be bundled)"
fi
# data/tajweed/kk.pdf is gitignored (12 MB), so a clean clone does not have it. The book screen
# then says the file is not in this build instead of failing; staging it when it is there keeps the
# owner's local build identical to what he tested.
if [[ -f "$TJ/kk.pdf" ]]; then
  cp -f "$TJ/kk.pdf" "$ROOT/app/assets/tj/kk.pdf"
else
  echo "note: $TJ/kk.pdf is not in this checkout; the tajweed book PDF will not be in this APK"
fi
[[ -f "$TJ/texts/aboutTajweed.txt" ]] && cp -f "$TJ/texts/aboutTajweed.txt" "$ROOT/app/assets/tj/aboutTajweed.txt"

run aapt2-compile "$BT/aapt2" compile --dir "$ROOT/app/res" -o "$WORK/res.zip"
run aapt2-link "$BT/aapt2" link -o "$WORK/base.apk" -I "$AJ" -A "$ROOT/app/assets" --manifest "$ROOT/app/AndroidManifest.xml" \
  --min-sdk-version 26 --target-sdk-version 33 --version-code "$VERSION_CODE" --version-name "$VERSION_NAME" --java "$WORK/gen" "$WORK/res.zip"
RJAVA="$(find "$WORK/gen" -name R.java)"; [[ -n "$RJAVA" ]] || die "aapt2 did not generate R.java"
run javac "$JAVAC" -encoding UTF-8 -source 8 -target 8 -Xlint:-options -cp "$AJ" -d "$WORK/cls" "${JAVA_FILES[@]}" "$RJAVA"

# every source file must have produced its class (a single class existing proves nothing)
MISSING=0
for f in "${JAVA_FILES[@]}"; do
  rel="${f#$SRC/}"; c="$WORK/cls/${rel%.java}.class"
  [[ -f "$c" ]] || { echo "missing class for $rel" >&2; MISSING=1; }
done
[[ $MISSING -eq 0 ]] || die "some classes were not produced"
mapfile -t CLASSES < <(find "$WORK/cls" -name '*.class' | sort)
run d8 "$BT/d8" --lib "$AJ" --min-api 26 --output "$WORK/dex" "${CLASSES[@]}"
[[ -f "$WORK/dex/classes.dex" ]] || die "d8 produced no classes.dex"

cp "$WORK/base.apk" "$WORK/unsigned.apk"
( cd "$WORK/dex" && zip -q "$WORK/unsigned.apk" classes.dex )
run zipalign "$BT/zipalign" -f 4 "$WORK/unsigned.apk" "$WORK/aligned.apk"

APK="$OUT/NoorAzkar-$MODE-v$VERSION_CODE.apk"
case "$MODE" in
  unsigned) cp "$WORK/aligned.apk" "$APK" ;;
  debug)
    DK="$OUT/debug.keystore"
    if [[ ! -f "$DK" ]]; then
      [[ -x "$KEYTOOL" ]] || die "keytool not found"
      run keytool "$KEYTOOL" -genkeypair -keystore "$DK" -storepass android -keypass android -alias androiddebugkey -keyalg RSA -keysize 2048 -validity 10000 -dname "CN=Android Debug,O=Android,C=US"
    fi
    run apksigner-sign "$BT/apksigner" sign --ks "$DK" --ks-pass pass:android --key-pass pass:android --ks-key-alias androiddebugkey --out "$APK" "$WORK/aligned.apk" ;;
  release)
    KP=(); [[ -n "${KEY_PASS:-}" ]] && KP=(--key-pass env:KEY_PASS)
    export KS_PASS
    run apksigner-sign "$BT/apksigner" sign --ks "$KEYSTORE" --ks-pass env:KS_PASS --ks-key-alias "$KEY_ALIAS" ${KP[@]+"${KP[@]}"} --out "$APK" "$WORK/aligned.apk" ;;
esac

# verify the result
run zip-test unzip -tq "$APK"
if [[ "$MODE" != unsigned ]]; then run apksigner-verify "$BT/apksigner" verify --verbose "$APK"; fi
run badging "$BT/aapt2" dump badging "$APK"
grep -q "package: name='com.abdullah.unlockpic' versionCode='$VERSION_CODE' versionName='$VERSION_NAME'" "$LOGS/badging.log" || die "APK badging does not match requested version"
# The app now uses the network for optional features (city name, Quran audio, update check). The core stays offline:
# every religious text is bundled and no screen blocks on a request. This check only reports which network permissions shipped.
if grep -q "android.permission.INTERNET" "$LOGS/badging.log"; then echo "note: INTERNET permission present (optional online features)"; fi

echo "BUILD OK ($MODE): $APK"
ls -l "$APK"
