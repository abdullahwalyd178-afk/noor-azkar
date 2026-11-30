#!/usr/bin/env bash
set -euo pipefail
ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
OUT="${TMPDIR:-/tmp}/noor_azkar_qibla_test"
rm -rf "$OUT"; mkdir -p "$OUT"
javac -encoding UTF-8 -d "$OUT" "$ROOT/app/src/com/abdullah/unlockpic/Qibla.java" "$ROOT/app/src/com/abdullah/unlockpic/AzkarExpansion.java" "$ROOT/tests/QiblaTest.java"
java -Dfile.encoding=UTF-8 -cp "$OUT" com.abdullah.unlockpic.QiblaTest
