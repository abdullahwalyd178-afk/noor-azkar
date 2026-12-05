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
 * and the fasting reminder. Plain reminders use setAndAllowWhileIdle (no exact-alarm permission is requested), so a reminder
 * can arrive a few minutes late. Prayer alarms are real alarms (setAlarmClock: exact, shows the alarm icon) so the
 * adhan sounds at the prayer time even in Doze; the after-prayer azkar stays on the inexact path.
 * Nothing here needs a network.
 */
public final class Alarms {

  public static final String A_WIRD = "wird", A_PRAYER = "prayer", A_AFTER = "after", A_FAST = "fast", A_BUSY = "busy",
      A_RING = "ring", A_KAHF = "kahf", A_MORNING = "morning", A_EVENING = "evening";

  static final int RC_WIRD = 1000, RC_PRAYER = 1100, RC_AFTER = 1200, RC_FAST = 1300, RC_BUSY = 1400, RC_RING = 1500, RC_KAHF = 1600, RC_MORNING = 1700,
      RC_EVENING = 1800, RC_ADHAN = 1900;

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
    try { scheduleKahf(c); } catch (Throwable e) { }
    // The persistent countdown notification belongs to a foreground service: keep it running
    // (it restarts itself on boot via BootReceiver -> scheduleAll).
    try { PrayerCountdownService.ensureRunning(c); } catch (Throwable e) { }
  }

  // ---- real alarms (setAlarmClock: exact, shows the alarm icon, rings on the alarm stream) ----

  public static void setExactAlarm(Context c, int rc, long at, Intent in) {
    AlarmManager am = c.getSystemService(AlarmManager.class);
    if (am == null) return;
    PendingIntent pi = PendingIntent.getBroadcast(c, rc, in, PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
    am.cancel(pi);
    Intent open = new Intent(c, AlarmActivity.class);
    open.putExtra("what", in.getStringExtra("what"));
    open.putExtra("detail", in.getStringExtra("detail"));
    // Carry the adhan marker through, so opening the screen from the alarm icon behaves like the adhan screen
    // (no beep restart, snooze replays the adhan instead of the beep).
    open.putExtra("adhan", in.getBooleanExtra("adhan", false));
    open.putExtra("i", in.getIntExtra("i", 0));
    open.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
    PendingIntent show = PendingIntent.getActivity(c, rc, open, PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
    try {
      if (android.os.Build.VERSION.SDK_INT >= 31 && !am.canScheduleExactAlarms()) {
        am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi); // exact alarms withheld: inexact is better than nothing
        return;
      }
      am.setAlarmClock(new AlarmManager.AlarmClockInfo(at, show), pi);
    } catch (Throwable e) {
      try { am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi); } catch (Throwable ignored) { }
    }
  }

  /** Snooze the currently ringing alarm; it rings again after `minutes`. */
  public static void snooze(Context c, int minutes, String what, String detail) {
    Intent in = new Intent(c, WirdReceiver.class).setAction(A_RING);
    in.putExtra("what", what == null ? "تنبيه" : what);
    in.putExtra("detail", detail == null ? "" : detail);
    setExactAlarm(c, RC_RING, System.currentTimeMillis() + Math.max(1, minutes) * 60000L, in);
  }

  /**
   * Snooze the adhan: it plays again after `minutes` (the beep snooze in snooze() is separate).
   * This re-fires the A_PRAYER alarm for that prayer under its own request code, so the regular
   * prayer alarm (RC_PRAYER + index, already rescheduled for the next day by the receiver) is
   * left alone; the receiver's adhan branch plays the adhan again when it fires.
   */
  public static void snoozeAdhan(Context c, int minutes, int prayerIndex) {
    int idx = Math.max(0, Math.min(PrayerTimes.NAMES.length - 1, prayerIndex));
    if (idx == PrayerCalc.SUNRISE) idx = PrayerCalc.FAJR;
    Intent in = intent(c, A_PRAYER, idx);
    in.putExtra("adhan", true);
    in.putExtra("what", "حان وقت " + PrayerTimes.NAMES[idx]);
    in.putExtra("detail", "الأذان يُسمَع الآن — اضغط لإيقافه");
    setExactAlarm(c, RC_ADHAN + idx, System.currentTimeMillis() + Math.max(1, minutes) * 60000L, in);
  }

  // ---- Friday Surat al-Kahf ----

  static final int KAHF_CHUNKS = 11, KAHF_CHUNK_AYAT = 10;

  static boolean kahfDone(Context c) { return Store.p(c).getBoolean("kahf_done|" + Store.today(), false); }

  public static void markKahfDone(Context c) {
    Store.p(c).edit().putBoolean("kahf_done|" + Store.today(), true).putInt("kahf_i", 0).apply();
    scheduleKahf(c);
  }

  /** Rings through Friday while the surah is not finished, then sets the next Friday. */
  static void scheduleKahf(Context c) {
    SharedPreferences p = Store.p(c);
    if (!p.getBoolean("kahf_on", true)) { cancel(c, RC_KAHF, kahfIntent(c)); return; }
    long now = System.currentTimeMillis();
    Calendar t = Calendar.getInstance();
    int h = Math.max(0, Math.min(23, p.getInt("kahf_h", 9))), m = Math.max(0, Math.min(59, p.getInt("kahf_m", 0)));
    boolean friday = t.get(Calendar.DAY_OF_WEEK) == Calendar.FRIDAY;
    if (friday && !kahfDone(c)) {
      Calendar at = (Calendar) t.clone();
      at.set(Calendar.HOUR_OF_DAY, h); at.set(Calendar.MINUTE, m); at.set(Calendar.SECOND, 0); at.set(Calendar.MILLISECOND, 0);
      long atMs = at.getTimeInMillis();
      if (atMs > now + 60000L) { setExactAlarm(c, RC_KAHF, atMs, kahfIntent(c)); return; }
      // already past the set time: keep ringing every 3 hours until 21:00
      Calendar last = (Calendar) t.clone();
      last.set(Calendar.HOUR_OF_DAY, 21); last.set(Calendar.MINUTE, 0); last.set(Calendar.SECOND, 0); last.set(Calendar.MILLISECOND, 0);
      if (now + 3 * 3600000L < last.getTimeInMillis()) { setExactAlarm(c, RC_KAHF, now + 3 * 3600000L, kahfIntent(c)); return; }
    }
    // next Friday at the set time
    Calendar at = (Calendar) t.clone();
    at.set(Calendar.HOUR_OF_DAY, h); at.set(Calendar.MINUTE, m); at.set(Calendar.SECOND, 0); at.set(Calendar.MILLISECOND, 0);
    do { at.add(Calendar.DAY_OF_YEAR, 1); } while (at.get(Calendar.DAY_OF_WEEK) != Calendar.FRIDAY);
    setExactAlarm(c, RC_KAHF, at.getTimeInMillis(), kahfIntent(c));
  }

  static Intent kahfIntent(Context c) {
    Intent in = new Intent(c, WirdReceiver.class).setAction(A_KAHF);
    in.putExtra("what", "سورة الكهف");
    in.putExtra("detail", "النهاردة جمعة. كمّل سورة الكهف من المكان اللي وقفت عنده.");
    return in;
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
    boolean adhanOn = p.getBoolean("adhan_on", true);
    for (int i = 0; i < 6; i++) {
      if (i == PrayerCalc.SUNRISE) continue;
      long ms = nextPrayerMillis(c, i);
      // The prayer alarm itself is exact (setAlarmClock): the adhan must sound at the prayer time,
      // even in Doze, and the receiver starts the adhan before the quiet-hours check, so Fajr —
      // inside the default 22:00-06:00 quiet window — is not swallowed. The same per-prayer toggle
      // (pn_<prayer>) gates both the notification and the adhan.
      if (p.getBoolean("pn_" + PRAYER_KEYS[i], true) && ms > 0) {
        Intent pi = intent(c, A_PRAYER, i);
        if (adhanOn) {
          pi.putExtra("adhan", true);
          pi.putExtra("what", "حان وقت " + PrayerTimes.NAMES[i]);
          pi.putExtra("detail", "الأذان يُسمَع الآن — اضغط لإيقافه");
        }
        setExactAlarm(c, RC_PRAYER + i, ms, pi);
      } else cancel(c, RC_PRAYER + i, intent(c, A_PRAYER, i));
      // After-prayer azkar stays on the inexact path: a notification a few minutes late is fine.
      if (p.getBoolean("pa_" + PRAYER_KEYS[i], true) && ms > 0) setAlarm(c, RC_AFTER + i, ms + delay * 60000L, intent(c, A_AFTER, i));
      else cancel(c, RC_AFTER + i, intent(c, A_AFTER, i));
    }

    // morning azkar after Fajr, evening azkar after Asr
    int ad = Math.max(0, Math.min(120, p.getInt("az_delay", 20)));
    long fajr = nextPrayerMillis(c, PrayerCalc.FAJR);
    if (p.getBoolean("az_morning", true) && fajr > 0) setAlarm(c, RC_MORNING, fajr + ad * 60000L, intent(c, A_MORNING, 0));
    else cancel(c, RC_MORNING, intent(c, A_MORNING, 0));
    long asr = nextPrayerMillis(c, PrayerCalc.ASR);
    if (p.getBoolean("az_evening", true) && asr > 0) setAlarm(c, RC_EVENING, asr + ad * 60000L, intent(c, A_EVENING, 0));
    else cancel(c, RC_EVENING, intent(c, A_EVENING, 0));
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
    if (!p.getBoolean("f_on", true)) { cancel(c, RC_FAST, i); return; }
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
