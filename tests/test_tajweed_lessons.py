#!/usr/bin/env python3
"""Validate introductory Tajweed lesson structure and every linked Quran excerpt.

The checks verify references against the bundled Tanzil text. They do not assess
pronunciation, certify a rule application, or replace a qualified Tajweed teacher.
"""
import json
import os
import re
import unittest
import sys

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
sys.path.insert(0, os.path.join(ROOT, "tests"))
from test_content_schema import schema_error
LESSONS = os.path.join(ROOT, "app", "assets", "tajweed_lessons_v1.json")
QURAN = os.path.join(ROOT, "app", "assets", "quran_uthmani.txt")


def normalize_arabic(value):
    value = re.sub(r"[\u0610-\u061A\u064B-\u065F\u0670\u06D6-\u06ED\u0640\u200B-\u200F\uFEFF]", "", value)
    for old, new in (("أ", "ا"), ("إ", "ا"), ("آ", "ا"), ("ٱ", "ا"),
                     ("ى", "ي"), ("ة", "ه"), ("ؤ", "و"), ("ئ", "ي")):
        value = value.replace(old, new)
    return " ".join(value.split())


def load_verses():
    verses = {}
    with open(QURAN, encoding="utf-8") as stream:
        for line in stream:
            if not line.strip() or line.startswith("#"):
                continue
            fields = line.rstrip("\n").split("|", 4)
            if len(fields) != 5:
                raise AssertionError("malformed Quran asset row: " + line[:80])
            surah, ayah = int(fields[0]), int(fields[1])
            verses[(surah, ayah)] = fields[4]
    return verses


class TajweedLessonTests(unittest.TestCase):
    @classmethod
    def setUpClass(cls):
        with open(LESSONS, encoding="utf-8") as stream:
            cls.doc = json.load(stream)
        with open(os.path.join(ROOT, "data", "tajweed_lessons_v1.json"), encoding="utf-8") as stream:
            cls.authoring_doc = json.load(stream)
        cls.verses = load_verses()
        with open(os.path.join(ROOT, "schemas", "tajweed-lessons-v1.schema.json"), encoding="utf-8") as stream:
            cls.schema = json.load(stream)

    def test_authoring_and_packaged_lesson_data_match(self):
        self.assertEqual(self.doc, self.authoring_doc)

    def test_lesson_document_matches_machine_schema(self):
        error = schema_error(self.doc, self.schema, self.schema)
        self.assertIsNone(error, error)

    def test_metadata_is_explicitly_a_teacher_review_draft(self):
        meta = self.doc["meta"]
        self.assertEqual(meta["version"], 1)
        self.assertEqual(meta["riwaya"], "حفص عن عاصم")
        self.assertEqual(meta["status"], "educational_draft_requires_teacher_review")
        self.assertIn("معلم مؤهل", meta["notice"])
        self.assertEqual(meta["source_text_license"], "Tanzil CC BY 3.0")

    def test_lesson_ids_and_rules_are_unique_and_complete(self):
        lessons = self.doc["lessons"]
        ids = [lesson["id"] for lesson in lessons]
        self.assertEqual(len(ids), len(set(ids)))
        self.assertGreaterEqual(len(lessons), 6)
        for lesson in lessons:
            self.assertTrue(lesson["title"].strip(), lesson["id"])
            self.assertTrue(lesson["summary"].strip(), lesson["id"])
            self.assertTrue(lesson["rules"], lesson["id"])
            for rule in lesson["rules"]:
                self.assertTrue(rule["name"].strip(), lesson["id"])
                self.assertTrue(rule["description"].strip(), lesson["id"])
                self.assertTrue(rule["examples"], rule["name"])

    def test_every_example_exists_in_the_exact_bundled_ayah(self):
        checked = 0
        for lesson in self.doc["lessons"]:
            for rule in lesson["rules"]:
                for example in rule["examples"]:
                    key = (example["surah"], example["ayah"])
                    self.assertIn(key, self.verses, "%s %s" % (lesson["id"], key))
                    excerpt = normalize_arabic(example["excerpt"])
                    verse = normalize_arabic(self.verses[key])
                    self.assertTrue(excerpt, example)
                    self.assertIn(excerpt, verse, "%s %s excerpt not in bundled Quran text" % (lesson["id"], key))
                    checked += 1
        self.assertGreaterEqual(checked, 10)

    def test_sources_are_https_and_lesson_copy_is_not_a_machine_grading_claim(self):
        self.assertTrue(self.doc["sources"])
        for source in self.doc["sources"]:
            self.assertTrue(source["url"].startswith("https://"), source)
        activity = open(os.path.join(ROOT, "app", "src", "com", "abdullah", "unlockpic", "TajweedActivity.java"), encoding="utf-8").read()
        self.assertIn("لا يقيّم", activity)
        self.assertNotIn("TFLite", activity)
        self.assertNotIn("ClipMap", activity)


if __name__ == "__main__":
    unittest.main(verbosity=2)
