package com.abdullah.unlockpic;

/**
 * Page, zoom and scroll arithmetic for the PDF reader. Pure Java on purpose so the rules can be
 * unit-tested without a device (tests/test_pdf.sh).
 */
public class PdfPaging {
  public static final float MIN_ZOOM = 1f;
  public static final float MAX_ZOOM = 4f;
  /** Rendering above this zoom would cost a lot of memory for a small gain; the bitmap is scaled up instead. */
  public static final float RENDER_CAP = 2.5f;

  private PdfPaging() {}

  public static int clampPage(int page, int count) {
    if (count <= 0) return 0;
    if (page < 0) return 0;
    if (page > count - 1) return count - 1;
    return page;
  }

  public static int nextPage(int page, int count) {
    return clampPage(page + 1, count);
  }

  public static int prevPage(int page, int count) {
    return clampPage(page - 1, count);
  }

  /** A 1-based page number typed by the user -> 0-based page, or -1 when it is not a page of this file. */
  public static int parsePage(String typed, int count) {
    if (typed == null || count <= 0) return -1;
    String s = typed.trim();
    if (s.length() == 0) return -1;
    StringBuilder digits = new StringBuilder();
    for (int i = 0; i < s.length(); i++) {
      char c = s.charAt(i);
      if (c >= '0' && c <= '9') digits.append(c);
      else if (c >= '\u0660' && c <= '\u0669') digits.append((char) ('0' + (c - '\u0660')));
      else if (c == ' ' || c == '\u060c' || c == ',') continue;
      else return -1;
    }
    if (digits.length() == 0 || digits.length() > 9) return -1;
    long n;
    try {
      n = Long.parseLong(digits.toString());
    } catch (NumberFormatException e) {
      return -1;
    }
    if (n < 1 || n > count) return -1;
    return (int) (n - 1);
  }

  public static float clampZoom(float zoom) {
    if (zoom < MIN_ZOOM) return MIN_ZOOM;
    if (zoom > MAX_ZOOM) return MAX_ZOOM;
    return zoom;
  }

  public static float zoomStep(float zoom, int dir) {
    if (dir > 0) return clampZoom(zoom * 1.25f);
    if (dir < 0) return clampZoom(zoom / 1.25f);
    return clampZoom(zoom);
  }

  /** Bitmap pixels per PDF point when the page is shown at viewWidthPx with zoom 1 (fit to width). */
  public static float baseScale(int viewWidthPx, int pageWidthPts) {
    if (viewWidthPx <= 0 || pageWidthPts <= 0) return 1f;
    return (float) viewWidthPx / (float) pageWidthPts;
  }

  /** Scale the bitmap is rendered at: the display scale, capped so a big page cannot blow up memory. */
  public static float renderScale(int viewWidthPx, int pageWidthPts, float zoom) {
    return baseScale(viewWidthPx, pageWidthPts) * Math.min(clampZoom(zoom), RENDER_CAP);
  }

  public static int maxScroll(int contentHeightPx, int viewHeightPx) {
    int m = contentHeightPx - viewHeightPx;
    return m > 0 ? m : 0;
  }

  public static int scrollTo(int scroll, float dy, int maxScroll) {
    int s = scroll + Math.round(dy);
    if (s < 0) return 0;
    if (s > maxScroll) return maxScroll;
    return s;
  }

  public static String progressLabel(int page, int count) {
    if (count <= 0) return "0 / 0";
    return (clampPage(page, count) + 1) + " / " + count;
  }
}

