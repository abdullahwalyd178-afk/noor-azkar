#!/usr/bin/env python3
"""Synchronize packaged content from the canonical data/ authoring files.

Default mode is a read-only parity check. Use --write only when intentionally
regenerating the Android assets from data/.
"""
import argparse
import os
import shutil

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
ASSET_PAIRS = (
    ("data/hadith_v2.json", "app/assets/hadith_v2.json"),
    ("data/azkar_v2.json", "app/assets/azkar_v2.json"),
    ("data/tajweed_lessons_v1.json", "app/assets/tajweed_lessons_v1.json"),
    ("data/mutashabih_v1.json", "app/assets/mutashabih_v1.json"),
    ("data/ayah_fawaid_v1.json", "app/assets/ayah_fawaid_v1.json"),
            ("data/word_meanings_v1.json", "app/assets/word_meanings_v1.json"),
)


def synchronize(root=ROOT, write=False):
    mismatches = []
    for source_rel, target_rel in ASSET_PAIRS:
        source = os.path.join(root, source_rel)
        target = os.path.join(root, target_rel)
        if not os.path.isfile(source):
            raise FileNotFoundError("canonical source missing: " + source_rel)
        if not os.path.isfile(target):
            if not write:
                mismatches.append(target_rel + " is missing")
                continue
            os.makedirs(os.path.dirname(target), exist_ok=True)
            shutil.copyfile(source, target)
            continue
        with open(source, "rb") as stream:
            source_bytes = stream.read()
        with open(target, "rb") as stream:
            target_bytes = stream.read()
        if source_bytes != target_bytes:
            if write:
                shutil.copyfile(source, target)
            else:
                mismatches.append(target_rel + " differs from " + source_rel)
    return mismatches


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    mode = parser.add_mutually_exclusive_group()
    mode.add_argument("--check", action="store_true", help="read-only parity check (default)")
    mode.add_argument("--write", action="store_true", help="regenerate packaged app assets from data/")
    args = parser.parse_args()
    mismatches = synchronize(write=args.write)
    if mismatches:
        for message in mismatches:
            print("ERROR: " + message)
        return 1
    print("Content asset parity OK" if not args.write else "Packaged content assets regenerated")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
