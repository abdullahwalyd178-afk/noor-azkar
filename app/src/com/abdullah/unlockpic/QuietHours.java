package com.abdullah.unlockpic;

/** Pure-Java quiet-window check (minutes of the day). No Android classes. */
public final class QuietHours {
  private QuietHours() {}

  public static final int DAY = 24 * 60;

  /** True when nowMin lies in [startMin, endMin); a window whose end is before its start crosses midnight. */
  public static boolean inWindow(int nowMin, int startMin, int endMin) {
    if (startMin == endMin) return false;
    int n = ((nowMin % DAY) + DAY) % DAY, s = ((startMin % DAY) + DAY) % DAY, e = ((endMin % DAY) + DAY) % DAY;
    if (s < e) return n >= s && n < e;
    return n >= s || n < e;
  }

  /** Two independent windows, each optional (start == end disables it). */
  public static boolean isQuiet(boolean enabled, int s1, int e1, int s2, int e2, int nowMin) {
    if (!enabled) return false;
    return inWindow(nowMin, s1, e1) || inWindow(nowMin, s2, e2);
  }

  public static String fmt(int min) {
    int m = ((min % DAY) + DAY) % DAY;
    return String.format(java.util.Locale.US, "%02d:%02d", m / 60, m % 60);
  }

  /** Parses "HH:mm"; returns -1 when the text is not a valid time. */
  public static int parse(String hhmm) {
    if (hhmm == null) return -1;
    String[] p = hhmm.trim().split(":");
    if (p.length != 2) return -1;
    try {
      int h = Integer.parseInt(p[0].trim()), m = Integer.parseInt(p[1].trim());
      if (h < 0 || h > 23 || m < 0 || m > 59) return -1;
      return h * 60 + m;
    } catch (NumberFormatException e) {
      return -1;
    }
  }
}

