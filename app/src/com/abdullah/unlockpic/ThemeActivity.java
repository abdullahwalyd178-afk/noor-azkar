package com.abdullah.unlockpic;
import android.app.Activity;
import android.graphics.*;
import android.os.Bundle;
import android.view.*;
import android.widget.*;
public class ThemeActivity extends Activity {
  protected void onCreate(Bundle b) { super.onCreate(b); build(); }
  private void build() {
    LinearLayout root = Ui.page(this, "🎨 تغيير الشكل", -1);
    int cur = Store.p(this).getInt("theme", 4);
    for (int i = 0; i < Store.THEMES.length; i++) {
      final int k = i; int[] T = Store.THEMES[i];
      TextView t = Ui.tv(this, Store.THEME_NAMES[i] + (i == cur ? "   ✓" : ""), 20, T[2], true);
      t.setGravity(Gravity.CENTER);
      t.setBackground(Store.grad(T[0], T[1], 20, this, i == cur ? T[2] : 0x00000000, i == cur ? 3 : 0));
      t.setPadding(0, Store.dp(this, 34), 0, Store.dp(this, 34));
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
