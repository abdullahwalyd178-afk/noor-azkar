package com.abdullah.unlockpic;
import java.util.*;
/** Offline prayer times (praytimes.org style astronomical formulas). Egyptian General Authority of Survey: Fajr 19.5, Isha 17.5, Asr shadow 1. */
public class PrayerTimes {
  static final String[] NAMES = {"الفجر", "الشروق", "الظهر", "العصر", "المغرب", "العشاء"};
  /** Legacy entry point (Egyptian method, explicit UTC offset). Delegates to PrayerCalc; NaN means "does not exist". */
  static double[] compute(int y, int m, int d, double lat, double lng, double tz) {
    return PrayerCalc.compute(y, m, d, lat, lng, tz, PrayerCalc.M_EGYPT, PrayerCalc.HL_ANGLE_BASED).t;
  }
  static String fmt(double h) { if (Double.isNaN(h)) return "غير متاح"; int m = (int) Math.round(h * 60); int hh = (m / 60) % 24, mm = m % 60; int h12 = hh % 12 == 0 ? 12 : hh % 12; return String.format(Locale.US, "%d:%02d %s", h12, mm, hh < 12 ? "ص" : "م"); }
  static final String[] CITY = {"الجيزة", "القاهرة", "الإسكندرية", "أسوان", "الأقصر", "المنصورة", "طنطا", "أسيوط", "بورسعيد", "مكة المكرمة", "المدينة المنورة", "الرياض"};
  static final double[][] LL = {{30.0131, 31.2089}, {30.0444, 31.2357}, {31.2001, 29.9187}, {24.0889, 32.8998}, {25.6872, 32.6396}, {31.0409, 31.3785}, {30.7865, 31.0004}, {27.1783, 31.1859}, {31.2653, 32.3019}, {21.4225, 39.8262}, {24.4672, 39.6111}, {24.7136, 46.6753}};
  /** Time zone of each city above (so the phone's zone is never used for a selected city). */
  static final String[] ZONE = {"Africa/Cairo", "Africa/Cairo", "Africa/Cairo", "Africa/Cairo", "Africa/Cairo", "Africa/Cairo", "Africa/Cairo", "Africa/Cairo", "Africa/Cairo", "Asia/Riyadh", "Asia/Riyadh", "Asia/Riyadh"};
  /** Default method of each city: Egyptian authority for Egypt, Umm al-Qura for Saudi cities. */
  static final int[] CITY_METHOD = {0, 0, 0, 0, 0, 0, 0, 0, 0, 1, 1, 1};
  static final String AUTO = "auto";

  static double[] latlng(android.content.Context c) {
    android.content.SharedPreferences p = Store.p(c);
    if (p.getBoolean("pcustom", false)) {
      double la = Double.longBitsToDouble(p.getLong("plat", 0)), lo = Double.longBitsToDouble(p.getLong("plng", 0));
      if (Double.isNaN(la) || Double.isInfinite(la) || Double.isNaN(lo) || Double.isInfinite(lo) || Math.abs(la) > 90 || Math.abs(lo) > 180) return LL[0];
      return new double[]{la, lo};
    }
    return LL[cityIndex(c)];
  }
  static int cityIndex(android.content.Context c) { return Math.max(0, Math.min(CITY.length - 1, Store.p(c).getInt("city", 0))); }
  /**
   * Zone for the selected place. A city picked from the Salatuk database stores its IANA zone id in
   * "pzone" (an unknown id falls back to the phone zone instead of crashing). Manual coordinates have
   * no known zone, so the phone's zone is used and the UI says so.
   */
  static String zone(android.content.Context c) {
    if (Store.p(c).getBoolean("pcustom", false)) {
      String z = Store.p(c).getString("pzone", "");
      if (z != null && z.length() > 0) {
        for (String id : java.util.TimeZone.getAvailableIDs()) if (id.equals(z)) return z;
      }
      return java.util.TimeZone.getDefault().getID();
    }
    return ZONE[cityIndex(c)];
  }
  /**
   * Method from setting "pmethod": -1/absent = automatic. Automatic uses the city's method, or for coordinates
   * (manual or from the phone's location) the method of the country the coordinates fall in, MWL elsewhere.
   */
  static int method(android.content.Context c) {
    int m = Store.p(c).getInt("pmethod", -1);
    if (m >= 0 && m < PrayerCalc.METHOD_NAMES.length) return m;
    if (Store.p(c).getBoolean("pcustom", false)) { double[] ll = latlng(c); return autoMethod(ll[0], ll[1]); }
    return CITY_METHOD[cityIndex(c)];
  }

