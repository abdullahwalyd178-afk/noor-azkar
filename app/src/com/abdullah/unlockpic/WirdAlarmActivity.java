package com.abdullah.unlockpic;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.drawable.GradientDrawable;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.media.AudioAttributes;
import android.media.AudioManager;
import android.media.Ringtone;
import android.media.RingtoneManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.speech.tts.TextToSpeech;
import android.view.Gravity;
import android.view.View;
import android.view.WindowManager;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.Locale;

/**
 * The wird reminder screen: a full-screen, calm reminder that opens from the reminder notification
 * with the verse read aloud on the alarm stream (so silent mode does not hide it). The frame is a
 * thin gold ornament, the verse sits in the middle in the page face, and the two actions are the
 * green "افتح الورد" and the quiet "أجّله". Turning the phone face down stops the voice and closes
 * the screen, which counts as a postponement, not as finishing the portion.
 */
public class WirdAlarmActivity extends Activity implements SensorEventListener {
  /** The nine verses the owner picked for this screen, verbatim. */
  static final String[] VERSES = {
      "وَلَقَدْ يَسَّرْنَا الْقُرْآنَ لِلذِّكْرِ فَهَلْ مِن مُّدَّكِرٍ",
      "فَاقْرَءُوا مَا تَيَسَّرَ مِنَ الْقُرْآنِ",
      "أَلَا بِذِكْرِ اللَّهِ تَطْمَئِنُّ الْقُلُوبُ",
      "إِنَّ هَٰذَا الْقُرْآنَ يَهْدِي لِلَّتِي هِيَ أَقْوَمُ",
      "وَنُنَزِّلُ مِنَ الْقُرْآنِ مَا هُوَ شِفَاءٌ وَرَحْمَةٌ لِّلْمُؤْمِنِينَ",
      "وَقَالَ الرَّسُولُ يَا رَبِّ إِنَّ قَوْمِي اتَّخَذُوا هَٰذَا الْقُرْآنَ مَهْجُورًا",
      "أَلَمْ يَأْنِ لِلَّذِينَ آمَنُوا أَن تَخْشَعَ قُلُوبُهُمْ لِذِكْرِ اللَّهِ وَمَا نَزَلَ مِنَ الْحَقِّ",
      "وَاتْلُ مَا أُوحِيَ إِلَيْكَ مِن كِتَابِ رَبِّكَ",
      "إِنَّا نَحْنُ نَزَّلْنَا الذِّكْرَ وَإِنَّا لَهُ لَحَافِظُونَ"
  };
  static final String[] REFS = {
      "القمر ١٧", "المزمل ٢٠", "الرعد ٢٨", "الإسراء ٩", "الإسراء ٨٢",
      "الفرقان ٣٠", "الحديد ١٦", "الكهف ٢٧", "الحجر ٩"
  };

  private TextToSpeech tts;
  private Ringtone fallback;
  private AudioManager am;
  private int savedAlarmVolume = -1;
  private final AudioManager.OnAudioFocusChangeListener focus = change -> { };
  private android.media.AudioFocusRequest focusRequest;
  private SensorManager sensors;
  private long flippedAt = 0;
  private boolean stopped;
  private QuranIndex qi;
  private Khatma khatma;

