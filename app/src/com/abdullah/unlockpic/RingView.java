package com.abdullah.unlockpic;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.view.View;

/** A circular progress ring: a faint full circle with a rounded arc on top, starting at 12 o'clock. */
public class RingView extends View {
  private final Paint track = new Paint(Paint.ANTI_ALIAS_FLAG);
  private final Paint arc = new Paint(Paint.ANTI_ALIAS_FLAG);
  private final RectF box = new RectF();
  private int progress;
  private final float stroke;

  public RingView(Context c, int trackColor, int arcColor) {
    super(c);
    stroke = Store.dp(c, 12);
    track.setStyle(Paint.Style.STROKE);
    track.setStrokeWidth(stroke);
    track.setColor(trackColor);
    arc.setStyle(Paint.Style.STROKE);
    arc.setStrokeWidth(stroke);
    arc.setStrokeCap(Paint.Cap.ROUND);
    arc.setColor(arcColor);
  }

  public void setProgress(int pct) {
    int p = Math.max(0, Math.min(100, pct));
    if (p != progress) {
      progress = p;
      invalidate();
    }
  }

  /** Recolours the arc at runtime (two-state prayer ring: green count-up after adhan / gold countdown before it). */
  public void setArcColor(int c) {
    arc.setColor(c);
    invalidate();
  }

  protected void onDraw(Canvas cv) {
    float pad = stroke / 2f + 2f;
    box.set(pad, pad, getWidth() - pad, getHeight() - pad);
    cv.drawArc(box, 0, 360, false, track);
    if (progress > 0) cv.drawArc(box, -90, 360f * progress / 100f, false, arc);
  }
}
