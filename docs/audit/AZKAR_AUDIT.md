# تدقيق بيانات الأذكار — Phase 1

مرجع الفرع: `audit/phase-1-content`  
المصدر: `app/assets/azkar_v2.json` و`data/reports/audit.json`  
النطاق: جميع السجلات الـ77، دون تعديل النصوص.

## الملخص

- الإجمالي: **77 ذكرًا** في **14 تصنيفًا**.
- الحالات: {"disputed":24,"needs_review":37,"unverified":1,"verified":15}.
- عدد السجلات ذات مرجع قرآني: **20**.
- سجل بلا درجات وبلا مرجع قرآني: **z61**.
- أعداد التكرار الأكبر من 1: **18 سجلًا**؛ لا يوجد إثبات مصدري لهذه الأعداد وفق وثائق المشروع.
- صباح/مساء: **23** سجلًا، منها **5** فقط لها صيغة `ev` منفصلة.
- لا توجد نصوص مكررة حرفيًا بعد تطبيع التشكيل والمسافات ضمن هذه المجموعة في الفحص الأولي.

## التوزيع حسب التصنيف

| التصنيف | العدد |
|---|---:|
| me | 23 |
| sleep | 6 |
| waking | 1 |
| toilet | 2 |
| wudu | 1 |
| home | 2 |
| mosque | 2 |
| adhan | 1 |
| after_prayer | 5 |
| food | 2 |
| travel | 2 |
| distress | 3 |
| dua | 21 |
| quran | 6 |

## توزيع التكرار

| العدد | عدد السجلات |
|---:|---:|
| 1 | 59 |
| 3 | 12 |
| 4 | 1 |
| 7 | 1 |
| 10 | 2 |
| 100 | 2 |

## سجل كل ذكر

