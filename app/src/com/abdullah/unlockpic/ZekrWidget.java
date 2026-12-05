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

/**
 * Home-screen card in the app's own colours: the hijri date, the next prayer with its clock time,
 * how long is left, and one zekr from the user's own list. Every value comes from the same sources
 * the app uses (arithmetic hijri calendar, the chosen city's calculation method, the enabled azkar);
 * nothing is typed in here.
 */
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

  /** "١٤ رجب" in Latin digits, from the app's arithmetic calendar (the app says it is arithmetic). */
  static String hijri(Context c) {
    try {
      Calendar k = Calendar.getInstance();
      int[] h = HijriDate.toHijri(k.get(Calendar.YEAR), k.get(Calendar.MONTH) + 1, k.get(Calendar.DAY_OF_MONTH));
      if (h == null || h.length < 3) return "";
      return Num.latin(h[2] + " " + HijriDate.MONTHS[h[1] - 1]);
    } catch (Throwable e) {
      return "";
    }
  }

  /** Next prayer: name, clock time and the time left, all from PrayerTimes. */
  static String[] next(Context c) {
    try {
      PrayerCalc.Next n = PrayerTimes.next(c);
      if (n == null) return new String[]{"", "", ""};
      double h;
      if (n.tomorrow) {
        Calendar k = Calendar.getInstance();
        k.add(Calendar.DAY_OF_YEAR, 1);
        double[] ll = PrayerTimes.latlng(c);
        PrayerCalc.Result r = PrayerCalc.computeIn(PrayerTimes.zone(c), k.get(Calendar.YEAR), k.get(Calendar.MONTH) + 1,
            k.get(Calendar.DAY_OF_MONTH), ll[0], ll[1], PrayerTimes.method(c), PrayerCalc.HL_ANGLE_BASED);
        h = r.t[n.index];
      } else {
        h = PrayerTimes.today(c).t[n.index];
      }
      String clock = PrayerTimes.fmt(h);
      long left = n.millis - System.currentTimeMillis();
      String remain = "";
      if (left > 0) {
        long mins = left / 60000L;
        long hh = mins / 60, mm = mins % 60;
        remain = "باقي " + (hh > 0 ? hh + " س " : "") + mm + " د" + (n.tomorrow ? " (غدًا)" : "");
      }
      return new String[]{PrayerTimes.NAMES[n.index], clock, remain};
    } catch (Throwable e) {
      return new String[]{"", "", ""};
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

    String[] np = next(context);
    String hij = hijri(context);

    for (int id : ids) {
      RemoteViews views = new RemoteViews(context.getPackageName(), R.layout.widget);
      views.setTextViewText(R.id.wtitle, "نور الأذكار");
      views.setTextViewText(R.id.whijri, hij);
      views.setTextViewText(R.id.wprayer, np[0].length() > 0 ? np[0] : "الصلاة");
      views.setTextViewText(R.id.wtime, np[1]);
      views.setTextViewText(R.id.wcount, np[2]);
      views.setTextViewText(R.id.wtext, text);

      Intent launch = new Intent(context, MainActivity.class);
      PendingIntent pending = PendingIntent.getActivity(context, 0, launch,
          PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
      views.setOnClickPendingIntent(R.id.wroot, pending);
      manager.updateAppWidget(id, views);
    }
  }
}
