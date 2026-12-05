import com.abdullah.unlockpic.AdhanPlan;
import com.abdullah.unlockpic.PrayerCalc;

import java.util.Arrays;

/**
 * Plain-JDK tests for AdhanPlan (the pure-Java decisions of the adhan feature).
 *
 * Same harness style as PrayerTest: compile the real class, run, exit 1 on any failure.
 * Adapted from the 30 Nov 2026 data/salatuk-import version: the Salatuk method mapping and
 * the countdown formatting were dropped with the countdown service and the city database
 * (out of scope now), and the default style is standard, not haramayn.
 */
public class AdhanFeatureTest {

  static int pass = 0, fail = 0;

  static void ok(boolean c, String msg) { if (c) pass++; else { fail++; System.out.println("FAIL: " + msg); } }
  static void eq(String got, String want, String msg) { ok(want.equals(got), msg + " got '" + got + "' want '" + want + "'"); }

  public static void main(String[] args) {
    // defaults
    eq(AdhanPlan.DEFAULT_STYLE, "standard", "default style is standard");
    ok(AdhanPlan.DEFAULT_VOICE == 1, "default voice is 1");

    // style / voice normalization (unknown falls back to the default, standard)
    eq(AdhanPlan.styleOrDefault("maghrebi"), "maghrebi", "style maghrebi");
    eq(AdhanPlan.styleOrDefault("MAGHREBI"), "maghrebi", "style case-insensitive");
    eq(AdhanPlan.styleOrDefault("standard"), "standard", "style standard");
    eq(AdhanPlan.styleOrDefault("bogus"), "standard", "unknown style -> standard");
    eq(AdhanPlan.styleOrDefault(null), "standard", "null style -> standard");
    eq(AdhanPlan.styleOrDefault(""), "standard", "empty style -> standard");
    eq(AdhanPlan.styleOrDefault(" haramayn "), "haramayn", "style trims spaces");
    ok(AdhanPlan.voiceOrDefault(1) == 1, "voice 1");
    ok(AdhanPlan.voiceOrDefault(2) == 2, "voice 2");
    ok(AdhanPlan.voiceOrDefault(7) == 1, "voice 7 -> 1");
    ok(AdhanPlan.voiceOrDefault(0) == 1, "voice 0 -> 1");

    // adhan playlists
    eq(Arrays.toString(AdhanPlan.playlistFor(PrayerCalc.FAJR, "haramayn", 1)),
        "[adhans/haramayn/01/01-fajr.ogg]", "fajr haramayn/1");
    eq(Arrays.toString(AdhanPlan.playlistFor(PrayerCalc.FAJR, "standard", 2)),
        "[adhans/standard/02/02-fajr.ogg]", "fajr standard/2 is a single file");
    eq(Arrays.toString(AdhanPlan.playlistFor(PrayerCalc.DHUHR, "maghrebi", 2)),
        "[adhans/maghrebi/02/02-debut.ogg, adhans/maghrebi/02/02-milieu.ogg, adhans/maghrebi/02/02-fin.ogg]",
        "dhuhr maghrebi/2 = debut+milieu+fin");
    eq(Arrays.toString(AdhanPlan.playlistFor(PrayerCalc.ISHA, "standard", 1)),
        "[adhans/standard/01/01-debut.ogg, adhans/standard/01/01-milieu.ogg, adhans/standard/01/01-fin.ogg]",
        "isha standard/1");
    eq(Arrays.toString(AdhanPlan.playlistFor(PrayerCalc.ASR, "haramayn", 2)),
        "[adhans/haramayn/02/02-debut.ogg, adhans/haramayn/02/02-milieu.ogg, adhans/haramayn/02/02-fin.ogg]",
        "asr haramayn/2");
    eq(Arrays.toString(AdhanPlan.playlistFor(PrayerCalc.MAGHRIB, null, 1)),
        "[adhans/standard/01/01-debut.ogg, adhans/standard/01/01-milieu.ogg, adhans/standard/01/01-fin.ogg]",
        "null style -> standard playlist");
    ok(AdhanPlan.playlistFor(PrayerCalc.SUNRISE, "haramayn", 1).length == 0, "sunrise has no adhan");
    ok(AdhanPlan.playlistFor(99, "haramayn", 1).length == 0, "unknown index has no adhan");
    ok(AdhanPlan.playlistFor(-1, "haramayn", 1).length == 0, "negative index has no adhan");
    eq(Arrays.toString(AdhanPlan.playlistFor(PrayerCalc.ASR, "bogus", 9)),
        "[adhans/standard/01/01-debut.ogg, adhans/standard/01/01-milieu.ogg, adhans/standard/01/01-fin.ogg]",
        "bad style/voice fall back to standard/01");

    System.out.println("adhan feature: " + pass + " passed, " + fail + " failed");
    if (fail > 0) System.exit(1);
  }

}
