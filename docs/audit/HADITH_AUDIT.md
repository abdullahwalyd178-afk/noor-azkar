# تدقيق بيانات الأحاديث — Phase 1

مرجع الفرع: `audit/phase-1-content`  
المصدر: `app/assets/hadith_v2.json`، `data/curation.json`، `data/reports/audit.json`  
النطاق: جميع السجلات الـ82.

## الملخص

- الإجمالي: **82 حديثًا**.
- التوزيع: {"nawawi":42,"qudsi":39,"nabawi":1}.
- الحالات: {"disputed":26,"needs_review":53,"unverified":3}.
- لا يوجد حديث واحد معتمد من مراجع بشري مسمى بوصفه `verified` وفق وثائق المشروع.
- سجلات بلا تخريج: n27, n41, q11, q30.
- سجلات بلا راوٍ منفصل: q1, q27.
- سجلات بلا أحكام مسجلة: n32, q26, q27.
- سجلات بلا موضوعات: n5, n11, n12, n14, n16, n20, n28, n31, n32, n33, q4.
- سجلات رصد فيها التدقيق اختلاف راوٍ/طريق عن الحكم المسجل: 30.
- ملاحظة تصنيف قدسي غير محسوم: 11 سجلًا وفق heuristic في تقرير التدقيق؛ هذه إشارة للمراجعة وليست حكمًا نهائيًا.

## كل السجلات

