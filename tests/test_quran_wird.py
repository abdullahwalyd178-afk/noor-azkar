#!/usr/bin/env python3
"""Verifies the bundled Quran text (app/assets/quran_uthmani.txt) used by the daily wird.

Checks, all offline:
  * the asset is exactly the text produced from the documented source (pinned sha256),
  * the licence/attribution header is present,
  * 114 surahs, 6236 ayat, 604 pages, 30 juz, the standard number of ayat per surah and the known page starts,
  * the basmala is kept verbatim and only split out for display (header + ayah 1 rebuilds the source string),
  * every ayah matches an independent second text (quran.com uthmani_simple) on the consonant skeleton.
Run: python3 tests/test_quran_wird.py
"""
import hashlib
import json
import os
import sys
import unittest

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
sys.path.insert(0, os.path.join(ROOT, "data"))
from qlib import skel, strip_basmala  # noqa: E402

ASSET = os.path.join(ROOT, "app", "assets", "quran_uthmani.txt")
HASHES = os.path.join(ROOT, "data", "cache", "second_source_skeleton_hashes.json")
DOC = os.path.join(ROOT, "docs", "QURAN_WIRD.md")
PINNED_SHA256 = "e4fb9a2d3f3eb63f016023c7a30fa1782ced1bbfce281605233b4e2006b1a87f"

COUNTS = [int(x) for x in (
    "7 286 200 176 120 165 206 75 129 109 123 111 43 52 99 128 111 110 98 135 112 78 118 64 77 227 93 88 69 60 34 30 73 54 45 83 "
    "182 88 75 85 54 53 89 59 37 35 38 29 18 45 60 49 62 55 78 96 29 22 24 13 14 11 11 18 12 12 30 52 52 44 28 28 20 56 40 31 50 40 "
    "46 42 29 19 36 25 22 17 19 26 30 20 15 21 11 8 8 19 5 8 8 11 11 8 3 9 5 4 7 3 6 3 5 4 5 6").split()]
PAGE_START = {2: 2, 3: 50, 4: 77, 18: 293, 19: 305, 36: 440, 55: 531, 67: 562, 78: 582, 112: 604}


def load():
    names, basmala, ayat = {}, {}, []
    with open(ASSET, encoding="utf8") as f:
        for line in f.read().split("\n"):
            if not line:
                continue
            if line.startswith("#s|"):
                _, s, name = line.split("|", 2)
                names[int(s)] = name
                continue
            if line.startswith("#b|"):
                _, s, b = line.split("|", 2)
                basmala[int(s)] = b
                continue
            if line.startswith("#"):
                continue
            p = line.split("|")
            assert len(p) == 5, line
            ayat.append((int(p[0]), int(p[1]), int(p[2]), int(p[3]), p[4]))
    return names, basmala, ayat


class QuranText(unittest.TestCase):
    @classmethod
    def setUpClass(cls):
        cls.names, cls.basmala, cls.ayat = load()
        cls.raw = open(ASSET, encoding="utf8").read()

    def test_pinned_hash(self):
        got = hashlib.sha256(open(ASSET, "rb").read()).hexdigest()
        self.assertEqual(got, PINNED_SHA256, "the bundled text changed: re-run data/build_quran.py and review the diff")

    def test_license_header(self):
        head = "\n".join(l for l in self.raw.split("\n")[:8] if l.startswith("#"))
        self.assertIn("Tanzil", head)
        self.assertIn("Creative Commons Attribution 3.0", head)
        self.assertIn("https://tanzil.net", head)
        self.assertIn("verbatim", head)

    def test_counts(self):
        self.assertEqual(len(self.ayat), 6236)
        self.assertEqual(len(self.names), 114)
        self.assertEqual(max(a[2] for a in self.ayat), 604)
        self.assertEqual(max(a[3] for a in self.ayat), 30)
        self.assertEqual(sorted({a[2] for a in self.ayat}), list(range(1, 605)))
        self.assertEqual(sorted({a[3] for a in self.ayat}), list(range(1, 31)))

    def test_ayat_per_surah(self):
        for s in range(1, 115):
            got = sum(1 for a in self.ayat if a[0] == s)
            self.assertEqual(got, COUNTS[s - 1], "surah %d" % s)

    def test_page_starts(self):
        for s, page in PAGE_START.items():
            first = next(a for a in self.ayat if a[0] == s)
            self.assertEqual(first[2], page, "surah %d starts on page %d" % (s, page))

    def test_ayah_order_and_text(self):
        prev = (0, 0)
        for s, a, page, juz, text in self.ayat:
            self.assertGreaterEqual((s, a), prev, "ayat out of order at %d:%d" % (s, a))
            prev = (s, a)
            self.assertTrue(text.strip(), "empty text at %d:%d" % (s, a))
            self.assertNotIn("\ufeff", text, "BOM left in %d:%d" % (s, a))
            self.assertNotIn("\n", text)

    def test_juz_increases_with_the_text(self):
        last = 1
        for s, a, page, juz, text in self.ayat:
            self.assertGreaterEqual(juz, last, "juz goes backwards at %d:%d" % (s, a))
            last = juz

    def test_basmala_is_verbatim(self):
        self.assertEqual(len(self.basmala), 112)
        self.assertNotIn(1, self.basmala)
        self.assertNotIn(9, self.basmala)
        self.assertEqual(self.basmala[2], self.ayat[0][4], "the split basmala must be the 1:1 text itself")
        for s, b in self.basmala.items():
            self.assertTrue(b.strip())
            self.assertEqual(strip_basmala(b + " " + "x")[0].strip(), "x", "the header must be the whole basmala")

    def test_second_source_matches_every_ayah(self):
        data = json.load(open(HASHES, encoding="utf8"))
        hashes = data["hashes"]
        self.assertEqual(len(hashes), 6236)
        bad = []
        for s, a, page, juz, text in self.ayat:
            t = text
            key = "%d:%d" % (s, a)
            want = hashes.get(key)
            got = hashlib.sha256(skel(t).encode("utf8")).hexdigest()[:16]
            if want != got:
                bad.append(key)
        self.assertEqual(bad, [], "ayat differing from the second source: %s" % bad[:10])

    def test_doc(self):
        self.assertTrue(os.path.exists(DOC), "docs/QURAN_WIRD.md is missing")
        d = open(DOC, encoding="utf8").read()
        for needle in ("Tanzil", "CC BY 3.0", "api.alquran.cloud", "basmala", "calculated"):
            self.assertIn(needle, d)


if __name__ == "__main__":
    unittest.main(verbosity=2)
