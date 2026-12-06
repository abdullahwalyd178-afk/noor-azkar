# جرد الأصول والحقوق — المستودع العام والـAPK (ASSET INVENTORY)

آخر تحديث: 2026-12-06 — هذا الملفّ جرد للحالة الراهنة، وليس تصريحًا بأن النشر مسموح. القرار لعبدالله.

## لماذا تغيّر هذا الملفّ

المستودع **عامّ**، فأي ملفّ مرفوع على أي فرع موزَّع بمجرّد رفعه، حتى بدون Release. النسخة السابقة كانت تفترض أن `data/` «أدوات بناء فقط ولا تُشحن»، وهذا صحيح بالنسبة للـAPK فقط، وليس صحيحًا بالنسبة للانكشاف: `data/` منشور في المستودع العامّ.

فحص هذه النسخة على فرعين: `integration/ui-instinct` (الهيد 75b1e73) و`integration/all-features` (9a55fc8)، وعلى APK مبنيّ من نفس الهيد (`BUILD_MODE=debug`, versionCode 39، 215,225,115 بايت، 1077 مدخلًا تحت `assets/`).

الأحجام من شجرة العمل على الهيد المذكور.

## أ) ما يُشحن في الـAPK — رخصته مفتوحة أو ملك المشروع

| الأصل | الحجم | المصدر | الحالة |
|---|---|---|---|
| `app/assets/fonts/{Tajawal×3, IBMPlexSansArabic×2, Amiri×2}` + `OFL-*.txt` | 1.5 م.ب | Google Fonts | SIL OFL 1.1 — الإسناد وملفّ الرخصة مشحونان |
| `app/assets/quran_uthmani.txt` | 1.4 م.ب | Tanzil Uthmani v1.1 (CC BY 3.0) | مفتوح بالإسناد؛ هيدر الملف يذكر Tanzil، و`About.java` ما زال يذكر QUL/وحي (تعارض إسناد، بند د) |
| `app/assets/word_meanings_v1.json` | 2.0 م.ب | Quranpedia — غريب القرآن، نسخة 2026-12-01 | مجاني داخل التطبيقات بشرط الإسناد + الرابط + رقم الإصدار (مذكورة في الشيت) |
| `app/assets/riyad_v1.json` | 976 ك.ب | CheeseWithSauce/HadithsJSONFormat | MIT |
| `app/assets/{azkar_v2, nawawi, qudsi, topics, hadith_v2}.json` | 220 ك.ب | متون من مصادرها + حقول تحقق داخلية | نصوص عبادة + جهد المشروع؛ الإسناد موثّق في `docs/AZKAR_VERIFICATION.md` و`docs/HADITH_VERIFICATION.md` |
| `app/assets/tajweed_lessons_v1.json` | 16 ك.ب | مؤلَّف داخل المشروع | ملك المشروع؛ ما زال مسودة تحتاج مراجعة معلّم |
| `app/assets/quran/tafsir/{earab,maany}.json` | 5.4 + 0.84 م.ب | islamic-data-assets (مصدر مذكور في نصّ الشيت فقط) | **غير محسوم** — انظر بند ج |
| `app/assets/quran/{quran-morphology.txt, morphology-terms-ar.json}` | 6.3 م.ب | Quranic Arabic Corpus 0.4 (د. كايس دوكس، ليدز) | الكود يذكر GPL؛ **يحتاج تأكيدًا** لأن GPL ليس ترخيص بيانات صريحًا |
| `app/assets/quran/irab/MASAQ.db.gz` | 14.6 م.ب | MASAQ | **مقيّد**: CC BY-NC 3.0 (غير تجاري) — يحتاج قرارًا |
| `app/assets/quran/qiraat/qiraat.json.gz` | 1.07 م.ب | Quranpedia (نسخة 2026-11-28) | رخصة داخل الملفّ نفسه: استعمال مجاني داخل التطبيقات بلا إسناد إلزامي، وإعادة نشر البيانات كملفّ قابل للتنزيل تتطلّب ذكر Quranpedia + الرابط + الإصدار. الرخصة والإصدار مضمّنان في الملفّ. **الملفّ منشور في مستودع عامّ = إعادة نشر بيانات**، فالشرط ينطبق ويُوفّى بما أنهما داخل الملفّ |
| `app/assets/quran/qiraat/mushafs-4.json.gz` | 424 ك.ب | Quranpedia — مصحف ورش | نفس ما سبق |
| `app/assets/tafsir/{muyassar,saadi,kathir}/*.gz` | 8.2 م.ب (342 ملفًا) | tafsir_api (spa5k) | **غير محسوم**: لا ترخيص لكل كتاب |
| `app/assets/quran/timings/alafasy-word-timings.json.gz` | 446 ك.ب | cpfair/quran-align (محاذاة كلمة بكلمة للعفاسي، 6236 آية) | مضمّن بطلب المالك (6 ديسمبر 2026)؛ نسخة المصدر في `data/timings/` |
| `app/assets/tj/` (659 ملفًا: صوت + `model/tajweedmate.tflite` + `kk.pdf` 12 م.ب) | 79 م.ب | تطبيق TajweedMate | مضمّن في APK بطلب المالك (6 ديسمبر 2026): الموديل والصوت والدروس داخل `assets/tj` ويلفّها `build.sh` عبر `aapt2 -A app/assets` |
| `app/assets/salatuk/SalatukDB.db.gz` | 10.1 م.ب | تطبيق Salatuk 3.7.73 (com.masarat.salati، MASARAT APP) | مضمّن بطلب المالك |
| `app/assets/adhans/` (42 ملفًا) | 8.8 م.ب | مستورد من تطبيق Salatuk | مضمّن بطلب المالك |
| `app/assets/riad.sqlite` | 27 م.ب | نسخة تطبيق رياض الصالحين (ZAD) | مضمّن بطلب المالك |
| `app/assets/wahy/{qcf4_fonts.zip, qcf4_bsml.ttf, quran_glyphs.db, The_Holy_Quran.db}` | 87 م.ب | QUL (خطوط QCF) + بيانات تطبيق وحي | **غير محسوم**: رخصة QUL تحتاج تأكيدًا لكل ملفّ |
| `app/assets/{mutashabih_v1, ayah_fawaid_v1}.json` | 3.6 م.ب | بيانات تطبيق وحي + «منتخب الفوائد» (جمع عبد الرحمن العواضي) | **غير محسوم** |
| `app/assets/hadith_sharh.json` | 7.5 م.ب | شرح ابن عثيمين (المكتبة الشاملة 15786) + ابن دقيق العيد (OpenITI) | **مقيّد**: NC/SA + مقتطفات مشتقة |

