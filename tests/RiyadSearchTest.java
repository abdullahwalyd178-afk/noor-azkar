package com.abdullah.unlockpic;

/** Unit tests for the Riyad as-Salihin search: folding, words, matching and ranking. */
public final class RiyadSearchTest {
  static int passed, failed;
  static void ok(String n, boolean c) { if (c) passed++; else { failed++; System.err.println("FAIL " + n); } }
  static void eqs(String n, String got, String want) { if (want.equals(got)) passed++; else { failed++; System.err.println("FAIL " + n + " got [" + got + "] want [" + want + "]"); } }
  static void eqi(String n, int got, int want) { if (got == want) passed++; else { failed++; System.err.println("FAIL " + n + " got [" + got + "] want [" + want + "]"); } }

  static final String HADITH = "وعن ابن عمر رضي الله عنهما أن رسول الله صلى الله عليه وسلم قال: «الحياء من الإيمان»";

  public static void main(String[] args) {
    eqs("norm drops diacritics", RiyadSearch.norm("الْحَيَاء"), "الحياء");
    eqs("norm folds hamza and ta", RiyadSearch.norm("إيمانٌ جماعة"), "ايمان جماعه");
    eqs("norm drops tatweel", RiyadSearch.norm("كتـــــاب"), "كتاب");
    eqs("norm null", RiyadSearch.norm(null), "");

    ok("words drops one-letter words", !RiyadSearch.words("و من الحياء").contains("و"));
    ok("words keeps content words", RiyadSearch.words("الحياء من الإيمان").contains("الحياء"));
    ok("words dedupes", RiyadSearch.words("الصلاة الصلاة").size() == 1);
    ok("empty query has no words", RiyadSearch.words("   ").isEmpty());

    ok("matches a word inside the text", RiyadSearch.matches(HADITH, "الحياء"));
    ok("matches folded spelling", RiyadSearch.matches(HADITH, "الايمان"));
    ok("matches with diacritics in the query", RiyadSearch.matches(HADITH, "الْحَيَاء"));
    ok("all words must be present", RiyadSearch.matches(HADITH, "الحياء الإيمان"));
    ok("a missing word fails", !RiyadSearch.matches(HADITH, "الحياء الزكاة"));
    ok("empty query matches nothing", !RiyadSearch.matches(HADITH, ""));

    ok("score is positive for a match", RiyadSearch.score(HADITH, "الحياء") > 0);
    eqi("score is zero without a match", RiyadSearch.score(HADITH, "الزكاة"), 0);
    ok("phrase outranks a single word",
        RiyadSearch.score(HADITH, "الحياء من الإيمان") > RiyadSearch.score(HADITH, "الحياء"));
    ok("more occurrences score higher",
        RiyadSearch.score("الحياء الحياء", "الحياء") > RiyadSearch.score("الحياء", "الحياء"));

    System.out.println(passed + " passed, " + failed + " failed");
    if (failed > 0) System.exit(1);
  }
}
