package com.abdullah.unlockpic;
import android.app.Activity;
import android.graphics.*;
import android.os.Bundle;
import android.view.*;
import android.widget.*;
public class ReaderActivity extends Activity {
  private int total, left;
  private TextView prog;
  protected void onCreate(Bundle b) {
    super.onCreate(b);
    final boolean ev = getIntent().getIntExtra("m", 0) == 1;
    LinearLayout root = Ui.page(this, ev ? "🌙 أذكار المساء" : "☀ أذكار الصباح", -1);
    prog = Ui.tv(this, "", 15, Color.DKGRAY, true);
    prog.setPadding(Store.dp(this, 18), Store.dp(this, 10), Store.dp(this, 18), 0);
    root.addView(prog);
    total = Adhkar.D.length; left = total;
    int bg1 = ev ? 0xFFE9E6FF : 0xFFFFF4D1, st = ev ? 0xFF6A5FD6 : 0xFFF0A500, bt = ev ? 0xFF3B3A9E : 0xFFE08A00;
    for (final Object[] d : Adhkar.D) {
      final int cnt = (Integer) d[1];
      final String text = ev ? (String) d[2] : (String) d[0];
      final LinearLayout c = new LinearLayout(this);
      c.setOrientation(LinearLayout.VERTICAL);
      c.setBackground(Store.grad(bg1, Color.WHITE, 18, this, st, 2));
      int p = Store.dp(this, 14); c.setPadding(p, p, p, p);
      LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
      lp.setMargins(Store.dp(this, 14), Store.dp(this, 10), Store.dp(this, 14), 0);
      TextView t = Ui.tv(this, text, 19, 0xFF2B2B2B, false); t.setLineSpacing(0, 1.3f);
      c.addView(t);
      final Button bn = new Button(this); bn.setAllCaps(false);
      bn.setText("اضغط للعد  ×" + cnt); bn.setTextColor(Color.WHITE);
      bn.setBackground(Store.box(bt, 22, this, 0, 0));
      LinearLayout.LayoutParams bl = new LinearLayout.LayoutParams(-1, Store.dp(this, 46)); bl.topMargin = Store.dp(this, 10);
      c.addView(bn, bl);
      final int[] r = {cnt};
      bn.setOnClickListener(v -> {
        if (r[0] <= 0) return;
        r[0]--;
        if (r[0] == 0) { bn.setText("✓ تم"); bn.setBackground(Store.box(0xFF2E9E5B, 22, this, 0, 0)); c.setAlpha(0.6f); left--; upd(); }
        else bn.setText("باقي  ×" + r[0]);
      });
      root.addView(c, lp);
    }
    root.addView(new View(this), new LinearLayout.LayoutParams(-1, Store.dp(this, 24)));
    upd();
  }
  private void upd() { prog.setText("تم " + (total - left) + " من " + total + (left == 0 ? "  🎉 تقبل الله" : "")); }
}

