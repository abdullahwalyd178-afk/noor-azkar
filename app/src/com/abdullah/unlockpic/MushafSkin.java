package com.abdullah.unlockpic;

import android.content.Context;
import android.graphics.Typeface;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

/**
 * The cream-and-green look of the mushaf page, shared by every sheet that opens on top of it
 * (word sheet, tafsir, surah index, saved list, hadith reader). One palette so the overlays look
 * like they belong to the page instead of floating above a different app.
 */
public final class MushafSkin {
  public static final int PAPER = 0xFFFBF4E2;   // sheet background
  public static final int CARD = 0xFFFFFCF2;    // raised card / field
  public static final int GREEN = 0xFF0B5D3B;   // deep header green
  public static final int GREEN2 = 0xFF2E7D4F;  // accent green (buttons, quotes)
  public static final int MINT = 0xFFDDEBD6;    // pale green fill
  public static final int GOLD = 0xFFC9A227;    // rule and ornament gold
  public static final int GOLD2 = 0xFFE8C86A;   // bright gold on green
  public static final int INK = 0xFF2A2118;     // body text
  public static final int MUTED = 0xFF7A6A4A;   // secondary text
  public static final int HAIR = 0x33A98B45;    // hairline gold

  private MushafSkin() {}

  static TextView tv(Context c, String s, int sp, int color, boolean bold) {
    TextView t = Ui.tv(c, s, sp, color, bold);
    t.setTextDirection(View.TEXT_DIRECTION_RTL);
    return t;
  }

  static LinearLayout.LayoutParams lp(int w, int h, float wt) {
    return new LinearLayout.LayoutParams(w, h, wt);
  }

  /** Rounded pill of text. */
  static TextView pill(Context c, String s, int bg, int fg, int sp) {
    TextView t = tv(c, s, sp, fg, true);
    t.setGravity(Gravity.CENTER);
    t.setBackground(Store.box(bg, 13, c, 0, 0));
    t.setPadding(Store.dp(c, 10), Store.dp(c, 5), Store.dp(c, 10), Store.dp(c, 5));
    return t;
  }

  /** The green band that names the surah and the ayah, like the top of a mushaf page. */
  static LinearLayout band(Context c, String right, String mid, String left) {
    LinearLayout row = new LinearLayout(c);
    row.setGravity(Gravity.CENTER_VERTICAL);
    row.setBackground(Store.box(GREEN, 16, c, 0, 0));
    row.setPadding(Store.dp(c, 12), Store.dp(c, 9), Store.dp(c, 12), Store.dp(c, 9));
    if (right != null) row.addView(tv(c, right, 16, GOLD2, true), lp(0, -2, 1f));
    if (mid != null) {
      TextView m = tv(c, mid, 14, GREEN, true);
      m.setGravity(Gravity.CENTER);
      m.setBackground(Store.box(GOLD2, 13, c, 0, 0));
      m.setPadding(Store.dp(c, 8), Store.dp(c, 2), Store.dp(c, 8), Store.dp(c, 2));
      m.setMinWidth(Store.dp(c, 34));
      row.addView(m, lp(-2, -2, 0f));
    }
    if (left != null) {
      TextView l = tv(c, left, 12, 0xCCFBF4E2, false);
      l.setGravity(Gravity.END);
      row.addView(l, lp(0, -2, 1f));
    }
    return row;
  }

  /** Thin gold rule with a small diamond in the middle. */
  static LinearLayout rule(Context c) {
    LinearLayout row = new LinearLayout(c);
    row.setGravity(Gravity.CENTER_VERTICAL);
    View a = new View(c); a.setBackgroundColor(HAIR);
    View b = new View(c); b.setBackgroundColor(HAIR);
    TextView d = tv(c, "\u2756", 9, GOLD, false);
    d.setGravity(Gravity.CENTER);
    row.addView(a, lp(0, Store.dp(c, 1), 1f));
    row.addView(d, lp(-2, -2, 0f));
    row.addView(b, lp(0, Store.dp(c, 1), 1f));
    return row;
  }

  /** Round icon button on the cream sheet. */
  static TextView round(Context c, String glyph, int bg, int fg) {
    TextView t = tv(c, glyph, 17, fg, false);
    t.setGravity(Gravity.CENTER);
    t.setBackground(Store.box(bg, 22, c, 0, 0));
    t.setMinWidth(Store.dp(c, 40));
    t.setMinHeight(Store.dp(c, 40));
    return t;
  }

  /** White card with a gold hairline, the surface every piece of text sits on. */
  static LinearLayout card(Context c, int radius) {
    LinearLayout l = new LinearLayout(c);
    l.setOrientation(LinearLayout.VERTICAL);
    l.setBackground(Store.box(CARD, radius, c, HAIR, 1));
    return l;
  }

  static Typeface naskh() {
    try { return Typeface.create("serif", Typeface.NORMAL); } catch (Throwable ignored) { return Typeface.SERIF; }
  }
}
