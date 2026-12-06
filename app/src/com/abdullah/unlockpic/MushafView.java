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
 */
public class MushafView extends View {
  private final Paint wordPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
  private final Paint bannerPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
  private final Paint numberPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
  private final Paint circlePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
  private List<WahyGlyphs.Line> lines = new ArrayList<WahyGlyphs.Line>();
  private int page = 1;
  private final ArrayList<float[]> hitRects = new ArrayList<float[]>();
  private final ArrayList<WahyGlyphs.Glyph> hitGlyphs = new ArrayList<WahyGlyphs.Glyph>();
  private final Paint hlWord = new Paint();
  private final Paint hlAyah = new Paint();
  private int selSura, selAyah, selWord;
  private boolean night;

  private static final char[] AR_DIGITS = {'٠', '١', '٢', '٣', '٤', '٥', '٦', '٧', '٨', '٩'};

  public MushafView(Context c) {
    super(c);
    int ink = 0xFF1B1B1B;
    int mark = 0xFF8A5B2A;
    wordPaint.setColor(ink);
    bannerPaint.setColor(ink);
    numberPaint.setColor(mark);
    numberPaint.setTextAlign(Paint.Align.CENTER);
    hlWord.setColor(0x99F1D77B);
    hlAyah.setColor(0x44F1D77B);
    circlePaint.setStyle(Paint.Style.STROKE);
    circlePaint.setColor(mark);
    circlePaint.setStrokeWidth(Math.max(1f, Store.dp(c, 1)));
    setBackgroundColor(0xFFFBF3DC);
  }

  public void setPage(int page, List<WahyGlyphs.Line> lines, Typeface pageFace, Typeface bannerFace) {
    this.page = page;
    this.lines = lines == null ? new ArrayList<WahyGlyphs.Line>() : lines;
    wordPaint.setTypeface(pageFace == null ? Typeface.SERIF : pageFace);
    bannerPaint.setTypeface(bannerFace == null ? Typeface.SERIF : bannerFace);
    numberPaint.setTypeface(Typeface.DEFAULT);
    invalidate();
  }

  public int getPage() { return page; }

  /** Night page: dark background, light ink (the tajweed colours stay as the font draws them). */
  public void setNight(boolean on) {
    night = on;
    wordPaint.setColor(on ? 0xFFEDE7DA : 0xFF1B1B1B);
    bannerPaint.setColor(on ? 0xFFEDE7DA : 0xFF1B1B1B);
    numberPaint.setColor(on ? 0xFFD9C79A : 0xFF8A5B2A);
    circlePaint.setColor(on ? 0xFFD9C79A : 0xFF8A5B2A);
    setBackgroundColor(on ? 0xFF14171C : 0xFFFBF3DC);
    invalidate();
  }

  /** Mark one word (and softly its whole ayah). Pass sura 0 to clear. */
  public void select(int sura, int ayah, int wordId) {
    selSura = sura; selAyah = ayah; selWord = wordId;
    invalidate();
  }

  /** The word under a tap, as {surah, ayah, wordId}, or null when the tap hit no word. */
  public int[] wordAt(float x, float y) {
    WahyGlyphs.Glyph g = hit(x, y);
    if (g == null || g.sura <= 0 || g.ayah <= 0) return null;
    return new int[]{g.sura, g.ayah, g.isWord() ? g.wordId : 0};
  }

  /** Recitation highlight: same paint as a tap selection, so the recited word glows. */
  public void setHighlightedWord(int sura, int ayah, int wordId) {
    select(sura, ayah, wordId);
  }

  /** The glyph under a touch point (word or ayah marker), or null. */
  public WahyGlyphs.Glyph hit(float x, float y) {
    for (int i = 0; i < hitRects.size(); i++) {
      float[] r = hitRects.get(i);
      if (x >= r[0] && x <= r[2] && y >= r[1] && y <= r[3]) return hitGlyphs.get(i);
    }
    return null;
  }

  protected void onDraw(Canvas canvas) {
    super.onDraw(canvas);
    if (lines.isEmpty()) return;
    int w = getWidth(), h = getHeight();
    if (w <= 0 || h <= 0) return;

    int pad = Math.max(8, w / 26);
    float availW = w - pad * 2f;
    int rows = lines.size();
    float rowH = (h - pad * 2f) / rows;

    // Measure every line at a reference size, then pick the largest size that fits the widest line
    // and the tallest row.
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
    // Row height limits the size: the QCF faces' real ink is about 1.4 em tall (the nominal
    // ascent+descent is far larger and would shrink the page), so size = rowH * 0.94 / 1.4.
    float size = Math.min(ref * (availW / widest), rowH * 0.67f);
    if (size < 4f) size = 4f;
    wordPaint.setTextSize(size);
    bannerPaint.setTextSize(size);
    numberPaint.setTextSize(size * 0.62f);

    hitRects.clear();
    hitGlyphs.clear();
    float baseline = pad + rowH * 0.72f;
    float rowTop = pad;
    for (WahyGlyphs.Line line : lines) {
      float total = 0f;
      for (WahyGlyphs.Glyph g : line.glyphs) total += advance(g);
      float x = pad + Math.max(0f, (availW - total) / 2f);
      for (WahyGlyphs.Glyph g : line.glyphs) {
        float adv = advance(g);
        if ((g.isWord() || g.isMarker()) && g.sura > 0) {
          float top = rowTop;
          hitRects.add(new float[]{x, top, x + adv, top + rowH});
          hitGlyphs.add(g);
          if (selSura > 0 && g.sura == selSura && g.ayah == selAyah) {
            boolean sw = g.isWord() && g.wordId == selWord && selWord > 0;
            canvas.drawRect(x, top + rowH * 0.06f, x + adv, top + rowH * 0.94f, sw ? hlWord : hlAyah);
          }
        }
        if (g.isWord()) {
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
      rowTop += rowH;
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
