package com.abdullah.unlockpic;
import android.app.Activity;
import android.graphics.*;
import android.os.Bundle;
import android.view.*;
import android.widget.*;
/**
 * Themes picker — agreed design: a 2-column grid of whole-app theme preview cards
 * (فاتح، سيبيا، أزرق ملكي، ليلي، أخضر غامق، بنفسجي، أسود عميق، وردي) + the 2 "التفسير"
 * variants, "اختار ثيم التطبيق كله، كل الشاشات بتتبعه".
 *
 * Store only has 9 accent triples, so a whole-app look is (theme index, dark, warm);
 * each agreed theme maps onto one combination. Store.java is NOT changed.
 */
public class ThemeActivity extends Activity {
  static final String[] NAMES = {"فاتح", "سيبيا", "أزرق ملكي", "ليلي", "أخضر غامق", "بنفسجي", "أسود عميق", "وردي"};
  static final int[] THEME = {0, 8, 7, 3, 1, 2, 3, 6};
  static final boolean[] DARK = {false, false, true, true, true, false, true, false};
  static final boolean[] WARM = {false, true, false, false, false, false, true, false};
  static final String[] EXTRA_NAMES = {"تفسير (فاتح)", "تفسير (ليلي)"};
  static final int[] EXTRA_THEME = {8, 8};
  static final boolean[] EXTRA_DARK = {false, true};
  static final boolean[] EXTRA_WARM = {false, false};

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

    // ---- the 8 agreed whole-app themes, 2-column grid of preview cards ----
    TextView th = Ui.tv(this, "اختار ثيم التطبيق كله، كل الشاشات بتتبعه", 16, Store.tx(this), true);
    th.setPadding(Store.dp(this, 18), Store.dp(this, 14), Store.dp(this, 18), Store.dp(this, 4));
    root.addView(th);
    int curT = Store.p(this).getInt("theme", 1);
    boolean curD = Store.dark(this), curW = Store.p(this).getBoolean("warm", true);
    for (int row = 0; row < 4; row++) {
      LinearLayout r = new LinearLayout(this);
      r.setOrientation(LinearLayout.HORIZONTAL);
      for (int col = 0; col < 2; col++) {
        final int i = row * 2 + col;
        boolean sel = curT == THEME[i] && curD == DARK[i] && curW == WARM[i];
        LinearLayout card = themeCard(Store.THEMES[THEME[i]], NAMES[i], sel);
        card.setOnClickListener(v -> apply(THEME[i], DARK[i], WARM[i]));
        LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(0, -2, 1f);
        clp.setMargins(Store.dp(this, 8), Store.dp(this, 6), Store.dp(this, 8), Store.dp(this, 6));
        r.addView(card, clp);
      }
      LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(-1, -2);
      rlp.setMargins(Store.dp(this, 8), 0, Store.dp(this, 8), 0);
      root.addView(r, rlp);
    }

    // ---- the 2 extra "التفسير" previews from the agreed design ----
    TextView eh = Ui.tv(this, "التفسير", 16, Store.tx(this), true);
    eh.setPadding(Store.dp(this, 18), Store.dp(this, 14), Store.dp(this, 18), Store.dp(this, 4));
    root.addView(eh);
    LinearLayout er = new LinearLayout(this);
    er.setOrientation(LinearLayout.HORIZONTAL);
    for (int i = 0; i < EXTRA_NAMES.length; i++) {
      final int k = i;
      boolean sel = curT == EXTRA_THEME[i] && curD == EXTRA_DARK[i] && curW == EXTRA_WARM[i];
      LinearLayout card = themeCard(Store.THEMES[EXTRA_THEME[i]], EXTRA_NAMES[i], sel);
      card.setOnClickListener(v -> apply(EXTRA_THEME[k], EXTRA_DARK[k], EXTRA_WARM[k]));
      LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(0, -2, 1f);
      clp.setMargins(Store.dp(this, 8), Store.dp(this, 6), Store.dp(this, 8), Store.dp(this, 6));
      er.addView(card, clp);
    }
    LinearLayout.LayoutParams erlp = new LinearLayout.LayoutParams(-1, -2);
    erlp.setMargins(Store.dp(this, 8), 0, Store.dp(this, 8), 0);
    root.addView(er, erlp);

    TextView n = Ui.tv(this, "الشكل بيتغير في الرئيسية والبطاقات والنوافذ الصغيرة.", 13, Color.GRAY, false);
    n.setPadding(Store.dp(this, 18), Store.dp(this, 14), Store.dp(this, 18), 0);
    root.addView(n);
  }

  /** Preview card: a gradient swatch on top, the theme name below, ✓ when selected. */
  private LinearLayout themeCard(int[] T, String name, boolean sel) {
    LinearLayout card = new LinearLayout(this);
    card.setOrientation(LinearLayout.VERTICAL);
    card.setBackground(Store.box(Store.cardBg(this), 18, this,
        sel ? T[2] : (Store.dark(this) ? 0xFF4A5364 : 0xFFE4E8DF), sel ? 3 : 1));
    View swatch = new View(this);
    swatch.setBackground(Store.grad(T[0], T[1], 14, this, 0, 0));
    LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(-1, Store.dp(this, 56));
    slp.setMargins(Store.dp(this, 10), Store.dp(this, 10), Store.dp(this, 10), 0);
    card.addView(swatch, slp);
    TextView t = Ui.tv(this, name + (sel ? "  ✓" : ""), 16,
        sel ? (Store.dark(this) ? Store.theme(this)[2] : Store.theme(this)[1]) : Store.tx(this), true);
    t.setGravity(Gravity.CENTER);
    t.setPadding(0, Store.dp(this, 10), 0, Store.dp(this, 12));
    card.addView(t);
    return card;
  }

  private void apply(int theme, boolean dark, boolean warm) {
    Store.p(this).edit().putInt("theme", theme).putBoolean("dark", dark).putBoolean("warm", warm).apply();
    WatchService.refresh();
    ZekrWidget.refresh(this);
    build();
  }
}
