package com.abdullah.unlockpic;

/**
 * Pure-Java planning for the daily wird: which pages a day covers, and how that range is split into parts of
 * near-equal length (contiguous ayat, so a part is always a readable run of the mushaf). No Android classes.
 */
public final class WirdPlan {
  public static final int MAX_PARTS = 8;

  public static final class Day {
    public final int startPage, endPage; // inclusive, 1..604
    public final int from, to;           // ayah indices, inclusive
    public final int[][] parts;          // [part][0]=from index, [part][1]=to index (inclusive)

    Day(int sp, int ep, int from, int to, int[][] parts) {
      this.startPage = sp; this.endPage = ep; this.from = from; this.to = to; this.parts = parts;
    }

    public int partCount() { return parts.length; }

    public int[] part(int i) { return parts[Math.max(0, Math.min(parts.length - 1, i))]; }

    /** Index of the part that contains ayah index i (0 when out of range). */
    public int partOf(int i) {
      for (int p = 0; p < parts.length; p++) if (i >= parts[p][0] && i <= parts[p][1]) return p;
      return 0;
    }
  }

  private WirdPlan() {}

  /** Pages needed per day to finish the mushaf in `days` days (at least 1, never more than the mushaf). */
  public static int pagesPerDay(int days, int totalPages) {
    int d = Math.max(1, days);
    int p = (int) Math.ceil(totalPages / (double) d);
    return Math.max(1, Math.min(totalPages, p));
  }

  /** The page the next day starts on, wrapping to page 1 after the last page (a new khatma). */
  public static int nextStartPage(int endPage, int totalPages) {
    if (endPage >= totalPages) return 1;
    return Math.max(1, endPage + 1);
  }

  public static boolean wraps(int endPage, int totalPages) { return endPage >= totalPages; }

  /** The day's plan: pages [startPage, startPage+pagesPerDay-1] capped at the last page, split into `parts`. */
  public static Day day(QuranIndex q, int startPage, int pagesPerDay, int parts) {
    return day(q, startPage, pagesPerDay, parts, false);
  }

  /**
   * Same as day(q, startPage, pagesPerDay, parts), but when sahabaHizb is true the internal part
   * boundaries snap to the nearest surah start when one is close (within a quarter of the ideal
   * part length), so a part does not cut a surah in two unless no boundary is near. The 4-argument
   * form is unchanged: it calls this with sahabaHizb=false.
   */
  public static Day day(QuranIndex q, int startPage, int pagesPerDay, int parts, boolean sahabaHizb) {
    return dayCapped(q, startPage, QuranIndex.PAGES, pagesPerDay, parts, sahabaHizb);
  }

  /**
   * Like day(), but the day never runs past rangeEnd (the khatmah's last page): a ranged
   * khatmah reads only inside its range and finishes at its own end instead of page 604.
   * day() is exactly dayCapped(..., PAGES, ...) — its behaviour is unchanged.
   */
  public static Day dayCapped(QuranIndex q, int startPage, int rangeEnd, int pagesPerDay, int parts, boolean sahabaHizb) {
    int total = QuranIndex.PAGES;
    int cap = Math.max(1, Math.min(total, rangeEnd));
    int sp = Math.max(1, Math.min(cap, startPage));
    int ep = Math.max(sp, Math.min(cap, sp + Math.max(1, pagesPerDay) - 1));
    int from = q.firstOnPage(sp), to = q.lastOnPage(ep);
    if (to < from) to = from;
    int k = Math.max(1, Math.min(MAX_PARTS, parts));
    if (!sahabaHizb) return new Day(sp, ep, from, to, split(q.weight, from, to, k));
    return new Day(sp, ep, from, to, splitSahaba(q, from, to, k));
  }

  /** Start page of the next day inside [rangeStart, rangeEnd]: after the last page the range restarts (a new khatmah). */
  public static int nextStartInRange(int endPage, int rangeStart, int rangeEnd) {
    if (endPage >= rangeEnd) return Math.max(1, rangeStart);
    return Math.max(1, endPage + 1);
  }

