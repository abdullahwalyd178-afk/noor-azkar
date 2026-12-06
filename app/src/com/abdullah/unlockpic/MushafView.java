package com.abdullah.unlockpic;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.view.View;

import java.util.ArrayList;
import java.util.List;

/**
 * Draws one mushaf page the way the page font lays it out.
 *
 * Every row of the glyph database is one drawn item on a line, in reading order:
 * type 1 = a word glyph, drawn with that page's QCF4 face; type 6 = a surah name banner, drawn with
 * the BSML face; type 2 = an ayah marker, drawn as the ayah number in Arabic-Indic digits because
 * the marker code points (F102..F8D3) have no glyph in any face shipped with the app.
 *
 * Lines are laid out top to bottom, each centred, and the type size is the largest that keeps the
 * widest line inside the view. No bidi reordering is applied: the database already stores glyphs in
 * mushaf order.
 *
 * Tap support (added for the word sheet, without touching the sizing): every word glyph's drawn
 * rectangle is recorded during onDraw, so wordAt(x, y) resolves a tap to (surah, ayah, wordId).
 * setHighlightedWord draws a translucent gold wash behind one word (used while reciting with a
 * reciter that has word timings).
 */
public class MushafView extends View {
  private final Paint wordPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
  private final Paint bannerPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
  private final Paint numberPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
  private final Paint circlePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
  private final Paint highlightPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
  private List<WahyGlyphs.Line> lines = new ArrayList<WahyGlyphs.Line>();
  private int page = 1;
  private final List<WordRect> wordRects = new ArrayList<WordRect>();
  private int hlSura, hlAyah, hlWordId;

  private static final class WordRect {
    final float left, top, right, bottom;
    final int sura, ayah, wordId;
    WordRect(float l, float t, float r, float b, int s, int a, int w) {
      left = l; top = t; right = r; bottom = b; sura = s; ayah = a; wordId = w;
    }
  }

  private static final char[] AR_DIGITS = {'٠', '١', '٢', '٣', '٤', '٥', '٦', '٧', '٨', '٩'};

  public MushafView(Context c) {
    super(c);
    int ink = Store.dark(c) ? 0xFFEDE7DA : 0xFF1B1B1B;
    int mark = Store.dark(c) ? 0xFFD9C79A : 0xFF8A5B2A;
    wordPaint.setColor(ink);
    bannerPaint.setColor(ink);
    numberPaint.setColor(mark);
    numberPaint.setTextAlign(Paint.Align.CENTER);
    circlePaint.setStyle(Paint.Style.STROKE);
    circlePaint.setColor(mark);
    circlePaint.setStrokeWidth(Math.max(1f, Store.dp(c, 1)));
    highlightPaint.setStyle(Paint.Style.FILL);
    highlightPaint.setColor(0x55FFD27A);
    setBackgroundColor(Store.dark(c) ? 0xFF14171C : 0xFFFFFCF4);
  }

  public void setPage(int page, List<WahyGlyphs.Line> lines, Typeface pageFace, Typeface bannerFace) {
    this.page = page;
    this.lines = lines == null ? new ArrayList<WahyGlyphs.Line>() : lines;
    wordPaint.setTypeface(pageFace == null ? Typeface.SERIF : pageFace);
    bannerPaint.setTypeface(bannerFace == null ? Typeface.SERIF : bannerFace);
    numberPaint.setTypeface(Typeface.DEFAULT);
    hlSura = 0;
    hlAyah = 0;
    hlWordId = 0;
    invalidate();
  }

  public int getPage() { return page; }

  /** Highlight one word (by its global word id) while reciting; 0 clears the highlight. */
  public void setHighlightedWord(int sura, int ayah, int wordId) {
    hlSura = sura;
    hlAyah = ayah;
    hlWordId = wordId;
    invalidate();
  }

  /** The word under a tap, as {surah, ayah, wordId}, or null when the tap hit no word. */
  public int[] wordAt(float x, float y) {
    for (WordRect r : wordRects) {
      if (x >= r.left && x <= r.right && y >= r.top && y <= r.bottom) {
        return new int[]{r.sura, r.ayah, r.wordId};
      }
    }
    return null;
  }

