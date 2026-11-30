package com.abdullah.unlockpic;

public final class ArabicSearchTest {
  private static void check(boolean condition, String message) {
    if (!condition) throw new AssertionError(message);
  }

  public static void main(String[] args) {
    check("اذكار".equals(ArabicSearch.normalize("أَذْكَارُ")), "diacritics and hamza normalization");
    check("الصلاه".equals(ArabicSearch.normalize("الصَّلَاةُ")), "diacritics and ta marbuta normalization");
    check("ايمان".equals(ArabicSearch.normalize("إِيمَان")), "hamza below normalization");
    check("سبحان الله".equals(ArabicSearch.normalize("سُبْحَانَـ  اللَّهِ")), "tatweel and whitespace normalization");
    check(ArabicSearch.contains("اذكار", "أَذْكَارُ الصباح"), "normalized substring search");
    check(ArabicSearch.contains("الصلاه", "الصَّلَاةُ"), "ta marbuta search");
    check(ArabicSearch.contains(null, "أي نص"), "empty query matches all");
    check(!ArabicSearch.contains("حديث", "ذكر الصباح"), "unrelated query does not match");
    check("".equals(ArabicSearch.normalize(null)), "null normalizes safely");
    System.out.println("ARABIC SEARCH OK");
  }
}
