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

bash tests/test_hadith_sharh.sh

bash tests/test_azkar_expansion.sh

python3 tests/test_content_schema.py

python3 tests/test_content_asset_sync.py

python3 data/sync_content_assets.py --check

python3 tests/test_canonical_preview.py

python3 tests/test_tajweed_lessons.py

python3 tests/test_quran_reader.py

python3 tests/test_design_system.py

python3 tests/test_progress_backup.py

python3 tests/test_update_security.py

python3 tests/test_final_release_gate.py

bash tests/test_arabic_search.sh

bash tests/test_azkar_display_policy.sh

bash tests/test_hadith_classification.sh

bash tests/test_color_contrast.sh

bash tests/test_release_security.sh

bash tests/test_qibla.sh

bash tests/test_quran_word_data.sh

python3 tests/test_quran_word_ids.py

python3 tests/test_quranpedia_envelope.py

python3 tests/test_quran_quarters.py

bash tests/test_tajweed_rules.sh

python3 tests/test_alafasy_timings.py

python3 tests/test_crash_reporter.py

python3 tests/test_root_causes.py

echo ALL TESTS OK
