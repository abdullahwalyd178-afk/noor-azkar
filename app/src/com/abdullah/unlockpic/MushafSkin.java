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
  // Palette values are resolved from the chosen theme, so every screen follows one switch.
  public static int PAPER;   // sheet background
  public static int CARD;    // raised card / field
  public static int GREEN;   // header band, primary
  public static int GREEN2;  // accent (buttons, quotes)
  public static int MINT;    // pale fill
  public static int GOLD;    // rule and ornament gold
  public static int GOLD2;   // bright gold on the band
  public static int INK;     // body text
  public static int MUTED;   // secondary text
  public static int HAIR;    // hairline
  public static int BAND;    // header band background (kept dark enough for gold text)

  public static final int THEME_LIGHT = 0, THEME_SEPIA = 1, THEME_DARK = 2, THEME_ROYAL = 3,
      THEME_FOREST = 4, THEME_PURPLE = 5, THEME_ROSE = 6, THEME_AMOLED = 7;
  public static final String[] THEME_NAMES = {"فاتح", "سيبيا", "ليلي", "أزرق ملكي", "أخضر غامق",
      "بنفسجي", "وردي", "أسود عميق"};

  static {
    light();
  }

  private MushafSkin() {}

  public static int theme(Context c) { return Store.p(c).getInt("mushaf_theme", THEME_LIGHT); }

  public static void setTheme(Context c, int t) {
    Store.p(c).edit().putInt("mushaf_theme", t).apply();
    apply(c);
  }

  /** Resolve the palette for the saved theme. Call once before building a screen. */
  public static void apply(Context c) {
    applyPalette(theme(c));
  }

  /** Resolve a palette by theme number, without needing a Context. */
  public static void applyPalette(int t) {
    switch (t) {
      case THEME_SEPIA:
        set(0xFFF0E4C8, 0xFFFAF2DE, 0xFF2F6B5A, 0xFF438570, 0xFFE2D8BA, 0xFFB98B2E, 0xFFE0C482,
            0xFF3A2E1E, 0xFF7E6E52, 0x55C7B288);
        break;
      case THEME_DARK:
        set(0xFF0D1715, 0xFF182722, 0xFF4AAA96, 0xFF7ED0BE, 0xFF20362F, 0xFFE4BE68, 0xFFF0D698,
            0xFFF8F7F2, 0xFFC4CCC6, 0x55465C52);
        break;
      case THEME_ROYAL:
        set(0xFFEEF2F8, 0xFFFFFFFF, 0xFF1B3A6B, 0xFF2E5C9A, 0xFFDCE6F3, 0xFFB98A2E, 0xFFE6C98A,
            0xFF14202E, 0xFF5C6B7E, 0x55C8D2E0);
        break;
      case THEME_FOREST:
        set(0xFFF1F5EE, 0xFFFFFFFF, 0xFF1F4D2E, 0xFF35754A, 0xFFDDEBD9, 0xFFA88A3C, 0xFFE0C98E,
            0xFF1B2A1F, 0xFF64746A, 0x55CBD8C6);
        break;
      case THEME_PURPLE:
        set(0xFFF5F1F8, 0xFFFFFFFF, 0xFF4B2C6B, 0xFF6E4A94, 0xFFE8DEF2, 0xFFB08A3E, 0xFFE3C98F,
            0xFF241A2E, 0xFF6E6179, 0x55D6CBE0);
        break;
      case THEME_ROSE:
        set(0xFFFAF2F1, 0xFFFFFFFF, 0xFF7B2D3E, 0xFFA24A5C, 0xFFF2DEE0, 0xFFB08A3E, 0xFFE6C98F,
            0xFF2C1A1E, 0xFF7A6469, 0x55E0CDCF);
        break;
      case THEME_AMOLED:
        set(0xFF000000, 0xFF0B0B0B, 0xFF4FB3A0, 0xFF7ED0BE, 0xFF10201C, 0xFFD8B35F, 0xFFEBD79C,
            0xFFFFFFFF, 0xFFB9C2BE, 0x5524302C);
        break;
      default:
        light();
    }
    BAND = GREEN;
    if (t == THEME_DARK) BAND = 0xFF1E5A4E;
    if (t == THEME_AMOLED) BAND = 0xFF10483C;
  }

  /**
   * One theme's colours without switching to it, for previews: {paper, card, green, mint, gold2,
   * ink, muted, band, hair}. The live palette is restored before returning.
   */
  public static int[] preview(int t) {
    int p = PAPER, cd = CARD, g = GREEN, g2 = GREEN2, m = MINT, go = GOLD, go2 = GOLD2,
        i = INK, mu = MUTED, h = HAIR, b = BAND;
    applyPalette(t);
    int[] r = {PAPER, CARD, GREEN, MINT, GOLD2, INK, MUTED, BAND, HAIR};
    PAPER = p; CARD = cd; GREEN = g; GREEN2 = g2; MINT = m; GOLD = go; GOLD2 = go2;
    INK = i; MUTED = mu; HAIR = h; BAND = b;
    return r;
  }

  private static void set(int paper, int card, int green, int green2, int mint, int gold, int gold2,
                          int ink, int muted, int hair) {
    PAPER = paper; CARD = card; GREEN = green; GREEN2 = green2; MINT = mint;
    GOLD = gold; GOLD2 = gold2; INK = ink; MUTED = muted; HAIR = hair;
  }

  private static void light() {
    PAPER = 0xFFF7F4EC; CARD = 0xFFFFFFFF; GREEN = 0xFF146356; GREEN2 = 0xFF2A8375;
    MINT = 0xFFDCEBE4; GOLD = 0xFFC09A3E; GOLD2 = 0xFFE7CE93;
    INK = 0xFF1C2B2A; MUTED = 0xFF5F6C68; HAIR = 0x55D6CDB8; BAND = GREEN;
  }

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
    row.setBackground(Store.box(BAND, 16, c, 0, 0));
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

  private static Typeface uiRegular, uiBold;

  /**
   * The interface face: Tajawal (OFL), the face the approved mockups were drawn in, so the built screens
   * match the reference; IBM Plex Sans Arabic is the runner-up from the font comparison. Used for the
   * khatma cards and the other reading screens so the numbers and labels stay legible.
   */
  static Typeface ui(Context c, boolean bold) {
    if (uiRegular == null) {
      try { uiRegular = Typeface.createFromAsset(c.getAssets(), "fonts/Tajawal-Regular.ttf"); }
      catch (Throwable e) { uiRegular = Typeface.SANS_SERIF; }
    }
    if (uiBold == null) {
      try { uiBold = Typeface.createFromAsset(c.getAssets(), "fonts/Tajawal-Bold.ttf"); }
      catch (Throwable e) { uiBold = Typeface.create(uiRegular, Typeface.BOLD); }
    }
    return bold ? uiBold : uiRegular;
  }

  /** Apply the interface face to a whole built view tree. */
  static void applyFont(View root) {
    if (root instanceof android.widget.TextView) {
      android.widget.TextView tv = (android.widget.TextView) root;
      tv.setTypeface(ui(tv.getContext(), tv.getTypeface() != null && tv.getTypeface().isBold()));
    } else if (root instanceof android.view.ViewGroup) {
      android.view.ViewGroup g = (android.view.ViewGroup) root;
      for (int i = 0; i < g.getChildCount(); i++) applyFont(g.getChildAt(i));
    }
  }
}
