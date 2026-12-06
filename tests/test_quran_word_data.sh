#!/usr/bin/env bash
# Compile and test the real Android-independent Quran word-data helpers.
set -euo pipefail
ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
[[ -n "${JAVA_HOME:-}" ]] && export PATH="$JAVA_HOME/bin:$PATH"
OUT="${TMPDIR:-/tmp}/noor_quran_word_data_test"; rm -rf "$OUT"; mkdir -p "$OUT"
javac -encoding UTF-8 -d "$OUT" \
  "$ROOT/app/src/com/abdullah/unlockpic/QuranWordData.java" \
  "$ROOT/tests/QuranWordDataTest.java"
java -Dfile.encoding=UTF-8 -cp "$OUT" com.abdullah.unlockpic.QuranWordDataTest
