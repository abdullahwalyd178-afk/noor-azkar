package com.abdullah.unlockpic;

import java.util.ArrayList;
import java.util.List;

/**
 * Tajweed rules that can be decided from the written Uthmani text alone.
 *
 * This is deliberately a small, checkable set — it colours only rules whose trigger is explicit in
 * the script (a sukoon, a tanween, a shadda), so nothing is guessed:
 *
 * <ul>
 *   <li>غنة — a noon or meem carrying a shadda.</li>
 *   <li>إخفاء — noon sakinah (or tanween) followed by one of ص ذ ث ك ج ش ق س د ط ز ف ت ض ظ.</li>
 *   <li>إدغام — noon sakinah (or tanween) followed by one of ي ر م ل و ن.</li>
 *   <li>إقلاب — noon sakinah (or tanween) followed by ب.</li>
 *   <li>إظهار — noon sakinah (or tanween) followed by one of ء ه ع ح غ خ.</li>
 *   <li>قلقلة — one of ق ط ب ج د carrying a sukoon, or ending the ayah.</li>
 * </ul>
 *
 * NOT covered, and not claimed: madd lengths (they depend on reading and on waqf), the rules that
 * need a recitation decision rather than the script (waqf/ibtida'), and anything the TajweedMate
 * model scores from audio — that model judges a recitation, it does not annotate text. The reader
 * says this in the legend.
 */
public final class TajweedRules {
  public static final int GHUNNA = 0, IKHFA = 1, IDGHAM = 2, IQLAB = 3, IZHAR = 4, QALQALAH = 5;

  public static final String[] NAMES = {"غنة", "إخفاء", "إدغام", "إقلاب", "إظهار", "قلقلة"};

  /** ARGB colours for the legend and the text spans (readable on the cream and dark papers). */
  public static final int[] COLORS = {
      0xFFB26A00, 0xFF1E6FB8, 0xFF7A3FA6, 0xFFC0392B, 0xFF2E7D32, 0xFF00838F};

  private static final char SHADDA = '\u0651';
  private static final char SUKOON = '\u0652';
  private static final char NOON = '\u0646';
  private static final char MEEM = '\u0645';
  private static final char FATHATAN = '\u064B';
  private static final char DAMMATAN = '\u064C';
  private static final char KASRATAN = '\u064D';

  private static final String IKHFA_LETTERS = "صذثكجشقسدطزفتضظ";
  private static final String IDGHAM_LETTERS = "يرملون";
  private static final String IZHAR_LETTERS = "ءهعحغخ";
  private static final char IQLAB_LETTER = 'ب';
  private static final String QALQALAH_LETTERS = "قطبجد";

  /** One coloured stretch of an ayah: [start, end) in the string it was computed from. */
  public static final class Span {
    public final int start, end, rule;

    Span(int start, int end, int rule) {
      this.start = start;
      this.end = end;
      this.rule = rule;
    }

    public String name() { return NAMES[rule]; }

    public String toString() { return name() + "@" + start + "-" + end; }
  }

  private TajweedRules() {}

  public static boolean isDiacritic(char c) {
    return (c >= '\u064B' && c <= '\u065F') || c == '\u0670' || (c >= '\u06D6' && c <= '\u06ED');
  }

  /** Index of the next non-diacritic character at or after i, or -1. */
  private static int nextLetter(String s, int i) {
    for (int k = i; k < s.length(); k++) {
      char c = s.charAt(k);
      if (isDiacritic(c) || Character.isWhitespace(c)) continue;
      return k;
    }
    return -1;
  }

  /** True when the character at i carries the given mark before the next letter. */
  private static boolean carries(String s, int i, char mark) {
    for (int k = i + 1; k < s.length() && isDiacritic(s.charAt(k)); k++) {
      if (s.charAt(k) == mark) return true;
    }
    return false;
  }

  /** True when the letter at i carries a short vowel or a tanween. */
  private static boolean hasVowel(String s, int i) {
    for (int k = i + 1; k < s.length() && isDiacritic(s.charAt(k)); k++) {
      char c = s.charAt(k);
      if (c == '\u064E' || c == '\u064F' || c == '\u0650' || c == FATHATAN || c == DAMMATAN
          || c == KASRATAN) {
        return true;
      }
    }
    return false;
  }

  /** The noon/tanween rule that starts at i (a noon or a tanween), or -1. */
  private static int noonRule(String s, int i) {
    char c = s.charAt(i);
    // A noon with a sukoon, or with no vowel mark at all, is sakinah (the mushaf leaves the sukoon
    // off in words like مِن before an idgham or iqlab letter).
    boolean noonSakinah = c == NOON && (carries(s, i, SUKOON) || !hasVowel(s, i));
    boolean tanween = carries(s, i, FATHATAN) || carries(s, i, DAMMATAN) || carries(s, i, KASRATAN);
    if (!noonSakinah && !tanween) return -1;
    int next = nextLetter(s, i + 1);
    if (next < 0) return -1;
    char n = s.charAt(next);
    if (IKHFA_LETTERS.indexOf(n) >= 0) return IKHFA;
    if (IDGHAM_LETTERS.indexOf(n) >= 0) return IDGHAM;
    if (n == IQLAB_LETTER) return IQLAB;
    if (IZHAR_LETTERS.indexOf(n) >= 0) return IZHAR;
    return -1;
  }

  /** Every rule span in one ayah's text, in reading order and never overlapping. */
  public static List<Span> spans(String ayah) {
    List<Span> out = new ArrayList<Span>();
    if (ayah == null) return out;
    for (int i = 0; i < ayah.length(); i++) {
      char c = ayah.charAt(i);
      if (isDiacritic(c)) continue;

      // غنة: noon or meem with a shadda.
      if ((c == NOON || c == MEEM) && carries(ayah, i, SHADDA)) {
        int end = endOfCluster(ayah, i);
        out.add(new Span(i, end, GHUNNA));
        i = end - 1;
        continue;
      }

      // قلقلة: ق ط ب ج د carrying a sukoon. (Qalqalah that only appears when stopping is not
      // coloured: the script does not mark where the reader stops.)
      if (QALQALAH_LETTERS.indexOf(c) >= 0) {
        int end = endOfCluster(ayah, i);
        if (carries(ayah, i, SUKOON)) {
          out.add(new Span(i, end, QALQALAH));
          i = end - 1;
          continue;
        }
      }

      // The noon/tanween family.
      int rule = noonRule(ayah, i);
      if (rule >= 0) {
        int end = endOfCluster(ayah, i);
        out.add(new Span(i, end, rule));
        i = end - 1;
      }
    }
    return out;
  }

  /** End index (exclusive) of the letter at i together with the marks that belong to it. */
  private static int endOfCluster(String s, int i) {
    int k = i + 1;
    while (k < s.length() && isDiacritic(s.charAt(k))) k++;
    return k;
  }

  /** How many spans of each rule an ayah has, for tests and for a quick summary line. */
  public static int[] counts(String ayah) {
    int[] counts = new int[NAMES.length];
    for (Span s : spans(ayah)) counts[s.rule]++;
    return counts;
  }
}
