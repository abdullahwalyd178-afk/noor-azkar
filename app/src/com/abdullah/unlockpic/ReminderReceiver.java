package com.abdullah.unlockpic;
import android.app.*;
import android.content.*;
public class ReminderReceiver extends BroadcastReceiver {
  public void onReceive(Context c, Intent in) {
    int k = in == null ? -1 : in.getIntExtra("k", -1);
    if (k < 0 || k >= Remind.NAMES.length) return;
    try { Remind.schedule(c); } catch (Throwable e) {}
    NotificationManager nm = c.getSystemService(NotificationManager.class);
    if (nm == null || !nm.areNotificationsEnabled()) return;
    nm.createNotificationChannel(new NotificationChannel("rem", "تذكير الأذكار", NotificationManager.IMPORTANCE_DEFAULT));
    Intent o = new Intent(c, ZekrActivity.class);
    o.putExtra("cat", k == 2 ? "sleep" : "me"); o.putExtra("ev", k == 1);
    PendingIntent pi = PendingIntent.getActivity(c, 600 + k, o, PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
    Notification n = new Notification.Builder(c, "rem").setSmallIcon(android.R.drawable.ic_popup_reminder)
        .setContentTitle("حان وقت " + Remind.NAMES[k]).setContentText("اضغط لفتح الأذكار").setContentIntent(pi).setAutoCancel(true).build();
    try { nm.notify(700 + k, n); } catch (RuntimeException e) {}
  }
}

