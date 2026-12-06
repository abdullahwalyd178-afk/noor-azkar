# Quran word sheet (WordSheet) — wiring notes

The mushaf screen's tap-a-word popup. Tap any word on a mushaf page to open it;
swipe still turns pages. The sheet has four tabs plus a tafsir button, a note editor,
last-read, the khatmah card, and a reciter bar.

## What was built (this work)

The popup did **not** exist on the branch — only `AyahExtrasActivity` (whole-ayah
meanings / mutashabih / fawaid, no tabs, no tap handling). Everything below was built
new on `integration/all-features`, except the المعنى tab's data source, which reuses
the already-wired `WahyContent.meanings` (now filtered to the tapped word).

## Files

| File | Role |
| --- | --- |
| `app/src/com/abdullah/unlockpic/WordSheet.java` | The popup activity: 4 tabs + تفاسير + ملاحظة + آخر قراءة + ختمتي + reciter bar |
| `app/src/com/abdullah/unlockpic/TafsirActivity.java` | Tafsir screen: 3 book tabs (الميسر / السعدي / ابن كثير) |
| `app/src/com/abdullah/unlockpic/QuranWordInfo.java` | All data loaders (morphology, MASAQ, earab, qiraat, Warsh, tafsir, timings) |
| `app/src/com/abdullah/unlockpic/QuranWordData.java` | Pure-Java parsers/labels/normalization (unit-tested on a plain JDK) |
| `app/src/com/abdullah/unlockpic/QuranNotes.java` | SharedPreferences storage: notes, last-read, khatmah |
| `app/src/com/abdullah/unlockpic/MushafView.java` | + word-rect recording, `wordAt(x, y)`, `setHighlightedWord(...)` — the 903435db sizing is untouched |
| `app/src/com/abdullah/unlockpic/MushafActivity.java` | + tap detection (onSingleTapUp), reciter bar, last-read saving |
| `app/src/com/abdullah/unlockpic/QuranAudio.java` | + reciter support (Yasser via everyayah, Alafasy via islamic.network), `playAyah`, `position()` |
| `app/src/com/abdullah/unlockpic/WahyGlyphs.java` | + `wordNumberInAyah`, `wordIdsForAyah` |
| `app/AndroidManifest.xml` | WordSheet + TafsirActivity registered (test_structure.py enforces this) |
| `build.sh` | Stages `data/wahy/The_Holy_Quran.db` into `app/assets/wahy/` (timings source) |
| `tests/QuranWordDataTest.java`, `tests/test_quran_word_data.sh` | Plain-JDK tests for QuranWordData |
| `tests/test_quran_word_ids.py` | CI join checks (glyph word ids ↔ morphology ↔ TB_Word timings) |

## Tabs and their data

- **المعنى** — `word_meanings_v1.json` via `WahyContent` (already on the branch), filtered to
  entries whose phrase contains the tapped word (normalized); falls back to all the ayah's
  meanings when nothing matches the word.
- **التصريف** — `app/assets/quran/quran-morphology.txt` (QAC, GPL, 77,429 words). The file is
  copied to internal storage once; an in-memory offset index maps word key → file offset, so a
  lookup reads only that word's segment lines. Shows الجذر / الصيغة / نوع الكلمة for the stem,
  then one row per segment.
- **الإعراب** — `app/assets/quran/irab/MASAQ.db.gz` (MASAQ, CC BY NC 3.0, 157,676 rows).
  Gunzipped to internal storage once (59 MB), opened read-only, queried per word. Plus the
  whole-ayah prose i'rab from `app/assets/quran/tafsir/earab.json` (6,236 entries, HTML stripped).
