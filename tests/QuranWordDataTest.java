package com.abdullah.unlockpic;

import java.util.Arrays;
import java.util.List;

/** Plain-JDK tests for QuranWordData (run by tests/test_quran_word_data.sh, no Android needed). */
public final class QuranWordDataTest {
  private static int checks = 0;

  private static void check(boolean cond, String what) {
    checks++;
    if (!cond) throw new AssertionError("FAIL: " + what);
  }

  private static void eq(Object want, Object got, String what) {
    checks++;
    if (want == null ? got != null : !want.equals(got)) {
      throw new AssertionError("FAIL: " + what + " — want <" + want + "> got <" + got + ">");
    }
  }

  public static void main(String[] args) {
    // Morphology parsing (verified samples: 2:229 word 6 «تسريح», 1:1:1 prefix+stem).
    QuranWordData.Segment s = QuranWordData.parseMorphologyLine(
        "2:229:6:1\tتَسْرِيحٌۢ\tN\tVN|VF:2|ROOT:سرح|LEM:تَسْرِيح|M|INDEF|NOM");
    check(s != null, "parse 2:229:6:1");
    eq(2, s.surah, "surah"); eq(229, s.ayah, "ayah"); eq(6, s.word, "word"); eq(1, s.segment, "segment");
    eq("تَسْرِيحٌۢ", s.token, "token"); eq("N", s.pos, "pos");
    eq("سرح", QuranWordData.rootOf(s), "root of tasrih");
    eq("تَسْرِيح", QuranWordData.lemmaOf(s), "lemma of tasrih");
    check(QuranWordData.wordType(s).contains("مصدر"), "wordType has masdar");
    check(QuranWordData.wordType(s).contains("اسم"), "wordType has noun");
    check(QuranWordData.wordType(s).contains("مرفوع"), "wordType has nominative");
    check(QuranWordData.parseMorphologyLine("bad line") == null, "malformed line -> null");
    check(QuranWordData.parseMorphologyLine("1:1:1:1\tبِ\tP\tP|PREF|LEM:ب") != null, "prefix segment parses");
    eq("", QuranWordData.rootOf(QuranWordData.parseMorphologyLine("1:1:1:1\tبِ\tP\tP|PREF|LEM:ب")),
        "prefix has no root");
    List<QuranWordData.Segment> segs = Arrays.asList(
        QuranWordData.parseMorphologyLine("1:1:3:1\tٱل\tP\tDET|PREF|LEM:ال"),
        QuranWordData.parseMorphologyLine("1:1:3:2\tرَّحْمَٰنِ\tN\tROOT:رحم|LEM:رَحْمٰن|MS|GEN|ADJ"));
    eq("رَحْمٰن", QuranWordData.lemmaOf(QuranWordData.stemSegment(segs)), "stem is the N segment");

    // Labels.
    eq("اسم", QuranWordData.posLabel("N"), "pos N");
    eq("فعل", QuranWordData.posLabel("V"), "pos V");
    eq("مصدر", QuranWordData.tagLabel("GERUND"), "tag GERUND");
    eq("معطوف", QuranWordData.roleLabel("CONJ_N"), "role CONJ_N");
    eq("مرفوع", QuranWordData.masaqCaseLabel("NOMINATIVE"), "case NOMINATIVE");
    eq("ZZZ", QuranWordData.tagLabel("ZZZ"), "unknown tag passes through");

    // Normalization + phrase matching (demo rules).
    eq("تسريح", QuranWordData.norm("تَسْرِيحٌۢ"), "norm strips tashkeel");
    eq("الرحمن", QuranWordData.norm("ٱلرَّحْمَٰنِ"), "norm alef variants");
    check(QuranWordData.phraseMatchesWord("أَن يَخَافَآ", "يَخَافَآ"), "phrase contains tapped word");
    check(QuranWordData.phraseMatchesWord("عَلَيْهِمَا", "عليهما"), "phrase equals tapped (norm)");
    check(!QuranWordData.phraseMatchesWord("الطَّلَاقُ", "تَسْرِيحٌ"), "unrelated phrase does not match");

    // HTML stripping.
    eq("«الم» حروف مقطعة لا محل لها.", QuranWordData.stripHtml("<p>«الم» حروف مقطعة لا محل لها.</p>"),
        "stripHtml");

    // Warsh diff (verified: 2:229 Hafs تَأْخُذُوا vs Warsh تَاخُذُوا).
    boolean[] d = QuranWordData.warshDiff("وَلَا يَحِلُّ لَكُمْ أَن تَأْخُذُوا مِمَّا",
        "وَلَا يَحِلُّ لَكُمُۥٓ أَن تَاخُذُوا مِمَّآ");
    check(d != null && d.length == 6, "diff length");
    check(!d[0] && !d[1] && !d[2] && !d[3], "identical words not marked");
    check(d[4], "تَأْخُذُوا vs تَاخُذُوا differs");
    check(QuranWordData.warshDiff("a b c", "a b") == null, "count mismatch -> null");

    System.out.println("QuranWordDataTest OK (" + checks + " checks)");
  }
}
