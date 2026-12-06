#!/usr/bin/env python3
"""Static integration checks for the Quran reader and Tajweed-to-ayah navigation."""
import os
import unittest
import xml.etree.ElementTree as ET

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
SRC = os.path.join(ROOT, "app", "src", "com", "abdullah", "unlockpic")
PKG = "com.abdullah.unlockpic"
ANDROID = "{http://schemas.android.com/apk/res/android}"


def read(path):
    with open(path, encoding="utf-8") as stream:
        return stream.read()


class QuranReaderIntegrationTests(unittest.TestCase):
    def test_activities_are_registered_and_reachable(self):
        manifest = ET.parse(os.path.join(ROOT, "app", "AndroidManifest.xml")).getroot()
        activities = {node.get(ANDROID + "name") for node in manifest.iter("activity")}
        self.assertIn(".QuranReaderActivity", activities)
        self.assertIn(".TajweedActivity", activities)
        self.assertIn(".HifzActivity", activities)
        home = read(os.path.join(SRC, "MainActivity.java"))
        self.assertIn("المصحف", home)
        self.assertIn("تعلم التجويد", home)
        self.assertIn("الحفظ والمراجعة", home)

    def test_reader_uses_canonical_quran_index_and_audio(self):
        reader = read(os.path.join(SRC, "QuranReaderActivity.java"))
        self.assertIn("QuranWordInfo.quranIndex(this)", reader,
                      "the reader shares the one parsed mushaf index instead of parsing its own copy")
        self.assertIn("index.render(from, to)", reader)
        self.assertIn("QuranAudio.play(this, selected, null)", reader)
        self.assertIn("quran_reader_bookmark", reader)
        self.assertIn("QuranIndex.AYAHS", reader)
        self.assertIn("QuranAudio.stop()", reader)

    def test_tajweed_examples_open_exact_surah_and_ayah(self):
        activity = read(os.path.join(SRC, "TajweedActivity.java"))
        self.assertIn('getJSONArray("lessons")', activity)
        self.assertIn('.putExtra("surah", surah).putExtra("ayah", ayah)', activity)
        self.assertIn("tajweed_done_", activity)
        self.assertIn("لا يقيّم", activity)

    def test_hifz_tracker_uses_local_self_reported_progress(self):
        hifz = read(os.path.join(SRC, "HifzActivity.java"))
        self.assertIn('Wird.q(this)', hifz)
        self.assertIn('"hifz|" + surah + "|" + ayah', hifz)
        self.assertIn('QuranAudio.play(this, idx, null)', hifz)
        self.assertIn("لا يختبر الحفظ", hifz)
        backup = read(os.path.join(SRC, "BackupRestoreActivity.java"))
        self.assertIn("Store.p(this).getAll()", backup)

    def test_no_proprietary_tajweed_model_or_audio_was_added(self):
        self.assertFalse(os.path.exists(os.path.join(ROOT, "app", "assets", "tajweedmate.tflite")))
        self.assertFalse(os.path.exists(os.path.join(ROOT, "app", "assets", "audio-lesson-map.json")))
        self.assertFalse(os.path.exists(os.path.join(ROOT, "app", "assets", "audio-inventory.json")))


if __name__ == "__main__":
    unittest.main(verbosity=2)