| ID | التصنيف | التكرار | الحالة | عدد الدرجات المسجلة | مرجع القرآن | نتائج التدقيق |
|---|---|---:|---|---:|---|---|
| z0 | me | 1 | disputed | 5 | 2:255 | quran_text_matches_mushaf:exact_alif_orthography; no_separate_evening_wording |
| z1 | me | 3 | needs_review | 5 | 112:1-4 | quran_text_matches_mushaf:exact; count_not_source_verified:3; no_separate_evening_wording |
| z2 | me | 3 | needs_review | 5 | 113:1-5 | quran_text_matches_mushaf:exact; count_not_source_verified:3; no_separate_evening_wording |
| z3 | me | 3 | needs_review | 5 | 114:1-6 | quran_text_matches_mushaf:exact_alif_orthography; count_not_source_verified:3; no_separate_evening_wording |
| z4 | me | 1 | disputed | 5 | — | — |
| z5 | me | 1 | needs_review | 5 | — | — |
| z6 | me | 1 | needs_review | 5 | — | no_separate_evening_wording |
| z7 | me | 4 | disputed | 5 | — | count_not_source_verified:4 |
| z8 | me | 1 | disputed | 5 | — | — |
| z9 | me | 3 | disputed | 5 | — | count_not_source_verified:3; no_separate_evening_wording |
| z10 | me | 3 | disputed | 5 | — | count_not_source_verified:3; no_separate_evening_wording |
| z11 | me | 7 | disputed | 5 | — | count_not_source_verified:7; no_separate_evening_wording |
| z12 | me | 1 | disputed | 5 | — | no_separate_evening_wording |
| z13 | me | 1 | needs_review | 5 | — | no_separate_evening_wording |
| z14 | me | 1 | disputed | 5 | — | — |
| z15 | me | 3 | needs_review | 5 | — | count_not_source_verified:3; no_separate_evening_wording |
| z16 | me | 3 | disputed | 5 | — | count_not_source_verified:3; no_separate_evening_wording |
| z17 | me | 3 | needs_review | 5 | — | count_not_source_verified:3; no_separate_evening_wording |
| z18 | me | 100 | disputed | 5 | — | count_not_source_verified:100; no_separate_evening_wording |
| z19 | me | 100 | needs_review | 5 | — | count_not_source_verified:100; no_separate_evening_wording |
| z20 | me | 10 | disputed | 5 | — | count_not_source_verified:10; no_separate_evening_wording |
| z21 | me | 10 | disputed | 5 | — | count_not_source_verified:10; no_separate_evening_wording |
| z22 | me | 3 | disputed | 5 | — | count_not_source_verified:3; no_separate_evening_wording |
| z23 | sleep | 1 | needs_review | 5 | — | — |
| z24 | sleep | 1 | needs_review | 5 | 2:255 | quran_text_matches_mushaf:exact_alif_orthography |
| z25 | sleep | 3 | needs_review | 5 | — | count_not_source_verified:3 |
| z26 | sleep | 1 | disputed | 5 | — | — |
| z27 | sleep | 3 | disputed | 5 | — | count_not_source_verified:3 |
| z28 | sleep | 1 | disputed | 5 | — | — |
| z29 | waking | 1 | needs_review | 5 | — | — |
| z30 | toilet | 1 | needs_review | 5 | — | — |
| z31 | toilet | 1 | needs_review | 5 | — | — |
| z32 | wudu | 1 | needs_review | 5 | — | — |
| z33 | home | 1 | disputed | 5 | — | — |
| z34 | home | 1 | disputed | 5 | — | — |
| z35 | mosque | 1 | needs_review | 5 | — | — |
| z36 | mosque | 1 | needs_review | 5 | — | — |
| z37 | adhan | 1 | disputed | 5 | — | — |
| z38 | after_prayer | 3 | needs_review | 5 | — | count_not_source_verified:3 |
| z39 | after_prayer | 1 | needs_review | 5 | — | — |
| z40 | after_prayer | 1 | needs_review | 5 | — | — |
| z41 | after_prayer | 1 | needs_review | 5 | — | — |
| z42 | after_prayer | 1 | needs_review | 5 | — | — |
| z43 | food | 1 | needs_review | 5 | — | — |
| z44 | food | 1 | disputed | 5 | — | — |
| z45 | travel | 1 | needs_review | 5 | — | — |
| z46 | travel | 1 | needs_review | 5 | — | — |
| z47 | distress | 1 | disputed | 5 | — | — |
| z48 | distress | 1 | needs_review | 5 | — | — |
| z49 | distress | 1 | needs_review | 5 | — | — |
| z50 | dua | 1 | needs_review | 5 | — | — |
| z51 | dua | 1 | needs_review | 5 | — | — |
| z52 | dua | 1 | needs_review | 5 | — | — |
| z53 | dua | 1 | disputed | 5 | — | — |
| z54 | dua | 1 | needs_review | 5 | — | — |
| z55 | dua | 1 | needs_review | 5 | — | — |
| z56 | dua | 1 | needs_review | 5 | — | — |
| z57 | dua | 1 | needs_review | 5 | — | — |
| z58 | dua | 1 | disputed | 5 | — | — |
| z59 | dua | 1 | needs_review | 5 | — | — |
| z60 | dua | 1 | needs_review | 5 | — | — |
| z61 | dua | 1 | unverified | 0 | — | no_grades_no_source |
| z62 | dua | 1 | verified | 0 | 2:201 | quran_text_matches_mushaf:partial |
| z63 | dua | 1 | verified | 0 | 20:25-26 | quran_text_matches_mushaf:partial |
| z64 | dua | 1 | verified | 0 | 20:114 | quran_text_matches_mushaf:partial |
| z65 | dua | 1 | verified | 0 | 2:286 | quran_text_matches_mushaf:partial |
| z66 | dua | 1 | verified | 0 | 17:24 | quran_text_matches_mushaf:partial |
| z67 | dua | 1 | verified | 0 | 25:74 | quran_text_matches_mushaf:partial |
| z68 | dua | 1 | verified | 0 | 3:8 | quran_text_matches_mushaf:exact |
| z69 | dua | 1 | verified | 0 | 7:23 | quran_text_matches_mushaf:partial |
| z70 | dua | 1 | verified | 0 | 2:127 | quran_text_matches_mushaf:partial |
| q100 | quran | 1 | verified | 0 | 1:1-7 | quran_text_matches_mushaf:exact |
| q101 | quran | 1 | verified | 0 | 2:255 | quran_text_matches_mushaf:exact_alif_orthography |
| q102 | quran | 1 | verified | 0 | 2:285-286 | quran_text_matches_mushaf:exact |
| q103 | quran | 1 | verified | 0 | 112:1-4 | quran_text_matches_mushaf:exact |
| q104 | quran | 1 | verified | 0 | 113:1-5 | quran_text_matches_mushaf:exact |
| q105 | quran | 1 | verified | 0 | 114:1-6 | quran_text_matches_mushaf:exact |

## نقاط تحتاج معالجة في المراحل اللاحقة

1. التكرارات في 18 سجلًا لم تُثبت من مصدر لكل ذكر.
2. 18 من 23 ذكرًا في تصنيف الصباح/المساء لا تملك صيغة مساء منفصلة؛ يجب التحقق هل النص مشترك أم أن الصيغة ناقصة.
3. السجل `z61` بلا درجات وبلا مصدر مسجل، وحالته `unverified`.
4. الحالات `disputed` يجب أن تعرض الخلاف بوضوح وألا تُعرض كتزكية عامة للنص.
5. حالة `verified` هنا لا تعني صحة حديث أو فضل؛ وثائق المشروع تربطها بمطابقة النص القرآني في سجلات القرآن. كما أن بعض النتائج القرآنية جزئية وليست نص آية كاملة.

## قيود التدقيق

هذا تدقيق هندسي للحقول والتناسق والمراجع المسجلة، وليس تصحيحًا شرعيًا. لم يتم تعديل أي ذكر أو عدد أو درجة.