package com.abdullah.unlockpic;
import android.content.*;
import android.provider.Settings;
public class BootReceiver extends BroadcastReceiver {
  public void onReceive(Context c, Intent i) {
    try { Remind.schedule(c); } catch (Exception e) {}
    if (Store.p(c).getBoolean("on", false) && Settings.canDrawOverlays(c))
      c.startForegroundService(new Intent(c, WatchService.class));
  }
}
