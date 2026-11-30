package com.abdullah.unlockpic;

import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.widget.RemoteViews;
import java.util.Calendar;
import java.util.List;

public class ZekrWidget extends AppWidgetProvider {
  static void refresh(Context context) {
    try {
      AppWidgetManager manager = AppWidgetManager.getInstance(context);
      int[] ids = manager.getAppWidgetIds(new ComponentName(context, ZekrWidget.class));
      if (ids != null && ids.length > 0) new ZekrWidget().onUpdate(context, manager, ids);
    } catch (RuntimeException ignored) {
      // Widget refresh failures must not crash the host application.
    }
  }

  /** Next prayer with its clock time (the widget's own update period refreshes it). */
  static String nextPrayer(Context c) {
    try {
      PrayerCalc.Next n = PrayerTimes.next(c);
      if (n == null) return "";
      PrayerCalc.Result r = PrayerTimes.today(c);
      String clock;
      if (n.tomorrow) {
        java.util.Calendar k = java.util.Calendar.getInstance();
        k.add(java.util.Calendar.DAY_OF_YEAR, 1);
        double[] ll = PrayerTimes.latlng(c);
        r = PrayerCalc.computeIn(PrayerTimes.zone(c), k.get(java.util.Calendar.YEAR), k.get(java.util.Calendar.MONTH) + 1,
            k.get(java.util.Calendar.DAY_OF_MONTH), ll[0], ll[1], PrayerTimes.method(c), PrayerCalc.HL_ANGLE_BASED);
      }
      clock = PrayerTimes.fmt(r.t[n.index]);
      return "الصلاة القادمة: " + PrayerTimes.NAMES[n.index] + (n.tomorrow ? " (غدًا)" : "") + " " + clock;
    } catch (Throwable e) {
      return "";
    }
  }

  @Override
  public void onUpdate(Context context, AppWidgetManager manager, int[] ids) {
    List<String> azkar = Store.expanded(context);
    Calendar now = Calendar.getInstance();
    int slot = now.get(Calendar.DAY_OF_YEAR) * 24 + now.get(Calendar.HOUR_OF_DAY);
    String text = azkar.isEmpty()
        ? "لا توجد أذكار مفعّلة. أضف أذكارك من التطبيق."
        : azkar.get(Math.floorMod(slot, azkar.size()));

    for (int id : ids) {
      RemoteViews views = new RemoteViews(context.getPackageName(), R.layout.widget);
      views.setTextViewText(R.id.wtext, text);
      views.setTextViewText(R.id.wnext, nextPrayer(context));
      views.setInt(R.id.wroot, "setBackgroundColor", Store.theme(context)[0]);
      Intent launch = new Intent(context, MainActivity.class);
      PendingIntent pending = PendingIntent.getActivity(context, 0, launch,
          PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
      views.setOnClickPendingIntent(R.id.wroot, pending);
      manager.updateAppWidget(id, views);
    }
  }
}

