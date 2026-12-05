package com.abdullah.unlockpic;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.os.IBinder;

/**
 * The persistent countdown notification: an ongoing (non-dismissible) foreground-service
 * notification at the top of the notification shade showing the live countdown to the next
 * adhan, e.g. "الفجر بعد 01:23:45". It survives the app being backgrounded because it belongs
 * to a foreground service, and it survives reboot because BootReceiver -> Alarms.scheduleAll()
 * restarts it.
 *
 * Update interval: once a minute (TICK_MS). Battery tradeoff: a 1-second tick would look
 * smoother but wakes the UI every second for a number nobody stares at; one minute is enough
 * for "how long until the adhan" and costs one cheap date computation per minute, no wake lock
 * held between ticks. The same countdown ticks every second inside PrayerActivity while it is
 * open.
 */
public class PrayerCountdownService extends Service {
  static final String ACTION_REFRESH = "countdown_refresh";
  static final String ACTION_REFRESH_NOW = "countdown_refresh_now";
  static final long TICK_MS = 60 * 1000L;
  static final int NOTIF_ID = 79;

  private final android.os.Handler h = new android.os.Handler(android.os.Looper.getMainLooper());
  private final Runnable tick = new Runnable() { public void run() { update(); h.postDelayed(this, TICK_MS); } };

  /** Start (or refresh) the countdown notification when the user enabled it. */
  static void ensureRunning(Context c) {
    try {
      if (!Store.p(c).getBoolean("countdown_on", true)) return;
      c.startForegroundService(new Intent(c, PrayerCountdownService.class).setAction(ACTION_REFRESH));
    } catch (Throwable ignored) { }
  }

  static void stop(Context c) {
    try { c.startService(new Intent(c, PrayerCountdownService.class).setAction("countdown_stop")); } catch (Throwable ignored) { }
  }

  public int onStartCommand(Intent in, int flags, int startId) {
    if (in != null && "countdown_stop".equals(String.valueOf(in.getAction()))) {
      try { stopForeground(true); } catch (Throwable ignored) { }
      stopSelf();
      return START_NOT_STICKY;
    }
    if (in != null && ACTION_REFRESH_NOW.equals(String.valueOf(in.getAction()))) {
      try { Alarms.scheduleAll(this); } catch (Throwable ignored) { }
    }
    update();
    h.removeCallbacks(tick);
    h.postDelayed(tick, TICK_MS);
    return START_STICKY;
  }

  private void update() {
    NotificationManager nm = getSystemService(NotificationManager.class);
    if (nm == null) return;
    try {
      nm.createNotificationChannel(new NotificationChannel("countdown", "العدّاد للصلاة", NotificationManager.IMPORTANCE_LOW));
      android.content.SharedPreferences sp = Store.p(this);
      java.util.Calendar now = java.util.Calendar.getInstance();
      String hijri = "";
      try {
        hijri = HijriDate.label(HijriDate.toHijri(now.get(java.util.Calendar.YEAR),
            now.get(java.util.Calendar.MONTH) + 1, now.get(java.util.Calendar.DAY_OF_MONTH)));
      } catch (Throwable ignored) { }
      int city = Math.max(0, Math.min(PrayerTimes.CITY.length - 1, sp.getInt("city", 0)));
      String place = sp.getString("pname", "");
      if (place == null || place.trim().isEmpty()) place = PrayerTimes.CITY[city];

      PrayerCalc.Next nx = PrayerTimes.next(this);
      String title = (hijri.isEmpty() ? "" : hijri + "  |  ") + place;
      String line1, line2;
      if (nx == null) {
        line1 = "تعذّر تحديد وقت الصلاة — افتح التطبيق وحدّد المدينة";
        line2 = "";
      } else {
        java.util.Calendar k = java.util.Calendar.getInstance(java.util.TimeZone.getTimeZone(PrayerTimes.zone(this)));
        k.setTimeInMillis(nx.millis);
        String hhmm = String.format(java.util.Locale.US, "%02d:%02d",
            k.get(java.util.Calendar.HOUR_OF_DAY), k.get(java.util.Calendar.MINUTE));
        line1 = "الصلاة القادمة: " + PrayerTimes.NAMES[nx.index] + " " + (nx.tomorrow ? "غدًا " : "") + hhmm;
        long nowMs = System.currentTimeMillis();
        int window = Math.max(5, sp.getInt("after_min", 45));
        long lastAdhan = PrayerTimes.previousMillis(this, nx);
        if (lastAdhan > 0 && nowMs - lastAdhan <= window * 60000L) {
          long passed = (nowMs - lastAdhan) / 1000L;
          line2 = "من الأذان  +" + String.format(java.util.Locale.US, "%02d:%02d", passed / 60L, passed % 60L);
        } else {
          line2 = "متبقي  " + AdhanPlan.formatCountdown(nx.millis - nowMs);
        }
      }

      Intent open = new Intent(this, PrayerActivity.class);
      open.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
      PendingIntent pi = PendingIntent.getActivity(this, NOTIF_ID, open,
          PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
      Intent again = new Intent(this, PrayerCountdownService.class).setAction(ACTION_REFRESH_NOW);
      PendingIntent piRefresh = PendingIntent.getService(this, NOTIF_ID + 1, again,
          PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);

      Notification.Builder b = new Notification.Builder(this, "countdown")
          .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
          .setContentTitle(title)
          .setContentText(line2.isEmpty() ? line1 : line1 + " · " + line2)
          .setContentIntent(pi)
          .setOngoing(true)
          .setOnlyAlertOnce(true)
          .addAction(new Notification.Action.Builder(null, "افتح", pi).build())
          .addAction(new Notification.Action.Builder(null, "تحديث الموقع", piRefresh).build());
      if (!line2.isEmpty()) {
        b.setStyle(new Notification.BigTextStyle().bigText(line1 + "\n" + line2));
      }
      startForeground(NOTIF_ID, b.build());
    } catch (Throwable ignored) { }
  }

  public void onDestroy() {
    h.removeCallbacksAndMessages(null);
    super.onDestroy();
  }

  public IBinder onBind(Intent i) { return null; }
}
