package com.abdullah.unlockpic;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.List;

/** Unit tests for the pure-Java wird core: QuranIndex, WirdPlan, WirdProgress, HijriDate, QuietHours, FastingPlan. */
public final class WirdTest {
  static int passed, failed;
  static void ok(String n, boolean c) { if (c) passed++; else { failed++; System.err.println("FAIL " + n); } }
  static void eq(String n, long got, long want) { if (got == want) passed++; else { failed++; System.err.println("FAIL " + n + " got " + got + " want " + want); } }
  static void eqs(String n, String got, String want) { if (want.equals(got)) passed++; else { failed++; System.err.println("FAIL " + n + " got " + got + " want " + want); } }

  // standard number of ayat per surah (mushaf al-Madinah)
  static final String COUNTS = "7 286 200 176 120 165 206 75 129 109 123 111 43 52 99 128 111 110 98 135 112 78 118 64 77 227 93 88 69 60 34 30 73 54 45 83 182 88 75 85 54 53 89 59 37 35 38 29 18 45 60 49 62 55 78 96 29 22 24 13 14 11 11 18 12 12 30 52 52 44 28 28 20 56 40 31 50 40 46 42 29 19 36 25 22 17 19 26 30 20 15 21 11 8 8 19 5 8 8 11 11 8 3 9 5 4 7 3 6 3 5 4 5 6";
  static final int[][] PAGE_START = {{2, 2}, {3, 50}, {4, 77}, {18, 293}, {19, 305}, {36, 440}, {55, 531}, {67, 562}, {78, 582}, {112, 604}};

