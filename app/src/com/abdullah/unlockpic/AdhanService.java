package com.abdullah.unlockpic;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.content.res.AssetFileDescriptor;
import android.media.AudioAttributes;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.media.MediaPlayer;
import android.os.IBinder;
import android.os.PowerManager;

/**
 * Plays the adhan at prayer time as a real alarm, not a notification.
 *
 * How it beats silent mode: the audio is played with USAGE_ALARM, i.e. on the ALARM stream
 * (AudioManager.STREAM_ALARM). The ringer mode (silent/vibrate) does not silence the alarm
 * stream — the same stream the clock app uses. See docs/ADHAN.md for the honest
 * limits: Do Not Disturb CAN silence the alarm stream unless the app is allowed as a DND
 * exception, and some phones' battery optimization can delay the exact alarm that starts this.
 *
 * The clips come from the Salatuk adhan set bundled under assets/adhans/ (see AdhanPlan for the
 * layout). When a clip is missing, this falls back to RingService's beep so the prayer is never
 * silently missed. Stops after the last clip, after MAX_MS, or when the user presses stop/snooze
 * in AlarmActivity.
 *
 * Adapted from the 30 Nov 2026 data/salatuk-import version. Two changes: the default style is
 * now standard (AdhanPlan.DEFAULT_STYLE) instead of haramayn, and the prayer index is kept in
 * a field (prayerIndex) — the import version read a local `idx` inside foreground(), which
 * would not have compiled. start() now returns whether the service was actually started, so
 * the receiver can fall back to a notification when the start itself fails.
 */
public class AdhanService extends Service {

  static final String ACTION_START = "adhan_start", ACTION_STOP = "adhan_stop";
  static final long MAX_MS = 5 * 60 * 1000L;
  static final int NOTIF_ID = 78;

  private MediaPlayer player;
  private String[] playlist = new String[0];
  private int track = 0;
  private int prayerIndex = PrayerCalc.FAJR;
  private String what = "حان وقت الصلاة";
  private final android.os.Handler h = new android.os.Handler(android.os.Looper.getMainLooper());
  private final Runnable timeout = new Runnable() { public void run() { finish(); } };
  private SensorManager sensors;
  private SensorEventListener flipListener;
  private long faceDownSince = 0L;

  /** Start the adhan for a prayer (index from PrayerCalc). Returns false when adhan is disabled or the start failed. */
  static boolean start(Context c, int prayerIndex) {
    if (!Store.p(c).getBoolean("adhan_on", true)) return false;
    try {
      c.startForegroundService(new Intent(c, AdhanService.class).setAction(ACTION_START)
          .putExtra("i", prayerIndex));
      return true;
    } catch (Throwable refused) {
      // Android 12+ refuses a foreground-service start from the background. Swallowing this used to
      // mean the phone stayed silent at prayer time with no sign of an error; show the alarm as a
      // full-screen notification instead so the prayer still reaches the user.
      CrashLog.handled(c, refused);
      int i = Math.max(0, Math.min(PrayerTimes.NAMES.length - 1, prayerIndex));
      AlarmNotify.show(c, "حان وقت " + PrayerTimes.NAMES[i],
          "الإقامة بعد " + Math.max(1, Store.p(c).getInt("iqama_min", 10)) + " دقائق", true, i);
      return false;
    }
  }

  static void stop(Context c) {
    try { c.startService(new Intent(c, AdhanService.class).setAction(ACTION_STOP)); } catch (Throwable ignored) { }
  }

  public int onStartCommand(Intent in, int flags, int startId) {
    String a = in == null ? ACTION_START : String.valueOf(in.getAction());
    if (ACTION_STOP.equals(a)) { finish(); return START_NOT_STICKY; }
    int idx = in == null ? PrayerCalc.FAJR : in.getIntExtra("i", PrayerCalc.FAJR);
    if (idx < 0 || idx >= PrayerTimes.NAMES.length || idx == PrayerCalc.SUNRISE) idx = PrayerCalc.FAJR;
    prayerIndex = idx;
    what = "حان وقت " + PrayerTimes.NAMES[idx];
    String style = Store.p(this).getString("adhan_style", AdhanPlan.DEFAULT_STYLE);
    int voice = Store.p(this).getInt("adhan_voice", AdhanPlan.DEFAULT_VOICE);
    playlist = AdhanPlan.playlistFor(idx, style, voice);
    track = 0;
    foreground();
    h.removeCallbacks(timeout);
    h.postDelayed(timeout, MAX_MS);
    playNext();
    return START_STICKY;
  }