  protected void onCreate(Bundle b) {
    super.onCreate(b);
    MushafSkin.apply(this);
    if (Build.VERSION.SDK_INT >= 27) {
      setShowWhenLocked(true);
      setTurnScreenOn(true);
    }
    getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON
        | WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON
        | WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED);
    try { qi = QuranIndex.parse(Store.asset(this, "quran_uthmani.txt")); } catch (Exception e) { qi = null; }
    khatma = Khatma.active(this);
    build();
    startSound();
    startFlipSensor();
  }

  /** The verse for today: it walks the list by day, so the same verse never repeats back to back. */
  static int verseFor(String day) {
    // Walk the list by whole days so the same verse never comes twice in a row.
    try {
      java.text.SimpleDateFormat f = new java.text.SimpleDateFormat("yyyy-MM-dd", Locale.US);
      java.util.Date d = f.parse(day);
      long epochDay = d.getTime() / 86400000L;
      return (int) (((epochDay % VERSES.length) + VERSES.length) % VERSES.length);
    } catch (Exception e) {
      return 0;
    }
  }

  private void build() {
    LinearLayout root = new LinearLayout(this);
    root.setOrientation(LinearLayout.VERTICAL);
    root.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
    root.setGravity(Gravity.CENTER_HORIZONTAL);
    GradientDrawable bg = new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,
        new int[]{MushafSkin.PAPER, MushafSkin.CARD, MushafSkin.PAPER});
    root.setBackground(bg);
    int pad = Store.dp(this, 22);
    root.setPadding(pad, Store.dp(this, 40), pad, Store.dp(this, 28));

    // Header: small app mark, the plan's name in olive, then the line that names the reminder.
    TextView mark = MushafSkin.tv(this, "☾", 20, MushafSkin.GREEN, false);
    mark.setGravity(Gravity.CENTER);
    root.addView(mark);
    String name = khatma == null ? "ختمتي" : khatma.name;
    TextView plan = MushafSkin.tv(this, name, 12, MushafSkin.GREEN2, true);
    plan.setGravity(Gravity.CENTER);
    plan.setPadding(0, Store.dp(this, 6), 0, 0);
    root.addView(plan);
    TextView kicker = MushafSkin.tv(this, "تذكير الورد", 12, MushafSkin.MUTED, false);
    kicker.setGravity(Gravity.CENTER);
    kicker.setPadding(0, Store.dp(this, 2), 0, 0);
    root.addView(kicker);

    // The verse inside a thin gold frame, with room to breathe.
    LinearLayout frame = new LinearLayout(this);
    frame.setOrientation(LinearLayout.VERTICAL);
    frame.setGravity(Gravity.CENTER);
    frame.setBackground(new Ornament(this));
    frame.setPadding(Store.dp(this, 20), Store.dp(this, 30), Store.dp(this, 20), Store.dp(this, 30));
    int idx = verseFor(Khatma.today());
    TextView verse = MushafSkin.tv(this, VERSES[idx], 28, MushafSkin.INK, false);
    android.graphics.Typeface naskh = MushafSkin.naskh();
    if (naskh != null) verse.setTypeface(naskh);
    verse.setGravity(Gravity.CENTER);
    verse.setLineSpacing(0, 1.8f);
    frame.addView(verse);
    TextView ref = MushafSkin.tv(this, REFS[idx], 12, MushafSkin.GREEN2, true);
    ref.setGravity(Gravity.CENTER);
    ref.setPadding(0, Store.dp(this, 12), 0, 0);
    frame.addView(ref);
    LinearLayout.LayoutParams fl = MushafSkin.lp(-1, 0, 1f);
    fl.topMargin = Store.dp(this, 18);
    fl.bottomMargin = Store.dp(this, 18);
    root.addView(frame, fl);

    // Today's portion badge.
    if (khatma != null && qi != null) {
      int[] portion = khatma.portion(qi, Khatma.today());
      String where = qi.surahName[qi.surah[portion[0]]] + " " + qi.ayah[portion[0]];
      TextView badge = MushafSkin.pill(this, "وردك النهاردة: " + where, MushafSkin.MINT, MushafSkin.GREEN, 13);
      badge.setGravity(Gravity.CENTER);
      LinearLayout.LayoutParams bl = MushafSkin.lp(-2, -2, 0f);
      bl.bottomMargin = Store.dp(this, 14);
      root.addView(badge, bl);
    }

    TextView open = MushafSkin.tv(this, "افتح الورد", 17, MushafSkin.CARD, true);
    open.setGravity(Gravity.CENTER);
    open.setBackground(Store.box(MushafSkin.GREEN, 22, this, 0, 0));
    open.setPadding(0, Store.dp(this, 15), 0, Store.dp(this, 15));
    open.setOnClickListener(v -> {
      stopSound();
      Intent it = new Intent(this, MushafActivity.class);
      if (khatma != null && qi != null) {
        int[] portion = khatma.portion(qi, Khatma.today());
        it.putExtra("surah", qi.surah[portion[0]]);
        it.putExtra("ayah", qi.ayah[portion[0]]);
      }
      it.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
      startActivity(it);
      finish();
    });
    root.addView(open, MushafSkin.lp(-1, -2, 0f));

    TextView later = MushafSkin.tv(this, "أجّله", 14, MushafSkin.MUTED, false);
    later.setGravity(Gravity.CENTER);
    later.setPadding(0, Store.dp(this, 14), 0, 0);
    later.setOnClickListener(v -> {
      stopSound();
      finish();
    });
    root.addView(later);

    setContentView(root);

    // Calm entrance: the whole screen fades and settles, the verse drops a few dp.
    root.setAlpha(0f);
    root.setScaleX(0.97f);
    root.setScaleY(0.97f);
    root.animate().alpha(1f).scaleX(1f).scaleY(1f).setDuration(300).start();
    frame.setTranslationY(-Store.dp(this, 16));
    frame.animate().translationY(0f).setDuration(300).setStartDelay(80).start();
  }

  // ---- sound ----

  private AudioAttributes alarmAttrs() {
    return new AudioAttributes.Builder()
        .setUsage(AudioAttributes.USAGE_ALARM)
        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
        .build();
  }

  private void startSound() {
    am = (AudioManager) getSystemService(AUDIO_SERVICE);
    if (am != null) {
      savedAlarmVolume = am.getStreamVolume(AudioManager.STREAM_ALARM);
      if (savedAlarmVolume == 0) {
        am.setStreamVolume(AudioManager.STREAM_ALARM, Math.max(1, am.getStreamMaxVolume(AudioManager.STREAM_ALARM) / 2), 0);
      }
      if (Build.VERSION.SDK_INT >= 26) {
        focusRequest = new android.media.AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT)
            .setAudioAttributes(alarmAttrs()).build();
        am.requestAudioFocus(focusRequest);
      } else {
        am.requestAudioFocus(focus, AudioManager.STREAM_ALARM, AudioManager.AUDIOFOCUS_GAIN_TRANSIENT);
      }
    }
    tts = new TextToSpeech(this, status -> {
      if (status != TextToSpeech.SUCCESS) { fallbackTone(); return; }
      int ok = tts.setLanguage(new Locale("ar"));
      if (ok == TextToSpeech.LANG_MISSING_DATA || ok == TextToSpeech.LANG_NOT_SUPPORTED) {
        fallbackTone();
        return;
      }
      tts.setSpeechRate(0.92f);
      speakVerse();
    });
  }

  private void speakVerse() {
    if (tts == null || stopped) return;
    if (Build.VERSION.SDK_INT >= 21) tts.setAudioAttributes(alarmAttrs());
    int idx = verseFor(Khatma.today());
    tts.speak(VERSES[idx], TextToSpeech.QUEUE_FLUSH, null, "wird");
  }

  /** No Arabic voice on the device: the alarm tone still sounds, and the screen stays open. */
  private void fallbackTone() {
    if (stopped) return;
    Uri uri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM);
    if (uri == null) uri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION);
    fallback = RingtoneManager.getRingtone(this, uri);
    if (fallback != null) {
      if (Build.VERSION.SDK_INT >= 21) fallback.setAudioAttributes(alarmAttrs());
      fallback.play();
    }
  }

  private void stopSound() {
    stopped = true;
    try { if (tts != null) { tts.stop(); tts.shutdown(); } } catch (Exception ignored) { }
    tts = null;
    try { if (fallback != null && fallback.isPlaying()) fallback.stop(); } catch (Exception ignored) { }
    fallback = null;
    if (am != null) {
      try {
        if (Build.VERSION.SDK_INT >= 26 && focusRequest != null) am.abandonAudioFocusRequest(focusRequest);
        else am.abandonAudioFocus(focus);
      } catch (Exception ignored) { }
      if (savedAlarmVolume >= 0) {
        try { am.setStreamVolume(AudioManager.STREAM_ALARM, savedAlarmVolume, 0); } catch (Exception ignored) { }
      }
    }
  }

  // ---- flip to stop ----

  private void startFlipSensor() {
    sensors = (SensorManager) getSystemService(SENSOR_SERVICE);
    if (sensors == null) return;
    Sensor accel = sensors.getDefaultSensor(Sensor.TYPE_ACCELEROMETER);
    if (accel != null) sensors.registerListener(this, accel, SensorManager.SENSOR_DELAY_NORMAL);
  }

  public void onSensorChanged(SensorEvent e) {
    if (e.sensor.getType() != Sensor.TYPE_ACCELEROMETER) return;
    float z = e.values[2];
    if (z < -8.5f) {
      if (flippedAt == 0) flippedAt = System.currentTimeMillis();
      else if (System.currentTimeMillis() - flippedAt > 500) {
        stopSound();
        finish();
      }
    } else {
      flippedAt = 0;
    }
  }

  public void onAccuracyChanged(Sensor s, int a) { }

  protected void onPause() {
    super.onPause();
    // Leaving the screen by any route stops the voice; the portion stays unfinished.
    stopSound();
  }

  protected void onDestroy() {
    super.onDestroy();
    stopSound();
    if (sensors != null) sensors.unregisterListener(this);
  }

  /** Thin gold frame with a small diamond at each corner. */
  private static final class Ornament extends android.graphics.drawable.Drawable {
    private final Paint line = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint diamond = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final float stroke, radius, gap, mark;

    Ornament(Activity a) {
      stroke = Math.max(1f, Store.dp(a, 1));
      radius = Store.dp(a, 18);
      gap = Store.dp(a, 5);
      mark = Store.dp(a, 4);
      line.setStyle(Paint.Style.STROKE);
      line.setStrokeWidth(stroke);
      line.setColor(MushafSkin.GOLD);
      diamond.setColor(MushafSkin.GOLD);
    }

    public void draw(Canvas cv) {
      RectF r = new RectF(getBounds());
      r.inset(stroke, stroke);
      cv.drawRoundRect(r, radius, radius, line);
      RectF inner = new RectF(r);
      inner.inset(gap, gap);
      cv.drawRoundRect(inner, Math.max(2f, radius - gap), Math.max(2f, radius - gap), line);
      // Small diamonds at the four corners.
      float[][] corners = {{r.left, r.top}, {r.right, r.top}, {r.left, r.bottom}, {r.right, r.bottom}};
      for (float[] c : corners) {
        android.graphics.Path p = new android.graphics.Path();
        p.moveTo(c[0], c[1] - mark);
        p.lineTo(c[0] + mark, c[1]);
        p.lineTo(c[0], c[1] + mark);
        p.lineTo(c[0] - mark, c[1]);
        p.close();
        cv.drawPath(p, diamond);
      }
    }

    public void setAlpha(int a) { }
    public void setColorFilter(android.graphics.ColorFilter f) { }
    public int getOpacity() { return android.graphics.PixelFormat.TRANSLUCENT; }
  }
}
