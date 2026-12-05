package com.abdullah.unlockpic;

/** Plain-JDK test for HadithSharah (no Android needed). Run via tests/test_hadith_sharh.sh. */
public final class HadithSharahTest {

  // A small sample asset: one Nawawi entry carrying BOTH sharhs
  // (Uthaymeen excerpt in text/source/ref/excerpt, the sharh attributed
  // to Ibn Daqiq al-Eid in the text_ibn_daqiq* fields) and one full
  // Riyad entry. Texts are verbatim from the real asset (v2/v1).
  private static final String SAMPLE = "{"
      + "\"meta\":{\"version\":3},"
      + "\"entries\":["
      + "{\"collection\":\"nawawi\",\"num\":1,\"text\":\""
      + "عَنْ أَمِيرِ المُؤمِنينَ وهو أبو حفص عمر بن الخطاب رضي الله عنه، آلت إليه الخلافة بتعيين" +
      + " أبي بكر الصديق رضي الله عنه له، فهو حسنة من حسنات أبي بكر، ونصبه في الخلافة شرعي، لأن" +
      + " الذي عينه أبو بكر، وأبو بكر تعين بمبايعة الصحابة له في السقيفة، فخلافته شرعية كخلافة أبي" +
      + " بكر، ولقد أحسن أبو بكر اختياراً حيث اختار عمر بن الخطاب رضي الله عنه. وفي قوله سَمِعْتُ" +
      + " دليل على أنه أخذه من النبي صلى الله عليه وسلم بلا واسطة."
      + "\",\"source\":\"شرح الأربعين النووية لابن عثيمين (ت 1421هـ) — نص المكتبة الشاملة السنية (alsunniah.com)، طبعة دار الثريا للنشر\",\"ref\":\"alsunniah.com/book/15786 — الحديث 1: إنما الأعمال بالنيات\",\"excerpt\":true,"
      + "\"text_ibn_daqiq\":\""
      + "والمراد بالأعمال: الأعمال الشرعية. ومعناه: لا يعتد بالأعمال بدون النية مثل الوضوء والغسل" +
      + " والتيمم وكذلك الصلاة والزكاة والصوم والحج والاعتكاف وسائر العبادات."
      + "\",\"source_ibn_daqiq\":\"شرح الأربعين النووية المنسوب إلى ابن دقيق العيد (ت 702هـ) — نص OpenITI (CC BY-NC-SA 4.0)، طبعة مؤسسة الريان 1424هـ/2003م\",\"ref_ibn_daqiq\":\"0702IbnDaqiqCidQushayri.SharhArbacinaNawawiyya.Shamela0011244-ara1 — الحديث 1: إنما الأعمال بالنيات\",\"excerpt_ibn_daqiq\":true},",
      + "{\"collection\":\"riyad\",\"num\":7,\"text\":\"شرح كامل لهذا الحديث.\","
      + "\"source\":\"دليل الفالحين لابن علان\",\"ref\":\"y\",\"excerpt\":false}"
      + "]}";

  private static void check(boolean condition, String message) {
    if (!condition) throw new AssertionError(message);
  }

