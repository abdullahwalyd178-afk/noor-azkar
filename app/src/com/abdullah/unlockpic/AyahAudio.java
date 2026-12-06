package com.abdullah.unlockpic;

import android.content.Context;
import android.media.AudioAttributes;
import android.media.MediaPlayer;
import android.widget.Toast;

import java.util.List;

/** Streams ayah recitation from everyayah.com (free, no key) and can continue through a list of ayahs. */
public final class AyahAudio {
  private static MediaPlayer player;
  private static boolean active;
  private AyahAudio() {}

  public interface Listener { void onAyah(int sura, int ayah); void onDone(); }

  public static boolean isPlaying() { return active; }

  public static void stop() {
    active = false;
    try { if (player != null) { player.stop(); player.release(); } } catch (Throwable ignored) { }
    player = null;
  }

  /** Play ayahs[i..] one after another; each item is {sura, ayah}. */
  public static void playList(final Context c, final List<int[]> ayahs, final int i, final Listener l) {
    stop();
    QuranAudio.stop();
    if (ayahs == null || i < 0 || i >= ayahs.size()) return;
    active = true;
    next(c.getApplicationContext(), ayahs, i, l);
  }

  private static void next(final Context c, final List<int[]> ayahs, final int i, final Listener l) {
    if (!active) return;
    if (i >= ayahs.size()) { active = false; if (l != null) l.onDone(); return; }
    final int[] a = ayahs.get(i);
    try {
      try { if (player != null) player.release(); } catch (Throwable ignored) { }
      player = new MediaPlayer();
      player.setAudioAttributes(new AudioAttributes.Builder()
          .setUsage(AudioAttributes.USAGE_MEDIA).setContentType(AudioAttributes.CONTENT_TYPE_SPEECH).build());
      player.setDataSource(MushafStore.audioUrl(c, a[0], a[1]));
      player.setOnPreparedListener(mp -> { if (mp != player) return; if (active) { try { mp.start(); } catch (Throwable ignored) { } if (l != null) l.onAyah(a[0], a[1]); } });
      player.setOnCompletionListener(mp -> { if (mp == player && active) next(c, ayahs, i + 1, l); });
      player.setOnErrorListener((mp, w, e) -> {
        if (mp != player) return true;
        stop();
        Toast.makeText(c, "تعذّر تشغيل التلاوة (اتأكد من الإنترنت)", Toast.LENGTH_SHORT).show();
        if (l != null) l.onDone();
        return true;
      });
      player.prepareAsync();
    } catch (Throwable e) {
      active = false;
      Toast.makeText(c, "تعذّر تشغيل التلاوة (اتأكد من الإنترنت)", Toast.LENGTH_SHORT).show();
      if (l != null) l.onDone();
    }
  }
}
