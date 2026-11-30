#!/usr/bin/env bash
# Compiles the real RiyadSearch class and runs tests/RiyadSearchTest.java against it (no Android needed).
set -euo pipefail
ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
[[ -n "${JAVA_HOME:-}" ]] && export PATH="$JAVA_HOME/bin:$PATH"
OUT="${TMPDIR:-/tmp}/noor_riyad_test"; rm -rf "$OUT"; mkdir -p "$OUT"
javac -encoding UTF-8 -d "$OUT" \
  "$ROOT/app/src/com/abdullah/unlockpic/RiyadSearch.java" \
  "$ROOT/tests/RiyadSearchTest.java"
java -Dfile.encoding=UTF-8 -cp "$OUT" com.abdullah.unlockpic.RiyadSearchTest
echo RIYAD SEARCH OK
