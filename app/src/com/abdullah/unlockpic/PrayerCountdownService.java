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
      PrayerCalc.Next nx = PrayerTimes.next(this);
      String title, text;
      if (nx == null) {
        title = "الصلاة القادمة";
        text = "تعذّر تحديد وقت الصلاة — افتح التطبيق وحدّد المدينة";
      } else {
        java.util.Calendar k = java.util.Calendar.getInstance(java.util.TimeZone.getTimeZone(PrayerTimes.zone(this)));
        k.setTimeInMillis(nx.millis);
        String hhmm = String.format(java.util.Locale.US, "%02d:%02d",
            k.get(java.util.Calendar.HOUR_OF_DAY), k.get(java.util.Calendar.MINUTE));
        title = "الصلاة القادمة: " + PrayerTimes.NAMES[nx.index] + " " + (nx.tomorrow ? "غدًا " : "") + hhmm;
        text = "متبقي " + AdhanPlan.formatCountdown(nx.millis - System.currentTimeMillis());
      }
      Intent open = new Intent(this, PrayerActivity.class);
      open.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
      PendingIntent pi = PendingIntent.getActivity(this, NOTIF_ID, open,
          PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
      Notification n = new Notification.Builder(this, "countdown")
          .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
          .setContentTitle(title)
          .setContentText(text)
          .setContentIntent(pi)
          .setOngoing(true)
          .setOnlyAlertOnce(true)
          .build();
      startForeground(NOTIF_ID, n);
    } catch (Throwable ignored) { }
  }

  public void onDestroy() {
    h.removeCallbacksAndMessages(null);
    super.onDestroy();
  }

  public IBinder onBind(Intent i) { return null; }
}
