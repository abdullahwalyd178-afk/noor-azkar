#!/usr/bin/env bash
# Compiles the real ReleaseInfo class and runs tests/ReleaseTest.java against it (no Android needed).
set -euo pipefail
ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
[[ -n "${JAVA_HOME:-}" ]] && export PATH="$JAVA_HOME/bin:$PATH"
OUT="${TMPDIR:-/tmp}/noor_release_test"; rm -rf "$OUT"; mkdir -p "$OUT"
javac -encoding UTF-8 -d "$OUT" \
  "$ROOT/app/src/com/abdullah/unlockpic/ReleaseInfo.java" \
  "$ROOT/tests/ReleaseTest.java"
java -Dfile.encoding=UTF-8 -cp "$OUT" com.abdullah.unlockpic.ReleaseTest
echo RELEASE OK
