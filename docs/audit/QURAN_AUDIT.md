# تدقيق القرآن — Phase 1

## الموجود في المستودع

- النص: `app/assets/quran_uthmani.txt`، حجم Git المسجل **1,442,085 بايت**.
- مصدر فحص مراجع الأذكار: `alquran.cloud`، إصدار `quran-simple`.
- نسخة cache: `data/cache/quran_simple_subset.json`.
- أداة الفحص: `data/verify_quran.py`.
- تقرير النتائج: `data/reports/quran_verification.json`.

## نتائج الفحص الموجود

- السجلات ذات `quran_ref` التي شملها التقرير: **20**.
- النتائج: {"exact_alif_orthography":4,"exact":8,"partial":8}.
- mismatch: **0** في العينة الحالية.

| ID | المرجع | النتيجة | ملاحظة |
|---|---|---|---|
| z0 | 2:255 | exact_alif_orthography | — |
| z1 | 112:1-4 | exact | — |
| z2 | 113:1-5 | exact | — |
| z3 | 114:1-6 | exact_alif_orthography | — |
| z24 | 2:255 | exact_alif_orthography | — |
| z62 | 2:201 | partial | item is a part of the cited ayat |
| z63 | 20:25-26 | partial | item is a part of the cited ayat |
| z64 | 20:114 | partial | item is a part of the cited ayat |
| z65 | 2:286 | partial | item is a part of the cited ayat |
| z66 | 17:24 | partial | item is a part of the cited ayat |
| z67 | 25:74 | partial | item is a part of the cited ayat |
| z68 | 3:8 | exact | — |
| z69 | 7:23 | partial | item is a part of the cited ayat |
| z70 | 2:127 | partial | item is a part of the cited ayat |
| q100 | 1:1-7 | exact | — |
| q101 | 2:255 | exact_alif_orthography | — |
| q102 | 2:285-286 | exact | — |
| q103 | 112:1-4 | exact | — |
| q104 | 113:1-5 | exact | — |
| q105 | 114:1-6 | exact | — |

## حدود مهمة

1. الفحص يغطي السجلات الـ20 التي تحمل `quran_ref` فقط، وليس كامل المصحف.
2. لا يفحص تلقائيًا كل اقتباس قرآني داخل متون الأحاديث أو بقية الأذكار.
3. بعض النتائج `partial`؛ أي إن الذكر جزء من الآية، ولا ينبغي وصفها بأنها تطابق الآية كاملة.
4. `exact_alif_orthography` يسمح باختلاف مواضع الألف/الهمزة بين الرسم العثماني والنص البسيط وفق خوارزمية التطبيع الحالية.
5. لا يمكن اعتبار نجاح المطابقة النصية دليلًا على صحة فضل الذكر أو صحة الحديث الذي ورد فيه.

## ما يجب أن تنفذه مرحلة لاحقة

- تعريف مصدر رسمي/مرجعي ثابت للنص العثماني مع إصدار وبصمة hash.
- التحقق من بنية السور والآيات وأعدادها على مستوى المصحف كاملًا.
- فصل النص العثماني المعروض عن النص المطبّع المستخدم للبحث والمقارنة.
- إضافة فحوص تمنع التطبيع من إخفاء اختلاف نصي مؤثر.
- تحديد سياسة ربط كل اقتباس قرآني في الأحاديث والأذكار بمرجعه.