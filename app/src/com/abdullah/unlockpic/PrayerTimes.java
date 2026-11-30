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
  /** Zone for the selected place. Manual coordinates have no known zone, so the phone's zone is used and the UI says so. */
  static String zone(android.content.Context c) {
    if (Store.p(c).getBoolean("pcustom", false)) return java.util.TimeZone.getDefault().getID();
    return ZONE[cityIndex(c)];
  }
  /** Method from setting "pmethod": -1/absent = automatic (by city; Egyptian for manual coordinates). */
  static int method(android.content.Context c) {
    int m = Store.p(c).getInt("pmethod", -1);
    if (m >= 0 && m < PrayerCalc.METHOD_NAMES.length) return m;
    return Store.p(c).getBoolean("pcustom", false) ? PrayerCalc.M_EGYPT : CITY_METHOD[cityIndex(c)];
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
}
