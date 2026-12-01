package com.abdullah.unlockpic;

public final class AzkarDisplayPolicyTest {
  private static void check(boolean condition, String message) {
    if (!condition) throw new AssertionError(message);
  }

  public static void main(String[] args) {
    String[] shared = {"same", "variant", "pending", "variant_review"};
    for (String policy : shared) {
      check(AzkarDisplayPolicy.shouldDisplay("me", policy, false), policy + " morning visible");
      check(AzkarDisplayPolicy.shouldDisplay("me", policy, true), policy + " evening visible");
    }
    check(AzkarDisplayPolicy.shouldDisplay("me", "morning_only", false), "morning-only remains in morning");
    check(!AzkarDisplayPolicy.shouldDisplay("me", "morning_only", true), "morning-only excluded from evening");
    check(AzkarDisplayPolicy.shouldDisplay("me", "daily_general", false), "daily-general remains in morning collection");
    check(!AzkarDisplayPolicy.shouldDisplay("me", "daily_general", true), "daily-general excluded from evening");
    check(AzkarDisplayPolicy.shouldDisplay("travel", "morning_only", true), "non-morning/evening categories unaffected");
    check("صيغة المساء".equals(AzkarDisplayPolicy.displayText("صيغة الصباح", "صيغة المساء", true)), "evening variant selected");
    check("صيغة الصباح".equals(AzkarDisplayPolicy.displayText("صيغة الصباح", "", true)), "empty evening text falls back safely");
    check("صيغة الصباح".equals(AzkarDisplayPolicy.displayText("صيغة الصباح", "صيغة المساء", false)), "morning text retained");
    check(AzkarDisplayPolicy.needsEveningCaution("pending"), "pending caution");
    check(AzkarDisplayPolicy.needsEveningCaution("variant_review"), "variant review caution");
    check(!AzkarDisplayPolicy.needsEveningCaution("same"), "no caution for same wording");
    System.out.println("AZKAR DISPLAY POLICY OK");
  }
}
