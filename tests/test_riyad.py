"""Checks the bundled Riyad as-Salihin asset: complete numbering, untouched text, recorded licence.

These are structure checks, not a proof of authenticity and not a scholarly review.
"""
import hashlib
import json
import os
import re
import unittest

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
ASSET = os.path.join(ROOT, "app", "assets", "riyad_v1.json")
SRC = os.path.join(ROOT, "app", "src", "com", "abdullah", "unlockpic")


def load():
    with open(ASSET, encoding="utf-8") as f:
        return json.load(f)


class RiyadAsset(unittest.TestCase):
    @classmethod
    def setUpClass(cls):
        cls.doc = load()
        cls.books = cls.doc["books"]
        cls.meta = cls.doc["meta"]

    def test_counts(self):
        self.assertEqual(self.meta["hadiths"], 1896)
        self.assertEqual(self.meta["books"], 20)
        self.assertEqual(sum(b["count"] for b in self.books), 1896)
        self.assertEqual(sum(len(b["items"]) for b in self.books), 1896)

    def test_numbers_are_the_full_run(self):
        nums = [n for b in self.books for n, _ in b["items"]]
        self.assertEqual(sorted(nums), list(range(1, 1897)), "the numbering must be 1..1896 with no gap")

    def test_every_book_is_contiguous_and_ordered(self):
        for b in self.books:
            nums = [n for n, _ in b["items"]]
            self.assertEqual(nums, sorted(nums), b["title"])
            self.assertEqual(nums, list(range(nums[0], nums[0] + len(nums))), b["title"])
            self.assertEqual(b["first"], nums[0])
            self.assertEqual(b["last"], nums[-1])
            self.assertEqual(b["count"], len(nums))

    def test_no_empty_or_mangled_text(self):
        for b in self.books:
            self.assertTrue(b["title"].strip(), "book without a title")
            self.assertRegex(b["title"], r"[\u0600-\u06FF]", b["title"])
            for n, text in b["items"]:
                self.assertTrue(text.strip(), "empty text at %d" % n)
                self.assertRegex(text, r"[\u0600-\u06FF]", "no Arabic at %d" % n)
                self.assertNotRegex(text, r"[A-Za-z]{4,}", "Latin words inside the Arabic at %d" % n)

    def test_text_hash_matches_the_recorded_one(self):
        digest = hashlib.sha256()
        for b in self.books:
            for n, t in b["items"]:
                digest.update(("%d\t%s\n" % (n, t)).encode("utf-8"))
        self.assertEqual(digest.hexdigest(), self.meta["text_sha256"],
                         "the bundled text changed without the recorded hash being updated")

    def test_source_and_licence_are_recorded(self):
        self.assertEqual(self.meta["license"], "MIT")
        self.assertIn("CheeseWithSauce/HadithsJSONFormat", self.meta["source_repo"])
        self.assertIn("github.com", self.meta["source_url"])
        self.assertIn("LICENSE", self.meta["license_file"])
        self.assertRegex(self.meta["source_commit"], r"^[0-9a-f]{40}$", "the source commit must be pinned")
        self.assertIn("sunnah.com", self.meta["license_note"], "the provenance caveat must stay in the asset")
        self.assertIn("مراجعة شرعية", self.meta["review"])

    def test_no_grading_is_claimed(self):
        # The source's grade field is unreliable, so the asset carries no grade at all.
        self.assertIn("grade", self.meta["grades"])
        for b in self.books:
            for item in b["items"]:
                self.assertEqual(len(item), 2, "a hadith entry is [number, text] only")

    def test_reader_shows_source_and_never_grades(self):
        act = open(os.path.join(SRC, "RiyadActivity.java"), encoding="utf-8").read()
        self.assertIn('Json.object(this, "riyad_v1.json")', act,
                      "one shared, non-throwing read so the book is not parsed per screen")
        self.assertIn('"ry_fav"', act)
        self.assertIn("RiyadSearch.score", act)
        self.assertIn("license_note", act)
        for banned in ("صحيح", "حسن", "ضعيف", "موثّق", "verified"):
            self.assertNotIn(banned, act.replace("مفيش مراجعة شرعية", ""))

    def test_builder_pins_the_source(self):
        build = open(os.path.join(ROOT, "data", "build_riyad.py"), encoding="utf-8").read()
        self.assertRegex(build, r'COMMIT = "[0-9a-f]{40}"')
        self.assertIn("--check", build)
        self.assertIn("EXPECT_HADITHS = 1896", build)


if __name__ == "__main__":
    unittest.main(verbosity=2)
