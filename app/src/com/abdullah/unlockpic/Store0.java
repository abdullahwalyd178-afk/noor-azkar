package com.abdullah.unlockpic;

import android.content.Context;
import android.content.SharedPreferences;

/** The few settings this private build remembers. */
public final class Store0 {
  private Store0() {}

  static SharedPreferences p(Context c) {
    return c.getSharedPreferences("zad", 0);
  }

  public static int fs(Context c) {
    return p(c).getInt("fs", 20);
  }

  public static void saveFs(Context c, int v) {
    p(c).edit().putInt("fs", v).apply();
  }

  public static int pos(Context c, int book) {
    return p(c).getInt("pos|" + book, 0);
  }

  public static void savePos(Context c, int book, int idx) {
    p(c).edit().putInt("pos|" + book, idx).apply();
  }
}
