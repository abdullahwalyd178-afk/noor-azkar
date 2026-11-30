"""Structural tests for the content database. They check shape and consistency only;
they do NOT judge whether any religious content is correct.

Run from anywhere:  python3 tests/test_data.py   (or: python3 -m unittest discover -s tests)
"""
import json, os, re, tempfile, unittest

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
DATA = os.path.join(ROOT, "data")
ASSETS = os.path.join(ROOT, "app", "assets")


def load_json(path):
    """Fail loudly if the file is missing or is not valid JSON."""
    if not os.path.isfile(path):
        raise FileNotFoundError("missing data file: " + path)
    with open(path, encoding="utf-8") as f:
        return json.load(f)


H = load_json(os.path.join(DATA, "hadith_v2.json"))
Z = load_json(os.path.join(DATA, "azkar_v2.json"))
KINDS = {"nawawi", "qudsi", "nabawi"}


class LoaderTests(unittest.TestCase):
    def test_missing_file_fails(self):
        with self.assertRaises(FileNotFoundError):
            load_json(os.path.join(DATA, "does_not_exist.json"))

    def test_corrupt_file_fails(self):
        with tempfile.NamedTemporaryFile("w", suffix=".json", delete=False, encoding="utf-8") as t:
            t.write("{ not json")
        try:
            with self.assertRaises(ValueError):
                load_json(t.name)
        finally:
            os.unlink(t.name)


class HadithStructure(unittest.TestCase):
    def test_counts(self):
        self.assertEqual(len(H), 82)
        self.assertEqual(sum(h["kind"] == "nawawi" for h in H), 42)

    def test_required_fields_and_types(self):
        for h in H:
            for k in ("id", "kind", "num", "narrator", "text", "takhrij", "grades", "note", "topics"):
                self.assertIn(k, h, h.get("id"))
            self.assertIsInstance(h["grades"], list, h["id"])
            self.assertIsInstance(h["topics"], list, h["id"])
            self.assertIn(h["kind"], KINDS, h["id"])

    def test_unique_ids(self):
        ids = [h["id"] for h in H]
        self.assertEqual(len(ids), len(set(ids)))

    def test_no_html(self):
        for h in H:
            self.assertFalse(re.search(r"<[^>]+>|&\w+;", h["text"] + h["takhrij"] + h["note"]), h["id"])

    def test_no_footnote_markers(self):
        for h in H:
            self.assertFalse(re.search(r"\(\d+\)", h["text"]), h["id"])

    def test_text_nonempty(self):
        for h in H:
            self.assertGreater(len(h["text"]), 30, h["id"])

    def test_named_cases(self):
        d = {h["id"]: h for h in H}
        for k in ("n41", "n19", "q1", "q11", "q20"):
            self.assertTrue(d[k]["note"], k)
        self.assertEqual(d["q20"]["kind"], "nabawi")


class AzkarStructure(unittest.TestCase):
    def test_top_level(self):
        self.assertIn("cats", Z)
        self.assertIn("items", Z)

    def test_unique_ids(self):
        ids = [z["id"] for z in Z["items"]]
        self.assertEqual(len(ids), len(set(ids)))

    def test_fields_and_cats(self):
        for z in Z["items"]:
            for k in ("id", "cat", "count", "text", "grades", "verified", "quran"):
                self.assertIn(k, z, z.get("id"))
            self.assertIn(z["cat"], Z["cats"], z["id"])
            self.assertIsInstance(z["count"], int, z["id"])
            self.assertGreaterEqual(z["count"], 1, z["id"])
            self.assertTrue(z["text"].strip(), z["id"])

    def test_flags_consistent(self):
        for z in Z["items"]:
            self.assertEqual(z["verified"], bool(z["grades"]) or z["quran"], z["id"])

    def test_z61_unverified(self):
        z = [x for x in Z["items"] if x["id"] == "z61"][0]
        self.assertFalse(z["verified"])


class AssetsInSync(unittest.TestCase):
    def test_assets_match_data(self):
        for name in ("hadith_v2.json", "azkar_v2.json"):
            with open(os.path.join(DATA, name), "rb") as a, open(os.path.join(ASSETS, name), "rb") as b:
                self.assertEqual(a.read(), b.read(), name + " differs between data/ and app/assets/")

    def test_other_assets_parse(self):
        for name in ("nawawi.json", "qudsi.json", "topics.json"):
            load_json(os.path.join(ASSETS, name))


if __name__ == "__main__":
    unittest.main(verbosity=2)
