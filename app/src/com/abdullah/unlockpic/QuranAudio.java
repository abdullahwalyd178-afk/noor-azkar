package com.abdullah.unlockpic;

import android.content.Context;
import android.media.AudioAttributes;
import android.media.MediaPlayer;
import android.widget.Toast;

/**
 * Recitation audio streamed per ayah (nothing is downloaded permanently, no key is used).
 *
 * Two reciters, switched from the mushaf screen or the word sheet (preference "quran_reciter"):
 * <ul>
 *   <li>مشاري العفاسي (default) — the free Islamic Network CDN, 128 kbps, one file per ayah by
 *       its global number (the original QuranAudio path, kept working).</li>
 *   <li>ياسر الدوسري — per-ayah files from everyayah.com, 128 kbps, names are the 6-digit
 *       surah+ayah (e.g. 002229.mp3). Verified reachable 2026-12-06.</li>
 * </ul>
 * Word-by-word highlighting: for Alafasy the packaged quran-align timings (AyahTimings, all 6,236
 * ayahs) drive the highlight from the player's position. For the other reciters in TB_Word's
 * timing columns (Husary, Minshawy, Abdulbasit, Sudais, Shaatree, Hani Rifai, Shuraym) the Wahy
 * start times are used. Yasser has NO timings in either source, so Yasser plays audio without
 * word highlighting; the sheet says so instead of faking it.
 */
public final class QuranAudio {
  public static final String SOURCE = "https://cdn.islamic.network/quran/audio/128/ar.alafasy/";
  public static final String YASSER_SOURCE = "https://everyayah.com/data/Yasser_Ad-Dussary_128kbps/";
  public static final String REC_YASSER = "yasser";
  public static final String REC_ALAFASY = "alafasy";
  private static MediaPlayer player;
  private static int current = -1;

  private QuranAudio() {}

  public static String url(int ayahIndex) { return SOURCE + (ayahIndex + 1) + ".mp3"; }

  /** Current reciter key ("alafasy" by default — the agreed default; Yasser stays selectable). */
  public static String reciter(Context c) {
    String r = Store.p(c).getString("quran_reciter", REC_ALAFASY);
    return REC_ALAFASY.equals(r) ? REC_ALAFASY : REC_YASSER;
  }

  public static void setReciter(Context c, String reciter) {
    Store.p(c).edit().putString("quran_reciter",
        REC_ALAFASY.equals(reciter) ? REC_ALAFASY : REC_YASSER).apply();
  }

  public static void toggleReciter(Context c) {
    setReciter(c, REC_ALAFASY.equals(reciter(c)) ? REC_YASSER : REC_ALAFASY);
  }

  public static String reciterLabel(Context c) {
    return REC_ALAFASY.equals(reciter(c)) ? "مشاري العفاسي" : "ياسر الدوسري";
  }

  public static int playing() { return current; }

  /** Global ayah index (0-based) currently playing, or -1. */
  public static int playingAyah() { return current; }

  /** Current playback position in milliseconds, or -1 when nothing is playing. */
  public static int position() {
    try {
      return player == null ? -1 : player.getCurrentPosition();
    } catch (Throwable e) {
      return -1;
    }
  }

  public static void stop() {
    try { if (player != null) { player.stop(); player.release(); } } catch (Throwable ignored) { }
    player = null;
    current = -1;
  }

  /** Plays one ayah (index in the mushaf order) and calls `after` when it finishes. */
  public static void play(final Context c, int ayahIndex, final Runnable after) {
    try {
      QuranIndex q = QuranWordInfo.quranIndex(c);
      if (q != null && ayahIndex >= 0 && ayahIndex < q.count) {
        playAyah(c, q.surah[ayahIndex], q.ayah[ayahIndex], after);
        return;
      }
    } catch (Throwable ignored) {
    }
    playUrl(c, url(ayahIndex), ayahIndex, after);
  }

  /** Plays one ayah (surah + ayah) with the current reciter and calls `after` when it finishes. */
  public static void playAyah(final Context c, final int surah, final int ayah, final Runnable after) {
    int ayahIndex = -1;
    try {
      QuranIndex q = QuranWordInfo.quranIndex(c);
      if (q != null) ayahIndex = q.indexOf(surah, ayah);
    } catch (Throwable ignored) {
    }
    if (ayahIndex < 0) {
      Toast.makeText(c, "تعذّر تحديد الآية", Toast.LENGTH_SHORT).show();
      return;
    }
    String url;
    if (REC_ALAFASY.equals(reciter(c))) {
      url = url(ayahIndex);
    } else {
      url = YASSER_SOURCE + String.format(java.util.Locale.US, "%03d%03d", surah, ayah) + ".mp3";
    }
    playUrl(c, url, ayahIndex, after);
  }

  private static void playUrl(final Context c, final String url, final int ayahIndex, final Runnable after) {
    stop();
    try {
      player = new MediaPlayer();
      player.setAudioAttributes(new AudioAttributes.Builder()
          .setUsage(AudioAttributes.USAGE_MEDIA)
          .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH).build());
      player.setDataSource(url);
      current = ayahIndex;
      player.setOnPreparedListener(mp -> { if (mp != player) return; try { mp.start(); } catch (Throwable ignored) { stop(); } });
      player.setOnCompletionListener(mp -> { if (mp != player) return; stop(); if (after != null) after.run(); });
      player.setOnErrorListener((mp, what, extra) -> {
        if (mp != player) return true;
        stop();
        Toast.makeText(c, "تعذّر تشغيل التلاوة (اتأكد من الإنترنت)", Toast.LENGTH_SHORT).show();
        return true;
      });
      player.prepareAsync();
    } catch (Throwable e) {
      stop();
      Toast.makeText(c, "تعذّر تشغيل التلاوة (اتأكد من الإنترنت)", Toast.LENGTH_SHORT).show();
    }
  }
}
