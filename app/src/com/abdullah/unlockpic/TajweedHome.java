package com.abdullah.unlockpic;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

/**
 * صفحة التجويد الرئيسية: خمسة مداخل زي التطبيق الأصلي (تعليم، التجويد، اختبار، القرآن، حفظ)،
 * كل مدخل بيفتح اللي تحته من المحتوى اللي عندنا فعلاً.
 */
public class TajweedHome extends Activity {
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
    Button back = flat("رجوع");
    back.setOnClickListener(v -> finish());
    top.addView(back);
    Button rights = flat("الحقوق");
    rights.setOnClickListener(v -> startActivity(new Intent(this, About.class)));
    top.addView(rights);
    TextView head = Ui0.tv(this, "التجويد", 15, 0xFFFFFFFF, true);
    head.setGravity(Gravity.CENTER);
    top.addView(head, new LinearLayout.LayoutParams(0, -2, 1f));
    band.addView(top);
    all.addView(band);

    ScrollView sv = new ScrollView(this);
    LinearLayout col = new LinearLayout(this);
    col.setOrientation(LinearLayout.VERTICAL);
    int p = Ui0.dp(this, 14);
    col.setPadding(p, p, p, Ui0.dp(this, 24));

    entry(col, "تعليم", "دروس التجويد بالصوت: 76 درس في الحروف والمدود وأحكام النون",
        () -> open(Tajweed.class, "lessons"));
    entry(col, "التجويد", "مقدمة في علم التجويد وأحكامه (نص التطبيق الأصلي)",
        () -> open(TajweedIntro.class, null));
    entry(col, "اختبار", "اختبار التلاوة — مش متاح في النسخة دي", this::testInfo);
    entry(col, "القرآن", "المصحف الملوّن بأحكام التجويد · 619 صفحة · جوّه التطبيق",
        () -> startActivity(new Intent(this, PdfActivity.class).putExtra("asset", "tj/kk.pdf")));
    entry(col, "حفظ", "سور للحفظ: النص مع التلاوة، 44 سورة ومقطع",
        () -> open(Tajweed.class, "mem"));
    entry(col, "مراجعة مكتوبة", "دروس التجويد المكتوبة مع عدّاد المراجعة (نسخة ثانية)",
        () -> startActivity(new Intent(this, TajweedActivity.class)));

    sv.addView(col);
    all.addView(sv, new LinearLayout.LayoutParams(-1, 0, 1f));
    setContentView(all);
  }

  private void open(Class<?> target, String tab) {
    Intent i = new Intent(this, target);
    if (tab != null) i.putExtra("tab", tab);
    startActivity(i);
  }

  /** اختبار التلاوة محتاج محرك تحليل تلاوة مش موجود في النسخة دي، فمفيش شاشة شكلها شغالة. */
  private void testInfo() {
    new AlertDialog.Builder(this)
        .setTitle("اختبار التلاوة")
        .setMessage("الاختبار محتاج محرك بيحلّل التلاوة ويقارنها بالنص، والمحرك ده مش موجود في النسخة دي. "
            + "فالشاشة دي مش متاحة في النسخة دي.")
        .setPositiveButton("تمام", null)
        .show();
  }

  private void entry(LinearLayout col, String title, String sub, Runnable run) {
    LinearLayout card = Ui0.card(this);
    LinearLayout row = new LinearLayout(this);
    row.setOrientation(LinearLayout.HORIZONTAL);
    row.setGravity(Gravity.CENTER_VERTICAL);
    LinearLayout texts = new LinearLayout(this);
    texts.setOrientation(LinearLayout.VERTICAL);
    texts.addView(Ui0.tv(this, title, 18, Ui0.txColor(this), true));
    TextView s = Ui0.tv(this, sub, 12, Ui0.tx2Color(this), false);
    s.setPadding(0, Ui0.dp(this, 3), 0, 0);
    texts.addView(s);
    row.addView(texts, new LinearLayout.LayoutParams(0, -2, 1f));
    TextView chev = Ui0.tv(this, "‹", 24, Ui0.tx2Color(this), false);
    chev.setPadding(Ui0.dp(this, 8), 0, 0, 0);
    row.addView(chev);
    card.addView(row);
    card.setOnClickListener(v -> run.run());
    col.addView(card);
  }

  private Button flat(String label) {
    Button b = new Button(this);
    b.setText(label);
    b.setAllCaps(false);
    b.setTextSize(13);
    b.setTextColor(0xFFFFFFFF);
    b.setBackgroundColor(0x00000000);
    b.setMinWidth(Ui0.dp(this, 56));
    b.setMinHeight(Ui0.dp(this, 42));
    return b;
  }
}
