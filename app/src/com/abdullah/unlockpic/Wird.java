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

  /** True once the user created a named khatmah (the range then bounds the daily plan). */
  public static boolean hasKhatmah(Context c) {
    return Store.p(c).getString(K_NAME, "").length() > 0;
  }

  /** First page of the current khatmah range (1 when no khatmah was created). */
  public static int khatmahStart(Context c) {
    return Math.max(1, Math.min(QuranIndex.PAGES, Store.p(c).getInt(K_ORIGIN, 1)));
  }

  /** Last page of the current khatmah range (604 when no khatmah was created). */
  public static int khatmahEnd(Context c) {
    int end = Store.p(c).getInt(K_END, QuranIndex.PAGES);
    return Math.max(khatmahStart(c), Math.min(QuranIndex.PAGES, end));
  }

  /**
   * Pages per day to finish the current khatmah range in `days` days — the range's own page
   * count, not the whole mushaf, so a ranged khatmah (e.g. pages 1-100 in 30 days) reads
   * 4 pages a day instead of 21 and finishes at its own end page.
   */
  public static int pagesPerDay(Context c) {
    int total = hasKhatmah(c) ? (khatmahEnd(c) - khatmahStart(c) + 1) : QuranIndex.PAGES;
    return WirdPlan.pagesPerDay(days(c), total);
  }

  public static int textSize(Context c) { return Math.max(18, Math.min(46, Store.p(c).getInt(K_FS, DEF_FS))); }

  /** Abandon the named khatmah (the daily wird keeps going over the whole mushaf). Used when the user picks a new start by hand. */
  public static void clearKhatmah(Context c) {
    Store.p(c).edit().remove(K_NAME).remove(K_SCOPE).remove(K_END).remove(K_ORIGIN).remove(K_START_DATE).apply();
  }

  /** Records the same khatmah in QuranNotes (the Quran screen's ختمتي) so both screens show one khatmah. */
  public static void syncKhatmahToNotes(Context c, int startPage, int endPage) {
    QuranIndex q = q(c);
    int fs = q.firstOnPage(startPage), ls = q.lastOnPage(endPage);
    QuranNotes.createKhatmah(c, q.surah[fs], q.ayah[fs], q.surah[ls], q.ayah[ls]);
  }

  /** Marks all of today's parts read and, when the same khatmah exists in QuranNotes, advances it by today's pages. */
  public static void completeToday(Context c) {
    WirdPlan.Day d = today(c);
    for (int i = 0; i < d.partCount(); i++) setStatus(c, i, WirdProgress.READ);
    if (hasKhatmah(c) && QuranNotes.hasKhatmah(c)
        && QuranNotes.khatmahFromIndex(c) == q(c).firstOnPage(khatmahStart(c))) {
      int pages = d.endPage - d.startPage + 1;
      for (int i = 0; i < pages; i++) if (!QuranNotes.completeWird(c)) break;
    }
  }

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
          if (prev.endPage >= khatmahEnd(c)) {
            p.edit().putInt(K_KHATMA, p.getInt(K_KHATMA, 0) + 1).apply();
            p.edit().putInt(K_START, khatmahStart(c)).apply();
          } else {
            p.edit().putInt(K_START, prev.endPage + 1).apply();
          }
        }
      }
      int ks = Math.max(khatmahStart(c), Math.min(khatmahEnd(c), p.getInt(K_START, 1)));
      p.edit().putInt(K_START, ks).apply();
      WirdPlan.Day d = WirdPlan.dayCapped(q(c), ks, khatmahEnd(c), pagesPerDay(c), parts(c), p.getBoolean(K_SAHABA, false));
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
    int ks = Math.max(khatmahStart(c), Math.min(khatmahEnd(c), p.getInt(K_START, 1)));
    p.edit().putInt(K_START, ks).apply();
    WirdPlan.Day d = WirdPlan.dayCapped(q(c), ks, khatmahEnd(c), pagesPerDay(c), parts(c), p.getBoolean(K_SAHABA, false));
    p.edit().putString("wday|" + date, d.startPage + "|" + d.endPage + "|" + d.partCount()).putString("wlast", date).apply();
    for (int i = 0; i < WirdPlan.MAX_PARTS; i++) p.edit().putInt("wst|" + date + "|" + i, WirdProgress.UNREAD).apply();
    p.edit().putInt("wv", 0).apply();
  }

  /** Start of the next day's portion, for the "you finished today" message. */
  public static int tomorrowStart(Context c) {
    WirdPlan.Day d = today(c);
    return WirdPlan.nextStartInRange(d.endPage, khatmahStart(c), khatmahEnd(c));
  }
}
