package com.abdullah.unlockpic;

import android.content.Context;
import android.content.SharedPreferences;

/** Holds the daily wird state: which pages today covers, how they are split, and the status of each part. */
public final class Wird {
  static final String K_START = "wstart", K_DAYS = "wdays", K_PARTS = "wparts", K_FS = "wfs", K_KHATMA = "wkhatma";
  /** Khatmah creation dialog (WirdActivity): name, scope ("parts"/"pages"/"surahs"), Sahaba-hizb split, end page, start date, origin page. */
  static final String K_NAME = "wk_name", K_SCOPE = "wk_scope", K_SAHABA = "wk_sahaba", K_END = "wk_end", K_START_DATE = "wk_start_date", K_ORIGIN = "wk_origin";
  static final int DEF_DAYS = 30, DEF_PARTS = 4, DEF_FS = 26;

  private static QuranIndex index;

  private Wird() {}

  /** The shared mushaf index; an empty one when the text could not be read (never null). */
  public static QuranIndex q(Context c) {
    QuranIndex shared = QuranWordInfo.quranIndex(c);
    if (shared != null) { index = shared; return shared; }
    if (index == null || index.count == 0) index = QuranIndex.empty();
    return index;
  }

  public static int parts(Context c) { return Math.max(1, Math.min(WirdPlan.MAX_PARTS, Store.p(c).getInt(K_PARTS, DEF_PARTS))); }

  public static int days(Context c) { return Math.max(1, Math.min(QuranIndex.PAGES, Store.p(c).getInt(K_DAYS, DEF_DAYS))); }

  public static int pagesPerDay(Context c) { return WirdPlan.pagesPerDay(days(c), QuranIndex.PAGES); }

  public static int textSize(Context c) { return Math.max(18, Math.min(46, Store.p(c).getInt(K_FS, DEF_FS))); }

  /** Today's plan, created on first open of the day; the start advances only when the previous day was fully read. */
  public static WirdPlan.Day today(Context c) {
    SharedPreferences p = Store.p(c);
    String date = Store.today();
    String key = "wday|" + date;
    String stored = p.getString(key, null);
    if (stored == null) {
      String last = p.getString("wlast", "");
      if (last.length() > 0) {
        WirdPlan.Day prev = dayFor(c, last);
        if (prev != null && WirdProgress.allRead(statuses(c, last, prev.partCount()))) {
          if (WirdPlan.wraps(prev.endPage, QuranIndex.PAGES)) p.edit().putInt(K_KHATMA, p.getInt(K_KHATMA, 0) + 1).apply();
          p.edit().putInt(K_START, WirdPlan.nextStartPage(prev.endPage, QuranIndex.PAGES)).apply();
        }
      }
      WirdPlan.Day d = WirdPlan.day(q(c), p.getInt(K_START, 1), pagesPerDay(c), parts(c), p.getBoolean(K_SAHABA, false));
      p.edit().putString(key, d.startPage + "|" + d.endPage + "|" + d.partCount()).putString("wlast", date).apply();
      for (int i = 0; i < d.partCount(); i++) p.edit().putInt("wst|" + date + "|" + i, WirdProgress.UNREAD).apply();
      return d;
    }
    return dayFor(c, date);
  }

  /** {startPage, endPage, parts} of today's stored plan, or null when today has no plan yet (no text is loaded). */
  public static int[] planPages(Context c) {
    String s = Store.p(c).getString("wday|" + Store.today(), null);
    if (s == null) return null;
    String[] a = s.split("\\|");
    if (a.length != 3) return null;
    try {
      int sp = Integer.parseInt(a[0]), ep = Integer.parseInt(a[1]), n = Integer.parseInt(a[2]);
      if (sp < 1 || ep > QuranIndex.PAGES || n < 1) return null;
      return new int[]{sp, ep, n};
    } catch (NumberFormatException e) {
      return null;
    }
  }

  public static WirdPlan.Day dayFor(Context c, String date) {
    String stored = Store.p(c).getString("wday|" + date, null);
    if (stored == null) return null;
    String[] a = stored.split("\\|");
    if (a.length != 3) return null;
    try {
      int sp = Integer.parseInt(a[0]), ep = Integer.parseInt(a[1]), n = Integer.parseInt(a[2]);
      return WirdPlan.day(q(c), sp, ep - sp + 1, n, Store.p(c).getBoolean(K_SAHABA, false));
    } catch (NumberFormatException e) {
      return null;
    }
  }

  public static int[] statuses(Context c, String date, int count) {
    int[] st = new int[Math.max(1, count)];
    for (int i = 0; i < st.length; i++) st[i] = Store.p(c).getInt("wst|" + date + "|" + i, WirdProgress.UNREAD);
    return st;
  }

  public static void setStatus(Context c, int part, int value) {
    Store.p(c).edit().putInt("wst|" + Store.today() + "|" + part, value).apply();
  }

  /** Recomputes today's plan after the user changes a setting; today's statuses restart (the day is re-planned). */
  public static void replan(Context c) {
    SharedPreferences p = Store.p(c);
    String date = Store.today();
    WirdPlan.Day d = WirdPlan.day(q(c), p.getInt(K_START, 1), pagesPerDay(c), parts(c), p.getBoolean(K_SAHABA, false));
    p.edit().putString("wday|" + date, d.startPage + "|" + d.endPage + "|" + d.partCount()).putString("wlast", date).apply();
    for (int i = 0; i < WirdPlan.MAX_PARTS; i++) p.edit().putInt("wst|" + date + "|" + i, WirdProgress.UNREAD).apply();
    p.edit().putInt("wv", 0).apply();
  }

  /** Start of the next day's portion, for the "you finished today" message. */
  public static int tomorrowStart(Context c) {
    WirdPlan.Day d = today(c);
    return WirdPlan.nextStartPage(d.endPage, QuranIndex.PAGES);
  }
}
