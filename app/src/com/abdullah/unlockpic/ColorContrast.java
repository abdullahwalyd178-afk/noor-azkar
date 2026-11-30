package com.abdullah.unlockpic;

/** WCAG contrast helpers for opaque sRGB colors used by the app's custom UI. */
final class ColorContrast {
  private static final int BLACK = 0xFF000000;
  private static final int WHITE = 0xFFFFFFFF;

  private ColorContrast() {}

  private static double channel(int value) {
    double c = value / 255.0;
    return c <= 0.04045 ? c / 12.92 : Math.pow((c + 0.055) / 1.055, 2.4);
  }

  static double luminance(int color) {
    return 0.2126 * channel((color >> 16) & 255)
        + 0.7152 * channel((color >> 8) & 255)
        + 0.0722 * channel(color & 255);
  }

  static double ratio(int foreground, int background) {
    double a = luminance(foreground);
    double b = luminance(background);
    return (Math.max(a, b) + 0.05) / (Math.min(a, b) + 0.05);
  }

  static double minimumRatio(int foreground, int backgroundA, int backgroundB) {
    return Math.min(ratio(foreground, backgroundA), ratio(foreground, backgroundB));
  }

  static int readableForeground(int backgroundA, int backgroundB) {
    double white = minimumRatio(WHITE, backgroundA, backgroundB);
    double black = minimumRatio(BLACK, backgroundA, backgroundB);
    return white >= black ? WHITE : BLACK;
  }

  static int ensureContrast(int preferred, int backgroundA, int backgroundB) {
    return minimumRatio(preferred, backgroundA, backgroundB) >= 4.5
        ? preferred : readableForeground(backgroundA, backgroundB);
  }
}

