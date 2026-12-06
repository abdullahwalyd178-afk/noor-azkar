package com.abdullah.unlockpic;

import android.app.Activity;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

/** سياسة الاستخدام والحقوق: صفحة واحدة فيها كل الإسناد والتراخيص. */
public class About extends Activity {
  protected void onCreate(Bundle b) {
    super.onCreate(b);
    LinearLayout all = new LinearLayout(this);
    all.setOrientation(LinearLayout.VERTICAL);
    all.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
    all.setBackgroundColor(Ui0.bgColor(this));

    LinearLayout band = new LinearLayout(this);
    band.setOrientation(LinearLayout.VERTICAL);
    band.setBackground(Ui0.band(this, "").getBackground());
    band.setPadding(Ui0.dp(this, 8), Ui0.dp(this, 8), Ui0.dp(this, 8), Ui0.dp(this, 8));
    LinearLayout top = new LinearLayout(this);
    top.setGravity(Gravity.CENTER_VERTICAL);
    Button back = new Button(this);
    back.setText("رجوع");
    back.setAllCaps(false);
    back.setTextColor(0xFFFFFFFF);
    back.setBackgroundColor(0x00000000);
    back.setOnClickListener(v -> finish());
    top.addView(back);
    TextView head = Ui0.tv(this, "الاستخدام والحقوق", 15, 0xFFFFFFFF, true);
    head.setGravity(Gravity.CENTER);
    top.addView(head, new LinearLayout.LayoutParams(0, -2, 1f));
    band.addView(top);
    all.addView(band);

    ScrollView sv = new ScrollView(this);
    LinearLayout col = new LinearLayout(this);
    col.setOrientation(LinearLayout.VERTICAL);
    int p = Ui0.dp(this, 14);
    col.setPadding(p, p, p, Ui0.dp(this, 24));

    col.addView(section("الاستخدام",
        "نسخة خاصة للاستخدام الشخصي، مش للنشر ولا للتوزيع. القرآن والتفاسير والإعراب والتجويد شغالين أوفلاين من ملفات جوه التطبيق. صلاحية الإنترنت موجودة لحاجتين بس: فحص التحديثات، وتنزيل التلاوات لو المستخدم طلبها."));

    col.addView(section("رياض الصالحين",
        "قاعدة البيانات والنصوص من نسخة تطبيق رياض الصالحين (ZAD). الحقوق محفوظة لناشرها، ومستخدمة هنا في نسخة شخصية فقط."));

    col.addView(section("التجويد",
        "بيانات الدروس والمقاطع الصوتية والمحرك الصوتي مصدرها تطبيق TajweedMate، ومستخدمة هنا في نسخة شخصية غير منشورة. شكرًا لفريق TajweedMate على عملهم. أسماء الدروس والتلاوات زي ما هي في بياناتهم من غير أي تعديل."));

    col.addView(section("معاني الكلمات",
        "معاني الكلمات من خدمة «غريب القرآن» في الموسوعة القرآنية quranpedia.net (مركز أصول)، نسخة البيانات 2026-12-01. الكتب: السراج في بيان غريب القرآن للخضيري، التبيان في تفسير غريب القرآن لابن الهائم، تذكرة الأريب لابن الجوزي، كلمات القرآن لحسنين مخلوف. النصوص كما هي من غير تعديل."));

    col.addView(section("المحرك الصوتي",
        "تقييم التلاوة نفسه لسه مش مفعّل: محتاج خطوات معالجة الصوت وقراءة النتيجة. لحد ما يتوفر، الشاشة بتشغّل التلاوات والمقاطع بس."));

    col.addView(section("الخط",
        "خط Tajawal وخط IBM Plex Sans Arabic وخط Amiri مستخدمين تحت رخصة SIL Open Font License 1.1."));


    col.addView(section("نص المصحف",
        "النص العثماني من مشروع تنزيل (tanzil.net)، إصدار Uthmani 1.1، برخصة CC BY 3.0. النص زي ما هو من غير تغيير؛ الفرق الوحيد حذف علامة BOM وفصل البسملة في العرض. الخطوط المصحفية (QCF) من QUL (qul.tarteel.ai) تحت رخصتها الأصلية."));

    col.addView(section("بيانات وحي",
        "بيانات المصحف وواجهته والخطوط من تطبيق «وحي». الحقوق محفوظة لأصحابها؛ البيانات مدمجة هنا بطلب من صاحب النسخة، والمسؤولية عن أي نشر أو توزيع على المستخدم مش على التطبيق."));

    col.addView(section("التصريف والإعراب",
        "التصريف من Quranic Arabic Corpus (corpus.quran.com) لجامعة ليدز، برخصة GPL. الإعراب النحوي من قاعدة MASAQ برخصة CC BY-NC 3.0 (غير تجاري). وإعراب الآية النصّي من بيانات islamic-data-assets، وترخيصه مش موثّق لحد الآن."));

    col.addView(section("القراءات ومصحف ورش",
        "القراءات ونص مصحف ورش عن نافع من الموسوعة القرآنية quranpedia.net (مركز أصول)، نسخة البيانات 2026-11-28. النصوص كما هي من غير تعديل."));

    col.addView(section("التفاسير",
        "التفاسير من واجهة tafsir_api (spa5k) اللي بتجمع نصوص التفاسير من مصادرها الأصلية، وكل تفسير منسوب لصاحبه في الشاشة."));

    col.addView(section("المعاجم والغريب",
        "معاني الكلمات من خدمة «غريب القرآن» في الموسوعة القرآنية quranpedia.net، ومن معاجم: السراج للخضيري، التبيان لابن الهائم، تذكرة الأريب لابن الجوزي، كلمات القرآن لحسنين مخلوف."));

    col.addView(section("الخطوط",
        "خط Tajawal وخط IBM Plex Sans Arabic وخط Amiri تحت رخصة SIL Open Font License 1.1، ومستخدمين هنا في الواجهة. وخطوط المصحف (QCF) من QUL تحت رخصتها الأصلية."));

    col.addView(section("بدون ضمان",
        "التطبيق مكتوب لاستخدام شخصي ومفيش أي ضمان لصحته أو ملاءمته. راجع النصوص دايماً على المصدر الأصلي."));

    sv.addView(col);
    all.addView(sv, new LinearLayout.LayoutParams(-1, 0, 1f));
    setContentView(all);
  }

  private LinearLayout section(String title, String body) {
    LinearLayout card = Ui0.card(this);
    card.addView(Ui0.tv(this, title, 16, Ui0.txColor(this), true));
    TextView t = Ui0.tv(this, body, 14, Ui0.tx2Color(this), false);
    t.setLineSpacing(Ui0.dp(this, 4), 1.5f);
    t.setPadding(0, Ui0.dp(this, 6), 0, 0);
    t.setTextIsSelectable(true);
    card.addView(t);
    return card;
  }
}
