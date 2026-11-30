package com.abdullah.unlockpic;

import java.util.GregorianCalendar;
import java.util.TimeZone;

/**
 * Pure-Java prayer-time core (no Android classes, so it is unit-testable on a plain JDK).
 * Astronomical formulas follow the praytimes.org description (low-precision solar position).
 * See docs/PRAYER_CALCULATION_METHODS.md.
 *
 * Output index order: 0 Fajr, 1 Sunrise, 2 Dhuhr, 3 Asr, 4 Maghrib, 5 Isha (hours, local time of the given zone offset).
 * A value is NaN when it does not exist astronomically and no documented adjustment could define it. It is never clamped.
 */
public final class PrayerCalc {
  private PrayerCalc() {}

  public static final int FAJR = 0, SUNRISE = 1, DHUHR = 2, ASR = 3, MAGHRIB = 4, ISHA = 5;

  /** Calculation methods. Isha is either an angle or a fixed number of minutes after Maghrib. */
  public static final int M_EGYPT = 0, M_UMM_AL_QURA = 1, M_MWL = 2;
  public static final String[] METHOD_NAMES = {"الهيئة المصرية العامة للمساحة", "أم القرى (مكة)", "رابطة العالم الإسلامي"};
  static final double[] FAJR_ANGLE = {19.5, 18.5, 18.0};
  static final double[] ISHA_ANGLE = {17.5, 0, 17.0};
  static final double[] ISHA_MINUTES = {0, 90, 0};

  /** High-latitude handling. */
  public static final int HL_NONE = 0, HL_ANGLE_BASED = 1;

  /** Result flags per time. */
  public static final int F_OK = 0, F_ADJUSTED = 1, F_UNDEFINED = 2;

  public static final class Result {
    public final double[] t = new double[6];
    public final int[] flag = new int[6];
  }

  static double dr(double d) { return d * Math.PI / 180; }
  static double rd(double r) { return r * 180 / Math.PI; }
  static double fixA(double a) { return a - 360 * Math.floor(a / 360); }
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

  /** Time (hours, before zone adjustment) when the sun is at -angle below the horizon; NaN if it never gets there. */
  static double angleTime(double angle, double t, boolean ccw, double jdate, double lat) {
    double[] s = sun(jdate + t);
    double noon = fixH(12 - s[1]);
    double x = (-Math.sin(dr(angle)) - Math.sin(dr(s[0])) * Math.sin(dr(lat))) / (Math.cos(dr(s[0])) * Math.cos(dr(lat)));
    if (Double.isNaN(x) || x < -1 || x > 1) return Double.NaN; // impossible geometry: report it, do not clamp
    double v = rd(Math.acos(x)) / 15;
    return noon + (ccw ? -v : v);
  }

  static double asrTime(double factor, double t, double jdate, double lat) {
    double decl = sun(jdate + t)[0];
    double angle = -rd(Math.atan(1.0 / (factor + Math.tan(dr(Math.abs(lat - decl))))));
    return angleTime(angle, t, false, jdate, lat);
  }

  public static void validate(double lat, double lng, double tz, int method, int highLat) {
    if (Double.isNaN(lat) || Double.isInfinite(lat) || lat < -90 || lat > 90) throw new IllegalArgumentException("invalid latitude: " + lat);
    if (Double.isNaN(lng) || Double.isInfinite(lng) || lng < -180 || lng > 180) throw new IllegalArgumentException("invalid longitude: " + lng);
    if (Double.isNaN(tz) || Double.isInfinite(tz) || tz < -14 || tz > 14) throw new IllegalArgumentException("invalid timezone offset: " + tz);
    if (method < 0 || method >= FAJR_ANGLE.length) throw new IllegalArgumentException("invalid method: " + method);
    if (highLat != HL_NONE && highLat != HL_ANGLE_BASED) throw new IllegalArgumentException("invalid high-latitude method: " + highLat);
  }

