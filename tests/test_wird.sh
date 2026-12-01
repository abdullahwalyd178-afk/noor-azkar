#!/usr/bin/env bash
# Compiles the real pure-Java wird classes and runs tests/WirdTest.java against the bundled Quran asset.
set -euo pipefail
ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
[[ -n "${JAVA_HOME:-}" ]] && export PATH="$JAVA_HOME/bin:$PATH"
OUT="${TMPDIR:-/tmp}/noor_wird_test"; rm -rf "$OUT"; mkdir -p "$OUT"
javac -encoding UTF-8 -d "$OUT" \
  "$ROOT/app/src/com/abdullah/unlockpic/QuranIndex.java" \
  "$ROOT/app/src/com/abdullah/unlockpic/WirdPlan.java" \
  "$ROOT/app/src/com/abdullah/unlockpic/WirdProgress.java" \
  "$ROOT/app/src/com/abdullah/unlockpic/HijriDate.java" \
  "$ROOT/app/src/com/abdullah/unlockpic/QuietHours.java" \
  "$ROOT/app/src/com/abdullah/unlockpic/FastingPlan.java" \
  "$ROOT/tests/WirdTest.java"
java -Dfile.encoding=UTF-8 -cp "$OUT" com.abdullah.unlockpic.WirdTest "$ROOT/app/assets/quran_uthmani.txt"
echo WIRD OK