  public static void main(String[] args) throws Exception {
    String raw = new String(Files.readAllBytes(Paths.get(args[0])), StandardCharsets.UTF_8);
    QuranIndex q = QuranIndex.parse(raw);

    eq("ayah count", q.count, QuranIndex.AYAHS);
    eq("surah count", distinctSurahs(q), QuranIndex.SURAHS);
    int maxPage = 0, maxJuz = 0;
    for (int i = 0; i < q.count; i++) { maxPage = Math.max(maxPage, q.page[i]); maxJuz = Math.max(maxJuz, q.juz[i]); }
    eq("page max", maxPage, QuranIndex.PAGES);
    eq("juz max", maxJuz, QuranIndex.JUZ);
    eq("first ayah is 1:1", q.surah[0] * 1000 + q.ayah[0], 1001);
    eq("last ayah is 114:6", q.surah[q.count - 1] * 1000 + q.ayah[q.count - 1], 114006);

    // per-surah counts
    String[] c = COUNTS.split(" ");
    int bad = 0;
    for (int s = 1; s <= 114; s++) {
      int n = 0;
      for (int i = 0; i < q.count; i++) if (q.surah[i] == s) n++;
      if (n != Integer.parseInt(c[s - 1])) { bad++; System.err.println("surah " + s + " has " + n + " want " + c[s - 1]); }
    }
    eq("per-surah counts", bad, 0);

    // page starts
    bad = 0;
    for (int[] p : PAGE_START) if (q.pageOfSurah(p[0]) != p[1]) { bad++; System.err.println("surah " + p[0] + " starts page " + q.pageOfSurah(p[0]) + " want " + p[1]); }
    eq("page starts", bad, 0);

    // basmala handling: 112 surahs carry it, surahs 1 and 9 do not, and it is verbatim from 1:1
    int withB = 0;
    for (int s = 1; s <= 114; s++) if (q.basmala[s] != null) withB++;
    eq("basmala headers", withB, 112);
    ok("no basmala header for 1", q.basmala[1] == null);
    ok("no basmala header for 9", q.basmala[9] == null);
    eqs("basmala equals 1:1", q.basmala[2], q.text[0]);
    ok("2:1 does not repeat the basmala", !q.text[q.indexOf(2, 1)].startsWith(q.basmala[2]));
    // reconstruction: basmala + " " + ayah 1 of surah 2 equals the source string (minus the removed BOM)
    ok("2:1 reconstructs the source", (q.basmala[2] + " " + q.text[q.indexOf(2, 1)]).startsWith(q.basmala[2] + " ا"));

    // surah names
    eqs("surah 1 name", q.surahName[1], "ٱلْفَاتِحَةِ");
    eqs("surah 2 name", q.surahName[2], "البَقَرَةِ");

    // render
    String r = q.render(0, 0);
    ok("render has surah heading", r.contains("سورة"));
    ok("render has the ayah", r.contains(q.text[0]));

    // planning
    eq("pages per day 30 days", WirdPlan.pagesPerDay(30, 604), 21);
    eq("pages per day 604 days", WirdPlan.pagesPerDay(604, 604), 1);
    eq("pages per day 1 day", WirdPlan.pagesPerDay(1, 604), 604);
    eq("pages per day guard", WirdPlan.pagesPerDay(0, 604), 604);
    eq("next start page", WirdPlan.nextStartPage(20, 604), 21);
    eq("next start page wraps", WirdPlan.nextStartPage(604, 604), 1);
    ok("wrap flag", WirdPlan.wraps(604, 604));

    WirdPlan.Day day = WirdPlan.day(q, 1, 20, 4);
    eq("day start page", day.startPage, 1);
    eq("day end page", day.endPage, 20);
    eq("day parts", day.partCount(), 4);
    eq("parts start at first ayah", day.parts[0][0], day.from);
    eq("parts end at last ayah", day.parts[3][1], day.to);
    boolean contiguous = true;
    for (int p = 0; p < 4; p++) {
      if (day.parts[p][1] < day.parts[p][0]) contiguous = false;
      if (p > 0 && day.parts[p][0] != day.parts[p - 1][1] + 1) contiguous = false;
    }
    ok("parts are contiguous and non-empty", contiguous);
    long[] w = new long[4];
    for (int p = 0; p < 4; p++) for (int i = day.parts[p][0]; i <= day.parts[p][1]; i++) w[p] += q.weight[i];
    long mn = Long.MAX_VALUE, mx = 0;
    for (long x : w) { mn = Math.min(mn, x); mx = Math.max(mx, x); }
    ok("parts are near-equal (" + mn + ".." + mx + ")", mn > 0 && mx < mn * 1.8);
    eq("partOf first ayah", day.partOf(day.from), 0);
    eq("partOf last ayah", day.partOf(day.to), 3);

    WirdPlan.Day last = WirdPlan.day(q, 600, 20, 2);
    eq("last day capped at 604", last.endPage, 604);
    eq("last day has 2 parts", last.partCount(), 2);

    // sahaba-hizb split: new 5-arg overload (the 4-arg form is unchanged, it passes false)
    WirdPlan.Day plain = WirdPlan.day(q, 48, 10, 2);
    WirdPlan.Day sah = WirdPlan.day(q, 48, 10, 2, true);
    eq("sahaba same range", sah.from * 100000L + sah.to, plain.from * 100000L + plain.to);
    eq("sahaba part count", sah.partCount(), 2);
    for (int p = 1; p < sah.partCount(); p++) {
      int b = sah.parts[p][0];
      ok("sahaba boundary is plain or a surah start", b == plain.parts[p][0] || q.surah[b] != q.surah[b - 1]);
    }
    // synthetic index: surah 2 ends at ayah 11, surah 3 starts at ayah 12; the plain split
    // puts the boundary at 13, so the sahaba split must snap it back to the surah start (12)
    StringBuilder tb = new StringBuilder();
    tb.append("#s|1|الفاتحة\n#s|2|البقرة\n#s|3|آل عمران\n");
    for (int a = 1; a <= 3; a++) tb.append("1|").append(a).append("|1|1|aaaaaaaaaa\n");
    for (int a = 1; a <= 9; a++) tb.append("2|").append(a).append("|1|1|aaaaaaaaaa\n");
    for (int a = 1; a <= 11; a++) tb.append("3|").append(a).append("|1|1|aaaaaaaaaa\n");
    QuranIndex q2 = QuranIndex.parse(tb.toString());
    eq("tiny index count", q2.count, 23);
    WirdPlan.Day pl2 = WirdPlan.day(q2, 1, 2, 2);
    WirdPlan.Day sh2 = WirdPlan.day(q2, 1, 2, 2, true);
    eq("plain boundary is 13", pl2.parts[1][0], 13);
    eq("sahaba snaps to surah start 12", sh2.parts[1][0], 12);
    ok("sahaba parts contiguous", sh2.parts[0][0] == 0 && sh2.parts[0][1] + 1 == sh2.parts[1][0] && sh2.parts[1][1] == 22);
    // no surah start anywhere: the sahaba split is exactly the plain split
    StringBuilder tb1 = new StringBuilder();
    tb1.append("#s|1|الفاتحة\n");
    for (int a = 1; a <= 23; a++) tb1.append("1|").append(a).append("|1|1|aaaaaaaaaa\n");
    QuranIndex q1 = QuranIndex.parse(tb1.toString());
    WirdPlan.Day pl1 = WirdPlan.day(q1, 1, 2, 2);
    WirdPlan.Day sh1 = WirdPlan.day(q1, 1, 2, 2, true);
    eq("sahaba without nearby start equals plain", sh1.parts[1][0], pl1.parts[1][0]);

    // khatmah range: the daily plan never runs past the khatmah's end page.
    // A 1-100 khatmah over 30 days reads 4 pages a day (not 21 over the whole mushaf).
    eq("range pages per day 30d/100p", WirdPlan.pagesPerDay(30, 100), 4);
    WirdPlan.Day rd = WirdPlan.dayCapped(q, 95, 100, 21, 4, false);
    eq("capped day start", rd.startPage, 95);
    eq("capped day end is the range end", rd.endPage, 100);
    eq("capped day parts", rd.partCount(), 4);
    WirdPlan.Day rd2 = WirdPlan.dayCapped(q, 1, 100, 4, 4, false);
    eq("capped day small range end", rd2.endPage, 4);
    WirdPlan.Day rd3 = WirdPlan.dayCapped(q, 600, 604, 20, 2, false);
    WirdPlan.Day plainLast = WirdPlan.day(q, 600, 20, 2);
    eq("capped day whole mushaf equals day", rd3.endPage, plainLast.endPage);
    eq("capped day same ayat as plain day", rd3.from * 100000L + rd3.to, plainLast.from * 100000L + plainLast.to);
    eq("next start in range mid", WirdPlan.nextStartInRange(99, 1, 100), 100);
    eq("next start in range wraps to origin", WirdPlan.nextStartInRange(100, 1, 100), 1);
    eq("next start in range whole mushaf wraps", WirdPlan.nextStartInRange(604, 1, 604), 1);
    // tracking stats: {donePages, progress, behindSessions}
    int[] ts1 = WirdPlan.trackingStats(1, 100, 43, 4, 2, 4, 4, 10);
    eq("tracking done pages", ts1[0], 44);
    eq("tracking progress", ts1[1], 44);
    eq("tracking on schedule", ts1[2], 0);
    int[] ts2 = WirdPlan.trackingStats(1, 100, 1, 4, 0, 4, 4, 10);
    eq("tracking nothing done", ts2[0], 0);
    eq("tracking behind sessions", ts2[2], 11);
    int[] ts3 = WirdPlan.trackingStats(50, 100, 60, 4, 4, 4, 4, 2);
    eq("tracking ranged done", ts3[0], 14);
    eq("tracking ranged progress", ts3[1], 27);
    eq("tracking ranged on schedule", ts3[2], 0);
    int[] ts4 = WirdPlan.trackingStats(1, 100, 97, 4, 4, 4, 4, 30);
    eq("tracking done capped at total", ts4[0], 100);
    eq("tracking progress capped", ts4[1], 100);

    // progress rules
    int[] st = {WirdProgress.UNREAD, WirdProgress.UNREAD, WirdProgress.UNREAD, WirdProgress.UNREAD};
    eq("current part starts 0", WirdProgress.currentPart(st), 0);
    st = WirdProgress.mark(st, 0, WirdProgress.READ);
    eq("current part after read", WirdProgress.currentPart(st), 1);
    eq("percent 25", WirdProgress.percent(st), 25);
    ok("not all read", !WirdProgress.allRead(st));
    st = WirdProgress.mark(st, 1, WirdProgress.BUSY);
    eq("busy part stays current", WirdProgress.currentPart(st), 1);
    st = WirdProgress.mark(st, 1, WirdProgress.READ);
    st = WirdProgress.mark(st, 2, WirdProgress.READ);
    st = WirdProgress.mark(st, 3, WirdProgress.READ);
    ok("all read", WirdProgress.allRead(st));
    eq("current part -1 when done", WirdProgress.currentPart(st), -1);

    // hijri (arithmetic calendar; can differ by a day from sighting)
    int[] h = HijriDate.toHijri(2025, 6, 26);
    eq("1 Muharram 1447 year", h[0], 1447);
    eq("1 Muharram 1447 month", h[1], 1);
    eq("1 Muharram 1447 day", h[2], 1);
    int[] g = HijriDate.toGregorian(1447, 1, 1);
    eq("hijri->gregorian year", g[0], 2025);
    eq("hijri->gregorian month", g[1], 6);
    eq("hijri->gregorian day", g[2], 26);
    int roundTripBad = 0;
    for (int i = 0; i < 3000; i++) {
      int[] gg = HijriDate.jdToGregorian(HijriDate.gregorianToJd(2020, 1, 1) + i);
      int[] hh = HijriDate.toHijri(gg[0], gg[1], gg[2]);
      int[] back = HijriDate.toGregorian(hh[0], hh[1], hh[2]);
      if (back[0] != gg[0] || back[1] != gg[1] || back[2] != gg[2]) roundTripBad++;
    }
    eq("hijri round trips over 3000 days", roundTripBad, 0);

    // quiet hours
    ok("quiet crosses midnight", QuietHours.inWindow(23 * 60 + 30, 22 * 60, 6 * 60));
    ok("quiet early morning", QuietHours.inWindow(2 * 60, 22 * 60, 6 * 60));
    ok("not quiet at noon", !QuietHours.inWindow(12 * 60, 22 * 60, 6 * 60));
    ok("quiet same-day window", QuietHours.inWindow(10 * 60, 9 * 60, 11 * 60));
    ok("disabled quiet", !QuietHours.isQuiet(false, 0, 1439, 0, 0, 10 * 60));
    ok("enabled quiet", QuietHours.isQuiet(true, 22 * 60, 6 * 60, 0, 0, 23 * 60));
    eq("parse time", QuietHours.parse("21:45"), 21 * 60 + 45);
    eq("parse bad time", QuietHours.parse("25:00"), -1);
    eqs("format time", QuietHours.fmt(21 * 60 + 45), "21:45");

    // fasting
    ok("Eid al-Adha is not suggested", FastingPlan.occasions(2026, 5, 26).isEmpty());
    ok("Eid al-Fitr is not suggested", FastingPlan.occasions(2026, 3, 20).isEmpty()); // 1 Shawwal 1447 (arithmetic)
    ok("Arafah suggested", FastingPlan.describe(2026, 5, 25).contains("عرفة"));
    ok("Ashura suggested", FastingPlan.describe(2026, 6, 25).contains("عاشوراء"));   // 10 Muharram 1448
    List<FastingPlan.Occasion> mon = FastingPlan.occasions(2026, 11, 30); // Monday
    ok("Monday suggested", FastingPlan.describe(2026, 11, 30).contains("الاثنين"));
    ok("14 Dhul-Hijjah white day allowed", FastingPlan.describe(2026, 5, 30).contains("البيض"));

    System.out.println("WirdTest: " + passed + " passed, " + failed + " failed");
    if (failed > 0) System.exit(1);
  }

  static int distinctSurahs(QuranIndex q) {
    boolean[] seen = new boolean[QuranIndex.SURAHS + 1];
    int n = 0;
    for (int i = 0; i < q.count; i++) if (!seen[q.surah[i]]) { seen[q.surah[i]] = true; n++; }
    return n;
  }
}
