package com.abdullah.unlockpic;

/** Pure display policy for the audited morning/evening Azkar collection. */
final class AzkarDisplayPolicy {
  private AzkarDisplayPolicy() {}

  static boolean shouldDisplay(String category, String policy, boolean evening) {
    if (!"me".equals(category) || !evening) return true;
    return !"morning_only".equals(policy) && !"daily_general".equals(policy);
  }

  static String displayText(String morningText, String eveningText, boolean evening) {
    if (evening && eveningText != null && !eveningText.trim().isEmpty()) return eveningText;
    return morningText == null ? "" : morningText;
  }

  static boolean needsEveningCaution(String policy) {
    return "pending".equals(policy) || "variant_review".equals(policy);
  }
}

