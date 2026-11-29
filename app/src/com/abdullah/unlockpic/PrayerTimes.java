package com.abdullah.unlockpic;
import java.util.*;
/** Offline prayer times (praytimes.org style astronomical formulas). Egyptian General Authority of Survey: Fajr 19.5, Isha 17.5, Asr shadow 1. */
public class PrayerTimes {
  static final String[] NAMES = {"الفجر", "الشروق", "الظهر", "العصر", "المغرب", "العشاء"};
  static double dr(double d) { return d * Math.PI / 180; }
  static double rd(double r) { return r * 180 / Math.PI; }
  static double fixA(double a) { a = a - 360 * Math.floor(a / 360); return a; }
  static double fixH(double h) { return h - 24 * Math.floor(h / 24); }
  static double jd(int y, int m, int d) {
    if (m <= 2) { y -= 1; m += 12; }
    double A = Math.floor(y / 100.0), B = 2 - A + Math.floor(A / 4);
    return Math.floor(365.25 * (y + 4716)) + Math.floor(30.6001 * (m + 1)) + d + B - 1524.5;
  }
  static double[] sun(double j) {
    double D = j - 2451545.0, g = fixA(357.529 + 0.98560028 * D), q = fixA(280.459 + 0.98564736 * D);
    double L = fixA(q + 1.915 * Math.sin(dr(g)) + 0.020 * Math.sin(dr(2 * g)));
    double e = 23.439 - 0.00000036 * D;
    double RA = rd(Math.atan2(Math.cos(dr(e)) * Math.sin(dr(L)), Math.cos(dr(L)))) / 15;
    double eqt = q / 15 - fixH(RA);
    double decl = rd(Math.asin(Math.sin(dr(e)) * Math.sin(dr(L))));
    return new double[]{decl, eqt};
  }
  static double angleTime(double angle, double t, boolean ccw, double jdate, double lat, double lng) {
    double decl = sun(jdate + t)[0];
    double noon = fixH(12 - sun(jdate + t)[1]);
    double x = (-Math.sin(dr(angle)) - Math.sin(dr(decl)) * Math.sin(dr(lat))) / (Math.cos(dr(decl)) * Math.cos(dr(lat)));
    double v = rd(Math.acos(Math.max(-1, Math.min(1, x)))) / 15;
    return noon + (ccw ? -v : v);
  }
  static double asrTime(double factor, double t, double jdate, double lat) {
    double decl = sun(jdate + t)[0];
    double angle = -rd(Math.atan(1.0 / (factor + Math.tan(dr(Math.abs(lat - decl))))));
    return angleTime(angle, t, false, jdate, lat, 0);
  }
  /** returns hours (local time) for Fajr, Sunrise, Dhuhr, Asr, Maghrib, Isha; tz in hours */
  static double[] compute(int y, int m, int d, double lat, double lng, double tz) {
    double j = jd(y, m, d) - lng / (15 * 24);
    double[] t = {5, 6, 12, 13, 18, 18};
    for (int it = 0; it < 3; it++) {
      double[] n = new double[6];
      n[0] = angleTime(19.5, t[0] / 24, true, j, lat, lng);
      n[1] = angleTime(0.833, t[1] / 24, true, j, lat, lng);
      n[2] = fixH(12 - sun(j + t[2] / 24)[1]);
      n[3] = asrTime(1, t[3] / 24, j, lat);
      n[4] = angleTime(0.833, t[4] / 24, false, j, lat, lng);
      n[5] = angleTime(17.5, t[5] / 24, false, j, lat, lng);
      t = n;
    }
    double adj = tz - lng / 15;
    double[] r = new double[6];
    for (int i = 0; i < 6; i++) r[i] = fixH(t[i] + adj);
    return r;
  }
  static String fmt(double h) { int m = (int) Math.round(h * 60); int hh = (m / 60) % 24, mm = m % 60; int h12 = hh % 12 == 0 ? 12 : hh % 12; return String.format(Locale.US, "%d:%02d %s", h12, mm, hh < 12 ? "ص" : "م"); }
  static final String[] CITY = {"الجيزة", "القاهرة", "الإسكندرية", "أسوان", "الأقصر", "المنصورة", "طنطا", "أسيوط", "بورسعيد", "مكة المكرمة", "المدينة المنورة", "الرياض"};
  static final double[][] LL = {{30.0131, 31.2089}, {30.0444, 31.2357}, {31.2001, 29.9187}, {24.0889, 32.8998}, {25.6872, 32.6396}, {31.0409, 31.3785}, {30.7865, 31.0004}, {27.1783, 31.1859}, {31.2653, 32.3019}, {21.4225, 39.8262}, {24.4672, 39.6111}, {24.7136, 46.6753}};
  static double[] latlng(android.content.Context c) {
    android.content.SharedPreferences p = Store.p(c);
    if (p.getBoolean("pcustom", false)) return new double[]{Double.longBitsToDouble(p.getLong("plat", 0)), Double.longBitsToDouble(p.getLong("plng", 0))};
    return LL[Math.max(0, Math.min(CITY.length - 1, p.getInt("city", 0)))];
  }
  static double[] today(android.content.Context c) {
    double[] ll = latlng(c); Calendar k = Calendar.getInstance();
    double tz = (k.get(Calendar.ZONE_OFFSET) + k.get(Calendar.DST_OFFSET)) / 3600000.0;
    return compute(k.get(Calendar.YEAR), k.get(Calendar.MONTH) + 1, k.get(Calendar.DAY_OF_MONTH), ll[0], ll[1], tz);
  }
  public static void main(String[] a) {
    double[] r = compute(Integer.parseInt(a[0]), Integer.parseInt(a[1]), Integer.parseInt(a[2]), Double.parseDouble(a[3]), Double.parseDouble(a[4]), Double.parseDouble(a[5]));
    for (int i = 0; i < 6; i++) System.out.println(NAMES[i] + " " + String.format(Locale.US, "%02d:%02d", (int) Math.floor(r[i]), (int) Math.round((r[i] - Math.floor(r[i])) * 60) % 60));
  }
}
