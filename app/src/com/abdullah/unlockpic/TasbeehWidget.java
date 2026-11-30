package com.abdullah.unlockpic;

import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.widget.RemoteViews;

/** Home-screen tasbih: one tap on the widget counts a tasbih and refreshes the count. */
public class TasbeehWidget extends AppWidgetProvider {
  static final String ACTION_TAP = "com.abdullah.unlockpic.TASBEEH_TAP";

  static void refresh(Context c) {
    try {
      AppWidgetManager m = AppWidgetManager.getInstance(c);
      int[] ids = m.getAppWidgetIds(new ComponentName(c, TasbeehWidget.class));
      if (ids != null && ids.length > 0) new TasbeehWidget().onUpdate(c, m, ids);
    } catch (Throwable ignored) { }
  }

  @Override
  public void onReceive(Context c, Intent in) {
    if (in != null && ACTION_TAP.equals(in.getAction())) {
      count(c);
      refresh(c);
      return;
    }
    super.onReceive(c, in);
  }

  static void count(Context c) {
    android.content.SharedPreferences p = Store.p(c);
    String day = "td|" + Store.today();
    p.edit().putInt("tc", p.getInt("tc", 0) + 1).putInt(day, p.getInt(day, 0) + 1).apply();
    if (p.getBoolean("tvib", true)) {
      try {
        android.os.Vibrator v = c.getSystemService(android.os.Vibrator.class);
        if (v != null) v.vibrate(android.os.VibrationEffect.createOneShot(25, android.os.VibrationEffect.DEFAULT_AMPLITUDE));
      } catch (Throwable ignored) { }
    }
  }

  @Override
  public void onUpdate(Context c, AppWidgetManager m, int[] ids) {
    android.content.SharedPreferences p = Store.p(c);
    int count = p.getInt("tc", 0), goal = p.getInt("tt", 33);
    for (int id : ids) {
      RemoteViews v = new RemoteViews(c.getPackageName(), R.layout.tasbeeh_widget);
      v.setTextViewText(R.id.tw_count, String.valueOf(count));
      v.setTextViewText(R.id.tw_goal, goal > 0 ? "الهدف " + goal : "بدون هدف");
      v.setTextViewText(R.id.tw_tap, "اضغط للتسبيح");
      v.setInt(R.id.tw_root, "setBackgroundColor", Store.theme(c)[0]);
      PendingIntent tap = PendingIntent.getBroadcast(c, 1, new Intent(c, TasbeehWidget.class).setAction(ACTION_TAP),
          PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
      v.setOnClickPendingIntent(R.id.tw_root, tap);
      m.updateAppWidget(id, v);
    }
  }
}