  private void foreground() {
    NotificationManager nm = getSystemService(NotificationManager.class);
    if (nm == null) return;
    try {
      nm.createNotificationChannel(new NotificationChannel("adhan", "الأذان", NotificationManager.IMPORTANCE_HIGH));
      Intent open = new Intent(this, AlarmActivity.class);
      open.putExtra("what", what).putExtra("detail", "اضغط لإيقاف الأذان");
      open.putExtra("adhan", true).putExtra("i", prayerIndex);
      open.putExtra("detail", "الإقامة بعد " + Math.max(1, Store.p(this).getInt("iqama_min", 10)) + " دقائق — اضغط لإيقاف الأذان");
      open.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
      PendingIntent full = PendingIntent.getActivity(this, NOTIF_ID, open,
          PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
      Intent stopIn = new Intent(this, AdhanService.class).setAction(ACTION_STOP);
      PendingIntent stopPi = PendingIntent.getService(this, NOTIF_ID + 1, stopIn,
          PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
      Notification n = new Notification.Builder(this, "adhan")
          .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
          .setContentTitle(what).setContentText("الأذان يُسمَع الآن — اضغط لإيقافه")
          .setFullScreenIntent(full, Store.p(this).getBoolean("adhan_fullscreen", true))
          .setContentIntent(full)
          .addAction(new Notification.Action.Builder(null, "إيقاف", stopPi).build())
          .setOngoing(true)
          .build();
      startForeground(NOTIF_ID, n);
    } catch (Throwable ignored) { }
  }

  private void playNext() {
    releasePlayer();
    if (track >= playlist.length) { finish(); return; }
    try {
      AssetFileDescriptor fd = getAssets().openFd(playlist[track]);
      MediaPlayer mp = new MediaPlayer();
      mp.setAudioAttributes(new AudioAttributes.Builder()
          .setUsage(AudioAttributes.USAGE_ALARM)
          .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
          .build());
      mp.setWakeMode(getApplicationContext(), PowerManager.PARTIAL_WAKE_LOCK);
      mp.setDataSource(fd.getFileDescriptor(), fd.getStartOffset(), fd.getLength());
      fd.close();
      mp.setOnCompletionListener(new MediaPlayer.OnCompletionListener() {
        public void onCompletion(MediaPlayer m) { track++; playNext(); }
      });
      mp.setOnErrorListener(new MediaPlayer.OnErrorListener() {
        public boolean onError(MediaPlayer m, int whatCode, int extra) { fallbackBeep(); return true; }
      });
      mp.prepare();
      player = mp;
      mp.start();
      startFlipWatch();
    } catch (Throwable e) {
      fallbackBeep();
    }
  }

  /** A clip is missing or unplayable: ring the built-in beep instead of staying silent. */
  private void fallbackBeep() {
    releasePlayer();
    try { RingService.start(this, what, "تعذّر تشغيل ملف الأذان — التنبيه البديل"); } catch (Throwable ignored) { }
    finish();
  }

  /**
   * Silence the adhan when the phone is flipped face-down, while it plays and only then. The
   * setting is "flip_silence" (on by default). No sensor is registered when the setting is off or
   * the device has no accelerometer, so nothing listens outside adhan playback.
   */
  private void startFlipWatch() {
    if (flipListener != null) return;
    try {
      if (!Store.p(this).getBoolean("flip_silence", true)) return;
      sensors = (SensorManager) getSystemService(SENSOR_SERVICE);
      if (sensors == null) return;
      Sensor acc = sensors.getDefaultSensor(Sensor.TYPE_ACCELEROMETER);
      if (acc == null) return;
      faceDownSince = 0L;
      flipListener = new SensorEventListener() {
        public void onSensorChanged(SensorEvent e) {
          float[] v = e.values;
          if (AdhanPlan.isFaceDown(v[0], v[1], v[2])) {
            if (faceDownSince == 0L) faceDownSince = System.currentTimeMillis();
            else if (System.currentTimeMillis() - faceDownSince >= AdhanPlan.FLIP_HOLD_MS) {
              stopFlipWatch();
              finish();
            }
          } else {
            faceDownSince = 0L;
          }
        }
        public void onAccuracyChanged(Sensor s, int accuracy) { }
      };
      sensors.registerListener(flipListener, acc, SensorManager.SENSOR_DELAY_NORMAL);
    } catch (Throwable ignored) { }
  }

  private void stopFlipWatch() {
    try { if (sensors != null && flipListener != null) sensors.unregisterListener(flipListener); } catch (Throwable ignored) { }
    sensors = null;
    flipListener = null;
    faceDownSince = 0L;
  }

  private void releasePlayer() {
    if (player != null) {
      try { player.stop(); } catch (Throwable ignored) { }
      try { player.release(); } catch (Throwable ignored) { }
      player = null;
    }
  }

  private void finish() {
    stopFlipWatch();
    h.removeCallbacksAndMessages(null);
    releasePlayer();
    try { stopForeground(true); } catch (Throwable ignored) { }
    stopSelf();
  }

  public void onDestroy() {
    stopFlipWatch();
    h.removeCallbacksAndMessages(null);
    releasePlayer();
    super.onDestroy();
  }

  public IBinder onBind(Intent i) { return null; }

}
