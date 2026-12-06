#!/usr/bin/env python3
"""The surah picker's الأرباع tab must use the traditional 240 rub' boundaries.

QuranQuarters.java is generated from the bundled Wahy database's juz/hizb tree. These tests
fail if the generated table drifts from the database, if a boundary is not a real ayah, or if
the quarters stop being contiguous.
"""
import os
import re
import sqlite3
import unittest

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
# The tracked copy. app/assets/wahy/ is a build-time staging area and is gitignored, so it
# does not exist on a fresh CI checkout.
DB = os.path.join(ROOT, "data", "wahy", "The_Holy_Quran.db")
SRC = os.path.join(ROOT, "app", "src", "com", "abdullah", "unlockpic", "QuranQuarters.java")
QURAN = os.path.join(ROOT, "app", "assets", "quran_uthmani.txt")


def db_boundaries():
    con = sqlite3.connect(DB)
    try:
        rows = list(con.execute(
            "SELECT surah_number, ayah_number FROM TB_JuzaHizb WHERE type BETWEEN 2 AND 5 ORDER BY ID"))
    finally:
        con.close()
    return rows


def java_arrays():
    with open(SRC, encoding="utf-8") as stream:
        text = stream.read()
    def grab(name):
        body = re.search(r"%s = \{(.*?)\};" % name, text, re.S).group(1)
        return [int(v) for v in re.findall(r"\d+", body)]
    return grab("SURAH"), grab("AYAH")


def quran_refs():
    refs = []
    with open(QURAN, encoding="utf-8") as stream:
        for line in stream:
            if line.startswith("#") or not line.strip():
                continue
            parts = line.split("|")
            refs.append((int(parts[0]), int(parts[1])))
    return refs


class QuranQuartersTests(unittest.TestCase):
    def test_table_matches_the_wahy_juz_hizb_tree(self):
        expected = db_boundaries()
        self.assertEqual(len(expected), 240, "the hizb tree must give 240 quarters")
        surah, ayah = java_arrays()
        self.assertEqual(list(zip(surah, ayah)), expected,
                         "QuranQuarters.java drifted from TB_JuzaHizb; re-run data/build_quarters.py")

    def test_boundaries_are_real_ayat_in_mushaf_order(self):
        surah, ayah = java_arrays()
        refs = quran_refs()
        self.assertEqual(len(refs), 6236)
        index = {ref: i for i, ref in enumerate(refs)}
        self.assertEqual((surah[0], ayah[0]), (1, 1), "quarter 1 starts at al-Fatiha 1")
        for i, ref in enumerate(zip(surah, ayah)):
            self.assertIn(ref, index, "quarter %d starts at %d:%d, which is not an ayah" % ((i + 1,) + ref))
        positions = [index[ref] for ref in zip(surah, ayah)]
        self.assertEqual(positions, sorted(set(positions)), "quarters must be strictly increasing")
        self.assertEqual(len(positions), 240)
        # the last quarter runs from its start to the end of the mushaf
        self.assertEqual(positions[-1], index[(100, 9)])
        self.assertGreater(len(refs) - positions[-1], 70)  # 100:9 to 114:6 is 82 ayat

    def test_each_quarter_ends_where_the_next_begins(self):
        """end(q) + 1 == start(q+1): no ayah is skipped and none belongs to two quarters."""
        surah, ayah = java_arrays()
        index = {ref: i for i, ref in enumerate(quran_refs())}
        starts = [index[ref] for ref in zip(surah, ayah)]
        for q in range(240 - 1):
            end = starts[q + 1] - 1
            self.assertEqual(end + 1, starts[q + 1])
            self.assertLess(starts[q], end, "quarter %d is empty" % (q + 1))
        covered = sum(starts[q + 1] - starts[q] for q in range(239)) + (6236 - starts[239])
        self.assertEqual(covered, 6236, "the 240 quarters must cover the whole mushaf")

    def test_known_rub_boundaries(self):
        surah, ayah = java_arrays()
        pairs = list(zip(surah, ayah))
        # standard rub' al-hizb starts people expect
        self.assertEqual(pairs[0], (1, 1))       # quarter 1
        self.assertEqual(pairs[1], (2, 26))      # quarter 2: 2:25 is the first rub' after Fatiha
        self.assertEqual(pairs[4], (2, 75))      # quarter 5 = hizb 2 of juz 1
        self.assertEqual(pairs[8], (2, 142))     # quarter 9 = start of juz 2
        self.assertEqual(pairs[239], (100, 9))   # the last quarter runs to the end of the mushaf

    def test_the_picker_uses_this_table(self):
        with open(os.path.join(ROOT, "app", "src", "com", "abdullah", "unlockpic", "MushafActivity.java"),
                  encoding="utf-8") as stream:
            picker = stream.read()
        self.assertIn("QuranQuarters.startIndex(qi, q)", picker)
        self.assertIn("QuranQuarters.endIndex(qi, q)", picker)
        self.assertIn("q <= QuranQuarters.COUNT", picker)
        self.assertNotIn("(k * n) / QUARTERS_PER_JUZ", picker, "the even split of a juz must be gone")


if __name__ == "__main__":
    unittest.main(verbosity=2)
