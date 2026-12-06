package com.abdullah.unlockpic;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.media.AudioAttributes;
import android.media.AudioManager;
import android.media.ToneGenerator;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.os.VibrationEffect;
import android.os.Vibrator;

/**
 * A real alarm, not a notification: it rings on the ALARM audio stream (so it sounds even when notification sound is
 * off), vibrates, and keeps a foreground notification with a full-screen intent to AlarmActivity.
 * The tone is generated on the device (no audio file), and stops after MAX_MS or when the user dismisses it.
 */
public class RingService extends Service {
  static final String ACTION_START = "ring_start", ACTION_STOP = "ring_stop";
  static final long MAX_MS = 5 * 60 * 1000L;
  static final int NOTIF_ID = 77;

  private String what = "تنبيه", detail = "";
  private ToneGenerator tone;
  private Vibrator vibrator;
  private final Handler h = new Handler(Looper.getMainLooper());
  private final Runnable beat = new Runnable() {
    public void run() {
      try { if (tone != null) tone.startTone(ToneGenerator.TONE_CDMA_ALERT_CALL_GUARD, 900); } catch (Throwable ignored) { }
      try { if (vibrator != null) vibrator.vibrate(VibrationEffect.createWaveform(new long[]{0, 700, 500}, 0)); } catch (Throwable ignored) { }
      h.postDelayed(this, 1600L);
    }
  };

  static void start(Context c) {
    start(c, "تنبيه", "");
  }

  static void start(Context c, String what, String detail) {
    try {
      c.startForegroundService(new Intent(c, RingService.class).setAction(ACTION_START)
          .putExtra("what", what).putExtra("detail", detail));
    } catch (Throwable refused) {
      // Same background-start refusal as the adhan: keep the alarm visible instead of silent.
      CrashLog.handled(c, refused);
      AlarmNotify.show(c, what, detail, false, -1);
    }
  }

  static void stop(Context c) {
    try { c.startService(new Intent(c, RingService.class).setAction(ACTION_STOP)); } catch (Throwable ignored) { }
  }

  public void onCreate() {
    super.onCreate();
    try { tone = new ToneGenerator(AudioManager.STREAM_ALARM, ToneGenerator.MAX_VOLUME); } catch (Throwable ignored) { }
    vibrator = getSystemService(Vibrator.class);
  }

  public int onStartCommand(Intent in, int flags, int startId) {
    String a = in == null ? ACTION_START : String.valueOf(in.getAction());
    if (ACTION_STOP.equals(a)) { finish(); return START_NOT_STICKY; }
    what = in == null ? "تنبيه" : in.getStringExtra("what");
    detail = in == null ? "" : in.getStringExtra("detail");
    foreground();
    h.removeCallbacks(beat);
    h.post(beat);
    h.postDelayed(new Runnable() { public void run() { finish(); } }, MAX_MS);
    return START_STICKY;
  }

  private void foreground() {
    NotificationManager nm = getSystemService(NotificationManager.class);
    if (nm == null) return;
    try {
      nm.createNotificationChannel(new NotificationChannel("alarm", "المنبّه", NotificationManager.IMPORTANCE_HIGH));
      Intent open = new Intent(this, AlarmActivity.class);
      open.putExtra("what", what).putExtra("detail", detail);
      open.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
      PendingIntent full = PendingIntent.getActivity(this, 77, open, PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
      Notification n = new Notification.Builder(this, "alarm")
          .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
          .setContentTitle(what == null ? "تنبيه" : what).setContentText("اضغط لإيقاف التنبيه")
          .setFullScreenIntent(full, true)
          .setContentIntent(full)
          .setOngoing(true)
          .build();
      startForeground(NOTIF_ID, n);
    } catch (Throwable ignored) { }
  }

  private void finish() {
    h.removeCallbacksAndMessages(null);
    try { if (tone != null) tone.stopTone(); } catch (Throwable ignored) { }
    try { if (vibrator != null) vibrator.cancel(); } catch (Throwable ignored) { }
    try { stopForeground(true); } catch (Throwable ignored) { }
    stopSelf();
  }

  public void onDestroy() {
    h.removeCallbacksAndMessages(null);
    try { if (tone != null) tone.release(); } catch (Throwable ignored) { }
    try { if (vibrator != null) vibrator.cancel(); } catch (Throwable ignored) { }
    super.onDestroy();
  }

  public IBinder onBind(Intent i) { return null; }
}
