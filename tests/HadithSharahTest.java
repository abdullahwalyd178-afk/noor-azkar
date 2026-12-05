package com.abdullah.unlockpic;

/** Plain-JDK test for HadithSharah (no Android needed). Run via tests/test_hadith_sharh.sh. */
public final class HadithSharahTest {

  // A small sample asset: one Nawawi excerpt entry and one full Riyad entry.
  private static final String SAMPLE = "{"
      + "\"meta\":{\"version\":1},"
      + "\"entries\":["
      + "{\"collection\":\"nawawi\",\"num\":1,\"text\":\"والمراد بالأعمال: الأعمال الشرعية.\","
      + "\"source\":\"شرح الأربعين النووية المنسوب إلى ابن دقيق العيد\",\"ref\":\"x\",\"excerpt\":true},"
      + "{\"collection\":\"riyad\",\"num\":7,\"text\":\"شرح كامل لهذا الحديث.\","
      + "\"source\":\"دليل الفالحين لابن علان\",\"ref\":\"y\",\"excerpt\":false}"
      + "]}";

  private static void check(boolean condition, String message) {
    if (!condition) throw new AssertionError(message);
  }

  public static void main(String[] args) {
    // lookup: existing entries
    check(HadithSharah.lookup(SAMPLE, "nawawi", 1).contains("الأعمال الشرعية"), "nawawi 1 text");
    check(HadithSharah.lookup(SAMPLE, "riyad", 7).equals("شرح كامل لهذا الحديث."), "riyad 7 text");
    // lookup: nothing invented for missing entries
    check("".equals(HadithSharah.lookup(SAMPLE, "nawawi", 2)), "missing nawawi is empty");
    check("".equals(HadithSharah.lookup(SAMPLE, "qudsi", 1)), "missing qudsi is empty");
    check("".equals(HadithSharah.lookup(SAMPLE, "riyad", 1896)), "missing riyad is empty");
    check("".equals(HadithSharah.lookup(SAMPLE, "", 1)), "empty collection is empty");
    check("".equals(HadithSharah.lookup(SAMPLE, "nawawi", 0)), "num 0 is empty");

    // source attribution travels with the entry
    check(HadithSharah.sourceOf(SAMPLE, "nawawi", 1).contains("ابن دقيق العيد"), "nawawi source names Ibn Daqiq");
    check(HadithSharah.sourceOf(SAMPLE, "riyad", 7).contains("دليل الفالحين"), "riyad source names Dalil al-Falihin");
    check("".equals(HadithSharah.sourceOf(SAMPLE, "nawawi", 2)), "missing source is empty");

    // excerpt flag
    check(HadithSharah.isExcerpt(SAMPLE, "nawawi", 1), "nawawi 1 is an excerpt");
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
    check(nawawiNote.contains("ابن دقيق العيد") || nawawiNote.contains("ابن عثيمين"),
        "nawawi missing note names a sharh (Ibn Daqiq al-Eid or Ibn Uthaymeen)");
    check(HadithSharah.missingNote("riyad").length() > 0, "riyad missing note exists");
    check(!HadithSharah.missingNote("riyad").contains("docs/"), "riyad missing note carries no developer path");
    check(!HadithSharah.missingNote("riyad").contains("لم يُرفق"), "riyad missing note carries no developer wording");
    check(HadithSharah.missingNote("qudsi").length() > 0, "qudsi missing note exists");
    check(HadithSharah.missingNote("unknown").length() > 0, "unknown missing note exists");

    // malformed input never throws and never invents text
    check("".equals(HadithSharah.lookup(null, "nawawi", 1)), "null json lookup");
    check("".equals(HadithSharah.lookup("", "nawawi", 1)), "empty json lookup");
    check("".equals(HadithSharah.lookup("{\"entries\":[{\"collection\":\"nawawi\"", "nawawi", 1)), "truncated json lookup");
    check("".equals(HadithSharah.lookup("not json at all", "nawawi", 1)), "garbage json lookup");
    check(HadithSharah.count("not json at all") == 0, "garbage json count");
    check(!HadithSharah.isExcerpt(null, "nawawi", 1), "null json excerpt");

    // escaped characters inside entry text are unescaped
    String escaped = "{\"entries\":[{\"collection\":\"nawawi\",\"num\":3,\"text\":\"سطر أول\\nسطر ثانٍ\",\"source\":\"مصدر\",\"excerpt\":false}]}";
    check(HadithSharah.lookup(escaped, "nawawi", 3).contains("\n"), "escaped newline is unescaped");

    System.out.println("HADITH SHARH OK");
  }
}
