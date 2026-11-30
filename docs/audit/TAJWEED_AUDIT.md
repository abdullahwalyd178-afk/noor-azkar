# تدقيق قسم التجويد — Phase 1

## الحالة المعمارية

- التجويد موجود حاليًا في تطبيق مستقل داخل `zadapp` بحزمة `com.abdullah.zadriad`، وليس وحدة مدمجة داخل تطبيق Noor الرئيسي.
- `zadapp/README.md` يصرح أن أصول المحتوى والصوت غير ملتزمة بالمستودع.
- الملفات المطلوبة على جهاز البناء بحسب README:
  - `zadapp/assets/riad.sqlite`
  - `zadapp/assets/tj/mem/`
  - `zadapp/assets/tj/course/`
- هذه المسارات غير موجودة في شجرة الملفات الحالية؛ لذلك لا يمكن إعادة بناء أو اختبار تجربة الصوت والحفظ من هذا المستودع وحده.

## خريطة المقاطع في ClipMap.java

- عدد سجلات الربط: **612**.
- المسارات الفريدة: **612**؛ لا توجد مسارات مكررة داخل الخريطة نفسها.
- علامة الربط: {"0":213,"1":399} حيث `1` موصوفة بأنها مؤكدة و`0` تقريبية.
- عدد السجلات ذات مفتاح `LessonXXX` (مقاطع بلا درس محدد): **146**.
- الخريطة تشمل مفاتيح الدروس التالية:

| مفتاح الدرس | عدد المقاطع |
|---|---:|
| LessonXXX | 146 |
| Dammah | 54 |
| Fathah | 53 |
| Kasrah | 48 |
| MaddLetterAlif | 36 |
| Tanween | 36 |
| MaddLetterYaa | 32 |
| Letters | 28 |
| MaddLetterWaaw | 28 |
| MoonandSunLetters | 28 |
| JazmorSukoon | 26 |
| Shadda | 26 |
| Qalqalah | 12 |
| Lafzatullah | 11 |
| Saktah | 4 |
| memorize/036_yaseen_1 | 1 |
| memorize/036_yaseen_2 | 1 |
| memorize/036_yaseen_3 | 1 |
| memorize/036_yaseen_4 | 1 |
| memorize/036_yaseen_5 | 1 |
| memorize/036_yaseen_6 | 1 |
| memorize/048_fath_1 | 1 |
| memorize/048_fath_2 | 1 |
| memorize/048_fath_3 | 1 |
| memorize/048_fath_4 | 1 |
| memorize/048_fath_5 | 1 |
| memorize/048_fath_6 | 1 |
| memorize/067_mulk_1 | 1 |
| memorize/067_mulk_2 | 1 |
| memorize/067_mulk_3 | 1 |
| memorize/068_qalam_1 | 1 |
| memorize/068_qalam_2 | 1 |
| memorize/068_qalam_3 | 1 |
| memorize/078_naba_1 | 1 |
| memorize/078_naba_2 | 1 |
| memorize/001_fatihah | 1 |
| memorize/067_mulk | 1 |
| memorize/093_duha | 1 |
| memorize/094_inshirah | 1 |
| memorize/095_teyn | 1 |
| memorize/096_alaq | 1 |
| memorize/097_qadr | 1 |
| memorize/098_bayyinah | 1 |
| memorize/099_zilzal | 1 |
| memorize/100_adiyat | 1 |
| memorize/101_qaariah | 1 |
| memorize/102_takaathur | 1 |
| memorize/103_asr | 1 |
| memorize/104_humazah | 1 |
| memorize/105_feel | 1 |
| memorize/106_quraysh | 1 |
| memorize/107_maaoon | 1 |
| memorize/108_kawthar | 1 |
| memorize/109_kaafiroon | 1 |
| memorize/110_nasr | 1 |
| memorize/111_masad | 1 |
| memorize/112_ikhlaas | 1 |
| memorize/113_falaq | 1 |
| memorize/114_naas | 1 |

## مخاطر ونواقص

1. لا يمكن التحقق من وجود أي ملف صوتي أو تشغيله لأن الأصول غير موجودة في المستودع.
2. لا يمكن إثبات صحة علامة `1` (مؤكد) من الكود وحده؛ يلزم مصدر الخريطة الأصلية ومقارنة كل ملف.
3. **146** مقطعًا مجمعة تحت `LessonXXX`، ما يجعل تنظيمها التعليمي ضعيفًا.
4. **213** ربطًا معلّمة كتقريبية؛ يجب ألا تعرض للمستخدم كأنها مطابقة مؤكدة.
5. يجب فحص النص العربي المصاحب لكل مقطع، والتأكد من مطابقته للتلاوة والموضع القرآني.
6. بيانات الحفظ الصوتية والنصوص غير موجودة؛ لا يمكن التحقق من اكتمال السور أو التطابق بين النص والتلاوة.
7. يجب توثيق ترخيص ومصدر كل قاعدة بيانات وتسجيل صوتي قبل تضمينها أو توزيع APK.

## توصية معمارية

لا تدمج ملفات zadapp أو تنسخ أصولًا خارجية إلى Noor قبل حل المصدر والترخيص وإمكانية إعادة البناء. الأفضل بناء وحدة محتوى مستقلة ذات manifest يصف كل درس ومقطع وملف وصيغته وترخيصه وبصمته، ثم ربطها بواجهة Noor بعد تحقق الأصول.