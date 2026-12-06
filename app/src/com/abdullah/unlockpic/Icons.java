package com.abdullah.unlockpic;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.view.View;

/**
 * Small vector marks used by the mushaf screens: the eight-point star that carries a surah number,
 * the play arrow on each index row, and the kaaba that marks where a surah was revealed. They are
 * drawn here instead of shipping bitmaps, so every theme's colours apply.
 */
final class Icons {
  private Icons() {}

  /** Eight-point star (two squares turned 45°) with the number in the middle. */
  static View star(Context c, final String label, final int fill, final int textColor) {
    return new View(c) {
      @Override protected void onDraw(Canvas cv) {
        int w = getWidth(), h = getHeight();
        float cx = w / 2f, cy = h / 2f;
        float R = Math.min(w, h) / 2f - 1f;
        Path p = new Path();
        for (int i = 0; i < 16; i++) {
          double a = Math.PI * i / 8.0 - Math.PI / 2.0;
          float r = (i % 2 == 0) ? R : R * 0.74f;
          float x = cx + (float) (r * Math.cos(a));
          float y = cy + (float) (r * Math.sin(a));
          if (i == 0) p.moveTo(x, y); else p.lineTo(x, y);
        }
        p.close();
        Paint fillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        fillPaint.setColor(fill);
        cv.drawPath(p, fillPaint);
        Paint text = new Paint(Paint.ANTI_ALIAS_FLAG);
        text.setColor(textColor);
        text.setTextAlign(Paint.Align.CENTER);
        text.setTextSize(R * 0.66f);
        Typeface face = MushafSkin.naskh();
        text.setTypeface(face == null ? Typeface.DEFAULT_BOLD : face);
        Paint.FontMetrics fm = text.getFontMetrics();
        cv.drawText(label, cx, cy - (fm.ascent + fm.descent) / 2f, text);
      }
    };
  }

  /** Paper plane inside a soft disc: the "open this surah" mark on an index row. */
  static View plane(Context c, final int disc, final int ink) {
    return new View(c) {
      @Override protected void onDraw(Canvas cv) {
        int w = getWidth(), h = getHeight();
        float r = Math.min(w, h) / 2f;
        Paint bg = new Paint(Paint.ANTI_ALIAS_FLAG);
        bg.setColor(disc);
        cv.drawCircle(w / 2f, h / 2f, r, bg);
        Path p = new Path();
        float s = r * 1.05f;
        float cx = w / 2f, cy = h / 2f;
        p.moveTo(cx - s * 0.62f, cy + s * 0.62f);
        p.lineTo(cx + s * 0.72f, cy - s * 0.62f);
        p.lineTo(cx + s * 0.30f, cy + s * 0.68f);
        p.lineTo(cx + s * 0.02f, cy + s * 0.24f);
        p.close();
        Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);
        fill.setColor(ink);
        cv.drawPath(p, fill);
        Path fold = new Path();
        fold.moveTo(cx + s * 0.72f, cy - s * 0.62f);
        fold.lineTo(cx + s * 0.02f, cy + s * 0.24f);
        fold.lineTo(cx + s * 0.30f, cy + s * 0.68f);
        fold.close();
        Paint shade = new Paint(Paint.ANTI_ALIAS_FLAG);
        shade.setColor(ink);
        shade.setAlpha(150);
        cv.drawPath(fold, shade);
      }
    };
  }

  /** Play arrow inside a soft disc: the "open this row" mark on an index row. */
  static View play(Context c, final int disc, final int ink) {
    return new View(c) {
      @Override protected void onDraw(Canvas cv) {
        int w = getWidth(), h = getHeight();
        float r = Math.min(w, h) / 2f;
        Paint bg = new Paint(Paint.ANTI_ALIAS_FLAG);
        bg.setColor(disc);
        cv.drawCircle(w / 2f, h / 2f, r, bg);
        Path p = new Path();
        float s = r * 1.05f;
        float cx = w / 2f, cy = h / 2f;
        // Right-pointing triangle, centred on the disc.
        p.moveTo(cx - s * 0.45f, cy - s * 0.60f);
        p.lineTo(cx + s * 0.65f, cy);
        p.lineTo(cx - s * 0.45f, cy + s * 0.60f);
        p.close();
        Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);
        fill.setColor(ink);
        cv.drawPath(p, fill);
      }
    };
  }

  /** The kaaba: a dark cube with the gold band and the door. */
  static View kaaba(Context c) {
    return new View(c) {
      @Override protected void onDraw(Canvas cv) {
        int w = getWidth(), h = getHeight();
        float bw = w * 0.78f, bh = h * 0.78f;
        float x = (w - bw) / 2f, y = (h - bh) / 2f;
        Paint cube = new Paint(Paint.ANTI_ALIAS_FLAG);
        cube.setColor(0xFF1B1B1B);
        RectF body = new RectF(x, y, x + bw, y + bh);
        cv.drawRoundRect(body, bw * 0.10f, bw * 0.10f, cube);
        Paint gold = new Paint(Paint.ANTI_ALIAS_FLAG);
        gold.setColor(0xFFD8B35F);
        cv.drawRect(x, y + bh * 0.26f, x + bw, y + bh * 0.36f, gold);
        cv.drawRect(x + bw * 0.40f, y + bh * 0.58f, x + bw * 0.60f, y + bh * 0.86f, gold);
      }
    };
  }

  /** Open-mushaf mark: a rounded page with two lines, used next to the current portion. */
  static View page(Context c, final int line, final int paper) {
    return new View(c) {
      @Override protected void onDraw(Canvas cv) {
        int w = getWidth(), h = getHeight();
        float pad = Math.min(w, h) * 0.12f;
        RectF body = new RectF(pad, pad, w - pad, h - pad);
        Paint bg = new Paint(Paint.ANTI_ALIAS_FLAG);
        bg.setColor(paper);
        cv.drawRoundRect(body, pad * 0.9f, pad * 0.9f, bg);
        Paint stroke = new Paint(Paint.ANTI_ALIAS_FLAG);
        stroke.setStyle(Paint.Style.STROKE);
        stroke.setStrokeWidth(Math.max(2f, w * 0.055f));
        stroke.setColor(line);
        cv.drawRoundRect(body, pad * 0.9f, pad * 0.9f, stroke);
        Paint ink = new Paint(Paint.ANTI_ALIAS_FLAG);
        ink.setColor(line);
        float lh = Math.max(2f, h * 0.05f);
        cv.drawRect(w * 0.30f, h * 0.34f, w * 0.70f, h * 0.34f + lh, ink);
        cv.drawRect(w * 0.30f, h * 0.50f, w * 0.70f, h * 0.50f + lh, ink);
        cv.drawRect(w * 0.30f, h * 0.66f, w * 0.56f, h * 0.66f + lh, ink);
      }
    };
  }
}
