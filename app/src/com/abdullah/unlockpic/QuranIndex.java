package com.abdullah.unlockpic;

import java.util.ArrayList;
import java.util.List;

/**
 * Pure-Java index over the bundled Uthmani text (app/assets/quran_uthmani.txt). No Android classes, so it is
 * unit-tested on a plain JDK. The text itself is Tanzil (CC BY 3.0), copied verbatim: see docs/QURAN_WIRD.md.
 *
 * File format: data lines "surah|ayah|page|juz|text"; header lines "#s|surah|name" (surah name) and
 * "#b|surah|basmala" (the basmala that the source glues to the first ayah of that surah).
 */
public final class QuranIndex {
  public static final int SURAHS = 114, AYAHS = 6236, PAGES = 604, JUZ = 30;

  public int count;
  public final int[] surah, ayah, page, juz, weight;
  /** Number of ayat in each surah, counted from the bundled text. */
  public final int[] ayahCount = new int[SURAHS + 1];
  public final String[] text;
  public final String[] surahName = new String[SURAHS + 1];
  public final String[] basmala = new String[SURAHS + 1];

  private QuranIndex(int n) {
    count = n;
    surah = new int[n]; ayah = new int[n]; page = new int[n]; juz = new int[n]; weight = new int[n]; text = new String[n];
  }

  /**
   * A valid index with no ayat, for the screens that must render something when the mushaf text
   * could not be read. It has one slot in every array so a stray lookup cannot throw, but count is
   * 0, so every loop and render produces nothing.
   */
  public static QuranIndex empty() {
    QuranIndex q = new QuranIndex(1);
    q.page[0] = 0;
    q.count = 0;
    return q;
  }

  public static QuranIndex parse(String raw) {
    if (raw == null) throw new IllegalArgumentException("no mushaf text");
    String[] lines = raw.split("\n");
    int n = 0;
    for (String l : lines) if (!l.startsWith("#") && l.indexOf('|') > 0) n++;
    if (n == 0) throw new IllegalArgumentException("no ayah lines in the mushaf text");
    QuranIndex q = new QuranIndex(n);
    int k = 0;
    for (String l : lines) {
      if (l.isEmpty() || l.startsWith("#")) {
        if (l.startsWith("#s|") || l.startsWith("#b|")) {
          String[] h = l.split("\\|", 3);
          int s = Integer.parseInt(h[1].trim());
          if (s < 1 || s > SURAHS) throw new IllegalArgumentException("bad surah header: " + l);
          if (h.length < 3) throw new IllegalArgumentException("bad header: " + l);
          if (l.startsWith("#s|")) q.surahName[s] = h[2]; else q.basmala[s] = h[2];
        }
        continue;
      }
      String[] p = l.split("\\|", 5);
      if (p.length != 5) throw new IllegalArgumentException("bad ayah line: " + l);
      q.surah[k] = Integer.parseInt(p[0].trim());
      q.ayah[k] = Integer.parseInt(p[1].trim());
      q.page[k] = Integer.parseInt(p[2].trim());
      q.juz[k] = Integer.parseInt(p[3].trim());
      q.text[k] = p[4];
      q.weight[k] = p[4].length();
      if (q.surah[k] >= 1 && q.surah[k] <= SURAHS) q.ayahCount[q.surah[k]]++;
      k++;
    }
    if (k != n) throw new IllegalStateException("parsed " + k + " of " + n + " ayat");
    return q;
  }

  /** First ayah index on page p (or the next page when p is out of range). */
  public int firstOnPage(int p) {
    for (int i = 0; i < count; i++) if (page[i] >= p) return i;
    return count - 1;
  }

  /** Last ayah index on page p (or the previous page when p is out of range). */
  public int lastOnPage(int p) {
    int r = 0;
    for (int i = 0; i < count; i++) if (page[i] <= p) r = i;
    return r;
  }

  public int firstOfSurah(int s) {
    for (int i = 0; i < count; i++) if (surah[i] == s) return i;
    return 0;
  }

  public int pageOfSurah(int s) { return page[firstOfSurah(s)]; }

  public int indexOf(int s, int a) {
    for (int i = 0; i < count; i++) if (surah[i] == s && ayah[i] == a) return i;
    return -1;
  }

  /** Display reference such as "البقرة ٢٥٥" (Arabic-Indic digits are not used: plain digits keep it unambiguous). */
  public String ref(int i) { return surahName[surah[i]] + " " + ayah[i]; }

  public String surahLabel(int s) { return "سورة " + (surahName[s] == null ? String.valueOf(s) : surahName[s]); }

  /**
   * Display text for ayat [from..to]: a surah heading when a surah starts, the basmala line for surahs that have one,
   * then the ayat. Ayat are separated by the end-of-ayah marker with the ayah number.
   */
  public String render(int from, int to) {
    StringBuilder b = new StringBuilder();
    int cur = -1;
    for (int i = Math.max(0, from); i <= Math.min(count - 1, to); i++) {
      if (surah[i] != cur) {
        cur = surah[i];
        if (b.length() > 0) b.append("\n\n");
        b.append(surahLabel(cur)).append('\n');
        if (basmala[cur] != null) b.append(basmala[cur]).append('\n');
      }
      b.append(text[i]).append(" ۝").append(ayah[i]).append('\n');
    }
    return b.toString().trim();
  }

  /** The ayat of one part as a list of indices, for per-ayah actions such as bookmarks. */
  public List<Integer> range(int from, int to) {
    List<Integer> l = new ArrayList<Integer>();
    for (int i = Math.max(0, from); i <= Math.min(count - 1, to); i++) l.add(i);
    return l;
  }
}
