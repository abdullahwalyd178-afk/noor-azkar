package com.abdullah.unlockpic;

/** Pure-Java state rules for the wird parts. No Android classes. */
public final class WirdProgress {
  public static final int UNREAD = 0, READ = 1, BUSY = 2;

  private WirdProgress() {}

  public static boolean isRead(int[] st, int i) { return i >= 0 && i < st.length && st[i] == READ; }

  public static int readCount(int[] st) {
    int n = 0;
    for (int v : st) if (v == READ) n++;
    return n;
  }

  public static boolean allRead(int[] st) {
    if (st.length == 0) return false;
    for (int v : st) if (v != READ) return false;
    return true;
  }

  /** The part to show now: the first part not marked read (a busy part stays in place, it is not skipped). */
  public static int currentPart(int[] st) {
    for (int i = 0; i < st.length; i++) if (st[i] != READ) return i;
    return -1;
  }

  /** Percentage read, 0..100 (integer). */
  public static int percent(int[] st) {
    if (st.length == 0) return 0;
    return (int) Math.round(100.0 * readCount(st) / st.length);
  }

  /** "مشغول" never loses a part: it is deferred, so it stays unread and the next reminder shows it again. */
  public static int[] mark(int[] st, int part, int value) {
    int[] c = st.clone();
    if (part >= 0 && part < c.length) c[part] = value;
    return c;
  }
}

