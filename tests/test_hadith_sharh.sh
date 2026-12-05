#!/usr/bin/env bash

# Compiles the real HadithSharah class and runs tests/HadithSharahTest.java against it (no Android needed).

set -euo pipefail

ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"

[[ -n "${JAVA_HOME:-}" ]] && export PATH="$JAVA_HOME/bin:$PATH"

OUT="${TMPDIR:-/tmp}/noor_sharh_test"; rm -rf "$OUT"; mkdir -p "$OUT"

javac -encoding UTF-8 -d "$OUT" \
  "$ROOT/app/src/com/abdullah/unlockpic/HadithSharah.java" \
  "$ROOT/tests/HadithSharahTest.java"

java -Dfile.encoding=UTF-8 -cp "$OUT" com.abdullah.unlockpic.HadithSharahTest

echo HADITH SHARH OK
