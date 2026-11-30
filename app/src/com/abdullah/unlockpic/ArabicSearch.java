package com.abdullah.unlockpic;

import java.util.Locale;

/** Shared Arabic normalization and substring matching for local content search. */
final class ArabicSearch {
  private ArabicSearch() {}

  static String normalize(String value) {
    if (value == null) return "";
    return value.toLowerCase(Locale.ROOT)
        .replaceAll("[\\u0610-\\u061A\\u064B-\\u065F\\u0670\\u06D6-\\u06ED\\u0640\\u200B-\\u200F\\uFEFF]", "")
        .replace('أ', 'ا').replace('إ', 'ا').replace('آ', 'ا').replace('ٱ', 'ا')
        .replace('ى', 'ي').replace('ة', 'ه').replace('ؤ', 'و').replace('ئ', 'ي')
        .replaceAll("\\s+", " ").trim();
  }

  static boolean contains(String query, String content) {
    String normalizedQuery = normalize(query);
    return normalizedQuery.isEmpty() || normalize(content).contains(normalizedQuery);
  }
}

