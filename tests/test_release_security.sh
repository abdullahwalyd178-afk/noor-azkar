#!/usr/bin/env bash
set -euo pipefail
ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
[[ -n "${JAVA_HOME:-}" ]] && export PATH="$JAVA_HOME/bin:$PATH"
OUT="${TMPDIR:-/tmp}/noor_release_security_test"; rm -rf "$OUT"; mkdir -p "$OUT"
javac -encoding UTF-8 -d "$OUT" \
  "$ROOT/app/src/com/abdullah/unlockpic/ReleaseInfo.java" \
  "$ROOT/tests/ReleaseInfoSecurityTest.java"
java -cp "$OUT" com.abdullah.unlockpic.ReleaseInfoSecurityTest
