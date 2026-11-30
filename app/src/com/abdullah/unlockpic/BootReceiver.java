package com.abdullah.unlockpic;
import android.content.*;
import android.provider.Settings;
public class BootReceiver extends BroadcastReceiver {
  public void onReceive(Context c, Intent i) {
    String a = i == null ? null : i.getAction();
    // Reminders are rescheduled on boot, app update, clock change and time-zone change.
    try { Remind.schedule(c); } catch (Throwable e) {}
    try { Alarms.scheduleAll(c); } catch (Throwable e) {}
    ZekrWidget.refresh(c);
    if (!Intent.ACTION_BOOT_COMPLETED.equals(a) && !Intent.ACTION_MY_PACKAGE_REPLACED.equals(a)) return;
    try {
      if (Store.p(c).getBoolean("on", false) && Settings.canDrawOverlays(c))
        c.startForegroundService(new Intent(c, WatchService.class));
    } catch (Throwable e) { /* background-start restrictions: the user can start it again from Settings */ }
  }
}