  protected void onDraw(Canvas canvas) {
    super.onDraw(canvas);
    wordRects.clear();
    if (lines.isEmpty()) return;
    int w = getWidth(), h = getHeight();
    if (w <= 0 || h <= 0) return;

    int pad = Math.max(8, w / 26);
    float availW = w - pad * 2f;
    int rows = lines.size();
    float rowH = (h - pad * 2f) / rows;

    // Measure every line at a reference size, then pick the largest size that fits the widest line
    // and the tallest row.
    // NOTE: the QCF Uthmani face has very tall diacritic stacks, so its ink spans far more than
    // the nominal text size. Sizing from rowH * 0.68 made neighbouring lines' glyphs overlap
    // (the bug seen on dense pages such as Al-An'am p.150). Size from the faces' real
    // ascent+descent instead, so one line's full ink fits inside one row.
    final float ref = 100f;
    wordPaint.setTextSize(ref);
    bannerPaint.setTextSize(ref);
    numberPaint.setTextSize(ref * 0.62f);
    float widest = 0f;
    for (WahyGlyphs.Line line : lines) {
      float total = 0f;
      for (WahyGlyphs.Glyph g : line.glyphs) total += advance(g);
      if (total > widest) widest = total;
    }
    if (widest <= 0f) return;
    Paint.FontMetrics wordFm = wordPaint.getFontMetrics();
    Paint.FontMetrics bannerFm = bannerPaint.getFontMetrics();
    float span = Math.max(wordFm.descent - wordFm.ascent, bannerFm.descent - bannerFm.ascent);
    if (span <= 0f) span = ref;
    float sizeByHeight = ref * (rowH * 0.94f / span);
    float size = Math.min(ref * (availW / widest), sizeByHeight);
    if (size < 4f) size = 4f;
    float k = size / ref;
    wordPaint.setTextSize(size);
    bannerPaint.setTextSize(size);
    numberPaint.setTextSize(size * 0.62f);

    // Centre each line's full ink span inside its row, instead of a fixed 0.72 fraction.
    float ascent = Math.min(wordFm.ascent, bannerFm.ascent) * k;
    float inkSpan = span * k;
    float baseline = pad + (-ascent) + (rowH - inkSpan) / 2f;
    for (WahyGlyphs.Line line : lines) {
      float total = 0f;
      for (WahyGlyphs.Glyph g : line.glyphs) total += advance(g) * k;
      float x = pad + Math.max(0f, (availW - total) / 2f);
      for (WahyGlyphs.Glyph g : line.glyphs) {
        float adv = advance(g) * k;
        if (g.isWord()) {
          float top = baseline + ascent;
          wordRects.add(new WordRect(x, top, x + adv, top + inkSpan, g.sura, g.ayah, g.wordId));
          if (g.wordId > 0 && g.wordId == hlWordId && g.sura == hlSura && g.ayah == hlAyah) {
            canvas.drawRect(x, top, x + adv, top + inkSpan, highlightPaint);
          }
          if (g.code != null && g.code.length() > 0) canvas.drawText(g.code, x, baseline, wordPaint);
        } else if (g.isBanner()) {
          if (g.code != null && g.code.length() > 0) canvas.drawText(g.code, x, baseline, bannerPaint);
        } else if (g.isMarker()) {
          String num = ayahNumber(g.ayah);
          if (num.length() > 0) {
            float cx = x + adv / 2f;
            float cy = baseline - size * 0.30f;
            canvas.drawCircle(cx, cy, size * 0.42f, circlePaint);
            canvas.drawText(num, cx, cy + size * 0.17f, numberPaint);
          }
        }
        x += adv;
      }
      baseline += rowH;
    }
  }

  private float advance(WahyGlyphs.Glyph g) {
    if (g.isMarker()) return numberPaint.measureText(ayahNumber(g.ayah)) + numberPaint.getTextSize() * 0.9f;
    if (g.code == null || g.code.length() == 0) return 0f;
    return (g.isWord() ? wordPaint : bannerPaint).measureText(g.code);
  }

  private static String ayahNumber(int n) {
    if (n <= 0) return "";
    String digits = String.valueOf(n);
    StringBuilder sb = new StringBuilder(digits.length());
    for (int i = 0; i < digits.length(); i++) {
      char c = digits.charAt(i);
      sb.append(c >= '0' && c <= '9' ? AR_DIGITS[c - '0'] : c);
    }
    return sb.toString();
  }
}
