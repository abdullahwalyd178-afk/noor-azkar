package com.abdullah.unlockpic;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Keyword search over the Riyad as-Salihin text the app ships.
 * Pure Java (no Android types) so the desktop tests can run it. It never rewrites or summarises a
 * hadith: it only decides which stored passages contain the words of the query.
 */
public final class RiyadSearch {
  private RiyadSearch() {}

  /** Diacritics, tatweel and bidi marks out; hamza, ya and ta-marbuta folded. Same rules as AskSearch. */
  public static String norm(String value) {
    if (value == null) return "";
    return value.toLowerCase(Locale.ROOT)
        .replaceAll("[\\u0610-\\u061A\\u064B-\\u065F\\u0670\\u06D6-\\u06ED\\u0640\\u200B-\\u200F\\uFEFF]", "")
        .replace('أ', 'ا').replace('إ', 'ا').replace('آ', 'ا').replace('ٱ', 'ا')
        .replace('ى', 'ي').replace('ة', 'ه').replace('ؤ', 'و').replace('ئ', 'ي')
        .replaceAll("\\s+", " ").trim();
  }

  /** The words of the query worth matching: 2+ letters, no repeats, at most 8. */
  public static List<String> words(String query) {
    List<String> out = new ArrayList<>();
    for (String w : norm(query).split(" ")) {
      if (w.length() < 2 || out.contains(w)) continue;
      out.add(w);
      if (out.size() == 8) break;
    }
    return out;
  }

  /** A hadith matches when every query word appears somewhere in its normalised text. */
  public static boolean matches(String text, String query) {
    List<String> ws = words(query);
    if (ws.isEmpty()) return false;
    String hay = norm(text);
    for (String w : ws) if (!hay.contains(w)) return false;
    return true;
  }

  /** Higher is better: the whole phrase first, then the number of query words that occur. */
  public static int score(String text, String query) {
    if (!matches(text, query)) return 0;
    String hay = norm(text);
    int s = 1;
    String phrase = norm(query);
    if (phrase.length() > 2) {
      int at = hay.indexOf(phrase);
      while (at >= 0) { s += 10; at = hay.indexOf(phrase, at + 1); }
    }
    for (String w : words(query)) {
      int at = hay.indexOf(w);
      while (at >= 0) { s += 1; at = hay.indexOf(w, at + 1); }
    }
    return s;
  }
}