  /**
   * Automatic calculation method for a coordinate. Bounding boxes only, so it is a heuristic and the user can always
   * pick a method by hand: Egypt -> Egyptian General Authority of Survey, Saudi Arabia -> Umm al-Qura, elsewhere MWL.
   */
  static int autoMethod(double lat, double lng) {
    if (lat >= 22.0 && lat <= 31.7 && lng >= 24.7 && lng <= 34.95) return PrayerCalc.M_EGYPT;
    if (lat >= 16.0 && lat <= 32.2 && lng >= 34.5 && lng <= 55.7) return PrayerCalc.M_UMM_AL_QURA;
    return PrayerCalc.M_MWL;
  }

  /** Absolute time of prayer `idx` on the day `dayOffset` days from today, in the place's own zone (-1 when undefined). */
  static long millisFor(android.content.Context c, int dayOffset, int idx) {
    double[] ll = latlng(c);
    String z = zone(c);
    java.util.Calendar k = java.util.Calendar.getInstance(java.util.TimeZone.getTimeZone(z));
    k.add(java.util.Calendar.DAY_OF_MONTH, dayOffset);
    int y = k.get(java.util.Calendar.YEAR), m = k.get(java.util.Calendar.MONTH) + 1, d = k.get(java.util.Calendar.DAY_OF_MONTH);
    PrayerCalc.Result r = PrayerCalc.computeIn(z, y, m, d, ll[0], ll[1], method(c), PrayerCalc.HL_ANGLE_BASED);
    if (Double.isNaN(r.t[idx])) return -1;
    double off = PrayerCalc.offsetHours(z, y, m, d);
    java.util.Calendar u = java.util.Calendar.getInstance(java.util.TimeZone.getTimeZone("UTC"));
    u.clear(); u.set(y, m - 1, d, 0, 0, 0);
    return u.getTimeInMillis() + Math.round((r.t[idx] - off) * 3600000.0);
  }
  static PrayerCalc.Result today(android.content.Context c) {
    double[] ll = latlng(c); String z = zone(c);
    java.util.Calendar k = java.util.Calendar.getInstance(java.util.TimeZone.getTimeZone(z));
    return PrayerCalc.computeIn(z, k.get(Calendar.YEAR), k.get(Calendar.MONTH) + 1, k.get(Calendar.DAY_OF_MONTH), ll[0], ll[1], method(c), PrayerCalc.HL_ANGLE_BASED);
  }
  static PrayerCalc.Next next(android.content.Context c) {
    double[] ll = latlng(c);
    return PrayerCalc.next(zone(c), System.currentTimeMillis(), ll[0], ll[1], method(c), PrayerCalc.HL_ANGLE_BASED);
  }

  /** The adhan time of the prayer just before `next` (sunrise is skipped), for the post-adhan counter. */
  public static long previousMillis(android.content.Context c, PrayerCalc.Next next) {
    if (next == null) return 0;
    int day = next.tomorrow ? 1 : 0;
    for (int i = next.index - 1; i >= 0; i--) {
      if (i == 1) continue; // sunrise is not one of the five prayers
      long m = millisFor(c, day, i);
      if (m > 0) return m;
    }
    return millisFor(c, day - 1, 5); // before Fajr: yesterday's Isha
  }
}

