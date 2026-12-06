#!/usr/bin/env python3
"""Checks the packaged Alafasy word timings (quran-align) and the mapping the app uses.

The app reads assets/quran/timings/alafasy-word-timings.json.gz with a streaming JsonReader,
sorts each ayah's segments by start time, drops zero-length intervals, and maps a segment's
half-open word range onto the ayah's ordered word ids from the glyph database. This test pins the
properties that make that safe, against the packaged file and the real word table.
"""
import gzip
import json
import os
import re
import sqlite3
import unittest

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
ASSET = os.path.join(ROOT, "app", "assets", "quran", "timings", "alafasy-word-timings.json.gz")
GLYPHS = os.path.join(ROOT, "data", "wahy", "quran_glyphs.db")
SOURCE = os.path.join(ROOT, "app", "src", "com", "abdullah", "unlockpic")


def read(name):
    with open(os.path.join(SOURCE, name), encoding="utf-8") as stream:
        return stream.read()


class AlafasyTimingsTests(unittest.TestCase):
    @classmethod
    def setUpClass(cls):
        with gzip.open(ASSET, "rt", encoding="utf-8") as stream:
            cls.data = json.load(stream)
        db = sqlite3.connect(GLYPHS)
        cls.words = {}
        for sura, ayah, count in db.execute(
                "SELECT sura, ayah, COUNT(DISTINCT word_id) FROM glyph WHERE type = 1 GROUP BY sura, ayah"):
            cls.words[(sura, ayah)] = count
        db.close()

    def test_every_ayah_is_present_exactly_once(self):
        keys = [(e["surah"], e["ayah"]) for e in self.data]
        self.assertEqual(len(keys), 6236)
        self.assertEqual(len(set(keys)), 6236, "duplicate ayah keys")
        self.assertEqual(set(keys), set(self.words), "the timings must cover the same ayahs as the mushaf")

    def test_segments_are_half_open_and_word_ranges_are_ordered(self):
        for entry in self.data:
            for start, end, start_ms, end_ms in entry["segments"]:
                self.assertIsInstance(start, int)
                self.assertIsInstance(end, int)
                self.assertLessEqual(start, end, (entry["surah"], entry["ayah"]))

    def test_the_file_is_not_sorted_so_the_app_must_sort(self):
        unsorted = [e for e in self.data
                    if [s[2] for s in e["segments"]] != sorted(s[2] for s in e["segments"])]
        self.assertEqual(len(unsorted), 4, "the dataset's known out-of-order ayahs")
        self.assertIn("Collections.sort", read("AyahTimings.java"))

    def test_zero_length_intervals_are_dropped_by_the_reader(self):
        bad = [(e["surah"], e["ayah"], s) for e in self.data for s in e["segments"] if s[3] <= s[2]]
        self.assertEqual(len(bad), 21, "the dataset's known unusable intervals")
        self.assertIn("s.endMs <= s.startMs", read("AyahTimings.java"))

    def test_multi_word_segments_are_kept_as_one_range(self):
        multi = [(e["surah"], e["ayah"]) for e in self.data for s in e["segments"] if s[1] - s[0] > 1]
        self.assertEqual(len(multi), 23, "segments covering more than one word")
        self.assertEqual(len(set(multi)), 21, "ayahs with such a segment")
        code = read("AyahTimings.java")
        self.assertIn("s.wordCount()", code, "the whole range is highlighted together")
        self.assertIn("selectRange", read("MushafView.java"))

    def test_a_range_that_does_not_fit_the_ayah_is_dropped_not_shifted(self):
        over = [(e["surah"], e["ayah"], max(s[1] for s in e["segments"]))
                for e in self.data
                if e["segments"] and max(s[1] for s in e["segments"]) > self.words[(e["surah"], e["ayah"])]]
        self.assertEqual(sorted((s, a) for s, a, _ in over), [(10, 1), (13, 1), (15, 7)],
                         "the only ayahs whose ranges exceed the word count")
        code = read("AyahTimings.java")
        self.assertIn("s.endWord > orderedWordIds.size()", code)
        self.assertIn("return new int[0]", code, "an out-of-bounds range yields no highlight")

    def test_the_app_reads_the_packaged_file_with_a_streaming_reader(self):
        code = read("AyahTimings.java")
        self.assertIn('"quran/timings/alafasy-word-timings.json.gz"', code)
        self.assertIn("GZIPInputStream", code)
        self.assertIn("JsonReader", code)
        self.assertNotIn("readValue", code, "the whole file is never materialised")
        self.assertTrue(os.path.isfile(ASSET))

    def test_the_highlight_is_driven_by_the_player_position(self):
        activity = read("MushafActivity.java")
        self.assertIn("QuranAudio.position()", activity)
        self.assertIn("AyahTimings.wordIdsAt(", activity)
        self.assertIn("view.clearHighlight()", activity, "cleared on stop and on ayah change")
        self.assertIn("mushaf_word_highlight", activity, "the toggle is persisted like the tajweed one")

    def test_one_known_mapping_example(self):
        # Al-Fatiha 1:7 has 9 words; its last segment covers the ninth word from 6640 ms to 12320 ms.
        entry = next(e for e in self.data if (e["surah"], e["ayah"]) == (1, 7))
        segments = sorted((s for s in entry["segments"] if s[3] > s[2]), key=lambda s: s[2])
        self.assertEqual(segments[-1], [8, 9, 6640, 12320])
        self.assertEqual(self.words[(1, 7)], 9)
        inside = [s for s in segments if s[2] <= 8500 < s[3]]
        self.assertEqual(inside, [[8, 9, 6640, 12320]], "at 8.5 s the ninth word is the one recited")


if __name__ == "__main__":
    unittest.main(verbosity=2)
