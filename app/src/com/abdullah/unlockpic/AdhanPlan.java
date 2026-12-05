package com.abdullah.unlockpic;

/**
 * Pure-Java decisions for the adhan (no Android classes, so it is unit-testable
 * on a plain JDK, like PrayerCalc and Qibla).
 *
 * Which adhan audio files to play for a prayer (Salatuk splits the call into segments:
 * debut/milieu/fin, and a single file for Fajr).
 *
 * Audio layout in the APK (assets/adhans/, copied from the Salatuk set — see docs/ADHAN.md):
 *   haramayn/01/01-debut.ogg, 01-milieu.ogg, 01-fin.ogg, 01-fajr.ogg (and the same under 02/)
 *   maghrebi/01/... , standard/01/... (same four files under 01/ and 02/).
 * ASSUMPTION (verify by listening on the phone): for a normal prayer the full call is the three
 * segments in order debut -> milieu -> fin; for Fajr the single *-fajr.ogg file is the whole call.
 *
 * Adapted from the 30 Nov 2026 data/salatuk-import version: the Salatuk calculation-method
 * mapping (mapMethod) and the countdown formatting (formatCountdown) were dropped with the
 * countdown service and the city database, which are out of scope for this feature. The
 * default style changed from haramayn to standard.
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

}
