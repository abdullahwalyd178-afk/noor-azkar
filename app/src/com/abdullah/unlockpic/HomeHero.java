package com.abdullah.unlockpic;

import android.content.Context;
import android.graphics.*;
import android.view.View;
import java.util.Calendar;

/**
 * The home header: a sky that takes its colours from the current prayer time, a sun (or moon at
 * night), a layered mosque silhouette and two hanging lanterns. Drawn in code so it scales to any
 * width and follows the light/dark theme without shipping an image.
 */
public class HomeHero extends View {
  private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
  private final boolean dark;

  public HomeHero(Context c) {
    super(c);
    dark = Store.dark(c);
    setLayerType(LAYER_TYPE_SOFTWARE, null);
  }

  /** Sky colours per prayer window: dawn, day, sunset, night. */
  private int[] sky() {
    int hr = Calendar.getInstance().get(Calendar.HOUR_OF_DAY);
    if (dark) {
      if (hr >= 4 && hr < 6) return new int[]{0xFF1B3B4A, 0xFF0C1F22};
      if (hr >= 6 && hr < 16) return new int[]{0xFF14503F, 0xFF0A211B};
      if (hr >= 16 && hr < 19) return new int[]{0xFF3A2A44, 0xFF10161C};
      return new int[]{0xFF10233A, 0xFF070F18};
    }
    if (hr >= 4 && hr < 6) return new int[]{0xFFF3D9B0, 0xFFEFE6D2};
    if (hr >= 6 && hr < 16) return new int[]{0xFFBFE0DE, 0xFFF4ECDA};
    if (hr >= 16 && hr < 19) return new int[]{0xFFF6D3AE, 0xFFF5EBD8};
    return new int[]{0xFF9FB6C8, 0xFFE7E7DE};
  }

  protected void onDraw(Canvas cv) {
    int w = getWidth(), h = getHeight();
    int[] sk = sky();
    p.setShader(new LinearGradient(0, 0, 0, h, sk[0], sk[1], Shader.TileMode.CLAMP));
    cv.drawRect(0, 0, w, h, p);
    p.setShader(null);

    // sun or moon
    int hr = Calendar.getInstance().get(Calendar.HOUR_OF_DAY);
    boolean night = hr < 6 || hr >= 19;
    float sx = w * 0.24f, sy = h * 0.42f, sr = h * 0.13f;
    p.setColor(night ? 0xFFE8E4D2 : 0xFFF7E4A8);
    cv.drawCircle(sx, sy, sr, p);
    if (night) {
      p.setColor(sk[0]);
      cv.drawCircle(sx + sr * 0.45f, sy - sr * 0.3f, sr * 0.9f, p);
    }

    // mosque silhouette: three domes, two minarets, a wall
    int base = h - 2;
    p.setColor(dark ? 0xFF0B241E : 0xFFCBD5C6);
    float domeR = w * 0.20f;
    cv.drawCircle(w * 0.50f, base - domeR * 0.55f, domeR, p);
    cv.drawRect(w * 0.50f - domeR, base - domeR * 0.55f, w * 0.50f + domeR, base, p);
    cv.drawCircle(w * 0.20f, base - domeR * 0.42f, domeR * 0.62f, p);
    cv.drawRect(w * 0.20f - domeR * 0.62f, base - domeR * 0.42f, w * 0.20f + domeR * 0.62f, base, p);
    cv.drawCircle(w * 0.80f, base - domeR * 0.42f, domeR * 0.62f, p);
    cv.drawRect(w * 0.80f - domeR * 0.62f, base - domeR * 0.42f, w * 0.80f + domeR * 0.62f, base, p);
    for (float mx : new float[]{w * 0.07f, w * 0.93f}) {
      cv.drawRect(mx - w * 0.018f, base - h * 0.62f, mx + w * 0.018f, base, p);
      cv.drawCircle(mx, base - h * 0.62f, w * 0.030f, p);
    }
    // gold finials
    p.setColor(dark ? 0xFFD6B060 : 0xFFA8843C);
    cv.drawCircle(w * 0.50f, base - domeR * 1.62f, w * 0.014f, p);
    cv.drawCircle(w * 0.07f, base - h * 0.66f, w * 0.010f, p);
    cv.drawCircle(w * 0.93f, base - h * 0.66f, w * 0.010f, p);

    // two lanterns hanging from the top edge
    for (float[] ln : new float[][]{{w * 0.16f, h * 0.20f}, {w * 0.28f, h * 0.30f}}) {
      float lx = ln[0], drop = ln[1];
      p.setColor(dark ? 0x66FFFFFF : 0x55303A30);
      cv.drawRect(lx - 1f, 0, lx + 1f, drop, p);
      p.setColor(0xFFE0BE74);
      Path top = new Path();
      top.moveTo(lx - w * 0.032f, drop + h * 0.03f);
      top.lineTo(lx + w * 0.032f, drop + h * 0.03f);
      top.lineTo(lx + w * 0.024f, drop + h * 0.12f);
      top.lineTo(lx - w * 0.024f, drop + h * 0.12f);
      top.close();
      cv.drawPath(top, p);
      p.setColor(0xFFF0D79C);
      cv.drawRect(lx - w * 0.006f, drop + h * 0.12f, lx + w * 0.006f, drop + h * 0.14f, p);
    }
  }
}
