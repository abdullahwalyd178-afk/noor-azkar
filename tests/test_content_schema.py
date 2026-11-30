#!/usr/bin/env python3
"""Validate bundled v2 content against the checked-in JSON Schema contracts.

This is structural validation only. It does not authenticate religious content,
verify a narrator/route, or certify a scholar's grading.
"""
import json
import os
import re
import unittest

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
SCHEMAS = os.path.join(ROOT, "schemas")


def load_json(*parts):
    with open(os.path.join(ROOT, *parts), encoding="utf-8") as stream:
        return json.load(stream)


def schema_error(value, schema, root, path="$"):
    """Small dependency-free validator for the JSON Schema keywords used here."""
    if "$ref" in schema:
        ref = schema["$ref"]
        if not ref.startswith("#/$defs/"):
            return "%s: unsupported schema reference %s" % (path, ref)
        target = root["$defs"][ref.rsplit("/", 1)[1]]
        return schema_error(value, target, root, path)

    expected = schema.get("type")
    types = expected if isinstance(expected, list) else [expected] if expected else []
    if types:
        def matches(kind):
            if kind == "object": return isinstance(value, dict)
            if kind == "array": return isinstance(value, list)
            if kind == "string": return isinstance(value, str)
            if kind == "boolean": return isinstance(value, bool)
            if kind == "integer": return isinstance(value, int) and not isinstance(value, bool)
            if kind == "number": return isinstance(value, (int, float)) and not isinstance(value, bool)
            if kind == "null": return value is None
            return False
        if not any(matches(kind) for kind in types):
            return "%s: expected %s, got %s" % (path, "|".join(types), type(value).__name__)

    if "const" in schema and value != schema["const"]:
        return "%s: %r does not equal const %r" % (path, value, schema["const"])
    if "enum" in schema and value not in schema["enum"]:
        return "%s: %r is not in enum %r" % (path, value, schema["enum"])
    if isinstance(value, str) and "pattern" in schema and not re.search(schema["pattern"], value):
        return "%s: string does not match pattern %s" % (path, schema["pattern"])
    if isinstance(value, str) and len(value) < schema.get("minLength", 0):
        return "%s: string shorter than minLength" % path
    if isinstance(value, (int, float)) and not isinstance(value, bool) and value < schema.get("minimum", float("-inf")):
        return "%s: number below minimum" % path

    if isinstance(value, dict):
        missing = [key for key in schema.get("required", []) if key not in value]
        if missing:
            return "%s: missing required properties %s" % (path, ", ".join(missing))
        if len(value) < schema.get("minProperties", 0):
            return "%s: too few object properties" % path
        props = schema.get("properties", {})
        for key, child in value.items():
            if key in props:
                error = schema_error(child, props[key], root, path + "." + key)
                if error: return error
            elif schema.get("additionalProperties") is False:
                return "%s.%s: additional property is not allowed" % (path, key)
            elif isinstance(schema.get("additionalProperties"), dict):
                error = schema_error(child, schema["additionalProperties"], root, path + "." + key)
                if error: return error

    if isinstance(value, list) and len(value) < schema.get("minItems", 0):
        return "%s: too few array items" % path
    if isinstance(value, list) and "items" in schema:
        for index, child in enumerate(value):
            error = schema_error(child, schema["items"], root, "%s[%d]" % (path, index))
            if error: return error
    return None


class ContentSchemaTests(unittest.TestCase):
    @classmethod
    def setUpClass(cls):
        cls.hadith_schema = load_json("schemas", "hadith-v2.schema.json")
        cls.azkar_schema = load_json("schemas", "azkar-v2.schema.json")
        cls.hadith = load_json("data", "hadith_v2.json")
        cls.azkar = load_json("data", "azkar_v2.json")

    def assert_valid(self, value, schema):
        error = schema_error(value, schema, schema)
        self.assertIsNone(error, error)

    def test_hadith_data_and_packaged_asset_match_schema(self):
        self.assert_valid(self.hadith, self.hadith_schema)
        self.assertEqual(self.hadith, load_json("app", "assets", "hadith_v2.json"))

    def test_azkar_data_and_packaged_asset_match_schema(self):
        self.assert_valid(self.azkar, self.azkar_schema)
        self.assertEqual(self.azkar, load_json("app", "assets", "azkar_v2.json"))

    def test_hadith_identity_and_collection_counts_are_preserved(self):
        ids = [item["id"] for item in self.hadith]
        self.assertEqual(len(ids), len(set(ids)))
        kinds = [item["kind"] for item in self.hadith]
        self.assertEqual((kinds.count("nawawi"), kinds.count("qudsi"), kinds.count("nabawi")), (42, 39, 1))
        self.assertEqual(len(self.hadith), 82)

    def test_azkar_ids_and_categories_are_valid(self):
        items = self.azkar["items"]
        ids = [item["id"] for item in items]
        self.assertEqual(len(ids), len(set(ids)))
        for item in items:
            self.assertIn(item["cat"], self.azkar["cats"], item["id"])
            if "duplicate_of" in item:
                self.assertIn(item["duplicate_of"], set(ids), item["id"])
        self.assertEqual(len(items), 77)

    def test_route_scoped_and_multi_part_evidence_is_not_flattened(self):
        q30 = next(item for item in self.hadith if item["id"] == "q30")
        self.assertEqual(len(q30["parts"]), 2)
        self.assertTrue(q30["grade_scope"])
        self.assertTrue(all(isinstance(scope, str) for scope in q30["grade_scope"]))

    def test_schema_rejects_missing_required_fields(self):
        broken = dict(self.hadith[0])
        del broken["narrator"]
        self.assertIn("narrator", schema_error([broken], self.hadith_schema, self.hadith_schema))

    def test_schema_rejects_invalid_status(self):
        broken = dict(self.hadith[0])
        broken["status"] = "authenticated"
        self.assertIn("authenticated", schema_error([broken], self.hadith_schema, self.hadith_schema))

    def test_legacy_collections_remain_parseable_and_untouched(self):
        nawawi = load_json("app", "assets", "nawawi.json")
        qudsi = load_json("app", "assets", "qudsi.json")
        self.assertEqual(len(nawawi), 42)
        self.assertEqual(len(qudsi), 40)
        self.assertTrue(all(set(item) == {"n", "t"} for item in nawawi + qudsi))


if __name__ == "__main__":
    unittest.main(verbosity=2)
