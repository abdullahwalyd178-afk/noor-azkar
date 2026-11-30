# Azkar verification (77 records)

Generated from `app/assets/azkar_v2.json` and `data/reports/audit.json`. Text, evening variants, counts and grades are unchanged from the backup.

Summary: {"disputed": 24, "needs_review": 45, "unverified": 1, "verified": 7}

## What is and is not verified
- Quran records: only full exact or orthographic-only matches are `verified`. Records matched only as a partial excerpt remain `needs_review`; a partial match does not prove the entire stored text is an exact Quran quotation.
- Repetition counts: **no count is source-verified** (18 records have a count above 1; each carries `count_not_source_verified:N`, and the app says so).
- Morning/evening: only 5 of 23 morning/evening records carry a separate evening wording (`ev`); the others are listed as `no_separate_evening_wording` (valid only if the same wording is used morning and evening: needs a scholar to confirm).
- z61 has no grade and is not a Quran verse: `unverified` with `no_grades_no_source`.
- Records z0, z4, z7, z8, z9, z10, z11, z12, z14, z16, z18, z21, z22 have recorded criticism: `disputed`; the criticism and the approving grades are both shown. Whether a weak part is an addition to an authentic core needs a scholar (z0: the recorded Albani grade calls an addition irregular).

## Flag changes (from the records' own grades)
| id | weak | disputed | triggered by |
|---|---|---|---|
| z4 | True -> True | False -> True | الألباني / ضعيف الأدب المفرد / ضعيف بهذا اللفظ |
| z7 | True -> True | False -> True | الألباني / ضعيف أبي داود / ضعيف; الألباني / السلسلة الضعيفة / ضعيف |
| z8 | True -> True | False -> True | الألباني / هداية الرواة / إسناده ضعيف |
| z9 | True -> True | False -> True | الألباني / ضعيف الجامع / ضعيف; الألباني / هداية الرواة / فيه] جعفر بن ميمون ؛ وفيه ضعف |
| z10 | True -> True | False -> True | الألباني / ضعيف الجامع / ضعيف; الألباني / ضعيف النسائي / ضعيف |
| z11 | True -> True | False -> True | الألباني / السلسلة الضعيفة / ضعيف; الألباني / ضعيف أبي داود / موضوع; الألباني / ضعيف الجامع / ضعيف |
| z12 | True -> True | False -> True | الألباني / هداية الرواة / إسناده ضعيف |
| z14 | True -> True | False -> True | الألباني / السلسلة الصحيحة / قوله وإذا أمسى] شاذة |
| z16 | True -> True | False -> True | الألباني / ضعيف ابن ماجه / ضعيف; الألباني / السلسلة الضعيفة / ضعيف |
| z18 | True -> True | False -> True | الألباني / ضعيف الترغيب / ضعيف; الألباني / ضعيف أبي داود / ضعيف; الألباني / ضعيف الجامع / ضعيف |
| z20 | False -> True | False -> True | الذهبي / تلخيص المستدرك / فيه] الحسن [بن عطية] ضعفه الأزدي |
| z22 | True -> True | False -> True | الألباني / ضعيف الجامع / ضعيف; النووي / الأذكار للنووي / إسناده فيه ضعف |
| z26 | True -> True | False -> True | الألباني / ضعيف الترغيب / ضعيف; الألباني / ضعيف الترمذي / إسناده ضعيف وقوله وبرسولك للحديث في الصحيح |
| z27 | False -> True | False -> True | ابن عدي / الكامل في الضعفاء / فيه] علي بن عابس هو مع ضعفه يكتب حديثه |
| z28 | True -> True | False -> True | الألباني / ضعيف الترغيب / ضعيف |
| z33 | False -> True | False -> True | شعيب الأرناؤوط / تخريج سنن أبي داود / مرسل إسناده قوي; ابن حجر العسقلاني / نتائج الأفكار / قوي الإسناد لكنه مرسل |
| z37 | True -> True | False -> True | الألباني / إرواء الغليل / زيادة إنك لا تخلف الميعاد شاذة |
| z44 | False -> True | False -> True | الذهبي / تلخيص المستدرك / فيه] أبو مرحوم ضعف، وهو عبد الرحيم بن ميمون |
| z47 | True -> True | False -> True | الألباني / السلسلة الضعيفة / منكر بزيادة الصرف |
| z53 | True -> True | False -> True | النووي / الأذكار للنووي / إسناده ضعيف; ابن حجر العسقلاني / مختصر زوائد البزار / فيه داود] وعطية [ضعيفان |
| z58 | True -> True | False -> True | الألباني / السلسلة الضعيفة / ضعيف; الألباني / ضعيف الجامع / ضعيف |

## All records
| id | cat | count | status | weak | audit findings |
|---|---|---|---|---|---|
| z0 | me | 1 | disputed | True | quran_text_matches_mushaf:exact_alif_orthography, no_separate_evening_wording |
| z1 | me | 3 | needs_review | False | quran_text_matches_mushaf:exact, count_not_source_verified:3, no_separate_evening_wording |
| z2 | me | 3 | needs_review | False | quran_text_matches_mushaf:exact, count_not_source_verified:3, no_separate_evening_wording |
| z3 | me | 3 | needs_review | False | quran_text_matches_mushaf:exact_alif_orthography, count_not_source_verified:3, no_separate_evening_wording |
| z4 | me | 1 | disputed | True | - |
| z5 | me | 1 | needs_review | False | - |
| z6 | me | 1 | needs_review | False | no_separate_evening_wording |
| z7 | me | 4 | disputed | True | count_not_source_verified:4 |
| z8 | me | 1 | disputed | True | - |
| z9 | me | 3 | disputed | True | count_not_source_verified:3, no_separate_evening_wording |
| z10 | me | 3 | disputed | True | count_not_source_verified:3, no_separate_evening_wording |
| z11 | me | 7 | disputed | True | count_not_source_verified:7, no_separate_evening_wording |
| z12 | me | 1 | disputed | True | no_separate_evening_wording |
| z13 | me | 1 | needs_review | False | no_separate_evening_wording |
| z14 | me | 1 | disputed | True | - |
| z15 | me | 3 | needs_review | False | count_not_source_verified:3, no_separate_evening_wording |
| z16 | me | 3 | disputed | True | count_not_source_verified:3, no_separate_evening_wording |
| z17 | me | 3 | needs_review | False | count_not_source_verified:3, no_separate_evening_wording |
| z18 | me | 100 | disputed | True | count_not_source_verified:100, no_separate_evening_wording |
| z19 | me | 100 | needs_review | False | count_not_source_verified:100, no_separate_evening_wording |
| z20 | me | 10 | disputed | True | count_not_source_verified:10, no_separate_evening_wording |
| z21 | me | 10 | disputed | True | count_not_source_verified:10, no_separate_evening_wording |
| z22 | me | 3 | disputed | True | count_not_source_verified:3, no_separate_evening_wording |
| z23 | sleep | 1 | needs_review | False | - |
| z24 | sleep | 1 | needs_review | False | quran_text_matches_mushaf:exact_alif_orthography |
| z25 | sleep | 3 | needs_review | False | count_not_source_verified:3 |
| z26 | sleep | 1 | disputed | True | - |
| z27 | sleep | 3 | disputed | True | count_not_source_verified:3 |
| z28 | sleep | 1 | disputed | True | - |
| z29 | waking | 1 | needs_review | False | - |
| z30 | toilet | 1 | needs_review | False | - |
| z31 | toilet | 1 | needs_review | False | - |
| z32 | wudu | 1 | needs_review | False | - |
| z33 | home | 1 | disputed | True | - |
| z34 | home | 1 | disputed | True | - |
| z35 | mosque | 1 | needs_review | False | - |
| z36 | mosque | 1 | needs_review | False | - |
| z37 | adhan | 1 | disputed | True | - |
| z38 | after_prayer | 3 | needs_review | False | count_not_source_verified:3 |
| z39 | after_prayer | 1 | needs_review | False | - |
| z40 | after_prayer | 1 | needs_review | False | - |
| z41 | after_prayer | 1 | needs_review | False | - |
| z42 | after_prayer | 1 | needs_review | False | - |
| z43 | food | 1 | needs_review | False | - |
| z44 | food | 1 | disputed | True | - |
| z45 | travel | 1 | needs_review | False | - |
| z46 | travel | 1 | needs_review | False | - |
| z47 | distress | 1 | disputed | True | - |
| z48 | distress | 1 | needs_review | False | - |
| z49 | distress | 1 | needs_review | False | - |
| z50 | dua | 1 | needs_review | False | - |
| z51 | dua | 1 | needs_review | False | - |
| z52 | dua | 1 | needs_review | False | - |
| z53 | dua | 1 | disputed | True | - |
| z54 | dua | 1 | needs_review | False | - |
| z55 | dua | 1 | needs_review | False | - |
| z56 | dua | 1 | needs_review | False | - |
| z57 | dua | 1 | needs_review | False | - |
| z58 | dua | 1 | disputed | True | - |
| z59 | dua | 1 | needs_review | False | - |
| z60 | dua | 1 | needs_review | False | - |
| z61 | dua | 1 | unverified | False | no_grades_no_source |
| z62 | dua | 1 | needs_review | False | quran_text_matches_mushaf:partial |
| z63 | dua | 1 | needs_review | False | quran_text_matches_mushaf:partial |
| z64 | dua | 1 | needs_review | False | quran_text_matches_mushaf:partial |
| z65 | dua | 1 | needs_review | False | quran_text_matches_mushaf:partial |
| z66 | dua | 1 | needs_review | False | quran_text_matches_mushaf:partial |
| z67 | dua | 1 | needs_review | False | quran_text_matches_mushaf:partial |
| z68 | dua | 1 | verified | False | quran_text_matches_mushaf:exact |
| z69 | dua | 1 | needs_review | False | quran_text_matches_mushaf:partial |
| z70 | dua | 1 | needs_review | False | quran_text_matches_mushaf:partial |
| q100 | quran | 1 | verified | False | quran_text_matches_mushaf:exact |
| q101 | quran | 1 | verified | False | quran_text_matches_mushaf:exact_alif_orthography |
| q102 | quran | 1 | verified | False | quran_text_matches_mushaf:exact |
| q103 | quran | 1 | verified | False | quran_text_matches_mushaf:exact |
| q104 | quran | 1 | verified | False | quran_text_matches_mushaf:exact |
| q105 | quran | 1 | verified | False | quran_text_matches_mushaf:exact |


## Morning/evening display safety metadata
The reader now uses an explicit `evening_policy` field for all 23 records previously grouped as morning/evening. Same-wording items are shown in both periods only where the indexed source review supports that mapping; separate variants use the stored evening text. The reader excludes the Fajr-context-only z17 from evening, labels z19 as a general daily dhikr rather than a time-specific evening item, and hides z22 as a duplicate of travel item z46. z0 remains visible with an unresolved-applicability warning; z5 and z14 retain their separate evening text with route/wording review warnings. This is display metadata only: no Arabic wording, grading, count, or verification status changed. See `docs/audit/MORNING_EVENING_DISPLAY_POLICY.md`.
