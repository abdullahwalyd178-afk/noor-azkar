#!/usr/bin/env bash
# Compiles the real AskSearch class and runs tests/AskTest.java against it (no Android needed).
set -euo pipefail
ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
[[ -n "${JAVA_HOME:-}" ]] && export PATH="$JAVA_HOME/bin:$PATH"
OUT="${TMPDIR:-/tmp}/noor_ask_test"; rm -rf "$OUT"; mkdir -p "$OUT"
javac -encoding UTF-8 -d "$OUT" \
  "$ROOT/app/src/com/abdullah/unlockpic/ArabicSearch.java" \
  "$ROOT/app/src/com/abdullah/unlockpic/AskSearch.java" \
  "$ROOT/tests/AskTest.java"
java -Dfile.encoding=UTF-8 -cp "$OUT" com.abdullah.unlockpic.AskTest
echo ASK OK
