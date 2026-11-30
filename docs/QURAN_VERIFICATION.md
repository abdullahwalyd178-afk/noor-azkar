# Quran verification

Source: alquran.cloud, edition `quran-simple` (`https://api.alquran.cloud/v1/surah/<n>/quran-simple`), cached in `data/cache/quran_simple_subset.json` (fetched 2026-11-30) so the check runs offline. Refresh with `python3 data/verify_quran.py --refresh`.

Method (`data/verify_quran.py`): remove a title, bracketed reference, basmala/isti'adha prefix and diacritics; compare to the cited ayat. Uthmani and simple scripts place some alifs differently, so words are compared on a skeleton without alif/hamza carriers; the status says whether the plain letters were identical too.

Statuses: `exact`, `exact_alif_orthography` (same words, alif placement differs only), `partial` (the item is a prayer quoting part of the cited ayat), `mixed` (extra wording), `mismatch`/`bad_reference` (fail).

Result: 20 records checked, mismatches: 0.

| id | reference | status |
|---|---|---|
| z0 | 2:255 | exact_alif_orthography |
| z1 | 112:1-4 | exact |
| z2 | 113:1-5 | exact |
| z3 | 114:1-6 | exact_alif_orthography |
| z24 | 2:255 | exact_alif_orthography |
| z62 | 2:201 | partial |
| z63 | 20:25-26 | partial |
| z64 | 20:114 | partial |
| z65 | 2:286 | partial |
| z66 | 17:24 | partial |
| z67 | 25:74 | partial |
| z68 | 3:8 | exact |
| z69 | 7:23 | partial |
| z70 | 2:127 | partial |
| q100 | 1:1-7 | exact |
| q101 | 2:255 | exact_alif_orthography |
| q102 | 2:285-286 | exact |
| q103 | 112:1-4 | exact |
| q104 | 113:1-5 | exact |
| q105 | 114:1-6 | exact |

Limits: only the 20 records that carry `quran_ref` are covered; a Quranic verse quoted inside a hadith text (e.g. in Nawawi/Qudsi records) was not checked. q100-q105 are now covered. z0 and z24 contain the isti'adha / a title around the ayah; z0 carries a recorded Albani grade about an *addition*, which this check does not evaluate.
