package com.abdullah.unlockpic;
import android.app.PendingIntent;
import android.appwidget.*;
import android.content.*;
import android.widget.RemoteViews;
public class ZekrWidget extends AppWidgetProvider {
  static void refresh(Context c) {
    try { AppWidgetManager m = AppWidgetManager.getInstance(c); int[] ids = m.getAppWidgetIds(new ComponentName(c, ZekrWidget.class)); if (ids != null && ids.length > 0) new ZekrWidget().onUpdate(c, m, ids); } catch (Throwable e) {}
  }
  public void onUpdate(Context c, AppWidgetManager m, int[] ids) {
    java.util.Calendar cal = java.util.Calendar.getInstance();
    int k = (cal.get(java.util.Calendar.DAY_OF_YEAR) * 24 + cal.get(java.util.Calendar.HOUR_OF_DAY)) % Store.DEF.length;
    for (int id : ids) {
      RemoteViews rv = new RemoteViews(c.getPackageName(), R.layout.widget);
      rv.setTextViewText(R.id.wtext, Store.DEF[k]);
      rv.setInt(R.id.wroot, "setBackgroundColor", Store.theme(c)[0]);
      rv.setOnClickPendingIntent(R.id.wroot, PendingIntent.getActivity(c, 0, new Intent(c, MainActivity.class), PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT));
      m.updateAppWidget(id, rv);
    }
  }
}