| ID | المجموعة | الرقم | الحالة | الراوي موجود | التخريج موجود | عدد الأحكام | عدد الموضوعات | نتائج التدقيق |
|---|---|---:|---|---|---|---:|---:|---|
| n1 | nawawi | 1 | disputed | نعم | نعم | 5 | 1 | — |
| n2 | nawawi | 2 | needs_review | نعم | نعم | 5 | 3 | — |
| n3 | nawawi | 3 | disputed | نعم | نعم | 5 | 3 | grade_for_other_narrator_route: جرير بن عبدالله | عبدالله بن عباس |
| n4 | nawawi | 4 | needs_review | نعم | نعم | 3 | 3 | — |
| n5 | nawawi | 5 | needs_review | نعم | نعم | 5 | 0 | — |
| n6 | nawawi | 6 | needs_review | نعم | نعم | 5 | 2 | — |
| n7 | nawawi | 7 | disputed | نعم | نعم | 5 | 1 | grade_for_other_narrator_route: أبو هريرة |
| n8 | nawawi | 8 | needs_review | نعم | نعم | 5 | 2 | grade_for_other_narrator_route: أبو هريرة | أوس بن أبي أوس وقيل أوس بن أوس والد عمرو |
| n9 | nawawi | 9 | needs_review | نعم | نعم | 5 | 1 | — |
| n10 | nawawi | 10 | needs_review | نعم | نعم | 5 | 3 | — |
| n11 | nawawi | 11 | disputed | نعم | نعم | 5 | 0 | grade_for_other_narrator_route: أبو رافع | عبدالله بن عمر | نميلة الفزاري والد عيسى |
| n12 | nawawi | 12 | disputed | نعم | نعم | 5 | 0 | grade_for_other_narrator_route: علي بن الحسين بن علي |
| n13 | nawawi | 13 | disputed | نعم | نعم | 5 | 2 | grade_for_other_narrator_route: أبو بكر الصديق | الضحاك بن مزاحم الهلالي | المغيرة بن شعبة | جابر بن عبدالله |
| n14 | nawawi | 14 | needs_review | نعم | نعم | 5 | 0 | — |
| n15 | nawawi | 15 | needs_review | نعم | نعم | 5 | 1 | grade_for_other_narrator_route: عبدالله بن عمرو |
| n16 | nawawi | 16 | needs_review | نعم | نعم | 4 | 0 | — |
| n17 | nawawi | 17 | needs_review | نعم | نعم | 5 | 2 | — |
| n18 | nawawi | 18 | disputed | نعم | نعم | 5 | 2 | grade_for_other_narrator_route: أبو ذر الغفاري |
| n19 | nawawi | 19 | needs_review | نعم | نعم | 5 | 1 | — |
| n20 | nawawi | 20 | needs_review | نعم | نعم | 5 | 0 | — |
| n21 | nawawi | 21 | disputed | نعم | نعم | 4 | 2 | grade_for_other_narrator_route: عائشة أم المؤمنين | عبدالله بن عباس | كبيشة |
| n22 | nawawi | 22 | disputed | نعم | نعم | 4 | 4 | grade_for_other_narrator_route: النعمان بن قوقل |
| n23 | nawawi | 23 | needs_review | نعم | نعم | 5 | 5 | — |
| n24 | nawawi | 24 | disputed | نعم | نعم | 5 | 4 | grade_for_other_narrator_route: أبو ذر | أبو هريرة | عياض بن حمار | نعيم بن همار الغطفاني |
| n25 | nawawi | 25 | needs_review | نعم | نعم | 4 | 3 | grade_for_other_narrator_route: أبو هريرة | رجل من بني ثعلبة بن يربوع |
| n26 | nawawi | 26 | needs_review | نعم | نعم | 5 | 2 | — |
| n27 | nawawi | 27 | needs_review | نعم | لا | 5 | 1 | no_takhrij_text |
| n28 | nawawi | 28 | needs_review | نعم | نعم | 5 | 0 | — |
| n29 | nawawi | 29 | needs_review | نعم | نعم | 5 | 4 | grade_for_other_narrator_route: أبو عبدالله الخزاعي | الصلت بن راشد |
| n30 | nawawi | 30 | disputed | نعم | نعم | 5 | 2 | — |
| n31 | nawawi | 31 | disputed | نعم | نعم | 5 | 0 | grade_for_other_narrator_route: أبو هريرة |
| n32 | nawawi | 32 | unverified | نعم | نعم | 0 | 0 | no_grades; not_matched_to_dorar |
| n33 | nawawi | 33 | needs_review | نعم | نعم | 5 | 0 | — |
| n34 | nawawi | 34 | needs_review | نعم | نعم | 5 | 1 | — |
| n35 | nawawi | 35 | needs_review | نعم | نعم | 5 | 1 | — |
| n36 | nawawi | 36 | needs_review | نعم | نعم | 5 | 5 | — |
| n37 | nawawi | 37 | disputed | نعم | نعم | 5 | 1 | grade_for_other_narrator_route: أبو ذر الغفاري | أبو هريرة | عياض بن حمار |
| n38 | nawawi | 38 | disputed | نعم | نعم | 5 | 1 | grade_for_other_narrator_route: معاذ بن جبل |
| n39 | nawawi | 39 | needs_review | نعم | نعم | 5 | 1 | — |
| n40 | nawawi | 40 | needs_review | نعم | نعم | 5 | 1 | — |
| n41 | nawawi | 41 | disputed | نعم | لا | 5 | 2 | no_takhrij_text |
| n42 | nawawi | 42 | needs_review | نعم | نعم | 5 | 2 | — |
| q1 | qudsi | 1 | needs_review | لا | نعم | 5 | 3 | qudsi_without_attribution_phrase |
| q2 | qudsi | 2 | needs_review | نعم | نعم | 5 | 1 | grade_for_other_narrator_route: عبدالله بن عباس |
| q3 | qudsi | 3 | needs_review | نعم | نعم | 5 | 3 | — |
| q4 | qudsi | 4 | needs_review | نعم | نعم | 5 | 0 | — |
| q5 | qudsi | 5 | needs_review | نعم | نعم | 5 | 1 | — |
| q6 | qudsi | 6 | disputed | نعم | نعم | 4 | 4 | qudsi_without_attribution_phrase |
| q7 | qudsi | 7 | needs_review | نعم | نعم | 5 | 3 | — |
| q8 | qudsi | 8 | needs_review | نعم | نعم | 5 | 2 | grade_for_other_narrator_route: عائشة أم المؤمنين |
| q9 | qudsi | 9 | needs_review | نعم | نعم | 5 | 1 | — |
| q10 | qudsi | 10 | disputed | نعم | نعم | 5 | 1 | grade_for_other_narrator_route: واثلة بن الأسقع الليثي أبو فسيلة |
| q11 | qudsi | 11 | needs_review | نعم | لا | 5 | 1 | no_takhrij_text |
| q12 | qudsi | 12 | needs_review | نعم | نعم | 5 | 1 | grade_for_other_narrator_route: أبو هريرة |
| q13 | qudsi | 13 | needs_review | نعم | نعم | 3 | 1 | qudsi_without_attribution_phrase; classification_doubtful |
| q14 | qudsi | 14 | needs_review | نعم | نعم | 3 | 3 | classification_doubtful |
| q15 | qudsi | 15 | needs_review | نعم | نعم | 5 | 2 | — |
| q16 | qudsi | 16 | disputed | نعم | نعم | 5 | 1 | grade_for_other_narrator_route: أبو هريرة | جندب بن عبد الله البجلي |
| q17 | qudsi | 17 | disputed | نعم | نعم | 5 | 4 | grade_for_other_narrator_route: أبو هريرة | أنس بن مالك | الحسن البصري |
| q18 | qudsi | 18 | disputed | نعم | نعم | 5 | 1 | grade_for_other_narrator_route: الشريد بن سويد الثقفي | معاذ بن جبل |
| q19 | qudsi | 19 | needs_review | نعم | نعم | 5 | 3 | grade_for_other_narrator_route: عبدالله بن عباس |
| q20 | nabawi | 20 | needs_review | نعم | نعم | 5 | 3 | nabawi_inside_qudsi_collection |
| q21 | qudsi | 21 | disputed | نعم | نعم | 5 | 1 | — |
| q22 | qudsi | 22 | disputed | نعم | نعم | 5 | 1 | grade_for_other_narrator_route: أنس بن مالك |
| q23 | qudsi | 23 | needs_review | نعم | نعم | 5 | 1 | — |
| q24 | qudsi | 24 | needs_review | نعم | نعم | 5 | 1 | qudsi_without_attribution_phrase |
| q25 | qudsi | 25 | disputed | نعم | نعم | 5 | 2 | grade_for_other_narrator_route: عبدالله بن عباس |
| q26 | qudsi | 26 | unverified | نعم | نعم | 0 | 2 | no_grades; not_matched_to_dorar |
| q27 | qudsi | 27 | unverified | لا | نعم | 0 | 1 | no_grades; not_matched_to_dorar; qudsi_without_attribution_phrase |
| q28 | qudsi | 28 | needs_review | نعم | نعم | 3 | 1 | — |
| q29 | qudsi | 29 | needs_review | نعم | نعم | 4 | 1 | — |
| q30 | qudsi | 30 | disputed | نعم | لا | 5 | 3 | grade_for_other_narrator_route: أبو أمامة الباهلي; no_takhrij_text; two_narrations_in_one_record |
| q31 | qudsi | 31 | needs_review | نعم | نعم | 5 | 1 | grade_for_other_narrator_route: أبو عبيدة | أبو هريرة; qudsi_without_attribution_phrase |
| q32 | qudsi | 32 | needs_review | نعم | نعم | 5 | 1 | qudsi_without_attribution_phrase |
| q33 | qudsi | 33 | disputed | نعم | نعم | 5 | 1 | — |
| q34 | qudsi | 34 | disputed | نعم | نعم | 5 | 2 | grade_for_other_narrator_route: أبو هريرة |
| q35 | qudsi | 35 | needs_review | نعم | نعم | 5 | 2 | — |
| q36 | qudsi | 36 | needs_review | نعم | نعم | 3 | 4 | qudsi_without_attribution_phrase |
| q37 | qudsi | 37 | needs_review | نعم | نعم | 5 | 1 | — |
| q38 | qudsi | 38 | needs_review | نعم | نعم | 5 | 2 | qudsi_without_attribution_phrase |
| q39 | qudsi | 39 | needs_review | نعم | نعم | 5 | 3 | grade_for_other_narrator_route: أبو هريرة; qudsi_without_attribution_phrase |
| q40 | qudsi | 40 | needs_review | نعم | نعم | 5 | 2 | qudsi_without_attribution_phrase |

