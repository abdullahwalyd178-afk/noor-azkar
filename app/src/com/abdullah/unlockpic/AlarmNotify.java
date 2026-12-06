package com.abdullah.unlockpic;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;

/**
 * The alarm that still reaches the user when Android refuses a background foreground-service start.
 *
 * From Android 12 a broadcast receiver may not start a foreground service while the app is in the
 * background: the call throws and the adhan or the ring never happens. That used to be swallowed by
 * a catch, so the phone stayed silent at prayer time with no sign anything had gone wrong. This
 * posts a high-importance notification with a full-screen intent instead, so the alarm screen opens
 * and the user sees the prayer even when the audio could not start by itself.
 */
public final class AlarmNotify {
  private static final String CHANNEL = "alarm_fallback";
  private static final int ID = 4242;

  private AlarmNotify() {}

  /** Shows the alarm as a notification; false when even that failed. */
  public static boolean show(Context c, String what, String detail, boolean adhan, int prayerIndex) {
    try {
      NotificationManager nm = (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
      if (nm == null) return false;
      if (android.os.Build.VERSION.SDK_INT >= 26) {
        nm.createNotificationChannel(new NotificationChannel(CHANNEL, "تنبيهات الصلاة",
            NotificationManager.IMPORTANCE_HIGH));
      }
      Intent open = new Intent(c, AlarmActivity.class);
      open.putExtra("what", what == null ? "حان وقت الصلاة" : what);
      open.putExtra("detail", detail == null ? "" : detail);
      open.putExtra("adhan", adhan);
      open.putExtra("i", prayerIndex);
      open.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
      PendingIntent pi = PendingIntent.getActivity(c, ID, open,
          PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
      Notification.Builder b = android.os.Build.VERSION.SDK_INT >= 26
          ? new Notification.Builder(c, CHANNEL) : new Notification.Builder(c);
      Notification n = b.setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
          .setContentTitle(what == null ? "حان وقت الصلاة" : what)
          .setContentText(detail == null || detail.length() == 0
              ? "اضغط لفتح شاشة التنبيه" : detail)
          .setFullScreenIntent(pi, true)
          .setContentIntent(pi)
          .setAutoCancel(true)
          .build();
      nm.notify(ID, n);
      return true;
    } catch (Throwable e) {
      return false;
    }
  }
}
