package com.abdullah.unlockpic;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import java.util.Calendar;
import java.util.List;

/** Delivers the wird, prayer, after-prayer and fasting notifications, then reschedules the next occurrence. */
public class WirdReceiver extends BroadcastReceiver {

  public void onReceive(Context c, Intent in) {
    String action = in == null ? "" : String.valueOf(in.getAction());
    int i = in == null ? 0 : in.getIntExtra("i", 0);
    try { Alarms.scheduleAll(c); } catch (Throwable e) { }
    if (Alarms.A_RING.equals(action)) { RingService.start(c); return; } // a real alarm: not silenced by quiet mode
    if (Alarms.A_KAHF.equals(action)) {
      if (!Alarms.kahfDone(c)) RingService.start(c);
      return;
    }
    // The adhan is a real alarm too: it sounds even in quiet hours (Fajr falls inside the
    // default 22:00-06:00 quiet window), so it is handled before the quiet check, like A_RING.
    // When the adhan switch is off, or the service failed to start, fall through to the old
    // behaviour below (alarm_all -> beep, otherwise a silent notification).
    if (Alarms.A_PRAYER.equals(action) && adhanOn(c) && AdhanService.start(c, i)) return;
    if (Alarms.quiet(c)) return; // quiet mode: no notification, the schedule is already refreshed
    if (Alarms.A_MORNING.equals(action)) { azkar(c, false); return; }
    if (Alarms.A_EVENING.equals(action)) { azkar(c, true); return; }
    if (Alarms.A_PRAYER.equals(action)) prayer(c, i);
    else if (Alarms.A_AFTER.equals(action)) afterPrayer(c, i);
    else if (Alarms.A_FAST.equals(action)) fasting(c);
    else wird(c, Alarms.A_BUSY.equals(action));
  }

  private boolean alarmMode(Context c) { return Store.p(c).getBoolean("alarm_all", true); }

  private boolean adhanOn(Context c) { return Store.p(c).getBoolean("adhan_on", true); }

  private void azkar(Context c, boolean evening) {
    Intent o = new Intent(c, ZekrActivity.class);
    o.putExtra("cat", "me");
    o.putExtra("ev", evening);
    String title = evening ? "أذكار المساء" : "أذكار الصباح";
    if (alarmMode(c)) { RingService.start(c, title, "وقت الأذكار"); return; }
    post(c, "rem", "تذكير الأذكار", title, "اضغط لقراءتها", o, evening ? 810 : 811);
  }

  private void wird(Context c, boolean deferred) {
    WirdPlan.Day d = Wird.today(c);
    int[] st = Wird.statuses(c, Store.today(), d.partCount());
    int cur = WirdProgress.currentPart(st);
    String title = deferred ? "وردك لسه مستني" : "ورد القرآن اليوم";
    String text = cur < 0
        ? "خلصت ورد اليوم. تقبّل الله."
        : "صفحة " + d.startPage + "–" + d.endPage + " • الجزء " + (cur + 1) + " من " + d.partCount()
          + " • " + WirdProgress.percent(st) + "%";
    if (alarmMode(c)) { RingService.start(c, title, text); return; }
    post(c, "wird", "ورد القرآن", title, text, new Intent(c, WirdActivity.class), 800);
  }

  private void prayer(Context c, int i) {
    if (i < 0 || i >= PrayerTimes.NAMES.length || i == PrayerCalc.SUNRISE) return;
    if (alarmMode(c)) { RingService.start(c, "حان وقت " + PrayerTimes.NAMES[i], "اضغط لإيقاف التنبيه"); return; }
    post(c, "prayer", "مواقيت الصلاة", "حان وقت " + PrayerTimes.NAMES[i],
        "اضغط لمواقيت اليوم", new Intent(c, PrayerActivity.class), 900 + i);
  }

  private void afterPrayer(Context c, int i) {
    if (i < 0 || i >= PrayerTimes.NAMES.length || i == PrayerCalc.SUNRISE) return;
    Intent o = new Intent(c, ZekrActivity.class);
    o.putExtra("cat", "after_prayer");
    o.putExtra("ev", false);
    if (alarmMode(c)) { RingService.start(c, "أذكار بعد صلاة " + PrayerTimes.NAMES[i], "اضغط لإيقاف التنبيه"); return; }
    post(c, "prayer", "مواقيت الصلاة", "أذكار بعد صلاة " + PrayerTimes.NAMES[i], "اضغط لقراءتها", o, 950 + i);
  }

  private void fasting(Context c) {
    Calendar t = Calendar.getInstance();
    t.add(Calendar.DAY_OF_YEAR, 1);
    int y = t.get(Calendar.YEAR), m = t.get(Calendar.MONTH) + 1, d = t.get(Calendar.DAY_OF_MONTH);
    List<FastingPlan.Occasion> o = FastingPlan.occasions(y, m, d);
    if (o.isEmpty()) return;
    int[] h = HijriDate.toHijri(y, m, d);
    if (alarmMode(c)) { RingService.start(c, "غدًا: " + FastingPlan.describe(y, m, d), HijriDate.label(h)); return; }
    post(c, "fast", "تذكير الصيام", "غدًا: " + FastingPlan.describe(y, m, d),
        HijriDate.label(h) + " (تاريخ محسوب، قد يختلف يومًا عن الرؤية)", new Intent(c, RemindersActivity.class), 980);
  }

  private void post(Context c, String channel, String channelName, String title, String text, Intent open, int nid) {
    NotificationManager nm = c.getSystemService(NotificationManager.class);
    if (nm == null) return;
    try {
      if (!nm.areNotificationsEnabled()) return;
      nm.createNotificationChannel(new NotificationChannel(channel, channelName, NotificationManager.IMPORTANCE_DEFAULT));
      open.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
      PendingIntent pi = PendingIntent.getActivity(c, nid, open, PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
      Notification n = new Notification.Builder(c, channel)
          .setSmallIcon(android.R.drawable.ic_popup_reminder)
          .setContentTitle(title).setContentText(text).setStyle(new Notification.BigTextStyle().bigText(text))
          .setContentIntent(pi).setAutoCancel(true).build();
      nm.notify(nid, n);
    } catch (Throwable e) { /* notifications disabled or restricted */ }
  }

}
