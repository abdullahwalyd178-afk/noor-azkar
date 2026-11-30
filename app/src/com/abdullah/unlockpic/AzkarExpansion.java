package com.abdullah.unlockpic;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Pure-Java expansion of enabled azkar; kept independent of Android for regression testing. */
final class AzkarExpansion {
  static final class Entry {
    final String text;
    final boolean enabled;
    final int count;

    Entry(String text, boolean enabled, int count) {
      this.text = text;
      this.enabled = enabled;
      this.count = count;
    }
  }

  private AzkarExpansion() {}

  /** Removes tashkeel/tatweel and unifies alef forms so prefixes can be compared. */
  static String plain(String v) {
    if (v == null) return "";
    return v.replaceAll("[\\u0610-\\u061A\\u064B-\\u065F\\u0670\\u06D6-\\u06ED\\u0640]", "")
        .replace('\u0623', '\u0627').replace('\u0625', '\u0627').replace('\u0622', '\u0627')
        .replaceAll("\\s+", " ").trim();
  }

  /**
   * Display category only (never changes any text): a built-in item is a dua (supplication) when it
   * starts with a supplication opener, otherwise it is a dhikr. The wording is not altered.
   */
  static boolean isDua(String text) {
    String t = plain(text);
    String[] openers = {"اللهم", "رب ", "ربنا", "يا مقلب", "لا اله الا انت سبحانك"};
    for (String o : openers) if (t.startsWith(o)) return true;
    return false;
  }

  static List<String> expand(List<Entry> entries) {
    if (entries == null || entries.isEmpty()) return Collections.emptyList();
    List<String> result = new ArrayList<String>();
    for (Entry entry : entries) {
      if (entry == null || !entry.enabled || entry.text == null) continue;
      String text = entry.text.trim();
      if (text.length() == 0) continue;
      int count = Math.max(1, Math.min(50, entry.count));
      for (int i = 0; i < count; i++) result.add(text);
    }
    return result;
  }
}

