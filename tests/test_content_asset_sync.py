#!/usr/bin/env python3
"""Tests for canonical data/ to packaged app asset synchronization."""
import os
import tempfile
import unittest

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
import sys
sys.path.insert(0, os.path.join(ROOT, "data"))
from sync_content_assets import synchronize


class ContentAssetSyncTests(unittest.TestCase):
    def make_tree(self, root):
        for source, target in (
            ("data/hadith_v2.json", "app/assets/hadith_v2.json"),
            ("data/azkar_v2.json", "app/assets/azkar_v2.json"),
            ("data/tajweed_lessons_v1.json", "app/assets/tajweed_lessons_v1.json"),
            ("data/mutashabih_v1.json", "app/assets/mutashabih_v1.json"),
            ("data/ayah_fawaid_v1.json", "app/assets/ayah_fawaid_v1.json"),
            ("data/word_meanings_v1.json", "app/assets/word_meanings_v1.json"),
        ):
            source_path = os.path.join(root, source)
            target_path = os.path.join(root, target)
            os.makedirs(os.path.dirname(source_path), exist_ok=True)
            os.makedirs(os.path.dirname(target_path), exist_ok=True)
            with open(source_path, "wb") as stream:
                stream.write(("canonical:" + source).encode("utf-8"))
            with open(target_path, "wb") as stream:
                stream.write(b"stale")

    def test_check_is_read_only_and_detects_drift(self):
        with tempfile.TemporaryDirectory() as root:
            self.make_tree(root)
            self.assertEqual(len(synchronize(root=root, write=False)), 6)
            with open(os.path.join(root, "app/assets/azkar_v2.json"), "rb") as stream:
                self.assertEqual(stream.read(), b"stale")

    def test_write_repairs_drift_and_followup_check_passes(self):
        with tempfile.TemporaryDirectory() as root:
            self.make_tree(root)
            self.assertEqual(synchronize(root=root, write=True), [])
            self.assertEqual(synchronize(root=root, write=False), [])
            for source, target in (
                ("data/hadith_v2.json", "app/assets/hadith_v2.json"),
                ("data/azkar_v2.json", "app/assets/azkar_v2.json"),
                ("data/tajweed_lessons_v1.json", "app/assets/tajweed_lessons_v1.json"),
                ("data/mutashabih_v1.json", "app/assets/mutashabih_v1.json"),
                ("data/ayah_fawaid_v1.json", "app/assets/ayah_fawaid_v1.json"),
            ("data/word_meanings_v1.json", "app/assets/word_meanings_v1.json"),
            ):
                with open(os.path.join(root, source), "rb") as left:
                    with open(os.path.join(root, target), "rb") as right:
                        self.assertEqual(left.read(), right.read())


if __name__ == "__main__":
    unittest.main(verbosity=2)
