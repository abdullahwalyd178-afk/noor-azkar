import com.abdullah.unlockpic.PrayerCalc;
import java.nio.file.*;
import java.util.*;

/** Plain-JDK tests for PrayerCalc (the same class the app ships). Exit code 1 on any failure. */
public class PrayerTest {
  static int pass = 0, fail = 0;
  static void ok(boolean c, String msg) { if (c) pass++; else { fail++; System.out.println("FAIL: " + msg); } }
  static int mins(String hhmm) { return Integer.parseInt(hhmm.substring(0, 2)) * 60 + Integer.parseInt(hhmm.substring(3, 5)); }
  static int fm(double h) { return (int) Math.round(h * 60) % 1440; }
  static int circ(int a, int b) { int d = Math.abs(a - b) % 1440; return Math.min(d, 1440 - d); }

  public static void main(String[] args) throws Exception {
    int tol = 2; // minutes (3 above 50 degrees latitude, where the low-precision sun formula drifts); reference rounds/truncates differently and uses slightly different solar formulas
    int worst = 0;
    for (String line : Files.readAllLines(Paths.get(args[0]))) {
      if (line.startsWith("#") || line.trim().isEmpty()) continue;
      String[] p = line.split(" ");
      double lat = Double.parseDouble(p[1]), lng = Double.parseDouble(p[2]);
      int am = Integer.parseInt(p[4]);
      int method = am == 5 ? PrayerCalc.M_EGYPT : am == 4 ? PrayerCalc.M_UMM_AL_QURA : PrayerCalc.M_MWL;
      String[] d = p[5].split("-");
      PrayerCalc.Result r = PrayerCalc.computeIn(p[3], Integer.parseInt(d[2]), Integer.parseInt(d[1]), Integer.parseInt(d[0]), lat, lng, method, PrayerCalc.HL_ANGLE_BASED);
      for (int i = 0; i < 6; i++) {
        int diff = circ(fm(r.t[i]), mins(p[6 + i]));
        worst = Math.max(worst, diff);
        ok(diff <= (Math.abs(lat) > 50 ? tol + 1 : tol), p[0] + " " + p[5] + " idx" + i + " got " + fm(r.t[i]) / 60 + ":" + fm(r.t[i]) % 60 + " ref " + p[6 + i] + " diff " + diff);
      }
    }
    System.out.println("reference comparison: worst diff " + worst + " min (tolerance " + tol + ", " + (tol + 1) + " above 50N)");

    // DST: Cairo 2026. Egypt DST starts Fri 24 Apr 2026 and ends Thu 29 Oct 2026 (JDK tzdata). Offsets must follow the CITY zone.
    ok(PrayerCalc.offsetHours("Africa/Cairo", 2026, 4, 23) == 2.0, "Cairo before DST UTC+2");
    ok(PrayerCalc.offsetHours("Africa/Cairo", 2026, 4, 25) == 3.0, "Cairo during DST UTC+3");
    ok(PrayerCalc.offsetHours("Africa/Cairo", 2026, 10, 30) == 2.0, "Cairo after DST UTC+2");
    PrayerCalc.Result a = PrayerCalc.computeIn("Africa/Cairo", 2026, 4, 23, 30.0444, 31.2357, 0, 1), b = PrayerCalc.computeIn("Africa/Cairo", 2026, 4, 25, 30.0444, 31.2357, 0, 1);
    int jump = fm(b.t[PrayerCalc.DHUHR]) - fm(a.t[PrayerCalc.DHUHR]);
    ok(jump > 50 && jump < 70, "Dhuhr jumps ~60 min across Cairo DST start, got " + jump);
    // phone zone is irrelevant: same inputs under a different default zone give the same result
    TimeZone old = TimeZone.getDefault(); TimeZone.setDefault(TimeZone.getTimeZone("Pacific/Auckland"));
    PrayerCalc.Result c = PrayerCalc.computeIn("Africa/Cairo", 2026, 11, 30, 30.0444, 31.2357, 0, 1);
    TimeZone.setDefault(old);
    PrayerCalc.Result c2 = PrayerCalc.computeIn("Africa/Cairo", 2026, 11, 30, 30.0444, 31.2357, 0, 1);
    ok(Arrays.equals(c.t, c2.t), "result independent of phone timezone");
    // London DST (Europe/London): UTC+0 -> +1 on 29 Mar 2026
    ok(PrayerCalc.offsetHours("Europe/London", 2026, 3, 28) == 0.0 && PrayerCalc.offsetHours("Europe/London", 2026, 3, 30) == 1.0, "London DST transition");

    // Umm al-Qura: Isha = Maghrib + 90 min
    PrayerCalc.Result m = PrayerCalc.computeIn("Asia/Riyadh", 2026, 11, 30, 21.4225, 39.8262, PrayerCalc.M_UMM_AL_QURA, 1);
    ok(circ(fm(m.t[5]), fm(m.t[4]) + 90) <= 1, "Umm al-Qura Isha = Maghrib + 90");
    // Egyptian method differs from Umm al-Qura in Makkah (not silently identical)
    PrayerCalc.Result me = PrayerCalc.computeIn("Asia/Riyadh", 2026, 11, 30, 21.4225, 39.8262, PrayerCalc.M_EGYPT, 1);
    ok(circ(fm(me.t[0]), fm(m.t[0])) > 3, "methods give different Fajr");

    // Polar / high latitude: no exception, no clamped plausible values
    PrayerCalc.Result t = PrayerCalc.computeIn("Europe/Oslo", 2026, 6, 21, 69.6492, 18.9553, 0, 1);
    ok(t.flag[PrayerCalc.SUNRISE] == PrayerCalc.F_UNDEFINED && Double.isNaN(t.t[PrayerCalc.SUNRISE]), "midnight sun: sunrise undefined");
    ok(t.flag[PrayerCalc.MAGHRIB] == PrayerCalc.F_UNDEFINED, "midnight sun: maghrib undefined");
    ok(!Double.isNaN(t.t[PrayerCalc.DHUHR]), "Dhuhr still defined at the pole circle");
    PrayerCalc.Result l = PrayerCalc.computeIn("Europe/London", 2026, 6, 21, 51.5074, -0.1278, 0, 1);
    ok(l.flag[PrayerCalc.FAJR] == PrayerCalc.F_ADJUSTED || l.flag[PrayerCalc.ISHA] == PrayerCalc.F_ADJUSTED, "London June: angle-based adjustment applied and flagged");
    PrayerCalc.Result ln = PrayerCalc.computeIn("Europe/London", 2026, 6, 21, 51.5074, -0.1278, 0, 0);
    ok(ln.flag[PrayerCalc.FAJR] == PrayerCalc.F_UNDEFINED || ln.flag[PrayerCalc.ISHA] == PrayerCalc.F_UNDEFINED, "London June without adjustment: Fajr/Isha undefined, not clamped");
    PrayerCalc.Result pole = PrayerCalc.computeIn("UTC", 2026, 6, 21, 89.0, 0.0, 0, 1);
    ok(Double.isNaN(pole.t[PrayerCalc.SUNRISE]), "89N in June: sunrise undefined");
    PrayerCalc.Result pole2 = PrayerCalc.computeIn("UTC", 2026, 12, 21, 89.0, 0.0, 0, 1);
    ok(Double.isNaN(pole2.t[PrayerCalc.SUNRISE]) && Double.isNaN(pole2.t[PrayerCalc.MAGHRIB]), "89N in December: polar night, undefined");

    // Validation
    double[][] bad = {{Double.NaN, 31}, {30, Double.NaN}, {Double.POSITIVE_INFINITY, 31}, {30, Double.NEGATIVE_INFINITY}, {91, 0}, {-91, 0}, {0, 181}};
    for (double[] b2 : bad) {
      try { PrayerCalc.computeIn("Africa/Cairo", 2026, 11, 30, b2[0], b2[1], 0, 1); ok(false, "accepted invalid coords " + Arrays.toString(b2)); } catch (IllegalArgumentException e) { ok(true, ""); }
    }
    try { PrayerCalc.compute(2026, 11, 30, 30, 31, 2, 99, 1); ok(false, "accepted bad method"); } catch (IllegalArgumentException e) { ok(true, ""); }
    try { PrayerCalc.compute(2026, 11, 30, 30, 31, Double.NaN, 0, 1); ok(false, "accepted NaN tz"); } catch (IllegalArgumentException e) { ok(true, ""); }
    try { PrayerCalc.compute(2026, 13, 30, 30, 31, 2, 0, 1); ok(false, "accepted month 13"); } catch (IllegalArgumentException e) { ok(true, ""); }
    try { PrayerCalc.compute(2026, 2, 30, 30, 31, 2, 0, 1); ok(false, "accepted impossible date Feb 30"); } catch (IllegalArgumentException e) { ok(true, ""); }
    try { PrayerCalc.compute(2026, 4, 31, 30, 31, 2, 0, 1); ok(false, "accepted impossible date Apr 31"); } catch (IllegalArgumentException e) { ok(true, ""); }
    try { PrayerCalc.computeIn("Not/A_Real_Zone", 2026, 11, 30, 30, 31, 0, 1); ok(false, "accepted unknown timezone"); } catch (IllegalArgumentException e) { ok(true, ""); }
    try { PrayerCalc.computeIn("", 2026, 11, 30, 30, 31, 0, 1); ok(false, "accepted empty timezone"); } catch (IllegalArgumentException e) { ok(true, ""); }

    // Next prayer logic (Cairo, 30 Nov 2026 local)
    TimeZone cz = TimeZone.getTimeZone("Africa/Cairo");
    PrayerCalc.Result day = PrayerCalc.computeIn("Africa/Cairo", 2026, 11, 30, 30.0444, 31.2357, 0, 1);
    long base = at(cz, 2026, 11, 30, 0, 0);
    // between Fajr and sunrise (05:30): next must be Dhuhr, never sunrise
    PrayerCalc.Next n1 = PrayerCalc.next("Africa/Cairo", at(cz, 2026, 11, 30, 5, 30), 30.0444, 31.2357, 0, 1);
    ok(n1.index == PrayerCalc.DHUHR && !n1.tomorrow, "after Fajr/before sunrise next is Dhuhr, got " + n1.index);
    PrayerCalc.Next n2 = PrayerCalc.next("Africa/Cairo", at(cz, 2026, 11, 30, 4, 0), 30.0444, 31.2357, 0, 1);
    ok(n2.index == PrayerCalc.FAJR, "before Fajr next is Fajr");
    PrayerCalc.Next n3 = PrayerCalc.next("Africa/Cairo", at(cz, 2026, 11, 30, 23, 30), 30.0444, 31.2357, 0, 1);
    ok(n3.index == PrayerCalc.FAJR && n3.tomorrow, "after Isha next is tomorrow's Fajr");
    PrayerCalc.Result nd = PrayerCalc.computeIn("Africa/Cairo", 2026, 12, 1, 30.0444, 31.2357, 0, 1);
    long expect = at(cz, 2026, 12, 1, 0, 0) + Math.round(nd.t[0] * 3600000.0);
    ok(Math.abs(n3.millis - expect) <= 60000, "tomorrow's Fajr time matches Dec 1 computation");
    PrayerCalc.Next n4 = PrayerCalc.next("Africa/Cairo", at(cz, 2026, 12, 1, 0, 5), 30.0444, 31.2357, 0, 1);
    ok(n4.index == PrayerCalc.FAJR && !n4.tomorrow, "just after midnight next is today's Fajr");
    // next prayer never reports sunrise for any minute of a day (sampled every 7 minutes)
    boolean sunriseSeen = false;
    for (int mm = 0; mm < 1440; mm += 7) { PrayerCalc.Next nn = PrayerCalc.next("Africa/Cairo", base + mm * 60000L, 30.0444, 31.2357, 0, 1); if (nn == null || nn.index == PrayerCalc.SUNRISE) sunriseSeen = true; }
    ok(!sunriseSeen, "next() never returns sunrise or null on a normal day");
    // next across the DST start in Cairo (Fri 24 Apr 2026 00:00 jumps to 01:00)
    PrayerCalc.Next n5 = PrayerCalc.next("Africa/Cairo", at(cz, 2026, 4, 23, 23, 30), 30.0444, 31.2357, 0, 1);
    ok(n5.index == PrayerCalc.FAJR && n5.tomorrow && n5.millis > at(cz, 2026, 4, 23, 23, 30), "next Fajr across Cairo DST start");
    // polar: next() must not crash
    PrayerCalc.Next n6 = PrayerCalc.next("Europe/Oslo", at(TimeZone.getTimeZone("Europe/Oslo"), 2026, 6, 21, 12, 0), 69.6492, 18.9553, 0, 1);
    ok(n6 == null || n6.index != PrayerCalc.SUNRISE, "polar next() is safe");

    System.out.println("prayer tests: passed " + pass + ", failed " + fail + ", skipped 0");
    System.exit(fail == 0 ? 0 : 1);
  }

  static long at(TimeZone z, int y, int m, int d, int h, int mi) {
    GregorianCalendar c = new GregorianCalendar(z); c.clear(); c.set(y, m - 1, d, h, mi, 0); return c.getTimeInMillis();
  }
}
