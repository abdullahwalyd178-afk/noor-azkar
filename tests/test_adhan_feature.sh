#!/bin/bash

# Compiles the REAL app class AdhanPlan.java and runs tests/AdhanFeatureTest.java against it.
# Same pattern as tests/test_prayer.sh. NOT wired into tests/run_all.sh or CI yet: the
# coordinator adds `bash tests/test_adhan_feature.sh` to run_all.sh (and a CI step) on merge.

set -euo pipefail

cd "$(dirname "${BASH_SOURCE[0]}")/.."

[[ -n "${JAVA_HOME:-}" ]] && export PATH="$JAVA_HOME/bin:$PATH"

OUT="${TMPDIR:-/tmp}/noor_adhan_test"; rm -rf "$OUT"; mkdir -p "$OUT"

javac -encoding UTF-8 -d "$OUT" app/src/com/abdullah/unlockpic/PrayerCalc.java app/src/com/abdullah/unlockpic/AdhanPlan.java tests/AdhanFeatureTest.java

java -Dfile.encoding=UTF-8 -cp "$OUT" AdhanFeatureTest

echo ADHAN FEATURE OK
