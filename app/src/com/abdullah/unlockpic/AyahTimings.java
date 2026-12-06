package com.abdullah.unlockpic;

import android.content.Context;
import android.util.JsonReader;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.zip.GZIPInputStream;

/**
 * Word-by-word timings for the Alafasy recitation, from the cpfair/quran-align dataset
 * (all 6,236 ayahs), packaged at assets/quran/timings/alafasy-word-timings.json.gz.
 *
 * Shape of one entry: {"surah":4,"ayah":78,"segments":[[startWord,endWord,startMs,endMs],...]}
 * where the word range is half-open and zero-based and the times are milliseconds from the start
 * of that ayah's own audio file.
 *
 * The rules this class enforces, because the raw file does not:
 * <ul>
 *   <li>The array in the file is not sorted by ayah, so the file is read whole and matched by key
 *       (surah * 1000 + ayah); the answer never depends on position in the array.</li>
 *   <li>Segments are sorted by start time before use (a few ayahs list them out of order).</li>
 *   <li>Zero-length or reversed intervals (endMs &lt;= startMs) are dropped, so the caller falls
 *       back to ayah-level highlighting for them.</li>
 *   <li>Nothing is loaded all at once: the gzip stream is parsed with JsonReader and only the
 *       requested ayah is kept. The last few ayahs stay in a small LRU cache because the player
 *       asks again while an ayah is reciting.</li>
 * </ul>
 */
public final class AyahTimings {
  public static final String ASSET = "quran/timings/alafasy-word-timings.json.gz";

  /** One stretch of an ayah's audio: half-open word range [startWord, endWord) and [startMs, endMs). */
  public static final class Segment {
    public final int startWord, endWord, startMs, endMs;

    Segment(int startWord, int endWord, int startMs, int endMs) {
      this.startWord = startWord;
      this.endWord = endWord;
      this.startMs = startMs;
      this.endMs = endMs;
    }

    public int wordCount() { return endWord - startWord; }
  }

  private static final int CACHE_SIZE = 16;
  private static final Map<Integer, List<Segment>> CACHE =
      new LinkedHashMap<Integer, List<Segment>>(CACHE_SIZE, 0.75f, true) {
        protected boolean removeEldestEntry(Map.Entry<Integer, List<Segment>> eldest) {
          return size() > CACHE_SIZE;
        }
      };

  private AyahTimings() {}

  /** The ayah's timed segments, sorted by start time, with unusable intervals removed. */
  public static List<Segment> forAyah(Context c, int sura, int ayah) {
    int key = sura * 1000 + ayah;
    synchronized (CACHE) {
      List<Segment> hit = CACHE.get(key);
      if (hit != null) return hit;
    }
    List<Segment> found = read(c, sura, ayah);
    synchronized (CACHE) {
      CACHE.put(key, found);
    }
    return found;
  }

  /** True when the packaged timings file can be opened. */
  public static boolean available(Context c) {
    try {
      InputStream in = c.getAssets().open(ASSET);
      in.close();
      return true;
    } catch (Throwable e) {
      return false;
    }
  }

  private static List<Segment> read(Context c, int sura, int ayah) {
    List<Segment> out = new ArrayList<Segment>();
    InputStream raw = null;
    JsonReader reader = null;
    try {
      raw = c.getAssets().open(ASSET);
      reader = new JsonReader(new InputStreamReader(new GZIPInputStream(raw), "UTF-8"));
      reader.beginArray();
      while (reader.hasNext()) {
        int s = -1, a = -1;
        List<Segment> segments = new ArrayList<Segment>();
        reader.beginObject();
        while (reader.hasNext()) {
          String name = reader.nextName();
          if ("surah".equals(name)) s = reader.nextInt();
          else if ("ayah".equals(name)) a = reader.nextInt();
          else if ("segments".equals(name)) readSegments(reader, segments);
          else reader.skipValue();
        }
        reader.endObject();
        if (s == sura && a == ayah) {
          out = clean(segments);
          break;
        }
      }
      reader.endArray();
    } catch (Throwable e) {
      out = new ArrayList<Segment>();
    } finally {
      try { if (reader != null) reader.close(); } catch (Throwable ignored) { }
      try { if (raw != null) raw.close(); } catch (Throwable ignored) { }
    }
    return out;
  }

  private static void readSegments(JsonReader reader, List<Segment> into) {
    try {
      reader.beginArray();
      while (reader.hasNext()) {
        reader.beginArray();
        int sw = reader.nextInt(), ew = reader.nextInt(), sMs = reader.nextInt(), eMs = reader.nextInt();
        while (reader.hasNext()) reader.skipValue();
        reader.endArray();
        into.add(new Segment(sw, ew, sMs, eMs));
      }
      reader.endArray();
    } catch (Throwable ignored) {
      // A malformed segment list leaves whatever was read so far; the caller fails safe.
    }
  }

  /** Sorts by start time and drops intervals that cannot be used for highlighting. */
  private static List<Segment> clean(List<Segment> segments) {
    List<Segment> kept = new ArrayList<Segment>();
    for (Segment s : segments) {
      if (s.endMs <= s.startMs) continue;
      if (s.endWord <= s.startWord) continue;
      kept.add(s);
    }
    Collections.sort(kept, new Comparator<Segment>() {
      public int compare(Segment a, Segment b) { return a.startMs - b.startMs; }
    });
    return kept;
  }

  /**
   * The word ids to highlight at a playback position, mapped through the ayah's ordered word ids.
   * Returns an empty array when the position falls in no segment, or when the segment's word range
   * does not fit the ayah's words (the range is dropped, never shifted onto other words).
   */
  public static int[] wordIdsAt(List<Segment> segments, List<Integer> orderedWordIds, int positionMs) {
    if (segments == null || orderedWordIds == null || orderedWordIds.isEmpty()) return new int[0];
    for (Segment s : segments) {
      if (positionMs < s.startMs || positionMs >= s.endMs) continue;
      if (s.startWord < 0 || s.endWord > orderedWordIds.size()) return new int[0];
      int[] ids = new int[s.wordCount()];
      for (int i = 0; i < ids.length; i++) ids[i] = orderedWordIds.get(s.startWord + i);
      return ids;
    }
    return new int[0];
  }

  /** True when the segment's word range fits the ayah, used to drop bad rows before playback. */
  public static boolean fits(Segment s, int wordCount) {
    return s != null && s.startWord >= 0 && s.endWord <= wordCount && s.endWord > s.startWord;
  }
}