## ب) ما هو منشور في المستودع ولا يدخل الـAPK (`data/`، 365 م.ب، 1219 ملفًا)

هذه ملفّات بناء، لكنها منشورة على الفروع العامة، أي مكشوفة ومُنزَّلة مع `git clone`.

| الأصل | الحجم | المصدر | الحالة |
|---|---|---|---|
| `data/tafsir/{katheer, muyassar, saady}.json` | 25 م.ب (15.9 + 6.6 + 2.9) | نفس تفاسير `assets/tafsir` بنصوصها الكاملة (JSON لا gz) | **غير محسوم** — لا حقول رخصة داخل الملفّات الثلاثة، ولا مصدر مذكور داخلها |
| `data/salatuk/` (`database/SalatukDB.db.gz` 12 م.ب + `images/` 465 ملفًا 9.9 م.ب + `audio/` + `app-identity.json` + `fonts.json`) | 22 م.ب | تطبيق Salatuk 3.7.73، مستخرج من APK قدّمه المالك | نسخة مصدرية؛ `data/salatuk/README.md` يوثّق المصدر |
| `data/tajweed/` (`audio/` 612 ملفًا 52 م.ب + `kk.pdf` 12 م.ب + `texts/` 50 + `course/` + `lib/` + `images/` + `translations.json`) | 65 م.ب | تطبيق TajweedMate | نسخة مصدرية داخل المستودع |
| `data/wahy/` (`qcf4_fonts.zip` 69 م.ب + `The_Holy_Quran.db` 14 م.ب + `quran_glyphs.db` 6.6 م.ب + `qcf4_bsml.ttf` + `fonts/`) | 247 م.ب | QUL + تطبيق وحي | **غير محسوم** (نفس بند QUL) |
| `data/{mutashabih_v1, ayah_fawaid_v1, word_meanings_v1, hadith_v2, azkar_v2, tajweed_lessons_v1}.json` | 5.9 م.ب | نسخ المصدر لما يُشحن في `assets/` | نفس أحكام القسم أ |
| `data/reports/`, `data/cache/`, `data/backup_pre_repair/` | 1.4 م.ب | مخرجات أدوات داخلية (تدقيق، مطابقة، تحقق) | ملك المشروع، لكنها مكشوفة بلا حاجة |
| `data/*.py` (build/verify/audit…) | — | كود المشروع | ملك المشروع |