  /** Compute with an explicit UTC offset in hours (already including DST for that date). */
  public static Result compute(int y, int m, int d, double lat, double lng, double tz, int method, int highLat) {
    validate(lat, lng, tz, method, highLat);
    validateDate(y, m, d);
    double j = jd(y, m, d) - lng / (15 * 24);
    double[] t = {5, 6, 12, 13, 18, 18};
    double fa = FAJR_ANGLE[method], ia = ISHA_ANGLE[method], im = ISHA_MINUTES[method];
    for (int it = 0; it < 4; it++) {
      double[] n = new double[6];
      n[0] = angleTime(fa, nz(t[0]) / 24, true, j, lat);
      n[1] = angleTime(0.833, nz(t[1]) / 24, true, j, lat);
      n[2] = fixH(12 - sun(j + t[2] / 24)[1]);
      n[3] = asrTime(1, nz(t[3]) / 24, j, lat);
      n[4] = angleTime(0.833, nz(t[4]) / 24, false, j, lat);
      n[5] = im > 0 ? Double.NaN : angleTime(ia, nz(t[5]) / 24, false, j, lat);
      if (im > 0 && !Double.isNaN(n[4])) n[5] = n[4] + im / 60.0;
      t = n;
    }
    Result r = new Result();
    double adj = tz - lng / 15;
    for (int i = 0; i < 6; i++) r.t[i] = Double.isNaN(t[i]) ? Double.NaN : t[i] + adj; // keep continuous (not wrapped) for night maths
    if (highLat == HL_ANGLE_BASED && !Double.isNaN(r.t[SUNRISE]) && !Double.isNaN(r.t[MAGHRIB])) {
      double night = fixH(r.t[SUNRISE] - r.t[MAGHRIB]);
      if (night == 0) night = 24;
      double fp = fa / 60.0 * night;
      double fajrLimit = r.t[SUNRISE] - fp;
      if (Double.isNaN(r.t[FAJR]) || fixH(r.t[SUNRISE] - r.t[FAJR]) > fp) { r.t[FAJR] = fajrLimit; r.flag[FAJR] = F_ADJUSTED; }
      if (im == 0) {
        double ip = ia / 60.0 * night;
        if (Double.isNaN(r.t[ISHA]) || fixH(r.t[ISHA] - r.t[MAGHRIB]) > ip) { r.t[ISHA] = r.t[MAGHRIB] + ip; r.flag[ISHA] = F_ADJUSTED; }
      }
    }
    for (int i = 0; i < 6; i++) {
      if (Double.isNaN(r.t[i])) r.flag[i] = F_UNDEFINED; else r.t[i] = fixH(r.t[i]);
    }
    return r;
  }

  private static double nz(double v) { return Double.isNaN(v) ? 12 : v; }

  private static TimeZone checkedZone(String zoneId) {
    if (zoneId == null || zoneId.trim().isEmpty()) throw new IllegalArgumentException("timezone ID is required");
    for (String id : TimeZone.getAvailableIDs()) {
      if (id.equals(zoneId)) return TimeZone.getTimeZone(id);
    }
    throw new IllegalArgumentException("unknown timezone ID: " + zoneId);
  }

  private static void validateDate(int y, int m, int d) {
    if (y < 1900 || y > 2200) throw new IllegalArgumentException("invalid year: " + y);
    GregorianCalendar date = new GregorianCalendar(TimeZone.getTimeZone("UTC"));
    date.setLenient(false);
    date.clear();
    date.set(y, m - 1, d, 12, 0, 0);
    try {
      date.getTimeInMillis();
    } catch (IllegalArgumentException ex) {
      throw new IllegalArgumentException("invalid date: " + y + "-" + m + "-" + d, ex);
    }
  }

  /** UTC offset (hours) of the zone at local noon of the given date; DST aware. */
  public static double offsetHours(String zoneId, int y, int m, int d) {
    TimeZone z = checkedZone(zoneId);
    validateDate(y, m, d);
    GregorianCalendar c = new GregorianCalendar(z);
    c.clear(); c.set(y, m - 1, d, 12, 0, 0);
    return z.getOffset(c.getTimeInMillis()) / 3600000.0;
  }

  /** Compute for the city's own zone and local date. */
  public static Result computeIn(String zoneId, int y, int m, int d, double lat, double lng, int method, int highLat) {
    checkedZone(zoneId);
    return compute(y, m, d, lat, lng, offsetHours(zoneId, y, m, d), method, highLat);
  }

  /** The next obligatory prayer after nowMillis. Sunrise is never returned. */
  public static final class Next {
    public int index;       // 0 Fajr, 2 Dhuhr, 3 Asr, 4 Maghrib, 5 Isha
    public long millis;     // absolute time
    public boolean tomorrow;
  }

  public static Next next(String zoneId, long nowMillis, double lat, double lng, int method, int highLat) {
    TimeZone z = TimeZone.getTimeZone(zoneId);
    GregorianCalendar now = new GregorianCalendar(z);
    now.setTimeInMillis(nowMillis);
    for (int add = 0; add <= 2; add++) {
      GregorianCalendar day = (GregorianCalendar) now.clone();
      day.add(java.util.Calendar.DAY_OF_MONTH, add);
      int y = day.get(java.util.Calendar.YEAR), m = day.get(java.util.Calendar.MONTH) + 1, d = day.get(java.util.Calendar.DAY_OF_MONTH);
      Result r = computeIn(zoneId, y, m, d, lat, lng, method, highLat);
      double off = offsetHours(zoneId, y, m, d);
      GregorianCalendar utc = new GregorianCalendar(TimeZone.getTimeZone("UTC"));
      utc.clear(); utc.set(y, m - 1, d, 0, 0, 0);
      long base = utc.getTimeInMillis(); // local date at 00:00 read as UTC; instant = base + (localHours - offset)
      for (int i : new int[]{FAJR, DHUHR, ASR, MAGHRIB, ISHA}) {
        if (Double.isNaN(r.t[i])) continue;
        long ms = base + Math.round((r.t[i] - off) * 3600000.0);
        if (ms > nowMillis) { Next n = new Next(); n.index = i; n.millis = ms; n.tomorrow = add > 0; return n; }
      }
    }
    return null;
  }
}

