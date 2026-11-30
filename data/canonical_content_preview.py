#!/usr/bin/env python3
"""Build a deterministic, lossless migration preview for current v2 content.

The preview wraps each original record instead of flattening or rewriting it.
No religious wording, source claim, grade, narrator, route, or review state is
inferred, corrected, merged, or discarded.
"""
import argparse
import hashlib
import json
import os

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))


def read_json(relative_path):
    with open(os.path.join(ROOT, relative_path), encoding="utf-8") as stream:
        return json.load(stream)


def stable_hash(value):
    encoded = json.dumps(
        value, ensure_ascii=False, sort_keys=True, separators=(",", ":")
    ).encode("utf-8")
    return hashlib.sha256(encoded).hexdigest()


def make_record(record_type, source_asset, index, source_record_id, collection, payload):
    text = payload.get("text")
    if not isinstance(text, str) or not text.strip():
        raise ValueError("%s has no non-empty text" % source_record_id)
    canonical_id = "%s:%s" % (record_type, source_record_id)
    return {
        "canonical_record_id": canonical_id,
        "record_type": record_type,
        "source_record_id": source_record_id,
        "source_asset": source_asset,
        "source_index": index,
        "collections": [collection],
        "text_sha256": hashlib.sha256(text.encode("utf-8")).hexdigest(),
        "payload_sha256": stable_hash(payload),
        # Preserve the complete original object, including fields unknown to this tool.
        "payload": payload,
    }


def build_preview():
    hadith_path = "data/hadith_v2.json"
    azkar_path = "data/azkar_v2.json"
    hadith = read_json(hadith_path)
    azkar_doc = read_json(azkar_path)
    azkar = azkar_doc["items"]

    records = []
    for index, item in enumerate(hadith):
        records.append(make_record(
            "hadith", hadith_path, index, item["id"],
            "hadith:" + item["kind"], item
        ))
    for index, item in enumerate(azkar):
        records.append(make_record(
            "azkar", azkar_path, index, item["id"],
            "azkar:" + item["cat"], item
        ))

    canonical_ids = [record["canonical_record_id"] for record in records]
    if len(canonical_ids) != len(set(canonical_ids)):
        raise ValueError("duplicate canonical record identity")

    return {
        "schema_version": 1,
        "source_snapshot": {
            "hadith_records": len(hadith),
            "azkar_records": len(azkar),
            "record_count": len(records),
        },
        "records": records,
    }


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument(
        "--output", default="build/canonical-content-preview-v1.json",
        help="output path relative to repository root (default: build/...)"
    )
    args = parser.parse_args()
    output_path = args.output
    if not os.path.isabs(output_path):
        output_path = os.path.join(ROOT, output_path)
    os.makedirs(os.path.dirname(output_path), exist_ok=True)

    preview = build_preview()
    with open(output_path, "w", encoding="utf-8", newline="\n") as stream:
        json.dump(preview, stream, ensure_ascii=False, indent=2)
        stream.write("\n")
    print("Wrote %d lossless records to %s" % (
        preview["source_snapshot"]["record_count"], output_path
    ))


if __name__ == "__main__":
    main()