## الحالات ذات الأولوية

- `n1`: يوجد حكم سلبي منسوب لابن حجر بجوار أحكام تصحيح؛ لا يحدد السجل اللفظ أو الطريق الذي يخصه.
- `n27` و`n41`: لا يوجد تخريج منفصل في الحقل.
- `n32`: بلا أحكام مسجلة، ويحتاج تخريجه وحكمه لمراجعة مصدرية.
- `q1` و`q27`: حقل الراوي منفصلًا فارغ.
- `q13` و`q14`: تصنيفهما ضمن القدسيات موضع شك وفق ملاحظات البيانات.
- `q20`: مصنف حاليًا `nabawi` رغم وجوده في الملف الخام `qudsi.json`؛ يجب الحفاظ على هذا التمييز وعدم إعادته للقدسيات تلقائيًا.
- `q26` و`q27`: بلا أحكام مسجلة.
- `q30`: يجمع روايتين في سجل واحد، والأحكام لا تنطبق بالضرورة على النصين معًا.

## ملفات المجموعات المتوازية

- `nawawi.json`: 42 سجلًا.
- `qudsi.json`: 40 سجلًا.
- `hadith_v2.json`: 82 سجلًا، منها 42 Nawawi و39 Qudsi وسجل واحد Nabawi.
- `HadithActivity` يقرأ `hadith_v2.json` لعرض القائمة. الملفات المنفصلة تمثل صيغ مصدر/بيانات متوازية، ويجب عدم حذفها قبل حصر كل مراجعها وفهم اختلاف النصوص والتخريج.
- مقارنة بادئة تقريبية بعد إزالة التشكيل ووسوم HTML وجمع المتن والتخريج: 41/42 من النووية و35/40 من القدسية أظهرت تطابقًا أوليًا. هذا ليس تحققًا من التطابق العلمي؛ بقية السجلات تتطلب مقارنة يدوية لأن النص الخام يجمع المتن والتخريج بصيغ مختلفة.

## طبقة المراجعة البشرية

`data/curation.json` تحتوي ملاحظات خاصة لأربعة سجلات فقط: `n1`, `n30`, `n32`, `q30`. حقل `reviewed_by` فارغ بحسب توثيق الملف؛ لا يوجد اعتماد بشري نهائي. يجب تطوير هذه الطبقة لتسجل اسم المراجع ومصدر كل قرار ونطاق الطريق/اللفظ الذي ينطبق عليه.

## قيود

لا تُضاف أحكام جديدة ولا يعاد تصنيف حديث اعتمادًا على مطابقة آلية أو تخمين. هذه المرحلة تسجل النواقص والتعارضات فقط.