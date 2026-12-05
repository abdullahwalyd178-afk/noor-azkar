package com.abdullah.unlockpic;

import android.app.AlarmManager;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.media.AudioAttributes;
import android.os.Build;

import java.util.Calendar;

/**
 * The wird reminder: one alarm a day at the active plan's time, on the days that plan allows. The
 * alarm posts a high-importance notification whose full-screen intent opens WirdAlarmActivity (so
 * the verse is read aloud on the alarm stream), and its two actions open the portion or mark it
 * done. A day that passes unmarked simply counts as a late session in Khatma.
 */
final class WirdReminder {
  static final String CHANNEL = "wird_reminder";
  static final String ACTION_FIRE = "com.abdullah.unlockpic.WIRD_FIRE";
  static final String ACTION_DONE = "com.abdullah.unlockpic.WIRD_DONE";
  static final String ACTION_LATER = "com.abdullah.unlockpic.WIRD_LATER";
  private static final int REQ = 4301;

  private WirdReminder() { }

  static void ensureChannel(Context c) {
    if (Build.VERSION.SDK_INT < 26) return;
    NotificationManager nm = (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
    if (nm == null || nm.getNotificationChannel(CHANNEL) != null) return;
    NotificationChannel ch = new NotificationChannel(CHANNEL, "تذكير الورد",
        NotificationManager.IMPORTANCE_HIGH);
    ch.setDescription("تذكير يومي بورد الختمة");
    ch.setSound(null, null);
    ch.enableVibration(true);
    ch.setShowBadge(true);
    NotificationManager policy = nm;
    try {
      if (policy.areNotificationsEnabled()) {
        ch.setBypassDnd(canBypassDnd(c));
      }
    } catch (Exception ignored) { }
    ch.setLockscreenVisibility(Notification.VISIBILITY_PUBLIC);
    nm.createNotificationChannel(ch);
  }

  private static boolean canBypassDnd(Context c) {
    NotificationManager nm = (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
    return nm != null && nm.isNotificationPolicyAccessGranted();
  }

  /** Arm the next reminder for the active plan, or clear it when there is none. */
  static void schedule(Context c) {
    AlarmManager am = (AlarmManager) c.getSystemService(Context.ALARM_SERVICE);
    if (am == null) return;
    PendingIntent pi = fireIntent(c);
    am.cancel(pi);
    Khatma k = Khatma.active(c);
    if (k == null) return;
    ensureChannel(c);
    long at = nextFire(k);
    try {
      if (Build.VERSION.SDK_INT >= 23) am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi);
      else am.setExact(AlarmManager.RTC_WAKEUP, at, pi);
    } catch (SecurityException e) {
      am.set(AlarmManager.RTC_WAKEUP, at, pi);
    }
  }

  static void cancel(Context c) {
    AlarmManager am = (AlarmManager) c.getSystemService(Context.ALARM_SERVICE);
    if (am != null) am.cancel(fireIntent(c));
  }

  private static PendingIntent fireIntent(Context c) {
    Intent it = new Intent(c, Receiver.class).setAction(ACTION_FIRE);
    return PendingIntent.getBroadcast(c, REQ, it,
        PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
  }

  /** The next moment the plan's reminder should fire, honouring its reading days. */
  static long nextFire(Khatma k) {
    Calendar cal = Calendar.getInstance();
    Calendar at = Calendar.getInstance();
    at.set(Calendar.HOUR_OF_DAY, k.remindMin / 60);
    at.set(Calendar.MINUTE, k.remindMin % 60);
    at.set(Calendar.SECOND, 0);
    at.set(Calendar.MILLISECOND, 0);
    if (at.getTimeInMillis() <= cal.getTimeInMillis()) at.add(Calendar.DAY_OF_YEAR, 1);
    for (int i = 0; i < 8; i++) {
      int dow = at.get(Calendar.DAY_OF_WEEK) - 1; // Sunday = 0
      if (k.remindDays.contains(String.valueOf(dow))) return at.getTimeInMillis();
      at.add(Calendar.DAY_OF_YEAR, 1);
    }
    return at.getTimeInMillis();
  }

  /** Show the reminder now (used by the alarm, the widget and the first-open sheet). */
  static void show(Context c) {
    Khatma k = Khatma.active(c);
    if (k == null) return;
    ensureChannel(c);
    NotificationManager nm = (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
    if (nm == null) return;

    QuranIndex qi = null;
    try { qi = QuranIndex.parse(Store.asset(c, "quran_uthmani.txt")); } catch (Exception ignored) { }
    String where = "وردك النهاردة";
    Intent open = new Intent(c, MushafActivity.class);
    if (qi != null) {
      int[] portion = k.portion(qi, Khatma.today());
      where = qi.surahName[qi.surah[portion[0]]] + " " + qi.ayah[portion[0]];
      open.putExtra("surah", qi.surah[portion[0]]);
      open.putExtra("ayah", qi.ayah[portion[0]]);
    }
    open.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
    PendingIntent openPi = PendingIntent.getActivity(c, REQ + 1, open,
        PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

    Intent full = new Intent(c, WirdAlarmActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
    PendingIntent fullPi = PendingIntent.getActivity(c, REQ + 2, full,
        PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

    PendingIntent donePi = PendingIntent.getBroadcast(c, REQ + 3,
        new Intent(c, Receiver.class).setAction(ACTION_DONE),
        PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    PendingIntent laterPi = PendingIntent.getBroadcast(c, REQ + 4,
        new Intent(c, Receiver.class).setAction(ACTION_LATER),
        PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

    Notification.Builder b = Build.VERSION.SDK_INT >= 26
        ? new Notification.Builder(c, CHANNEL) : new Notification.Builder(c);
    b.setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
        .setContentTitle(k.name)
        .setContentText("وردك النهاردة: " + where)
        .setStyle(new Notification.BigTextStyle().bigText("وردك النهاردة: " + where))
        .setAutoCancel(true)
        .setContentIntent(openPi)
        .setFullScreenIntent(fullPi, true)
        .addAction(new Notification.Action.Builder(null, "افتح الورد", openPi).build())
        .addAction(new Notification.Action.Builder(null, "أتممت الورد", donePi).build())
        .addAction(new Notification.Action.Builder(null, "أجّله", laterPi).build());
    if (Build.VERSION.SDK_INT >= 21) {
      b.setCategory(Notification.CATEGORY_ALARM);
      b.setVisibility(Notification.VISIBILITY_PUBLIC);
    }
    nm.notify(REQ, b.build());
  }

  /** Alarm, actions and the boot re-arm all land here. */
  public static final class Receiver extends BroadcastReceiver {
    public void onReceive(Context c, Intent it) {
      String action = it == null ? null : it.getAction();
      Khatma k = Khatma.active(c);
      if (ACTION_DONE.equals(action)) {
        if (k != null) Khatma.setDone(c, k.id, Khatma.today(), true);
        NotificationManager nm = (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
        if (nm != null) nm.cancel(REQ);
        schedule(c);
        return;
      }
      if (ACTION_LATER.equals(action)) {
        NotificationManager nm = (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
        if (nm != null) nm.cancel(REQ);
        AlarmManager am = (AlarmManager) c.getSystemService(Context.ALARM_SERVICE);
        if (am != null) {
          long at = System.currentTimeMillis() + (k == null ? 30 : k.postponeMin) * 60000L;
          am.set(AlarmManager.RTC_WAKEUP, at, fireIntent(c));
        }
        return;
      }
      show(c);
      if (k != null && k.loud) {
        try {
          c.startActivity(new Intent(c, WirdAlarmActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
        } catch (Exception ignored) { }
      }
      // Arm tomorrow's reminder as well, so the chain never breaks.
      schedule(c);
    }
  }
}
