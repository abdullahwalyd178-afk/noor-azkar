package com.abdullah.unlockpic;

/** One place for how numbers look: Latin digits (0-9) everywhere in the interface. */
public class Num {
  private static final char[] AR = {'\u0660','\u0661','\u0662','\u0663','\u0664','\u0665','\u0666','\u0667','\u0668','\u0669'};
  private static final char[] FA = {'\u06F0','\u06F1','\u06F2','\u06F3','\u06F4','\u06F5','\u06F6','\u06F7','\u06F8','\u06F9'};

  /** Rewrites Arabic-Indic (٠-٩) and Persian (۰-۹) digits in s as 0-9. */
  public static String latin(String s) {
    if (s == null || s.isEmpty()) return s;
    char[] out = null;
    for (int i = 0; i < s.length(); i++) {
      char ch = s.charAt(i);
      int d = -1;
      for (int k = 0; k < 10; k++) {
        if (ch == AR[k] || ch == FA[k]) { d = k; break; }
      }
      if (d >= 0) {
        if (out == null) out = s.toCharArray();
        out[i] = (char) ('0' + d);
      }
    }
    return out == null ? s : new String(out);
  }

  public static String n(long v) { return latin(String.format(java.util.Locale.US, "%d", v)); }

  public static String n(double v, int decimals) {
    return latin(String.format(java.util.Locale.US, "%." + decimals + "f", v));
  }

  /** Two-digit zero padded, e.g. 07. */
  public static String pad(long v) { return latin(String.format(java.util.Locale.US, "%02d", v)); }
}
