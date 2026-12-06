#!/usr/bin/env python3
"""Final repository, manifest, content-mirror, and CI release-gate checks."""
import os
import sys
import unittest
import xml.etree.ElementTree as ET

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
SRC = os.path.join(ROOT, "app", "src", "com", "abdullah", "unlockpic")
ANDROID = "{http://schemas.android.com/apk/res/android}"
sys.path.insert(0, os.path.join(ROOT, "data"))
from sync_content_assets import synchronize


def read(path):
    with open(os.path.join(ROOT, path), encoding="utf-8") as stream:
        return stream.read()


class FinalReleaseGateTests(unittest.TestCase):
    def test_manifest_exports_only_the_launcher_activity(self):
        manifest = ET.parse(os.path.join(ROOT, "app", "AndroidManifest.xml")).getroot()
        exported_activities = {
            node.get(ANDROID + "name")
            for node in manifest.iter("activity")
            if node.get(ANDROID + "exported") == "true"
        }
        self.assertEqual(exported_activities, {".MainActivity"})
        for tag in ("service", "receiver", "provider"):
            for node in manifest.iter(tag):
                self.assertEqual(node.get(ANDROID + "exported"), "false", tag)

    def test_all_authoring_and_packaged_assets_are_in_sync(self):
        self.assertEqual(synchronize(root=ROOT, write=False), [])

    def test_release_build_never_generates_or_commits_a_production_key(self):
        build = read("build.sh")
        self.assertIn("release mode needs: KEYSTORE", build)
        self.assertIn("never generates or replaces a release key", build.lower())
        release_section = build.split('if [[ "$MODE" == release ]]; then', 1)[1].split("\nfi\n", 1)[0]
        self.assertNotIn("keytool", release_section)
        for current, dirs, files in os.walk(ROOT):
            dirs[:] = [d for d in dirs if d not in (".git", "build", ".gradle")]
            for name in files:
                self.assertFalse(name.endswith((".jks", ".keystore")), os.path.join(current, name))

    def test_ci_contains_all_final_validation_and_build_gates(self):
        workflow = read(".github/workflows/ci.yml")
        for needle in (
            "tests/test_tajweed_lessons.py",
            "tests/test_quran_reader.py",
            "tests/test_design_system.py",
            "tests/test_progress_backup.py",
            "tests/test_update_security.py",
            "tests/test_final_release_gate.py",
            "data/sync_content_assets.py --check",
            "bash build.sh ",
            "gradlew --no-daemon :app:assembleDebug :app:lintDebug",
            "apksigner",
        ):
            self.assertIn(needle, workflow + read("build.sh"), needle)
        self.assertIn("BUILD_MODE: debug", workflow)

    def test_all_phase_docs_and_manual_review_gates_exist(self):
        for path in (
            "docs/CONTENT_SCHEMA_MIGRATION.md",
            "docs/PHASE_4_AZKAR_EXPERIENCE.md",
            "docs/PHASE_5_HADITH_LIBRARY.md",
            "docs/PHASE_6_QURAN_TAJWEED.md",
            "docs/PHASE_7_DESIGN_SYSTEM.md",
            "docs/PHASE_8_OFFLINE_PRIVACY_RELIABILITY.md",
            "docs/FINAL_QA_RELEASE_CHECKLIST.md",
            "docs/PROJECT_PHASE_STATUS.md",
        ):
            self.assertGreater(len(read(path)), 300, path)
        checklist = read("docs/FINAL_QA_RELEASE_CHECKLIST.md")
        self.assertIn("Human religious-content review", checklist)
        self.assertIn("TalkBack", checklist)
        self.assertIn("Do not generate", checklist)

    def test_tajweed_assets_are_packaged_and_no_auto_recitation_scoring(self):
        # app/assets/tj is gitignored staging, so a clean clone only has what build.sh stages from
        # tracked files. The gate checks those sources and the staging, not the working copy.
        build = read("build.sh")
        self.assertIn('-A "$ROOT/app/assets"', build)
        self.assertIn("app/assets/tj/model/tajweedmate.tflite", build)
        self.assertIn('$TJ/audio', build)
        for path in ("app/src/main/assets/tajweedmate.tflite",
                     "data/tajweed/texts/vocabulary.txt",
                     "data/tajweed/texts/aboutTajweed.txt",
                     "data/tajweed/kk.pdf"):
            self.assertTrue(os.path.isfile(os.path.join(ROOT, path)), path)
        # The book PDF is tracked in the repository, so a clean clone has it and build.sh refuses
        # to build an APK without it. The book screen keeps a readable fallback for a damaged copy.
        self.assertIn("app/assets/tj/kk.pdf", build)
        self.assertIn('missing $TJ/kk.pdf', build)
        self.assertGreater(os.path.getsize(os.path.join(ROOT, "data", "tajweed", "kk.pdf")),
                           1_000_000, "data/tajweed/kk.pdf is tracked, not a placeholder")
        pdf = read("app/src/com/abdullah/unlockpic/PdfActivity.java")
        self.assertIn("مش مضمّن في النسخة", pdf)
        audio = [n for n in os.listdir(os.path.join(ROOT, "data", "tajweed", "audio"))
                 if n.endswith((".mp3", ".m4a"))]
        self.assertGreater(len(audio), 500, "lesson audio is tracked in data/tajweed/audio")
        # The root copies that used to be forbidden stay forbidden: assets live under tj/ only.
        for name in ("tajweedmate.tflite", "audio-lesson-map.json", "audio-inventory.json"):
            self.assertFalse(os.path.exists(os.path.join(ROOT, "app", "assets", name)), name)
        # Including the model does not turn the app into a recitation judge.
        tajweed = read("app/src/com/abdullah/unlockpic/TajweedActivity.java")
        self.assertIn("لا يقيّم النطق", tajweed)
        hifz = read("app/src/com/abdullah/unlockpic/HifzActivity.java")
        self.assertIn("لا يختبر الحفظ", hifz)


if __name__ == "__main__":
    unittest.main(verbosity=2)
