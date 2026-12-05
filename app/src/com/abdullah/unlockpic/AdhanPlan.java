package com.abdullah.unlockpic;

/**
 * Pure-Java decisions for the adhan + countdown feature (no Android classes, so it is unit-testable
 * on a plain JDK, like PrayerCalc and Qibla).
 *
 * Covers:
 * - mapping Salatuk's per-country calculation-method strings (from data/salatuk/database, table
 *   `countries.calc_method` / `cities.calc_method`) to this app's three PrayerCalc methods;
 * - which adhan audio files to play for a prayer (Salatuk splits the call into segments:
 *   debut/milieu/fin, and a single file for Fajr);
 * - formatting the remaining time for the countdown notification.
 *
 * Audio layout in the APK (assets/adhans/, the Salatuk set — see docs/ADHAN.md).
 * Default style is standard (WP1); mapMethod and formatCountdown serve the countdown
 * service and the Salatuk city database.
 *   haramayn/01/01-debut.ogg, 01-milieu.ogg, 01-fin.ogg, 01-fajr.ogg (and the same under 02/)
 *   maghrebi/01/... , standard/01/... (same four files under 01/ and 02/).
 * ASSUMPTION (verify by listening on the phone): for a normal prayer the full call is the three
 * segments in order debut -> milieu -> fin; for Fajr the single *-fajr.ogg file is the whole call.
 */
public final class AdhanPlan {
  private AdhanPlan() {}

  /** Adhan styles (Salatuk muezzin groups). */
  public static final String[] STYLES = {"haramayn", "maghrebi", "standard"};
  public static final String[] STYLE_NAMES_AR = {"الحرمين", "المغربي", "العادي"};

  /** Default style and voice (SharedPreferences "adhan_style" / "adhan_voice"). */
  public static final String DEFAULT_STYLE = "standard";
  public static final int DEFAULT_VOICE = 1;

  /** Muezzin voice number inside a style: 1 or 2. */
  public static int voiceOrDefault(int v) { return v == 2 ? 2 : 1; }

  /** Unknown/empty style falls back to the default (standard). */
  public static String styleOrDefault(String s) {
    if (s == null) return DEFAULT_STYLE;
    String v = s.trim().toLowerCase(java.util.Locale.US);
    for (String st : STYLES) if (st.equals(v)) return st;
    return DEFAULT_STYLE;
  }

  /**
   * Map a Salatuk calc_method string to a PrayerCalc method. Only Egypt and Makkah have an exact
   * match in this app; every other Salatuk method (karachi, isna, ...) falls back to the Muslim
   * World League, which is the closest generic method this app ships. The user can always pick a
   * method by hand in PrayerActivity.
   */
  public static int mapMethod(String raw) {
    if (raw == null) return PrayerCalc.M_MWL;
    String v = raw.trim().toLowerCase(java.util.Locale.US);
    if ("egypt".equals(v)) return PrayerCalc.M_EGYPT;
    if ("makkah".equals(v)) return PrayerCalc.M_UMM_AL_QURA;
    return PrayerCalc.M_MWL;
  }

  /**
   * Asset paths (relative to assets/) of the adhan clips for a prayer. Fajr gets its own single
   * file; any other prayer gets the three segments in order. Sunrise never has an adhan.
   * Returns an empty array for Sunrise or an unknown index.
   */
  public static String[] playlistFor(int prayerIndex, String style, int voice) {
    if (prayerIndex == PrayerCalc.SUNRISE) return new String[0];
    if (prayerIndex != PrayerCalc.FAJR && prayerIndex != PrayerCalc.DHUHR && prayerIndex != PrayerCalc.ASR
        && prayerIndex != PrayerCalc.MAGHRIB && prayerIndex != PrayerCalc.ISHA) return new String[0];
    String st = styleOrDefault(style);
    String n = String.format(java.util.Locale.US, "%02d", voiceOrDefault(voice));
    String base = "adhans/" + st + "/" + n + "/";
    if (prayerIndex == PrayerCalc.FAJR) return new String[]{base + n + "-fajr.ogg"};
    return new String[]{base + n + "-debut.ogg", base + n + "-milieu.ogg", base + n + "-fin.ogg"};
  }


  /**
   * True when the accelerometer reading says the phone is lying face-down on a flat surface:
   * gravity pulls towards -z, and the phone is not tilted much in x or y. Used to silence a
   * playing adhan when the phone is flipped over. The thresholds are deliberately generous so a
   * hand-held tilt never stops the adhan, only a real flip onto its face.
   */
  public static boolean isFaceDown(float x, float y, float z) {
    return z < -8.0f && Math.abs(x) < 4.0f && Math.abs(y) < 4.0f;
  }

  /** How long the phone must stay face-down before the adhan stops, in milliseconds. */
  public static final long FLIP_HOLD_MS = 400L;

  /** "01:23:45" for a remaining duration; never negative, hours can exceed 24. */
  public static String formatCountdown(long millisLeft) {
    long s = Math.max(0L, millisLeft / 1000L);
    long h = s / 3600L, m = (s % 3600L) / 60L, sec = s % 60L;
    return String.format(java.util.Locale.US, "%02d:%02d:%02d", h, m, sec);
  }
}
