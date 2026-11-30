package com.abdullah.unlockpic;
import android.app.*;
import android.content.*;
import java.util.Calendar;
public class Remind {
  static final String[] KEYS = {"rm", "re", "rs"};
  static final String[] NAMES = {"أذكار الصباح", "أذكار المساء", "أذكار النوم"};
  static final int[] DEF_H = {5, 17, 22}, DEF_M = {30, 0, 30};
  static void schedule(Context c) {
    AlarmManager am = c.getSystemService(AlarmManager.class);
    if (am == null) return;
    for (int k = 0; k < 3; k++) {
      Intent i = new Intent(c, ReminderReceiver.class); i.putExtra("k", k);
      PendingIntent pi = PendingIntent.getBroadcast(c, 500 + k, i, PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
      am.cancel(pi);
      if (!Store.p(c).getBoolean(KEYS[k] + "_on", false)) continue;
      Calendar t = Calendar.getInstance();
      t.set(Calendar.HOUR_OF_DAY, Store.p(c).getInt(KEYS[k] + "_h", DEF_H[k])); t.set(Calendar.MINUTE, Store.p(c).getInt(KEYS[k] + "_m", DEF_M[k]));
      t.set(Calendar.SECOND, 0);
      if (t.getTimeInMillis() <= System.currentTimeMillis() + 5000) t.add(Calendar.DAY_OF_YEAR, 1);
      try { am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, t.getTimeInMillis(), pi); } catch (RuntimeException e) { /* alarm limit or restricted: skip */ }
    }
  }
}

