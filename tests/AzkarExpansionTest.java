package com.abdullah.unlockpic;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/** Runtime tests for the exact pure-Java expansion logic used by Store and the widget. */
public final class AzkarExpansionTest {
  private static int passed;
  private static int failed;

  private static void check(boolean condition, String message) {
    if (condition) passed++;
    else {
      failed++;
      System.err.println("FAIL: " + message);
    }
  }

  public static void main(String[] args) {
    check(AzkarExpansion.expand(null).isEmpty(), "null entry collection is empty");
    check(AzkarExpansion.expand(Collections.<AzkarExpansion.Entry>emptyList()).isEmpty(),
        "empty collection is empty");

    List<String> expanded = AzkarExpansion.expand(Arrays.asList(
        new AzkarExpansion.Entry("ذكر مكرر", true, 3),
        new AzkarExpansion.Entry("ذكر معطل", false, 4),
        new AzkarExpansion.Entry("   ", true, 2),
        null,
        new AzkarExpansion.Entry(null, true, 2),
        new AzkarExpansion.Entry("ذكر أخير", true, 1)));
    check(expanded.size() == 4, "only enabled non-empty entries are expanded");
    check(expanded.get(0).equals("ذكر مكرر") && expanded.get(1).equals("ذكر مكرر")
        && expanded.get(2).equals("ذكر مكرر") && expanded.get(3).equals("ذكر أخير"),
        "entry order and requested repetition count are preserved");

    check(AzkarExpansion.expand(Arrays.asList(
        new AzkarExpansion.Entry("حد أدنى", true, 0))).equals(Arrays.asList("حد أدنى")),
        "zero count is clamped to one");
    check(AzkarExpansion.expand(Arrays.asList(
        new AzkarExpansion.Entry("حد أقصى", true, 100))).size() == 50,
        "count is capped at fifty");
    check(AzkarExpansion.expand(Arrays.asList(
        new AzkarExpansion.Entry("افتراضي", true, -9))).size() == 1,
        "negative count cannot suppress an enabled entry");
    check(AzkarExpansion.expand(Arrays.asList(
        new AzkarExpansion.Entry("مسافات", true, 1))).get(0).equals("مسافات"),
        "surrounding whitespace is removed");

    System.out.println("azkar expansion tests: passed " + passed + ", failed " + failed);
    System.exit(failed == 0 ? 0 : 1);
  }
}
