#!/usr/bin/env bash
# Runs every test from any directory. Needs python3 and a JDK (for the prayer-time test).
set -euo pipefail
cd "$(dirname "${BASH_SOURCE[0]}")/.."
[[ -n "${JAVA_HOME:-}" ]] && export PATH="$JAVA_HOME/bin:$PATH"
python3 tests/test_data.py
python3 tests/test_religious_data.py
python3 data/verify_quran.py
python3 tests/test_structure.py
bash tests/test_prayer.sh
bash tests/test_azkar_expansion.sh
echo ALL TESTS OK