- **القراءات** — `app/assets/quran/qiraat/qiraat.json.gz` (Quranpedia, stream-scanned from the
  gzipped asset per lookup; groups whose phrase covers the tapped word are marked ◂). Below it,
  the full Warsh text of the ayah from `app/assets/quran/qiraat/mushafs-4.json.gz`, with words
  that differ from Hafs highlighted gold (position-wise diff that keeps the base letters —
  أ/إ/آ/ٱ, ى, ة, ئ, ؤ and the dagger alef are real differences between the readings).
  **Join rule: use `number_in_hafs`, never the dump's `number`** — the dump counts the Basmala
  as ayah 1 of every surah. Multi-element `number_in_hafs` arrays (surah 1) map to the last
  element (the ayah itself).
- **Tafsir** — the per-book JSON dumps (islamic-data-assets: `{muyassar,saady,katheer}.json`) live in
  `data/tafsir/` as repo-only source copies, out of the APK. At runtime the same three books are read
  from the bundled `app/assets/tafsir/<book>/<surah>.gz` set (`spa5k/tafsir_api`, 114 files per book,
  all 6,236 ayat): `QuranWordInfo.tafsir()` reads the JSON when a checkout has it and falls back to the
  gzip, so the tafsir screen and the word sheet keep working with nothing packaged twice.

## Reciter bar (مشاري العفاسي by default — ياسر الدوسري اختياري)

- Yasser: `https://everyayah.com/data/Yasser_Ad-Dussary_128kbps/SS SAAA.mp3` (6-digit
  surah+ayah, e.g. `002229.mp3`) — verified reachable 2026-12-06 (HTTP 200, audio/mpeg).
- Alafasy: the existing islamic.network CDN path (global ayah number).
- The switch is the preference `quran_reciter`; `QuranAudio.playAyah(surah, ayah, after)`
  resolves the URL per reciter. `QuranAudio.play(ayahIndex, after)` (used by
  QuranReaderActivity) now resolves through the same reciter-aware path.
- The mushaf screen's bar plays the page's ayat in order when "استمرار" is on, and polls
  `QuranAudio.position()` every 180 ms to highlight the current word in `MushafView`.

## Word timings — honest limitation

Timings come from `TB_Word.<reciter>_timing` in `data/wahy/The_Holy_Quran.db` (one start-time
number per word, e.g. 2:229 word 6 alafasy). `TB_RecitationTimings` is EMPTY (0 rows) and
`TB_Word_Info` is EMPTY (0 rows) — neither is used. **There is no Yasser timing column** in
the Wahy data, so Yasser plays audio without word highlighting; the sheet and the bar say
so instead of faking it. Timed reciters: Alafasy, Husary, Minshawy, Abdulbasit, Sudais,
Shaatree, Hani Rifai, Shuraym.

## Local storage (QuranNotes, SharedPreferences "s")

- Note per ayah: `quran_note_<global ayah index>`.
- Last-read: `quran_last_sura` / `quran_last_ayah` (saved by MushafActivity on every render).
- Khatmah: `quran_khatmah_from/to/current` (global ayah indices). A khatmah covers the whole
  Quran from the start ayah; the wird is one mushaf page; "أتممت الورد" advances to the next
  page. The Wahy tables TB_AyahNote / TB_Khatmah / TB_Bookmark are schema references only
  (no usable content), so nothing is imported from them.

## First-use costs (lazy, once per install)

Morphology copy 6.3 MB + index scan; MASAQ gunzip 59 MB (first i'rab tap, ~1 s);
Wahy DB copy 14 MB (first timed playback). Nothing happens at app start.

## Device-test gaps (not verifiable in CI)

- Tap hit-testing and the 903435db overlap fix on a real device (An'am p.150).
- WordSheet rendering with real fonts; the gold Warsh highlighting.
- Yasser audio playback from everyayah on a real network (verified only by HTTP HEAD/GET
  from this VM); Alafasy playback; the 180 ms highlight polling smoothness.
- MASAQ gunzip time and storage on a real phone (59 MB in internal storage).
- The khatmah flow end-to-end (create → complete wird → next page).
