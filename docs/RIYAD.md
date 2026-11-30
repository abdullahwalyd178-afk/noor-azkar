# رياض الصالحين in the app

The book is bundled as `app/assets/riyad_v1.json` and read by `RiyadActivity` (book list, hadiths of
each book, search over the whole book, bookmarks). 1,896 hadiths in 20 books.

## Source and licence

| | |
|---|---|
| Repository | `CheeseWithSauce/HadithsJSONFormat` |
| Folder | `Sunnah/riyadussalihin/` (one JSON file per book) |
| Commit | pinned in `data/build_riyad.py` and in the asset's `meta.source_commit` |
| Licence | **MIT** — a `LICENSE` file (MIT License) at the root of that repository |
| Licence URL | https://github.com/CheeseWithSauce/HadithsJSONFormat/blob/main/LICENSE |
| The repository's own words | "Free to use in any project, no credits required", with Arabic texts and references |

**What I verified, and what I did not.** I read the repository's `LICENSE` file (MIT), its README
("Free to use in any project"), and its folder listing (20 files, one per book, Arabic text plus
references). What I could **not** verify is the chain behind the digitisation: the README says the
data was taken from **sunnah.com**, and sunnah.com's own terms are not an open licence. So the licence
we rely on is the MIT grant made by the redistributor, not a grant from sunnah.com. The book itself
(رياض الصالحين, al-Nawawi, d. 676 AH) is a classical work whose text is public domain; what a
redistributor could claim is the digitisation, and that is what carries the MIT grant.

That caveat is written into the asset (`meta.license_note`) and shown on the book's screen in the app,
so nobody has to take this document's word for it. **If the owner wants a source whose chain is clean
from top to bottom, the options are OpenITI's Shamela-derived text (CC BY-NC-SA: non-commercial,
share-alike) or asking a publisher for permission. Nothing here prevents switching: the builder reads
one folder and writes one file.**

## What was done to the text

* **Nothing.** Every Arabic hadith string is copied byte for byte. The builder refuses to run if a text
  is empty, if a number is missing, repeated or outside 1..1896, if a book's numbers have a gap, or if
  the hadith or book count changes. `tests/test_riyad.py` re-checks the numbering and recomputes a
  SHA-256 over the whole text against the hash stored in the asset, so any silent edit fails the build.
* Two things are *not* text: the hadiths are sorted by their number (the source files are not in
  numeric order), and the decorative tatweel (`كتـــــاب`) is removed from **book titles** only.
* Nothing is added: no commentary, no translation, no summary.

## Gradings

The source's `grade` field is **unreliable**: it is empty for most hadiths and, in 265 records, it
contains the English translation instead of a grading. So the asset carries no grade at all, and the
app shows none. No hadith in this book is marked "صحيح", "موثّق" or otherwise authenticated by this app.
Where the printed matn itself ends with something like `((متفق عليه))`, that is part of the text as the
book prints it, not a grading we added.

**No scholarly review has been done on this data.** A reader should treat it as a convenience copy of a
printed book, not as a verified edition.

## Narrator

The source has no separate narrator field: the narrator is part of the matn as the book prints it
("وعن ابن عمر رضي الله عنهما أن رسول الله ﷺ قال..."). I did not extract it, because extracting means
cutting the text and guessing where the narrator ends.

## Rebuilding

```
python3 data/build_riyad.py          # fetch from the pinned commit and write the asset
python3 data/build_riyad.py --check  # rebuild in memory and fail if the committed asset differs
```

## Limits

* Not tested on a device or emulator: the reader screen, the bookmarks and the search are
  compile-checked, and the search logic is unit-tested (`tests/test_riyad_search.sh`).
* Search is keyword matching on folded Arabic (diacritics, hamza, ya and ta-marbuta folded). It does
  not understand meaning, and it does not search the English or the references.
* The 20 "books" are the source's division; it has no separate chapter (باب) headings inside a book, so
  the app does not invent them.
* Bookmarks are stored on the device only.

## شاشة القراءة الجديدة (v20)

- **حديث واحد في الشاشة** بدل قائمة طويلة: العنوان فوق (الكتاب + رقم الحديث)، والنص في النص، وشريط تحت فيه: السابق، التالي، أ−، أ+، رقم.
- **السحب** يمين/شمال بين الأحاديث (السحب لليسار = الحديث اللي بعده، زي الكتاب المطبوع).
- **حجم الخط** بيتحفظ ويطبّق على كل الأحاديث.
- **رقم**: تكتب رقم حديث وتتنقل عليه لو موجود في الكتاب ده.
- **النجمة** بتحفظ الحديث في المحفوظات.
- **متابعة القراءة**: كارت في أول صفحة الكتاب بيفتح آخر حديث وقفت عنده.
- النص زي ما هو من المصدر المفتوح، ومافيش أي تعديل أو اختصار أو درجة صحة.
