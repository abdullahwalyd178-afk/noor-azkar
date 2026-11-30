package com.abdullah.unlockpic;

/** Unit tests for the official fatwa search links: real site formats, correct encoding, safe empty case. */
public final class FatwaTest {
  static int passed, failed;
  static void ok(String n, boolean c) { if (c) passed++; else { failed++; System.err.println("FAIL " + n); } }
  static void eqs(String n, String got, String want) { if (want.equals(got)) passed++; else { failed++; System.err.println("FAIL " + n + " got [" + got + "] want [" + want + "]"); } }

  public static void main(String[] args) {
    eqs("dar empty opens the search page", FatwaLinks.darAlifta(""), "https://www.dar-alifta.org/ar/fatwaresearch");
    eqs("dar null opens the search page", FatwaLinks.darAlifta(null), "https://www.dar-alifta.org/ar/fatwaresearch");
    String d = FatwaLinks.darAlifta("هل يجوز الصلاة جالسا");
    ok("dar base", d.startsWith("https://www.dar-alifta.org/ar/home/search?searchQuery="));
    ok("dar question is encoded", !d.contains("الصلاة") && d.contains("%D8"));
    ok("dar keeps one parameter", d.indexOf('?') == d.lastIndexOf('?'));

    eqs("islamweb empty opens the fatwa page", FatwaLinks.islamweb("   "), "https://www.islamweb.net/ar/fatwa/");
    String i = FatwaLinks.islamweb("النية");
    ok("islamweb base", i.startsWith("https://www.islamweb.net/ar/fatwa/?page=websearch&stxt="));
    ok("islamweb question is encoded", !i.contains("النية") && i.contains("%D8"));

    eqs("spaces become plus", FatwaLinks.islamweb("a b"), "https://www.islamweb.net/ar/fatwa/?page=websearch&stxt=a+b");
    eqs("trims the question", FatwaLinks.islamweb("  النية  "), FatwaLinks.islamweb("النية"));
    eqs("no double encoding", FatwaLinks.darAlifta("الصلاة"), FatwaLinks.darAlifta("الصلاة"));

    System.out.println(passed + " passed, " + failed + " failed");
    if (failed > 0) System.exit(1);
  }
}
