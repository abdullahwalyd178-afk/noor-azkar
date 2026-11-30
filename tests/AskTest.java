package com.abdullah.unlockpic;

/** Unit tests for the pure-Java question search: normalization, tokens, scoring, ranking. */
public final class AskTest {
  static int passed, failed;
  static void ok(String n, boolean c) { if (c) passed++; else { failed++; System.err.println("FAIL " + n); } }
  static void eq(String n, long got, long want) { if (got == want) passed++; else { failed++; System.err.println("FAIL " + n + " got " + got + " want " + want); } }
  static void eqs(String n, String got, String want) { if (want.equals(got)) passed++; else { failed++; System.err.println("FAIL " + n + " got [" + got + "] want [" + want + "]"); } }

  public static void main(String[] args) {
    // normalization: diacritics out, hamza/ya/ta-marbuta folded
    eqs("strip diacritics", AskSearch.norm("الصَّلَاةُ"), "الصلاه");
    eqs("fold hamza", AskSearch.norm("أَحْمَد إبراهيم آمن"), "احمد ابراهيم امن");
    eqs("fold ya", AskSearch.norm("مُصْطَفَى"), "مصطفي");
    eqs("strip tatweel", AskSearch.norm("اللـــه"), "الله");
    eqs("null is empty", AskSearch.norm(null), "");
    eqs("collapse spaces", AskSearch.norm("  ذكر   الله  "), "ذكر الله");

    // tokens: 3+ letters, stopwords dropped, duplicates collapsed
    String[] t = AskSearch.tokens("هل يجوز ذكر الله في العمل؟");
    eq("token count", t.length, 3);
    eqs("token 1", t[0], "ذكر");
    eqs("token 2", t[1], "الله");
    eqs("token 3", t[2], "العمل");
    eq("short words dropped", AskSearch.tokens("من هو").length, 0);
    eq("empty question", AskSearch.tokens("").length, 0);
    eq("duplicates collapsed", AskSearch.tokens("الصلاة الصلاة الصلاة").length, 1);
    ok("token cap", AskSearch.tokens("كلمة كلمات كتاب كتب كاتب مكتوب كلام كلم كلمه كلمي").length <= 8);

    // matching and scoring (tokens are always passed already normalized)
    String niyyah = AskSearch.tokens("النية")[0];
    eqs("token is normalized", niyyah, "النيه");
    ok("direct match", AskSearch.match(AskSearch.norm("النية أساس العمل"), niyyah));
    ok("prefix match", AskSearch.match(AskSearch.norm("بالصلاة تقام"), AskSearch.tokens("الصلاة")[0]));
    ok("no match", !AskSearch.match(AskSearch.norm("الصدقة تطفي الخطيئة"), AskSearch.tokens("الصلاة")[0]));
    eq("two words score 20", AskSearch.scoreNorm(AskSearch.norm("النية أساس العمل"), AskSearch.tokens("النية في العمل")), 20);
    eq("phrase bonus", AskSearch.scoreNorm(AskSearch.norm("النية أساس العمل"), AskSearch.tokens("النية أساس")), 45);
    eq("no match is zero", AskSearch.scoreNorm(AskSearch.norm("الصدقة تطفي الخطيئة"), AskSearch.tokens("الصلاة")), 0);
    eq("empty question scores zero", AskSearch.scoreNorm(AskSearch.norm("النية أساس العمل"), new String[0]), 0);

    // ranking: best score first, shorter passage wins a tie
    String[] texts = {
      AskSearch.norm("الصدقة تطفي الخطيئة كما يطفي الماء النار"),
      AskSearch.norm("النية أساس العمل"),
      AskSearch.norm("النية"),
      AskSearch.norm("الصلاة عمود الدين")
    };
    int[] ord = AskSearch.order(texts, AskSearch.tokens("النية في العمل"));
    eq("two passages match", ord.length, 2);
    eq("best score first", ord[0], 1);
    eq("weaker score second", ord[1], 2);
    String[] tie = { AskSearch.norm("النية أساس كل عمل صالح في الحياة"), AskSearch.norm("النية") };
    int[] ordTie = AskSearch.order(tie, AskSearch.tokens("النية"));
    eq("tie keeps both", ordTie.length, 2);
    eq("shorter passage first", ordTie[0], 1);
    int[] none = AskSearch.order(texts, AskSearch.tokens("الحاسوب"));
    eq("no hits", none.length, 0);
    int[] emptyQ = AskSearch.order(texts, new String[0]);
    eq("empty question ranks nothing", emptyQ.length, 0);

    System.out.println(passed + " passed, " + failed + " failed");
    if (failed > 0) System.exit(1);
  }
}
