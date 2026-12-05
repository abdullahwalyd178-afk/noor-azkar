package com.abdullah.unlockpic;


/** Keeps collection membership distinct from the religious classification of each record. */
final class HadithCollectionPresentation {

  private HadithCollectionPresentation() {}

  static String collectionTitle(boolean qudsi) {
    return qudsi ? "مجموعة الأحاديث القدسية" : "الأربعون النووية";
  }

  static String collectionNote(int qudsiCount, int nabawiCount) {
    return "المجموعة تضم " + qudsiCount + " حديثًا قدسيًا و" + nabawiCount
        + " سجلًا نبويًا ملحقًا؛ السجل النبوي لا يُصنّف حديثًا قدسيًا.";
  }

  static String recordLabel(String kind) {
    if ("nawawi".equals(kind)) return "نووية";
    if ("qudsi".equals(kind)) return "قدسية";
    if ("nabawi".equals(kind)) return "نبوي ملحق بالمجموعة (ليس قدسيًا)";
    return "تصنيف غير محدد";
  }

  static String detailSourceName(String kind) {
    if ("nawawi".equals(kind)) return "الأربعون النووية";
    if ("qudsi".equals(kind)) return "الأحاديث القدسية";
    if ("nabawi".equals(kind)) return "حديث نبوي ملحق بالمجموعة (ليس قدسيًا)";
    return "مجموعة غير محددة";
  }

  /** Title of the unified library screen. */
  static String libraryTitle() {
    return "مكتبة الأحاديث";
  }

  /** Short label of a library filter: all, nawawi, qudsi, riyad or fav. */
  static String filterLabel(String filter) {
    if ("nawawi".equals(filter)) return "النووي";
    if ("qudsi".equals(filter)) return "القدسي";
    if ("riyad".equals(filter)) return "رياض الصالحين";
    if ("fav".equals(filter)) return "المفضلة";
    return "الكل";
  }

  /** Badge shown on every Riyadh as-Salihin row in the unified list. */
  static String riyadBadge() {
    return "رياض الصالحين";
  }
}
