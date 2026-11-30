package com.abdullah.unlockpic;

/**
 * Pure-Java Hijri date via the arithmetic (tabular) Islamic calendar, civil epoch 16 July 622 CE.
 * It is a calculation, not a sighting: the real month start can differ by a day (or more) from local sighting
 * and from the Umm al-Qura calendar. The app says this wherever it uses a Hijri date.
 */
public final class HijriDate {
  private HijriDate() {}

  public static final String[] MONTHS = {"محرم", "صفر", "ربيع الأول", "ربيع الآخر", "جمادى الأولى", "جمادى الآخرة",
      "رجب", "شعبان", "رمضان", "شوال", "ذو القعدة", "ذو الحجة"};

  /** Julian day number at 00:00 local (proleptic Gregorian). */
  public static long gregorianToJd(int y, int m, int d) {
    long a = (14 - m) / 12, yy = y + 4800 - a, mm = m + 12 * a - 3;
    return d + (153 * mm + 2) / 5 + 365 * yy + yy / 4 - yy / 100 + yy / 400 - 32045;
  }

  /** Gregorian [y,m,d] from a Julian day number. */
  public static int[] jdToGregorian(long jd) {
    long a = jd + 32044, b = (4 * a + 3) / 146097, c = a - 146097 * b / 4;
    long d2 = (4 * c + 3) / 1461, e = c - 1461 * d2 / 4, m2 = (5 * e + 2) / 153;
    int day = (int) (e - (153 * m2 + 2) / 5 + 1), month = (int) (m2 + 3 - 12 * (m2 / 10)), year = (int) (100 * b + d2 - 4800 + m2 / 10);
    return new int[]{year, month, day};
  }

  /** Julian day number of a Hijri date (arithmetic calendar, same epoch as above). */
  public static long hijriToJd(int hy, int hm, int hd) {
    return (11L * hy + 3) / 30 + 354L * hy + 30L * hm - (hm - 1) / 2 + hd + 1948440 - 386;
  }

  /** Hijri [year, month, day] for a Gregorian date (exact inverse of hijriToJd). */
  public static int[] toHijri(int y, int m, int d) {
    long jd = gregorianToJd(y, m, d);
    int hy = (int) Math.floor((jd - 1948440) * 30.0 / 10631.0) + 1;
    while (hijriToJd(hy + 1, 1, 1) <= jd) hy++;
    while (hijriToJd(hy, 1, 1) > jd) hy--;
    int hm = 1;
    while (hm < 12 && hijriToJd(hy, hm + 1, 1) <= jd) hm++;
    int hd = (int) (jd - hijriToJd(hy, hm, 1)) + 1;
    return new int[]{hy, hm, hd};
  }

  /** Gregorian [y,m,d] for a Hijri date. */
  public static int[] toGregorian(int hy, int hm, int hd) {
    return jdToGregorian(hijriToJd(hy, hm, hd));
  }

  public static String label(int[] h) {
    int i = Math.max(1, Math.min(12, h[1])) - 1;
    return h[2] + " " + MONTHS[i] + " " + h[0] + "هـ";
  }
}

