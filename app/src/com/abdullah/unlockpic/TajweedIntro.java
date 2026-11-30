package com.abdullah.unlockpic;

import android.app.Activity;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;

/**
 * النص التعريفي عن علم التجويد كما هو في التطبيق الأصلي (assets/tj/aboutTajweed.txt).
 * مفيش تعديل على النص ومفيش أي طلب شبكة.
 */
public class TajweedIntro extends Activity {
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
    TextView head = Ui0.tv(this, "مقدمة في علم التجويد", 15, 0xFFFFFFFF, true);
    head.setGravity(Gravity.CENTER);
    top.addView(head, new LinearLayout.LayoutParams(0, -2, 1f));
    band.addView(top);
    all.addView(band);

    ScrollView sv = new ScrollView(this);
    sv.setFillViewport(true);
    LinearLayout box = new LinearLayout(this);
    box.setOrientation(LinearLayout.VERTICAL);
    int p = Ui0.dp(this, 14);
    box.setPadding(p, p, p, Ui0.dp(this, 24));

    TextView note = Ui0.tv(this, "النص ده من التطبيق الأصلي ومكتوب بالإنجليزي زي ما هو، من غير تعديل ولا ترجمة.", 12, Ui0.tx2Color(this), false);
    note.setPadding(0, 0, 0, Ui0.dp(this, 10));
    box.addView(note);

    TextView txt = Ui0.tv(this, read(), 15, Ui0.txColor(this), false);
    txt.setTextIsSelectable(true);
    txt.setLineSpacing(Ui0.dp(this, 4), 1.35f);
    box.addView(txt);
    sv.addView(box);
    all.addView(sv, new LinearLayout.LayoutParams(-1, 0, 1f));
    setContentView(all);
  }

  private String read() {
    InputStream in = null;
    try {
      in = getAssets().open("tj/aboutTajweed.txt");
      ByteArrayOutputStream out = new ByteArrayOutputStream();
      byte[] buf = new byte[16384];
      int n;
      while ((n = in.read(buf)) > 0) out.write(buf, 0, n);
      String s = out.toString("UTF-8");
      if (s.startsWith("\uFEFF")) s = s.substring(1);
      return s;
    } catch (Exception e) {
      return "مش قادر أقرا النص من التطبيق.";
    } finally {
      try { if (in != null) in.close(); } catch (Exception ignored) { }
    }
  }
}
