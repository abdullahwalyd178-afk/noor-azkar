#!/usr/bin/env bash
# Runs every test from any directory. Needs python3 and a JDK (for the prayer-time test).
set -euo pipefail
cd "$(dirname "${BASH_SOURCE[0]}")/.."
[[ -n "${JAVA_HOME:-}" ]] && export PATH="$JAVA_HOME/bin:$PATH"
python3 tests/test_data.py
python3 tests/test_religious_data.py
python3 data/verify_quran.py
python3 tests/test_quran_wird.py
bash tests/test_wird.sh
bash tests/test_ask.sh
bash tests/test_fatwa.sh
bash tests/test_release.sh
python3 tests/test_structure.py
python3 tests/test_riyad.py
bash tests/test_riyad_search.sh
python3 tests/test_pdf.py
bash tests/test_pdf.sh
python3 tests/test_ui_features.py
bash tests/test_prayer.sh
bash tests/test_adhan_feature.sh
bash tests/test_azkar_expansion.sh
bash tests/test_qibla.sh
echo ALL TESTS OK
