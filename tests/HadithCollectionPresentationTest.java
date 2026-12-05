package com.abdullah.unlockpic;


public final class HadithCollectionPresentationTest {

  private static void check(boolean condition, String message) {

    if (!condition) throw new AssertionError(message);

  }

  public static void main(String[] args) {

    check("الأربعون النووية".equals(HadithCollectionPresentation.collectionTitle(false)), "Nawawi collection title");

    check("مجموعة الأحاديث القدسية".equals(HadithCollectionPresentation.collectionTitle(true)), "Qudsi collection title");

    check(HadithCollectionPresentation.collectionNote(39, 1).contains("39 حديثًا قدسيًا و1 سجلًا نبويًا"), "counts are explicit");

    check(HadithCollectionPresentation.collectionNote(39, 1).contains("لا يُصنّف حديثًا قدسيًا"), "Nabawi classification is explicit");

    check("قدسية".equals(HadithCollectionPresentation.recordLabel("qudsi")), "Qudsi record label");

    check(HadithCollectionPresentation.recordLabel("nabawi").contains("ليس قدسيًا"), "Nabawi record is not mislabeled");

    check(HadithCollectionPresentation.detailSourceName("nabawi").contains("ليس قدسيًا"), "Nabawi detail title is explicit");

    check("تصنيف غير محدد".equals(HadithCollectionPresentation.recordLabel("unknown")), "unknown kind fallback");

    // Library labels (WP3): the unified screen title, filter chips and the Riyad badge.
    check("مكتبة الأحاديث".equals(HadithCollectionPresentation.libraryTitle()), "library title");

    check("الكل".equals(HadithCollectionPresentation.filterLabel("all")), "filter all");

    check("النووي".equals(HadithCollectionPresentation.filterLabel("nawawi")), "filter nawawi");

    check("القدسي".equals(HadithCollectionPresentation.filterLabel("qudsi")), "filter qudsi");

    check("رياض الصالحين".equals(HadithCollectionPresentation.filterLabel("riyad")), "filter riyad");

    check("المفضلة".equals(HadithCollectionPresentation.filterLabel("fav")), "filter fav");

    check("الكل".equals(HadithCollectionPresentation.filterLabel("unknown")), "unknown filter falls back to all");

    check("رياض الصالحين".equals(HadithCollectionPresentation.riyadBadge()), "riyad badge");

    System.out.println("HADITH CLASSIFICATION OK");

  }

}