  public static void main(String[] args) {
    // lookup: existing entries
    check(HadithSharah.lookup(SAMPLE, "nawawi", 1).contains("أبي بكر"), "nawawi 1 text");
    check(HadithSharah.lookup(SAMPLE, "riyad", 7).equals("شرح كامل لهذا الحديث."), "riyad 7 text");
    // lookup: nothing invented for missing entries
    check("".equals(HadithSharah.lookup(SAMPLE, "nawawi", 2)), "missing nawawi is empty");
    check("".equals(HadithSharah.lookup(SAMPLE, "qudsi", 1)), "missing qudsi is empty");
    check("".equals(HadithSharah.lookup(SAMPLE, "riyad", 1896)), "missing riyad is empty");
    check("".equals(HadithSharah.lookup(SAMPLE, "", 1)), "empty collection is empty");
    check("".equals(HadithSharah.lookup(SAMPLE, "nawawi", 0)), "num 0 is empty");

    // source attribution travels with the entry
    check(HadithSharah.sourceOf(SAMPLE, "nawawi", 1).contains("ابن عثيمين"), "nawawi source names Ibn Uthaymeen");
    check(HadithSharah.sourceOf(SAMPLE, "riyad", 7).contains("دليل الفالحين"), "riyad source names Dalil al-Falihin");
    check("".equals(HadithSharah.sourceOf(SAMPLE, "nawawi", 2)), "missing source is empty");

    // per-sharh lookups: both sharhs live in the one entry
    check(HadithSharah.lookupSharah(SAMPLE, "nawawi", 1, HadithSharah.SHARH_UTHAYMEEN).contains("أبي بكر"), "nawawi 1 uthaymeen text");
    check(HadithSharah.lookupSharah(SAMPLE, "nawawi", 1, HadithSharah.SHARH_IBN_DAQIQ).contains("الأعمال الشرعية"), "nawawi 1 ibn-daqiq text");
    check(HadithSharah.sourceOfSharah(SAMPLE, "nawawi", 1, HadithSharah.SHARH_IBN_DAQIQ).contains("ابن دقيق العيد"), "nawawi ibn-daqiq source names Ibn Daqiq");
    check("".equals(HadithSharah.lookupSharah(SAMPLE, "nawawi", 1, "unknown")), "unknown sharh key is empty");
    check("".equals(HadithSharah.lookupSharah(SAMPLE, "nawawi", 2, HadithSharah.SHARH_IBN_DAQIQ)), "missing ibn-daqiq is empty");
    check(HadithSharah.hasSharah(SAMPLE, "nawawi", 1, HadithSharah.SHARH_UTHAYMEEN), "nawawi 1 has uthaymeen");
    check(HadithSharah.hasSharah(SAMPLE, "nawawi", 1, HadithSharah.SHARH_IBN_DAQIQ), "nawawi 1 has ibn-daqiq");
    check(!HadithSharah.hasSharah(SAMPLE, "nawawi", 2, HadithSharah.SHARH_IBN_DAQIQ), "nawawi 2 has no ibn-daqiq");
    check(HadithSharah.isExcerptSharah(SAMPLE, "nawawi", 1, HadithSharah.SHARH_UTHAYMEEN), "nawawi 1 uthaymeen is an excerpt");
    check(HadithSharah.isExcerptSharah(SAMPLE, "nawawi", 1, HadithSharah.SHARH_IBN_DAQIQ), "nawawi 1 ibn-daqiq is an excerpt");
    check(!HadithSharah.isExcerptSharah(SAMPLE, "nawawi", 1, "unknown"), "unknown sharh key is not an excerpt");
    check(!HadithSharah.isExcerptSharah(SAMPLE, "nawawi", 2, HadithSharah.SHARH_UTHAYMEEN), "missing entry is not an excerpt");

    // excerpt flag
    check(!HadithSharah.isExcerpt(SAMPLE, "riyad", 7), "riyad 7 is not an excerpt");
    check(!HadithSharah.isExcerpt(SAMPLE, "nawawi", 2), "missing entry is not an excerpt");

    // count
    check(HadithSharah.count(SAMPLE) == 2, "count is 2");
    check(HadithSharah.count(null) == 0, "null json count is 0");
    check(HadithSharah.count("") == 0, "empty json count is 0");

    // kind -> sharh collection mapping (the nabawi record must never be looked up as qudsi)
    check("nawawi".equals(HadithSharah.collectionForKind("nawawi")), "kind nawawi");
    check("qudsi".equals(HadithSharah.collectionForKind("qudsi")), "kind qudsi");
    check("".equals(HadithSharah.collectionForKind("nabawi")), "kind nabawi has no sharh collection");
    check("".equals(HadithSharah.collectionForKind("unknown")), "unknown kind has no sharh collection");
    check("".equals(HadithSharah.collectionForKind(null)), "null kind has no sharh collection");

    // missing notes name the classical source that would cover the collection
    // Either classical sharh of the Forty is acceptable: the note must name one of them, not invent a grade.
    String nawawiNote = HadithSharah.missingNote("nawawi");
    check(nawawiNote.contains("ابن دقيق العيد") && nawawiNote.contains("ابن عثيمين"),
        "nawawi missing note names both sharhs (Ibn Daqiq al-Eid and Ibn Uthaymeen)");
    check(HadithSharah.missingNote("riyad").contains("دليل الفالحين"), "riyad missing note names the sharh");
    check(HadithSharah.missingNote("qudsi").length() > 0, "qudsi missing note exists");
    check(HadithSharah.missingNote("unknown").length() > 0, "unknown missing note exists");

    // malformed input never throws and never invents text
    check("".equals(HadithSharah.lookup(null, "nawawi", 1)), "null json lookup");
    check("".equals(HadithSharah.lookup("", "nawawi", 1)), "empty json lookup");
    check("".equals(HadithSharah.lookup("{\"entries\":[{\"collection\":\"nawawi\"", "nawawi", 1)), "truncated json lookup");
    check("".equals(HadithSharah.lookup("not json at all", "nawawi", 1)), "garbage json lookup");
    check(HadithSharah.count("not json at all") == 0, "garbage json count");
    check(!HadithSharah.isExcerpt(null, "nawawi", 1), "null json excerpt");

    // the spaced boolean form in the real asset file ("excerpt": true)
    String spaced = "{\"entries\":[{\"collection\":\"nawawi\",\"num\":3,\"text\":\"نص.\",\"source\":\"مصدر\",\"excerpt\": true}]}";
    check(HadithSharah.isExcerpt(spaced, "nawawi", 3), "spaced excerpt flag is read");

    // escaped characters inside entry text are unescaped
    String escaped = "{\"entries\":[{\"collection\":\"nawawi\",\"num\":3,\"text\":\"سطر أول\\nسطر ثانٍ\",\"source\":\"مصدر\",\"excerpt\":false}]}";
    check(HadithSharah.lookup(escaped, "nawawi", 3).contains("\n"), "escaped newline is unescaped");

    System.out.println("HADITH SHARH OK");
  }
}
