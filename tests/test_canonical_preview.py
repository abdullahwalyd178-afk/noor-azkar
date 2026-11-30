#!/usr/bin/env python3
"""Regression tests for the lossless, deterministic canonical-content preview."""
import hashlib
import json
import os
import sys
import unittest

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
sys.path.insert(0, os.path.join(ROOT, "data"))
sys.path.insert(0, os.path.join(ROOT, "tests"))

from canonical_content_preview import build_preview, stable_hash
from test_content_schema import load_json, schema_error


class CanonicalPreviewTests(unittest.TestCase):
    @classmethod
    def setUpClass(cls):
        cls.preview = build_preview()
        cls.schema = load_json("schemas", "canonical-content-preview-v1.schema.json")
        cls.hadith = load_json("data", "hadith_v2.json")
        cls.azkar = load_json("data", "azkar_v2.json")["items"]

    def test_preview_matches_its_schema(self):
        error = schema_error(self.preview, self.schema, self.schema)
        self.assertIsNone(error, error)

    def test_counts_and_canonical_ids_are_stable(self):
        self.assertEqual(self.preview["source_snapshot"], {
            "hadith_records": 82, "azkar_records": 77, "record_count": 159
        })
        ids = [item["canonical_record_id"] for item in self.preview["records"]]
        self.assertEqual(len(ids), len(set(ids)))
        self.assertEqual(len(ids), 159)

    def test_every_source_record_is_preserved_exactly(self):
        records = self.preview["records"]
        for source_name, source in (("data/hadith_v2.json", self.hadith),
                                    ("data/azkar_v2.json", self.azkar)):
            selected = [r for r in records if r["source_asset"] == source_name]
            self.assertEqual(len(selected), len(source), source_name)
            for record in selected:
                original = source[record["source_index"]]
                self.assertEqual(record["payload"], original, record["canonical_record_id"])
                self.assertEqual(record["source_record_id"], original["id"])
                self.assertEqual(record["payload_sha256"], stable_hash(original))
                self.assertEqual(
                    record["text_sha256"],
                    hashlib.sha256(original["text"].encode("utf-8")).hexdigest()
                )

    def test_multi_part_and_route_scoped_data_survive_without_flattening(self):
        q30 = next(r["payload"] for r in self.preview["records"]
                   if r["canonical_record_id"] == "hadith:q30")
        self.assertEqual(len(q30["parts"]), 2)
        self.assertGreater(len(q30["grade_scope"]), 0)
        self.assertTrue(all(isinstance(x, str) for x in q30["grade_scope"]))

    def test_azkar_duplicate_and_evening_policy_survive(self):
        z22 = next(r["payload"] for r in self.preview["records"]
                   if r["canonical_record_id"] == "azkar:z22")
        self.assertEqual(z22["duplicate_of"], "z46")
        self.assertEqual(z22["evening_policy"], "duplicate")

    def test_preview_serialization_is_deterministic(self):
        first = json.dumps(build_preview(), ensure_ascii=False, indent=2) + "\n"
        second = json.dumps(build_preview(), ensure_ascii=False, indent=2) + "\n"
        self.assertEqual(first, second)


if __name__ == "__main__":
    unittest.main(verbosity=2)
