package com.abdullah.unlockpic;

import android.content.Context;

import java.util.HashMap;

/**
 * Reads the big packaged JSON assets once per process and hands every screen the same String.
 *
 * Each of these files used to be read again by every activity that opened, so the same 7.8 MB
 * sharh text could sit in memory three or four times at once (a String is two bytes per char).
 * One shared copy costs less and is what a mid-range phone can afford; the small files that are
 * parsed into objects already keep their own cache, so they are not listed here.
 */
public final class Assets {
  private static final String[] SHARED = {
      "hadith_sharh.json", "hadith_v2.json", "riyad_v1.json",
      "mutashabih_v1.json", "ayah_fawaid_v1.json", "word_meanings_v1.json",
  };

  private static final HashMap<String, String> CACHE = new HashMap<String, String>();

  private Assets() {}

  /** The asset text, shared across screens for the files in SHARED, read fresh otherwise. */
  public static String text(Context c, String name) {
    if (!shared(name)) return Store.asset(c, name);
    synchronized (CACHE) {
      String hit = CACHE.get(name);
      if (hit != null) return hit;
    }
    String read = Store.asset(c, name);
    // An empty answer is never cached, so a transient failure can be retried on the next open.
    if (read != null && read.length() > 2 && !"[]".equals(read)) {
      synchronized (CACHE) {
        CACHE.put(name, read);
      }
    }
    return read;
  }

  private static boolean shared(String name) {
    for (String s : SHARED) if (s.equals(name)) return true;
    return false;
  }
}
