#!/bin/bash
# Compiles the REAL app class PrayerCalc.java and runs tests/PrayerTest.java against tests/prayer_reference.tsv.
set -euo pipefail
cd "$(dirname "${BASH_SOURCE[0]}")/.."
[[ -n "${JAVA_HOME:-}" ]] && export PATH="$JAVA_HOME/bin:$PATH"
OUT="${TMPDIR:-/tmp}/noor_prayer_test"; rm -rf "$OUT"; mkdir -p "$OUT"
javac -encoding UTF-8 -d "$OUT" app/src/com/abdullah/unlockpic/PrayerCalc.java tests/PrayerTest.java
java -Dfile.encoding=UTF-8 -cp "$OUT" PrayerTest tests/prayer_reference.tsv
echo PRAYER OK
