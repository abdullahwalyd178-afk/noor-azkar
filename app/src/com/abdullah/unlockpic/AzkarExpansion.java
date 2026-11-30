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
