#!/usr/bin/env python3
"""Verify the Quran word-sheet data joins in the repo checkout (no network, no device).

Checks, all against files already on the branch:
  * the glyph database (data/wahy/quran_glyphs.db) gives the right number of distinct
    type-1 word ids per ayah, matching the QAC morphology word counts
    (app/assets/quran/quran-morphology.txt): 2:229 -> 46, 1:1 -> 4, 2:255 -> 50;
  * those word ids exist in the Wahy database (data/wahy/The_Holy_Quran.db) TB_Word table
    and carry alafasy start-time values (the recitation-timing join);
  * earab.json covers all 6,236 ayat and 2:229 is id 236;
  * qiraat.json.gz decompresses and has a 2:229 entry with variant groups;
  * mushafs-4.json.gz decompresses and its 2:229 entry joins via number_in_hafs == [236]
    (the dump's own `number` field is Quranpedia-internal and must not be used as the key).
"""
import gzip
import json
import os
import sqlite3
import sys

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
CHECKS = []


def check(cond, what):
    CHECKS.append(what)
    if not cond:
        raise AssertionError("FAIL: " + what)


def morph_word_counts():
    """(surah, ayah) -> number of distinct words in quran-morphology.txt."""
    counts = {}
    path = os.path.join(ROOT, "app/assets/quran/quran-morphology.txt")
    with open(path, encoding="utf-8") as f:
        for line in f:
            head = line.split("\t", 1)[0]
            parts = head.split(":")
            if len(parts) != 4:
                continue
            key = (int(parts[0]), int(parts[1]))
            counts[key] = counts.get(key, set())
            counts[key].add(int(parts[2]))
    return {k: len(v) for k, v in counts.items()}


def main():
    glyph_db = os.path.join(ROOT, "data/wahy/quran_glyphs.db")
    wahy_db = os.path.join(ROOT, "data/wahy/The_Holy_Quran.db")
    check(os.path.isfile(glyph_db), "glyph db present")
    check(os.path.isfile(wahy_db), "wahy db present")

    glyph = sqlite3.connect("file:%s?mode=ro" % glyph_db, uri=True)
    wahy = sqlite3.connect("file:%s?mode=ro" % wahy_db, uri=True)

    morph = morph_word_counts()
    for (sura, ayah), want in (((2, 229), 46), ((1, 1), 4), ((2, 255), 50)):
        rows = glyph.execute(
            "SELECT DISTINCT word_id FROM glyph WHERE sura = ? AND ayah = ? AND type = 1",
            (sura, ayah)).fetchall()
        ids = sorted(r[0] for r in rows if r[0] is not None and r[0] > 0)
        check(len(ids) == want,
              "glyph word ids for %d:%d == %d (got %d)" % (sura, ayah, want, len(ids)))
        check(ids == list(range(ids[0], ids[0] + len(ids))) if ids else False,
              "glyph word ids for %d:%d are consecutive" % (sura, ayah))
        check(morph.get((sura, ayah)) == want,
              "morphology word count for %d:%d == %d" % (sura, ayah, want))
        if (sura, ayah) == (2, 229):
            n = wahy.execute(
                "SELECT COUNT(*) FROM TB_Word WHERE ID IN (%s)"
                % ",".join("?" * len(ids)), ids).fetchone()[0]
            check(n == len(ids), "TB_Word has all 2:229 word ids")
            missing = wahy.execute(
                "SELECT COUNT(*) FROM TB_Word WHERE ID IN (%s)"
                % ",".join("?" * len(ids))
                + " AND (alafasy_timing IS NULL OR alafasy_timing = '')",
                ids).fetchone()[0]
            check(missing == 0, "all 2:229 words have alafasy timings")
            t = wahy.execute(
                "SELECT alafasy_timing FROM TB_Word WHERE ID = ?", (ids[5],)).fetchone()[0]
            check(t is not None and float(t) >= 0, "sample timing parses as seconds")

    # Word number inside the ayah: word 6 of 2:229 is the 6th distinct id.
    ids229 = [r[0] for r in glyph.execute(
        "SELECT DISTINCT word_id FROM glyph WHERE sura = 2 AND ayah = 229 AND type = 1"
        " ORDER BY word_id").fetchall()]
    below = glyph.execute(
        "SELECT COUNT(DISTINCT word_id) FROM glyph WHERE sura = 2 AND ayah = 229"
        " AND type = 1 AND word_id < ?", (ids229[5],)).fetchone()[0]
    check(below + 1 == 6, "wordNumberInAyah(2:229, 6th id) == 6")

    # earab: 6,236 entries, 2:229 is global id 236.
    with open(os.path.join(ROOT, "app/assets/quran/tafsir/earab.json"), encoding="utf-8") as f:
        earab = json.load(f)
    check(len(earab) == 6236, "earab has 6236 entries (got %d)" % len(earab))
    e229 = [e for e in earab if e.get("sura") == 2 and e.get("aya") == 229]
    check(len(e229) == 1 and e229[0].get("id") == 236, "earab 2:229 is id 236")

    # qiraat: 2:229 entry with variant groups.
    with gzip.open(os.path.join(ROOT, "app/assets/quran/qiraat/qiraat.json.gz"),
                   "rt", encoding="utf-8") as f:
        qiraat_doc = json.load(f)
    # The dump is an envelope: {license, schema, data}. Older commits stored the bare list.
    qiraat = qiraat_doc.get("data", qiraat_doc) if isinstance(qiraat_doc, dict) else qiraat_doc
    q229 = [e for e in qiraat if e.get("surah") == 2 and e.get("ayah") == 229]
    check(len(q229) == 1, "qiraat has a 2:229 entry")
    check(len(q229[0].get("qiraat", [])) >= 1, "qiraat 2:229 has variant groups")

    # Warsh: join via number_in_hafs, not the dump's own number.
    with gzip.open(os.path.join(ROOT, "app/assets/quran/qiraat/mushafs-4.json.gz"),
                   "rt", encoding="utf-8") as f:
        warsh_doc = json.load(f)
    # Same envelope; the mushaf payload is one mushaf object with a surahs list.
    if isinstance(warsh_doc, dict):
        warsh_doc = warsh_doc.get("data", warsh_doc)
    warsh = warsh_doc if isinstance(warsh_doc, list) else (
        [w for s in (warsh_doc.get("surahs") or []) for w in (s.get("ayahs") or [])] or [warsh_doc])
    w229 = [e for e in warsh if 236 in (e.get("number_in_hafs") or [])]
    check(len(w229) == 1, "warsh dump has exactly one entry with number_in_hafs 236")
    check(len(w229[0].get("text", "")) > 0, "warsh 2:229 text is present")

    glyph.close()
    wahy.close()
    print("test_quran_word_ids OK (%d checks)" % len(CHECKS))


if __name__ == "__main__":
    main()
