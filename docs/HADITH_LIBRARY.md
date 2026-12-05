# مكتبة الأحاديث (Hadith Library)

شاشة واحدة تجمع مجموعات الأحاديث الثلاث في التطبيق، بدل شاشتين منفصلتين.

## الدخول

- من الرئيسية: بلاطة **«📖 مكتبة الأحاديث»** (صف `r3`) — تفتح `HadithLibraryActivity` على فلتر «الكل».
- من شاشة رياض الصالحين: زر **«📖 مكتبة الأحاديث»** أعلى فهرس الكتب.
- التوافق القديم: `HadithActivity` (الـ extra القديم `"m"`: 0 = نووي، 1 = قدسي) صار مجرد محوّل
  يفتح المكتبة على الفلتر المناسب؛ أي نية أو اختصار قديم يشير إليها ما زال يعمل.

## المجموعات والفلاتر

| الفلتر | المصدر | العدد |
|---|---|---|
| الكل | كل ما يلي | — |
| النووي | `hadith_v2.json` (kind = `nawawi`) | 42 |
| القدسي | `hadith_v2.json` (kind = `qudsi`) | 39 |
| رياض الصالحين | `app/assets/riyad_v1.json` | 1,896 حديث في 20 كتابًا |
| المفضلة | المفضلة من المصدرين معًا | — |

- السجل النبوي الواحد الملحق بمجموعة القدسي (`kind = nabawi`) يظهر في «الكل» و«المفضلة» فقط،
  ولا يُصنَّف قدسيًا أبدًا (انظر `HadithCollectionPresentation`).
- شريط مواضيع (`topics.json`) يظهر فقط مع فلاتر النووي/القدسي/الكل؛ مع فلتر رياض الصالحين أو
  المفضلة يُخفى، ولو كان موضوع مفعّلًا تختفي صفوف رياض الصالحين مع ملاحظة رمادية.

## البحث

- بحث واحد مشترك للمصدرين: عبارة عربية بعد التطبيع (`ArabicSearch` / `Store.normArabic` —
  إزالة التشكيل والتطويل وتوحيد الألف والياء والتاء المربوطة).
- في مجموعة النووي/القدسي يبحث في النص والتخريج والراوي والملاحظة والمواضيع والأحكام.
- في رياض الصالحين يبحث في نص الحديث.
- النتائج محدودة بـ 60 نتيجة مع زر «عرض المزيد» (+60 كل ضغطة).

## صفوف القائمة

كل صف يعرض: شارة المجموعة (النووي / القدسي / رياض الصالحين)، رقم الحديث، أول سطر من النص
(أول 140 حرفًا + « …»، بحد أقصى 3 أسطر)، الراوي (النووي/القدسي) أو عنوان الكتاب (رياض الصالحين)،
ونجمة ★ إن كان في المفضلة.

- الضغط على حديث نووي/قدسي يفتح `HadithDetailActivity` (extra `"id"`) ويحفظ آخر موضع
  (`hlastn` / `hlastq`).
- الضغط على حديث من رياض الصالحين يفتح `RiyadReadActivity` (extras `"b"` و`"h"`) ويحفظ
  آخر موضع (`ry_last`).
- زر «📚 تصفح رياض الصالحين حسب الكتاب» يفتح `RiyadActivity` (الفهرس حسب الكتاب).
- أزرار «متابعة القراءة» تظهر عند وجود موضع محفوظ في أي من المصدرين.

## المعنى (الشرح)

- بطاقة «المعنى» في `HadithDetailActivity` و`RiyadReadActivity` (وزر «الشرح» في قارئ رياض الصالحين)
  تعرض نصًا حرفيًا موثقًا من الأصل `app/assets/hadith_sharh.json` **فقط حيث يوجد إدخال**،
  مع سطر المصدر، وملاحظة «مقتطف من الشرح» عند الإدخالات المقتطفة.
- في `HadithDetailActivity` يعرض كل حديث نووي **شرحين** في قسمين موسومين: «شرح ابن عثيمين (ت 1421هـ)»
  ثم «شرح المنسوب إلى ابن دقيق العيد (ت 702هـ)»، كلٌّ بنصه ومصدره وملاحظة الاقتطاف الخاصة به؛
  وإن وُجد شرح واحد فقط عُرض وحده.
- حيث لا يوجد إدخال تظهر عبارة صريحة بأن الشرح لم يُرفق بعد مع تسمية المصدر الكلاسيكي المقترح —
  التطبيق لا يكتب أي شرح من نفسه أبدًا.
