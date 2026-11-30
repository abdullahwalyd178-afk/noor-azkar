package com.abdullah.unlockpic;
import android.app.Activity;
import android.graphics.*;
import android.os.Bundle;
import android.view.*;
import android.widget.*;
public class ThemeActivity extends Activity {
  protected void onCreate(Bundle b) { super.onCreate(b); build(); }
  private void build() {
    LinearLayout root = Ui.page(this, "المظهر والألوان", -1);
    final int des = Store.p(this).getInt("design", 0);
    String[] dn = {"الحالي", "هادئ ١", "هادئ ٢"};
    LinearLayout drow = new LinearLayout(this);
    drow.setOrientation(LinearLayout.HORIZONTAL);
    for (int i = 0; i < dn.length; i++) {
      final int k = i; int[] DT = Store.theme(this);
      TextView b = Ui.tv(this, dn[i] + (des == k ? "  ✓" : ""), 15, des == k ? ColorContrast.readableForeground(DT[0], DT[1]) : Store.tx(this), true);
      b.setGravity(Gravity.CENTER);
      b.setBackground(Store.box(des == k ? DT[0] : Store.cardBg(this), 16, this, Store.dark(this) ? 0xFF4A5364 : 0xFFE4E8DF, 1));
      b.setPadding(0, Store.dp(this, 14), 0, Store.dp(this, 14));
      LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(0, -2, 1f);
      blp.setMargins(Store.dp(this, 6), 0, Store.dp(this, 6), 0);
      b.setOnClickListener(v -> { Store.p(this).edit().putInt("design", k).apply(); WatchService.refresh(); ZekrWidget.refresh(this); recreate(); });
      drow.addView(b, blp);
    }
    LinearLayout.LayoutParams dlp = new LinearLayout.LayoutParams(-1, -2);
    dlp.setMargins(Store.dp(this, 8), Store.dp(this, 12), Store.dp(this, 8), 0);
    root.addView(drow, dlp);
    TextView dh = Ui.tv(this, "تصميم الواجهة: الحالي، أو التصميم الهادئ بنسختيه (١ و٢). التغيير بيمشي على كل الشاشات.", 13, Color.GRAY, false);
    dh.setPadding(Store.dp(this, 18), Store.dp(this, 8), Store.dp(this, 18), Store.dp(this, 6));
    root.addView(dh);
    int cur = Store.p(this).getInt("theme", 1);
    for (int i = 0; i < Store.THEMES.length; i++) {
      final int k = i; int[] T = Store.THEMES[i];
      TextView t = Ui.tv(this, Store.THEME_NAMES[i] + (i == cur ? "   ✓" : ""), 20, ColorContrast.readableForeground(T[0], T[1]), true);
      t.setGravity(Gravity.CENTER);
      t.setBackground(Store.grad(T[0], T[1], 20, this, i == cur ? T[2] : 0x00000000, i == cur ? 3 : 0));
      t.setPadding(Store.dp(this, 16), Store.dp(this, 26), Store.dp(this, 16), Store.dp(this, 26));
      t.setElevation(Store.dp(this, 2));
      LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
      lp.setMargins(Store.dp(this, 14), Store.dp(this, 12), Store.dp(this, 14), 0);
      t.setOnClickListener(v -> { Store.p(this).edit().putInt("theme", k).apply(); WatchService.refresh(); ZekrWidget.refresh(this); build(); });
      root.addView(t, lp);
    }
    TextView n = Ui.tv(this, "الشكل بيتغير في الرئيسية والبطاقات والنوافذ الصغيرة.", 13, Color.GRAY, false);
    n.setPadding(Store.dp(this, 18), Store.dp(this, 14), Store.dp(this, 18), 0);
    root.addView(n);
  }
}

