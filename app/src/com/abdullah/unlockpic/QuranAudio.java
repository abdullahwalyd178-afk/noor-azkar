package com.abdullah.unlockpic;

import android.content.Context;
import android.media.AudioAttributes;
import android.media.MediaPlayer;
import android.widget.Toast;

/**
 * Recitation audio streamed from the free Islamic Network CDN (Mishary al-Afasy, 128 kbps), one file per ayah.
 * Needs the network; nothing is downloaded permanently and no key is used.
 */
public final class QuranAudio {
  public static final String SOURCE = "https://cdn.islamic.network/quran/audio/128/ar.alafasy/";
  private static MediaPlayer player;
  private static int current = -1;

  private QuranAudio() {}

  public static String url(int ayahIndex) { return SOURCE + (ayahIndex + 1) + ".mp3"; }

  public static int playing() { return current; }

  public static void stop() {
    try { if (player != null) { player.stop(); player.release(); } } catch (Throwable ignored) { }
    player = null;
    current = -1;
  }

  /** Plays one ayah (index in the mushaf order) and calls `after` when it finishes. */
  public static void play(final Context c, int ayahIndex, final Runnable after) {
    stop();
    try {
      player = new MediaPlayer();
      player.setAudioAttributes(new AudioAttributes.Builder()
          .setUsage(AudioAttributes.USAGE_MEDIA)
          .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH).build());
      player.setDataSource(url(ayahIndex));
      current = ayahIndex;
      player.setOnPreparedListener(mp -> { try { mp.start(); } catch (Throwable ignored) { } });
      player.setOnCompletionListener(mp -> { current = -1; if (after != null) after.run(); });
      player.setOnErrorListener((mp, what, extra) -> {
        current = -1;
        Toast.makeText(c, "تعذّر تشغيل التلاوة (اتأكد من الإنترنت)", Toast.LENGTH_SHORT).show();
        return true;
      });
      player.prepareAsync();
    } catch (Throwable e) {
      current = -1;
      Toast.makeText(c, "تعذّر تشغيل التلاوة (اتأكد من الإنترنت)", Toast.LENGTH_SHORT).show();
    }
  }
}