- التغطية الحالية: النووي 42 من 42 بشرحين (ابن عثيمين مقتطفات، والمنسوب إلى ابن دقيق العيد نص كامل
  مقيّد عدا الحديث 42 الجزئي)، القدسي 0، رياض الصالحين 0.
  التفاصيل الكاملة للمصادر وما ينقص: `docs/SHARH_SOURCES.md`.

### إضافة إدخالات شرح جديدة

1. انسخ النص **حرفيًا** من المصدر المسمّى (OpenITI — انظر `docs/SHARH_SOURCES.md`)،
   ولا تلخّص ولا تعيد صياغة.
2. أضف كائنًا مسطّحًا في `entries` في `hadith_sharh.json`:
   `{"collection":"nawawi"|"qudsi"|"riyad","num":<رقم الحديث>,"text":"…","source":"…","ref":"…","excerpt":true|false}`.
   - `excerpt:true` إن كان النص مقتطفًا من الشرح لا نصه الكامل.
   - القيم النصية يجب ألا تحتوي `}` غير مهرّبة (محلّل `HadithSharah` يعتمد على ذلك).
   - للنووي: كل إدخال يحمل شرحين في حقول مسطّحة مزدوجة — `text`/`source`/`ref`/`excerpt` لابن عثيمين،
     و`text_ibn_daqiq`/`source_ibn_daqiq`/`ref_ibn_daqiq`/`excerpt_ibn_daqiq` للشرح المنسوب إلى ابن
     دقيق العيد؛ ولا تُستخدم كائنات متداخلة أبدًا (المحلّل مسطّح).
3. حدّث سطر `coverage` في `meta`، وارفع رقم `version` إن تغيّرت التغطية.
4. شغّل `bash tests/test_hadith_sharh.sh` وتأكد من نجاحه.

## الملفات

- `app/src/com/abdullah/unlockpic/HadithLibraryActivity.java` — الشاشة الجديدة.
- `app/src/com/abdullah/unlockpic/HadithActivity.java` — محوّل توافق (شاشة قديمة).
- `app/src/com/abdullah/unlockpic/HadithDetailActivity.java` — + بطاقة «المعنى».
- `app/src/com/abdullah/unlockpic/RiyadActivity.java` — + زر المكتبة + نتائج بحث قابلة للضغط.
- `app/src/com/abdullah/unlockpic/RiyadReadActivity.java` — + بطاقة «المعنى» + تبويب «الشرح».
- `app/src/com/abdullah/unlockpic/HadithSharah.java` — محلّل/بحث خالص (بدون أندرويد).
- `app/src/com/abdullah/unlockpic/HadithCollectionPresentation.java` — + `libraryTitle` / `filterLabel` / `riyadBadge`.
- `app/assets/hadith_sharh.json` — إدخالات الشرح الموثقة (42 إدخالًا نوويًا، كلٌّ بشرحين).
- `tests/HadithSharahTest.java` + `tests/test_hadith_sharh.sh` — اختبار خالص بـ JDK.
- `tests/HadithCollectionPresentationTest.java` — ممدود بفحوصات تسميات المكتبة.

## إدخالات Manifest المطلوبة (يضيفها المنسّق — لا تعديل مني)

```xml
<activity android:name=".HadithLibraryActivity" android:exported="false"/>
```

بدون هذا السطر يفشل اختبار `test_every_activity_class_is_declared` في `tests/test_structure.py`.

## اختبارات

- `bash tests/test_hadith_sharh.sh` — جديد؛ يحتاج سطرًا في `tests/run_all.sh` (المنسّق).
- `bash tests/test_hadith_classification.sh` — يشمل فحوصات تسميات المكتبة الجديدة.
- اختبارات رياض القائمة (`tests/test_riyad.py`, `tests/test_riyad_search.sh`, `tests/test_pdf.py`)
  ما زالت سارية: `RiyadActivity` يحتفظ بكل السلاسل المطلوبة ولا يحتوي أيًا من الكلمات المحظورة
  (صحيح / حسن / ضعيف / موثّق / verified).

## ما لم يتغير

- `data/hadith_v2.json` و`app/assets/riyad_v1.json`: البنية والمحتوى كما هما تمامًا.
- `RiyadReader.java` و`RiyadBooks.java` و`RiyadSearch.java` و`RiyadDb.java`: بدون تغيير.
- بلاطة «رياض الصالحين» العلوية في الرئيسية ما زالت تفتح `RiyadBooks` (قارئ قاعدة البيانات
  للبناءات الخاصة)؛ وبطاقة «حديث اليوم» ما زالت تفتح `HadithDetailActivity` بالـ id.
