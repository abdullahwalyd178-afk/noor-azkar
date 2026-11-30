package com.abdullah.unlockpic;

import java.util.Arrays;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.Locale;
import java.util.Set;

/**
 * Question search over the azkar and hadith text the app already ships.
 * Offline and deterministic: it ranks existing passages and never writes an answer of its own,
 * so the screen can only show what the bundled, sourced text says.
 */
public final class AskSearch {
  private AskSearch() {}

  /** Words that carry the question rather than the topic. Stored already normalized (ة→ه، ى→ي، أإآ→ا). */
  static final String[] STOP = {
    "هل", "ما", "ماذا", "لماذا", "كيف", "متي", "اين", "من", "عن", "في", "علي", "الي", "مع", "او", "ثم", "لكن",
    "ان", "انه", "كان", "يكون", "هذا", "هذه", "ذلك", "تلك", "هو", "هي", "انا", "انت", "نحن", "هم", "الذي", "التي",
    "يا", "ايها", "ابحث", "دور", "حكم", "حكمه", "يجوز", "جائز", "افعل", "اعمل", "اقرا", "اذكر", "لي", "قد", "لقد",
    "كل", "بعض", "ايه", "اي", "شي", "شيء", "اذا", "عندي", "عند", "ممكن", "ازاي", "ايه", "فيه", "فيها"
  };

  /** Diacritics, tatweel and bidi marks out; hamza, ya and ta-marbuta folded. Same rules as Store.normArabic. */
  static String norm(String value) {
    if (value == null) return "";
    return value.toLowerCase(Locale.ROOT)
        .replaceAll("[\\u0610-\\u061A\\u064B-\\u065F\\u0670\\u06D6-\\u06ED\\u0640\\u200B-\\u200F\\uFEFF]", "")
        .replace('أ', 'ا').replace('إ', 'ا').replace('آ', 'ا').replace('ٱ', 'ا')
        .replace('ى', 'ي').replace('ة', 'ه').replace('ؤ', 'و').replace('ئ', 'ي')
        .replaceAll("\\s+", " ").trim();
  }

  /** The words of the question that carry the topic: 3+ letters, stopwords dropped, no repeats, at most 8. */
  static String[] tokens(String question) {
    Set<String> stop = new HashSet<String>(Arrays.asList(STOP));
    Set<String> out = new LinkedHashSet<String>();
    for (String t : norm(question).split("[^\\p{L}\\p{N}]+")) {
      if (t.length() < 3 || stop.contains(t)) continue;
      out.add(t);
      if (out.size() >= 8) break;
    }
    return out.toArray(new String[0]);
  }

  /** Prefixes that Arabic attaches to a word; dropping them lets "الصلاة" match "بالصلاة". */
  private static final String[] PREFIX = {"وال", "بال", "كال", "فال", "لل", "ال", "و", "ب", "ل", "ف"};

  /** True when the passage contains the word, or the word without one of those prefixes. */
  static boolean match(String normalized, String tok) {
    if (normalized.contains(tok)) return true;
    for (String p : PREFIX) {
      if (tok.length() > p.length() + 2 && tok.startsWith(p) && normalized.contains(tok.substring(p.length()))) return true;
    }
    return false;
  }

  /** 10 per matched word, plus 25 when the whole question appears verbatim in the passage. */
  static int scoreNorm(String normalized, String[] toks) {
    if (normalized == null || normalized.length() == 0 || toks.length == 0) return 0;
    int hits = 0;
    StringBuilder phrase = new StringBuilder();
    for (String t : toks) {
      if (match(normalized, t)) hits++;
      if (phrase.length() > 0) phrase.append(' ');
      phrase.append(t);
    }
    if (hits == 0) return 0;
    return hits * 10 + (normalized.contains(phrase.toString()) ? 25 : 0);
  }

  static int score(String text, String[] toks) { return scoreNorm(norm(text), toks); }

  /** Indices of the matching passages, best first: score down, then the shorter passage, then the original order. */
  static int[] order(String[] normalized, String[] toks) {
    int n = normalized.length;
    int[] idx = new int[n], sc = new int[n], len = new int[n];
    int m = 0;
    for (int i = 0; i < n; i++) {
      int s = scoreNorm(normalized[i], toks);
      if (s <= 0) continue;
      int ln = normalized[i] == null ? 0 : normalized[i].length();
      int j = m;
      while (j > 0 && (sc[j - 1] < s || (sc[j - 1] == s && len[j - 1] > ln))) {
        sc[j] = sc[j - 1]; len[j] = len[j - 1]; idx[j] = idx[j - 1]; j--;
      }
      sc[j] = s; len[j] = ln; idx[j] = i; m++;
    }
    return Arrays.copyOf(idx, m);
  }
}
