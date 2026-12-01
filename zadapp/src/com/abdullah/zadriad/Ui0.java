package com.abdullah.zadriad;

import android.content.Context;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.widget.LinearLayout;
import android.widget.TextView;

/** Small shared look for the private build: warm parchment palette, RTL by default. */
public final class Ui0 {
  public static final int BG = 0xFFF7F1E3;
  public static final int CARD = 0xFFFFFDF7;
  public static final int TX = 0xFF2B2118;
  public static final int TX2 = 0xFF7A6A55;
  public static final int BAND1 = 0xFF4A2E17;
  public static final int BAND2 = 0xFF8A5A2B;
  public static final int ACC = 0xFFB98A2E;
  public static final int LINE = 0xFFE7DDC8;

  private Ui0() {}

  public static int dp(Context c, float v) {
    return Math.round(v * c.getResources().getDisplayMetrics().density);
  }

  public static GradientDrawable round(int color, int radiusDp, int stroke, Context c) {
    GradientDrawable d = new GradientDrawable();
    d.setColor(color);
    d.setCornerRadius(dp(c, radiusDp));
    if (stroke != 0) d.setStroke(Math.max(1, dp(c, 1)), stroke);
    return d;
  }

  public static TextView tv(Context c, String s, int sp, int color, boolean bold) {
    TextView t = new TextView(c);
    t.setText(s);
    t.setTextSize(sp);
    t.setTextColor(color);
    t.setTextDirection(TextView.TEXT_DIRECTION_FIRST_STRONG);
    if (bold) t.setTypeface(Typeface.DEFAULT_BOLD);
    return t;
  }

  public static LinearLayout card(Context c) {
    LinearLayout l = new LinearLayout(c);
    l.setOrientation(LinearLayout.VERTICAL);
    l.setBackground(round(CARD, 18, LINE, c));
    l.setPadding(dp(c, 16), dp(c, 14), dp(c, 16), dp(c, 14));
    LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
    lp.setMargins(0, dp(c, 8), 0, 0);
    l.setLayoutParams(lp);
    return l;
  }

  public static TextView band(Context c, String title) {
    TextView head = new TextView(c);
    head.setText(title);
    head.setTextSize(21);
    head.setTypeface(Typeface.DEFAULT_BOLD);
    head.setTextColor(Color.WHITE);
    head.setGravity(Gravity.CENTER_VERTICAL);
    head.setPadding(dp(c, 20), dp(c, 20), dp(c, 20), dp(c, 16));
    head.setBackground(new GradientDrawable(GradientDrawable.Orientation.TL_BR, new int[] {BAND1, BAND2}));
    return head;
  }
}
