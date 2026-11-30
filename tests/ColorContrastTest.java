package com.abdullah.unlockpic;

public final class ColorContrastTest {
  private static void check(boolean condition, String message) {
    if (!condition) throw new AssertionError(message);
  }

  public static void main(String[] args) {
    check(Math.abs(ColorContrast.ratio(0xFFFFFFFF, 0xFF000000) - 21.0) < 0.01, "black/white contrast ratio");
    int orange = 0xFFC77A2E;
    int pink = 0xFFD0668F;
    int selected = ColorContrast.readableForeground(orange, pink);
    check(selected == 0xFF000000, "bright theme gradients should use dark text");
    check(ColorContrast.minimumRatio(selected, orange, pink) >= 4.5, "selected text meets AA contrast on both stops");
    check(ColorContrast.ensureContrast(0xFFFFFFFF, orange, pink) == selected, "unsafe preferred color is replaced");
    check(ColorContrast.ensureContrast(0xFFF0C43C, 0xFF06214F, 0xFF06214F) == 0xFFF0C43C,
        "already accessible theme accent is preserved");
    System.out.println("COLOR CONTRAST OK");
  }
}
