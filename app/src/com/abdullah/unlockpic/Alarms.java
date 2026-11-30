package com.abdullah.unlockpic;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;

/**
 * Every reminder this app schedules: the daily wird times, the prayer notifications with the after-prayer azkar,
 * and the fasting reminder. Alarms use setAndAllowWhileIdle (no exact-alarm permission is requested), so a reminder
 * can arrive a few minutes late. Nothing here needs a network.
 */
public final class Alarms {
  public static final String A_WIRD = "wird", A_PRAYER = "prayer", A_AFTER = "after", A_FAST = "fast", A_BUSY = "busy";
  static final int RC_WIRD = 1000, RC_PRAYER = 1100, RC_AFTER = 1200, RC_FAST = 1300, RC_BUSY = 1400;
  static final String[] PRAYER_KEYS = {"fajr", "sunrise", "dhuhr", "asr", "maghrib", "isha"};
  static final String DEFAULT_TIMES = "06:30,15:00,21:30";

  private Alarms() {}

  /** True when the user's quiet window is active now: no popups and no notifications are shown. */
  public static boolean quiet(Context c) {
    SharedPreferences p = Store.p(c);
    Calendar k = Calendar.getInstance();
    int now = k.get(Calendar.HOUR_OF_DAY) * 60 + k.get(Calendar.MINUTE);
    return QuietHours.isQuiet(p.getBoolean("q_on", false),
        p.getInt("q1s", 22 * 60), p.getInt("q1e", 6 * 60),
        p.getInt("q2s", 13 * 60), p.getInt("q2e", 15 * 60), now);
  }

  public static void scheduleAll(Context c) {
    try { scheduleWird(c); } catch (Throwable e) { /* a restricted alarm must not crash the receiver */ }
    try { schedulePrayers(c); } catch (Throwable e) { }
    try { scheduleFasting(c); } catch (Throwable e) { }
  }

  // ---- daily wird ----
  public static List<String> wirdTimes(Context c) {
    String s = Store.p(c).getString("wtimes", DEFAULT_TIMES);
    List<String> out = new ArrayList<String>();
    for (String t : s.split(",")) {
      String v = t.trim();
      if (QuietHours.parse(v) >= 0 && !out.contains(v)) out.add(v);
    }
    return out;
  }

  public static void setWirdTimes(Context c, List<String> times) {
    StringBuilder b = new StringBuilder();
    for (String t : times) {
      int m = QuietHours.parse(t);
      if (m < 0) continue;
      if (b.length() > 0) b.append(',');
      b.append(QuietHours.fmt(m));
    }
    Store.p(c).edit().putString("wtimes", b.toString()).apply();
    scheduleWird(c);
  }

  static void scheduleWird(Context c) {
    List<String> ts = wirdTimes(c);
    for (int i = 0; i < ts.size() && i < 12; i++) {
      int min = QuietHours.parse(ts.get(i));
      setAlarm(c, RC_WIRD + i, nextTimeOfDay(min), intent(c, A_WIRD, i));
    }
    for (int i = ts.size(); i < 12; i++) cancel(c, RC_WIRD + i, intent(c, A_WIRD, i));
  }

  /** Defers the wird reminder by `minutes` (the "مشغول" button); the part itself is not lost. */
  public static void deferWird(Context c, int minutes) {
    setAlarm(c, RC_BUSY, System.currentTimeMillis() + Math.max(5, minutes) * 60000L, intent(c, A_BUSY, 0));
  }

  public static void cancelDefer(Context c) { cancel(c, RC_BUSY, intent(c, A_BUSY, 0)); }

  // ---- prayers and the azkar after them ----
  static void schedulePrayers(Context c) {
    SharedPreferences p = Store.p(c);
    int delay = Math.max(0, Math.min(60, p.getInt("pa_delay", 10)));
    for (int i = 0; i < 6; i++) {
      if (i == PrayerCalc.SUNRISE) continue;
      long ms = nextPrayerMillis(c, i);
      if (p.getBoolean("pn_" + PRAYER_KEYS[i], true) && ms > 0) setAlarm(c, RC_PRAYER + i, ms, intent(c, A_PRAYER, i));
      else cancel(c, RC_PRAYER + i, intent(c, A_PRAYER, i));
      if (p.getBoolean("pa_" + PRAYER_KEYS[i], false) && ms > 0) setAlarm(c, RC_AFTER + i, ms + delay * 60000L, intent(c, A_AFTER, i));
      else cancel(c, RC_AFTER + i, intent(c, A_AFTER, i));
    }
  }

  static long nextPrayerMillis(Context c, int index) {
    long now = System.currentTimeMillis();
    for (int d = 0; d <= 1; d++) {
      long ms = PrayerTimes.millisFor(c, d, index);
      if (ms > now + 3000) return ms;
    }
    return -1;
  }

  // ---- fasting reminder (the evening before) ----
  static void scheduleFasting(Context c) {
    SharedPreferences p = Store.p(c);
    Intent i = intent(c, A_FAST, 0);
    if (!p.getBoolean("f_on", false)) { cancel(c, RC_FAST, i); return; }
    int h = Math.max(0, Math.min(23, p.getInt("f_h", 20))), m = Math.max(0, Math.min(59, p.getInt("f_m", 0)));
    Calendar t = Calendar.getInstance();
    t.set(Calendar.HOUR_OF_DAY, h); t.set(Calendar.MINUTE, m); t.set(Calendar.SECOND, 0); t.set(Calendar.MILLISECOND, 0);
    if (t.getTimeInMillis() <= System.currentTimeMillis() + 5000) t.add(Calendar.DAY_OF_YEAR, 1);
    setAlarm(c, RC_FAST, t.getTimeInMillis(), i);
  }

  // ---- helpers ----
  static long nextTimeOfDay(int minuteOfDay) {
    Calendar t = Calendar.getInstance();
    t.set(Calendar.HOUR_OF_DAY, minuteOfDay / 60);
    t.set(Calendar.MINUTE, minuteOfDay % 60);
    t.set(Calendar.SECOND, 0); t.set(Calendar.MILLISECOND, 0);
    if (t.getTimeInMillis() <= System.currentTimeMillis() + 5000) t.add(Calendar.DAY_OF_YEAR, 1);
    return t.getTimeInMillis();
  }

  static Intent intent(Context c, String action, int i) {
    Intent in = new Intent(c, WirdReceiver.class);
    in.setAction(action);
    in.putExtra("i", i);
    return in;
  }

  static void setAlarm(Context c, int rc, long at, Intent in) {
    AlarmManager am = c.getSystemService(AlarmManager.class);
    if (am == null) return;
    PendingIntent pi = PendingIntent.getBroadcast(c, rc, in, PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
    am.cancel(pi);
    try { am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi); } catch (RuntimeException e) { /* alarm limit */ }
  }

  static void cancel(Context c, int rc, Intent in) {
    AlarmManager am = c.getSystemService(AlarmManager.class);
    if (am == null) return;
    am.cancel(PendingIntent.getBroadcast(c, rc, in, PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT));
  }
}