## ج) غير المحسوم — قائمة صريحة

هذه بنود لا يجوز وصْفها بأنها جاهزة، وتحتاج قرارًا أو مصدرًا قبل أي نشر:

1. **التفاسير الثلاثة** — `app/assets/tafsir/*` (342 ملفًا) و`data/tafsir/*.json` (25 م.ب): لا ترخيص لكل كتاب ولا مصدر مذكور داخل الملفّات. المجموعة نفسها مكرّرة في مكانين، فالانكشاف مضاعف.
2. **`earab.json`** (5.4 م.ب) — المصدر المذكور في الواجهة «islamic-data-assets» فقط، ولا رخصة داخل الملفّ ولا رابط مصدر مسجّل. النسخة السابقة من هذا الجرد ذكرت CC BY-ND 4.0، لكن لا يوجد في المستودع ما يثبت ذلك؛ لو صحّ ND فالملفّ يُشحن كما نزل بلا تعديل.
3. **`maany.json`** (0.84 م.ب) — نفس العائلة، ولا رخصة مذكورة.
4. **MASAQ** (`MASAQ.db.gz`، 14.6 م.ب) — CC BY-NC 3.0: الاستعمال غير التجاري شرط، والتطبيق مجاني لكن القرار قرار المالك.
5. **QUL / وحي** (`qcf4_fonts.zip` 69 م.ب، `qcf4_bsml.ttf`، `quran_glyphs.db`، `The_Holy_Quran.db`) — رخصة QUL لكل ملفّ لم تُوثَّق في المستودع.
6. **`mutashabih_v1.json` و`ayah_fawaid_v1.json`** — بيانات تطبيق وحي و«منتخب الفوائد»؛ لا نصّ رخصة.
7. **Quranic Arabic Corpus** (`quran-morphology.txt`) — GPL مذكورة في تعليق الكود فقط.

## د) مطابقة الإسناد في `About.java` — الحالة بعد التصحيح

فُحصت الشاشة على الكود الفعلي، والنتيجة:

1. **نصّ المصحف**: `About.java` ينسبه إلى تنزيل (tanzil.net)، Uthmani 1.1، CC BY 3.0 — وهو الصحيح ومطابق لهيدر `quran_uthmani.txt`. لا تعارض هنا.
2. **خط Harmattan**: غير مذكور في `About.java` الخاصّ بنور الأذكار، وغير مشحون. ذكره موجود فقط في `zadapp/src/com/abdullah/zadriad/About.java` (تطبيق رياض الصالحين، مش داخل هذه النسخة). لا شيء يُصلَّح هنا.
3. **التصريف والإعراب والقراءات**: كان القسم يقول إنها «من غير مصدر مفتوح الترخيص»، وهذا ما عاد صحيحًا بعد إضافة الملفّات. صُحِّح إلى إسناد فعلي: Quranic Arabic Corpus (GPL)، MASAQ (CC BY-NC 3.0)، إعراب islamic-data-assets (ترخيصه غير موثّق، مذكور كذلك)، والقراءات ومصحف ورش من Quranpedia نسخة 2026-11-28.
4. **الخطوط**: Tajawal وIBM Plex Sans Arabic وAmiri تحت OFL 1.1، وخطوط QCF من QUL — مطابق للمشحون.

## هـ) الخلاصة

سجلّ فقط، بلا أحكام: هذا ما يُشحن في APK وما يوجد في المستودع دون أن يُشحن.

- **يُشحن في `app/assets/`**: كل ما في القسم أ، ومنه `tj/` (79 م.ب) و`wahy/` (87 م.ب) و`riad.sqlite` (27 م.ب) و`salatuk` و`adhans`.
- **في المستودع ولا يُشحن**: `data/tafsir` (25 م.ب)، `data/salatuk` (22 م.ب)، `data/tajweed` (65 م.ب)، `data/wahy` (247 م.ب) — 359 م.ب من نسخ المصدر.
- **قرار المالك (6 ديسمبر 2026)**: لا بوّابات ولا تحذيرات على أساس الحقوق؛ يُضمَّن ما يحتاجه التطبيق، وهذا الملفّ سجلّ لما هو مضمّن ومن أين جاء.
- لم يُحذف ولم يُنقل أي شيء في هذا التحديث؛ الملفّ توثيق فقط.
