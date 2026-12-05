package com.abdullah.unlockpic;

import android.app.Activity;
import android.graphics.Typeface;
import android.os.Bundle;
import android.view.GestureDetector;
import android.view.MotionEvent;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.List;

/** Mushaf pages (604) rendered from the bundled glyph database, swipe or buttons to turn. */
public class MushafActivity extends Activity {
  private MushafView view;
  private TextView caption;
  private int page = 1;
  private final Typeface[] pageFaces = new Typeface[2];
  private Typeface markFace;

  protected void onCreate(Bundle state) {
    super.onCreate(state);
    LinearLayout root = Ui.page(this, "المصحف", -1);
    int requested = getIntent().getIntExtra("page", 0);
    if (requested <= 0) requested = Store.p(this).getInt("mushaf_page", 1);
    page = Math.max(1, Math.min(WahyGlyphs.PAGES, requested));

    caption = Ui.tv(this, "", 14, Store.tx2(this), false);
    caption.setPadding(Store.dp(this, 16), Store.dp(this, 6), Store.dp(this, 16), Store.dp(this, 6));
    root.addView(caption);

    view = new MushafView(this);
    LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, 0, 1f);
    lp.setMargins(Store.dp(this, 8), 0, Store.dp(this, 8), Store.dp(this, 4));
    root.addView(view, lp);

    LinearLayout nav = new LinearLayout(this);
    nav.setOrientation(LinearLayout.HORIZONTAL);
    nav.setPadding(Store.dp(this, 12), Store.dp(this, 4), Store.dp(this, 12), Store.dp(this, 10));
    android.widget.Button prev = Ui.btn(this, "السابق", Store.theme(this)[2], Store.theme(this)[0]);
    android.widget.Button next = Ui.btn(this, "التالي", Store.theme(this)[2], Store.theme(this)[0]);
    prev.setOnClickListener(v -> turn(-1));
    next.setOnClickListener(v -> turn(1));
    LinearLayout.LayoutParams half = new LinearLayout.LayoutParams(0, Store.dp(this, 50), 1f);
    half.rightMargin = Store.dp(this, 6);
    nav.addView(prev, half);
    LinearLayout.LayoutParams half2 = new LinearLayout.LayoutParams(0, Store.dp(this, 50), 1f);
    nav.addView(next, half2);
    root.addView(nav);

    final GestureDetector swipe = new GestureDetector(this, new GestureDetector.SimpleOnGestureListener() {
      public boolean onFling(MotionEvent e1, MotionEvent e2, float vx, float vy) {
        if (e1 == null || e2 == null) return false;
        float dx = e2.getX() - e1.getX();
        float dy = e2.getY() - e1.getY();
        if (Math.abs(dx) < 90 || Math.abs(dx) < Math.abs(dy)) return false;
        turn(dx < 0 ? 1 : -1);
        return true;
      }
    });
    view.setOnTouchListener((v, event) -> swipe.onTouchEvent(event));

    if (!WahyGlyphs.ensureReady(this)) {
      root.addView(Ui.tv(this, "تعذّر فتح ملفات المصحف.", 15, 0xFFC0392B, true));
      return;
    }
    render();
  }

  private void turn(int delta) {
    int target = page + delta;
    if (target < 1 || target > WahyGlyphs.PAGES) return;
    page = target;
    render();
  }

  private void render() {
    List<WahyGlyphs.Line> lines = WahyGlyphs.page(this, page);
    int slot = page % 2;
    if (pageFaces[slot] == null) pageFaces[slot] = MushafFonts.page(this, page);
    if (markFace == null) markFace = MushafFonts.markers(this);
    view.setPage(page, lines, pageFaces[slot], markFace);
    String surah = "";
    for (WahyGlyphs.Line line : lines) {
      for (WahyGlyphs.Glyph g : line.glyphs) {
        if (g.sura > 0) { surah = WahyGlyphs.surahName(this, g.sura); break; }
      }
      if (surah.length() > 0) break;
    }
    caption.setText((surah.length() > 0 ? "سورة " + surah + " — " : "") + "صفحة " + page + " من " + WahyGlyphs.PAGES);
    Store.p(this).edit().putInt("mushaf_page", page).apply();
  }
}