  /**
   * Khatmah tracking numbers, pure: {donePages, progressPercent, behindSessions}.
   * done = pages of fully-read past days (K_START moved past them) + today's read share,
   * where today's share uses the day's real page count, not the planned rate, so the last
   * (shorter) day of a khatmah cannot over-count. behind = sessions behind the plan,
   * from the elapsed days since the khatmah started.
   */
  public static int[] trackingStats(int origin, int end, int khatmahStart, int dayPages, int readParts, int partCount, int ppd, int elapsedDays) {
    int total = Math.max(1, end - origin + 1);
    int done = Math.max(0, khatmahStart - origin) + (dayPages * readParts / Math.max(1, partCount));
    done = Math.max(0, Math.min(total, done));
    int progress = done * 100 / total;
    int expected = Math.min(total, (elapsedDays + 1) * Math.max(1, ppd));
    int behindPages = expected - done;
    int behind = behindPages > 0 ? (int) Math.ceil(behindPages / (double) Math.max(1, ppd)) : 0;
    return new int[]{done, progress, behind};
  }

  /** Splits [from,to] into k contiguous non-empty runs, snapping internal boundaries to nearby surah starts. */
  static int[][] splitSahaba(QuranIndex q, int from, int to, int k) {
    int n = to - from + 1;
    if (n <= 0) return new int[][]{{from, from}};
    k = Math.max(1, Math.min(k, n));
    if (k == 1) return new int[][]{{from, to}};
    int[][] plain = split(q.weight, from, to, k);
    int[] starts = new int[k];
    starts[0] = from;
    int window = Math.max(1, n / (4 * k)); // snap only when a surah start is this close to the ideal boundary
    for (int p = 1; p < k; p++) {
      int ideal = plain[p][0];
      int lo = starts[p - 1] + 1, hi = to - (k - 1 - p); // leave >= 1 ayah for every later part
      if (ideal < lo) ideal = lo;
      if (ideal > hi) ideal = hi;
      int best = ideal, bestDist = Integer.MAX_VALUE;
      for (int i = lo; i <= hi; i++) {
        if (i > from && q.surah[i] != q.surah[i - 1]) {
          int d = Math.abs(i - ideal);
          if (d < bestDist) { bestDist = d; best = i; }
        }
      }
      starts[p] = (bestDist <= window) ? best : ideal;
    }
    int[][] out = new int[k][2];
    for (int p = 0; p < k; p++) {
      out[p][0] = starts[p];
      out[p][1] = (p + 1 < k) ? starts[p + 1] - 1 : to;
    }
    return out;
  }

  /** Splits [from,to] into k contiguous runs of near-equal character length; every run is non-empty. */
  static int[][] split(int[] weight, int from, int to, int k) {
    int n = to - from + 1;
    if (n <= 0) return new int[][]{{from, from}};
    k = Math.max(1, Math.min(k, n));
    long total = 0;
    for (int i = from; i <= to; i++) total += Math.max(1, weight[i]);
    int[][] out = new int[k][2];
    int start = from;
    long acc = 0, target = total;
    for (int p = 0; p < k; p++) {
      long remainTarget = target / (k - p); // weight this part should carry
      long want = remainTarget;
      int end = start;
      long partAcc = 0;
      int left = to - start + 1, partsLeft = k - p;
      while (end < to && (partAcc < want || left > partsLeft)) {
        long w = Math.max(1, weight[end]);
        // stop before adding this ayah when the part is already close enough and enough ayat remain for the rest
        if (partAcc > 0 && partAcc + w / 2 > want && (to - end + 1) >= partsLeft) break;
        partAcc += w;
        end++;
        left = to - end + 1;
      }
      out[p][0] = start;
      out[p][1] = end;
      acc += partAcc;
      start = end + 1;
      target -= partAcc;
      if (start > to) { // ran out of ayat: give the remaining parts the last ayah so every part exists
        for (int r = p + 1; r < k; r++) { out[r][0] = to; out[r][1] = to; }
        return out;
      }
    }
    out[k - 1][1] = to;
    return out;
  }
}
