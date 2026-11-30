#!/usr/bin/env python3
"""Builds app/assets/riyad_v1.json from the open-licensed source, without touching the text.

Source: CheeseWithSauce/HadithsJSONFormat (MIT), folder Sunnah/riyadussalihin/.
The Arabic of every hadith is copied byte for byte (no trimming, no normalising, no re-wording);
only the book titles get their decorative tatweel removed, because they are headings, not the matn.

Checks it refuses to build on:
  * a missing or empty Arabic text
  * a hadith number that is missing, repeated or out of the 1..N run
  * a book whose numbers are not contiguous
  * a different hadith or book count than the recorded ones
  * a source commit other than the recorded one (so the text cannot change silently)

Usage: python3 data/build_riyad.py [--check]
  --check  rebuild in memory and compare with the committed asset; exit 1 on any difference
"""
import hashlib
import json
import os
import re
import sys
import urllib.request

REPO = "CheeseWithSauce/HadithsJSONFormat"
COMMIT = "1ef8f97ac41cd04845081de79529d879966c6fbc"          # pinned to a commit below once the text is accepted
PATH = "Sunnah/riyadussalihin/"
EXPECT_HADITHS = 1896
EXPECT_BOOKS = 20
ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
OUT = os.path.join(ROOT, "app", "assets", "riyad_v1.json")
UA = {"User-Agent": "noor-azkar-build"}


def get(url):
    req = urllib.request.Request(url, headers=UA)
    with urllib.request.urlopen(req, timeout=60) as r:
        return r.read()


def tree():
    data = json.loads(get("https://api.github.com/repos/%s/git/trees/%s?recursive=1" % (REPO, COMMIT)))
    files = [e["path"] for e in data["tree"]
             if e["type"] == "blob" and e["path"].startswith(PATH) and e["path"].endswith(".json")]
    return sorted(files)


def arabic_title(book):
    """The Arabic part of a source book title ('1 The Book of X كتاب كذا' -> 'كتاب كذا')."""
    m = re.search(r"[\u0600-\u06FF].*$", book)
    title = m.group(0) if m else book
    return title.replace("\u0640", "").strip()   # drop decorative tatweel in headings only


def build():
    files = tree()
    rows = []
    for path in files:
        raw = get("https://raw.githubusercontent.com/%s/%s/%s" % (REPO, COMMIT, path))
        items = json.loads(raw.decode("utf-8-sig"))
        for h in items:
            rows.append(h)

    found = {}
    for h in rows:
        m = re.search(r"Riyad as-Salihin (\d+)", h.get("reference") or "")
        if not m:
            raise SystemExit("hadith without a Riyad as-Salihin number: %r" % (h.get("reference"),))
        num = int(m.group(1))
        text = h.get("arabic") or ""
        if not text.strip():
            raise SystemExit("empty Arabic text at %s" % num)
        name = h.get("book") or ""
        key = arabic_title(name)
        if key not in found:
            found[key] = {"title": key,
                          "title_en": re.sub(r"^\d+\s*", "", name.split(key)[0]).strip(),
                          "items": []}
        found[key]["items"].append([num, text])

    # The source files are not ordered by hadith number; the numbering is the book's own order,
    # so sort by it. The text itself is never touched.
    books = sorted(found.values(), key=lambda b: min(n for n, _ in b["items"]))
    for b in books:
        b["items"].sort(key=lambda it: it[0])

    for b in books:
        nums = [n for n, _ in b["items"]]
        if nums != list(range(nums[0], nums[0] + len(nums))):
            raise SystemExit("book %r has a gap in its numbers" % b["title"])
    all_nums = [n for b in books for n, _ in b["items"]]
    if sorted(all_nums) != list(range(1, len(all_nums) + 1)):
        raise SystemExit("the book's hadith numbers are not 1..N")
    if len(all_nums) != EXPECT_HADITHS:
        raise SystemExit("expected %d hadiths, found %d" % (EXPECT_HADITHS, len(all_nums)))
    if len(books) != EXPECT_BOOKS:
        raise SystemExit("expected %d books, found %d" % (EXPECT_BOOKS, len(books)))

    for i, b in enumerate(books):
        b["n"] = i + 1
        b["first"] = b["items"][0][0]
        b["last"] = b["items"][-1][0]
        b["count"] = len(b["items"])

    digest = hashlib.sha256()
    for b in books:
        for n, t in b["items"]:
            digest.update(("%d\t%s\n" % (n, t)).encode("utf-8"))

    doc = {
        "meta": {
            "title": "رياض الصالحين",
            "author": "الإمام يحيى بن شرف النووي (ت 676 هـ)",
            "source_repo": REPO,
            "source_path": PATH,
            "source_commit": COMMIT,
            "source_url": "https://github.com/%s" % REPO,
            "license": "MIT",
            "license_file": "https://github.com/%s/blob/main/LICENSE" % REPO,
            "license_note": "المتن لكتاب كلاسيكي (النووي، ت 676 هـ). المصدر بيوزّع الملفات تحت MIT ومكتوب في README بتاعه إن النص مأخوذ من sunnah.com؛ ده مسجّل هنا للأمانة.",
            "grades": "المصدر مش بيوفّر درجة لكل حديث: حقل grade فاضي في معظم الأحاديث وفيه ترجمة إنجليزي في 265 حديث، فمش بنستخدمه ومفيش أي تصنيف من عندنا.",
            "review": "مفيش مراجعة شرعية مننا، ومفيش حديث متعَلّم إنه صحيح أو موثّق من جهة التطبيق.",
            "text_sha256": digest.hexdigest(),
            "hadiths": len(all_nums),
            "books": len(books),
            "fetched": "2026-11-30",
        },
        "books": books,
    }
    return json.dumps(doc, ensure_ascii=False, separators=(",", ":"))


def main():
    text = build()
    if "--check" in sys.argv:
        with open(OUT, encoding="utf-8") as f:
            have = f.read()
        if have != text:
            print("RIYAD ASSET DIFFERS from a fresh build of the source", file=sys.stderr)
            return 1
        print("riyad asset matches the source build")
        return 0
    with open(OUT, "w", encoding="utf-8") as f:
        f.write(text)
    doc = json.loads(text)
    print("wrote %s (%d bytes, %d hadiths, %d books, sha256 %s)"
          % (OUT, len(text.encode("utf-8")), doc["meta"]["hadiths"], doc["meta"]["books"],
             doc["meta"]["text_sha256"]))
    return 0


if __name__ == "__main__":
    sys.exit(main())
