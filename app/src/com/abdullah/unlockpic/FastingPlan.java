package com.abdullah.unlockpic;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.GregorianCalendar;
import java.util.List;
import java.util.TimeZone;

/**
 * Pure-Java fasting occasions (Monday/Thursday, the white days 13-15, Arafah 9 Dhul-Hijjah, Ashura 10 Muharram).
 * Hijri dates come from the arithmetic calendar, so a date can differ by a day from sighting; the app says so.
 * Days on which fasting is not prescribed (Eid al-Fitr, Eid al-Adha and the days of Tashreeq) are never suggested.
 */
public final class FastingPlan {
  private FastingPlan() {}

  public static final class Occasion {
    public final String label;   // why the day is a fasting day
    public final String detail;  // short note shown under it
    Occasion(String l, String d) { label = l; detail = d; }
  }

  /** Suggested fasting occasions for a Gregorian date; empty when there is none (or when it is a forbidden day). */
  public static List<Occasion> occasions(int y, int m, int d) {
    List<Occasion> out = new ArrayList<Occasion>();
    int[] h = HijriDate.toHijri(y, m, d);
    int hm = h[1], hd = h[2];
    if (hm == 10 && hd == 1) return out;                  // Eid al-Fitr
    if (hm == 12 && hd >= 10 && hd <= 13) return out;     // Eid al-Adha + Tashreeq
    GregorianCalendar c = new GregorianCalendar(TimeZone.getDefault());
    c.clear(); c.set(y, m - 1, d, 12, 0, 0);
    int dow = c.get(Calendar.DAY_OF_WEEK);
    if (dow == Calendar.MONDAY) out.add(new Occasion("الاثنين", "صيام تطوّع"));
    if (dow == Calendar.THURSDAY) out.add(new Occasion("الخميس", "صيام تطوّع"));
    if (hd >= 13 && hd <= 15 && hm != 9 && !(hm == 12 && hd == 13)) out.add(new Occasion("الأيام البيض", "اليوم " + hd + " من " + HijriDate.MONTHS[hm - 1]));
    if (hm == 12 && hd == 9) out.add(new Occasion("يوم عرفة", "9 ذو الحجة (تاريخ محسوب)"));
    if (hm == 1 && hd == 10) out.add(new Occasion("عاشوراء", "10 محرم (تاريخ محسوب)"));
    if (hm == 1 && hd == 9) out.add(new Occasion("تاسوعاء", "9 محرم (تاريخ محسوب)"));
    return out;
  }

  public static boolean suggested(int y, int m, int d) { return !occasions(y, m, d).isEmpty(); }

  public static String describe(int y, int m, int d) {
    List<Occasion> o = occasions(y, m, d);
    if (o.isEmpty()) return "";
    StringBuilder b = new StringBuilder();
    for (int i = 0; i < o.size(); i++) {
      if (i > 0) b.append(" • ");
      b.append(o.get(i).label);
    }
    return b.toString();
  }
}

