package com.abdullah.unlockpic;

/** Plain-Java tests for PdfPaging (no Android, no device). Run by tests/test_pdf.sh. */
public class PdfPagingTest {
  private static int checks = 0;

  private static void check(boolean ok, String what) {
    checks++;
    if (!ok) throw new AssertionError("FAILED: " + what);
  }

  private static void eq(Object want, Object got, String what) {
    check(want == null ? got == null : want.equals(got), what + " (want " + want + ", got " + got + ")");
  }

  public static void main(String[] a) {
    // page clamping
    eq(0, PdfPaging.clampPage(0, 10), "first page stays");
    eq(9, PdfPaging.clampPage(9, 10), "last page stays");
    eq(0, PdfPaging.clampPage(-5, 10), "negative clamps to first");
    eq(9, PdfPaging.clampPage(99, 10), "past the end clamps to last");
    eq(0, PdfPaging.clampPage(3, 0), "no pages clamps to 0");

    // next / prev stop at the edges instead of wrapping
    eq(1, PdfPaging.nextPage(0, 10), "next moves forward");
    eq(9, PdfPaging.nextPage(9, 10), "next stops at last");
    eq(0, PdfPaging.prevPage(0, 10), "prev stops at first");
    eq(4, PdfPaging.prevPage(5, 10), "prev moves back");

    // typed page numbers are 1-based
    eq(0, PdfPaging.parsePage("1", 10), "page 1 -> index 0");
    eq(9, PdfPaging.parsePage("10", 10), "page 10 -> index 9");
    eq(9, PdfPaging.parsePage(" 10 ", 10), "spaces are trimmed");
    eq(2, PdfPaging.parsePage("\u0663", 10), "arabic-indic digit 3 -> index 2");
    eq(-1, PdfPaging.parsePage("0", 10), "page 0 is not valid");
    eq(-1, PdfPaging.parsePage("11", 10), "past the end is not valid");
    eq(-1, PdfPaging.parsePage("", 10), "empty is not valid");
    eq(-1, PdfPaging.parsePage(null, 10), "null is not valid");
    eq(-1, PdfPaging.parsePage("صفحة 3", 10), "words are not a page number");
    eq(-1, PdfPaging.parsePage("3", 0), "no pages means nothing is valid");

    // zoom bounds
    eq(1f, PdfPaging.clampZoom(0.2f), "zoom never goes below 1");
    eq(4f, PdfPaging.clampZoom(9f), "zoom never goes above 4");
    check(PdfPaging.zoomStep(1f, 1) > 1f, "zoom in increases");
    eq(1f, PdfPaging.zoomStep(1f, -1), "zoom out at the floor stays at 1");
    eq(4f, PdfPaging.zoomStep(4f, 1), "zoom in at the ceiling stays at 4");

    // render scale: fit to width at zoom 1, capped for memory above 2.5
    eq(2f, PdfPaging.renderScale(1200, 600, 1f), "fit-to-width scale");
    check(Math.abs(PdfPaging.renderScale(1000, 400, 3f) - PdfPaging.baseScale(1000, 400) * PdfPaging.RENDER_CAP) < 0.001f,
        "render scale is capped at 2.5x the fit-to-width scale");
    check(PdfPaging.renderScale(1000, 400, 2f) > PdfPaging.renderScale(1000, 400, 1f), "zoom raises the render scale");
    eq(1f, PdfPaging.renderScale(0, 400, 1f), "no width means scale 1");

    // scroll arithmetic
    eq(0, PdfPaging.maxScroll(500, 900), "short page cannot scroll");
    eq(300, PdfPaging.maxScroll(1200, 900), "long page scrolls by the difference");
    eq(0, PdfPaging.scrollTo(10, -50, 300), "scrolling up stops at the top");
    eq(300, PdfPaging.scrollTo(290, 50, 300), "scrolling down stops at the bottom");
    eq(140, PdfPaging.scrollTo(100, 40, 300), "scrolling moves by the drag");

    // the label the user sees
    eq("1 / 10", PdfPaging.progressLabel(0, 10), "progress label is 1-based");
    eq("10 / 10", PdfPaging.progressLabel(9, 10), "progress label at the end");
    eq("0 / 0", PdfPaging.progressLabel(0, 0), "no pages label");

    System.out.println("PDF PAGING OK (" + checks + " checks)");
  }
}
