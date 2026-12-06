#!/usr/bin/env bash
# Compiles and runs the pure-JDK TajweedRules tests.
set -euo pipefail
cd "$(dirname "${BASH_SOURCE[0]}")/.."
JAVAC="${JAVA_HOME:+$JAVA_HOME/bin/}javac"
JAVA="${JAVA_HOME:+$JAVA_HOME/bin/}java"
OUT="$(mktemp -d)"
trap 'rm -rf "$OUT"' EXIT
"$JAVAC" -encoding UTF-8 -d "$OUT" \
  app/src/com/abdullah/unlockpic/TajweedRules.java \
  tests/TajweedRulesTest.java
"$JAVA" -cp "$OUT" TajweedRulesTest
