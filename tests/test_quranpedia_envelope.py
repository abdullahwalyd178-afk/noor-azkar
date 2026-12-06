#!/usr/bin/env python3
"""Regression tests for the two Quranpedia dumps the word sheet reads.

Both dumps are wrapped in {"license":…, "schema":…, "data":…}. The parsers used to read that
envelope as if it were the list itself, the exception was swallowed, and the القراءات and ورش
sections were empty for every ayah with no visible sign of it. These tests fail if the envelope is
ignored again, and they also check that a failure is reported instead of cached as "no data".
"""
import gzip
import json
import os
import re
import unittest

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
ASSETS = os.path.join(ROOT, "app", "assets", "quran", "qiraat")
SRC = os.path.join(ROOT, "app", "src", "com", "abdullah", "unlockpic")
QIRAAT = os.path.join(ASSETS, "qiraat.json.gz")
WARSH = os.path.join(ASSETS, "mushafs-4.json.gz")


def load(path):
    with gzip.open(path, "rt", encoding="utf-8") as stream:
        return json.load(stream)


def read_src(name):
    with open(os.path.join(SRC, name), encoding="utf-8") as stream:
        return stream.read()


def qiraat_for(dump, surah, ayah):
    """Mirror of QuranWordInfo.readQiraatAyahList over the parsed dump."""
    for entry in dump["data"]:
        if entry.get("surah") == surah and entry.get("ayah") == ayah:
            groups = []
            for group in entry.get("qiraat") or []:
                variants = []
                for variant in group.get("qiraat") or []:
                    names = []
                    for raw in variant.get("rewayat") or []:
                        rawi = raw.get("rawi") or {}
                        name = rawi.get("full_name") or rawi.get("name") or ""
                        if name and name not in names:
                            names.append(name)
                    if variant.get("qiraa_text"):
                        variants.append((variant["qiraa_text"], names))
                if group.get("ayah_word") and variants:
                    groups.append((group["ayah_word"], variants))
            return groups
    return []


def warsh_map(dump):
    """Mirror of QuranWordInfo.readWarshSurah/readWarshMushaf over the parsed dump.

    number_in_hafs is the surah-local Hafs ayah number: several numbers on one entry mean one
    Warsh ayah covers several Hafs ayat, a repeated number means Warsh splits one Hafs ayah, and
    the parts are joined in dump order.
    """
    out = {}
    data = dump["data"]
    mushafs = data if isinstance(data, list) else [data]
    for mushaf in mushafs:
        for surah in mushaf.get("surahs") or []:
            sid = surah.get("id")
            for ayah in surah.get("ayahs") or []:
                text = ayah.get("text")
                ids = ayah.get("number_in_hafs") or []
                if not text or not ids or not sid:
                    continue
                for hafs in ids:
                    if hafs < 1:
                        continue
                    key = (sid, hafs)
                    out[key] = text if key not in out else out[key] + " " + text
        bismillah = mushaf.get("bismillah")
        if bismillah:
            out[(1, 1)] = bismillah
    return out


class QuranpediaEnvelopeTests(unittest.TestCase):
    @classmethod
    def setUpClass(cls):
        cls.qiraat = load(QIRAAT)
        cls.warsh = load(WARSH)

    def test_both_dumps_are_wrapped_in_an_envelope(self):
        for dump in (self.qiraat, self.warsh):
            self.assertIsInstance(dump, dict, "the dump is an envelope object, not a list")
            self.assertIn("data", dump)

    def test_qiraat_returns_variants_for_an_ayah_that_has_them(self):
        # al-Fatiha 1:3 is the ayah the dump starts with (maliki / malki).
        groups = qiraat_for(self.qiraat, 1, 3)
        self.assertTrue(groups, "qiraat for 1:3 came back empty")
        phrase, variants = groups[0]
        self.assertTrue(phrase)
        self.assertTrue(variants[0][0])
        self.assertTrue(variants[0][1], "rawi names came back empty")

    def test_qiraat_covers_a_real_share_of_the_mushaf(self):
        with_ayat = [e for e in self.qiraat["data"] if e.get("qiraat")]
        self.assertGreater(len(with_ayat), 1000)
        hits = 0
        for entry in with_ayat[:300]:
            if qiraat_for(self.qiraat, entry["surah"], entry["ayah"]):
                hits += 1
        self.assertEqual(hits, 300, "some ayat with qiraat produced nothing")

    def test_warsh_covers_every_ayah_and_joins_on_number_in_hafs(self):
        mapping = warsh_map(self.warsh)
        self.assertEqual(len(mapping), 6236, "Warsh text should cover all 6236 ayat")
        # al-Fatiha 1:1 is the dump's own Basmala, not the merged first entry
        self.assertTrue(mapping[(1, 1)].strip())
        self.assertNotIn("\u0874", mapping[(1, 1)][:1])
        # the well-known ayat must land on their own numbers
        self.assertIn("إِلَٰهَ", mapping[(2, 255)])   # ayat al-kursi
        self.assertIn("أَوْفُواْ", mapping[(5, 1)])
        self.assertIn("بَرَآءَة", mapping[(9, 1)])
        self.assertIn("قُلَ", mapping[(114, 1)])

    def test_parsers_read_the_envelope_and_report_failures(self):
        src = read_src("QuranWordInfo.java")
        self.assertIn("readQiraatRoot", src)
        self.assertIn("readWarshRoot", src)
        self.assertIn("JsonToken.BEGIN_OBJECT", src)
        self.assertIn('"data".equals(name)', src)
        self.assertIn('"rawi".equals(n)', src)
        self.assertIn("public static String qiraatError()", src)
        self.assertIn("public static String warshError()", src)
        # a failed parse must not be cached as the answer
        self.assertIsNone(
            re.search(r"catch \(Throwable ignored\) \{\s*\}\s*finally[^}]*\}\s*warshCache = map;", src),
            "a swallowed parse error still caches an empty Warsh map")
        self.assertNotIn("warshCache = map;\n    return map;\n  }\n\n  /** Full Warsh", src)
        sheet = read_src("WordSheet.java")
        self.assertIn("QuranWordInfo.qiraatError()", sheet)
        self.assertIn("QuranWordInfo.warshError()", sheet)


if __name__ == "__main__":
    unittest.main(verbosity=2)
