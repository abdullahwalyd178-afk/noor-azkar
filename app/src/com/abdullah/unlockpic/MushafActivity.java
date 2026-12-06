package com.abdullah.unlockpic;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.graphics.Typeface;
import android.os.Bundle;
import android.os.Handler;
import android.view.GestureDetector;
import android.view.MotionEvent;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.List;

/**
 * Mushaf pages (604) rendered from the bundled glyph database, swipe or buttons to turn.
 * Tap a word to open its sheet (WordSheet); the reciter bar at the bottom plays the page's
 * ayat (Yasser al-Dosari by default) and, for reciters with word timings, highlights each
 * word as it is recited.
 */
public class MushafActivity extends Activity {
  private MushafView view;
  private TextView caption;
  private int page = 1;
  private final Typeface[] pageFaces = new Typeface[2];
  private Typeface markFace;
  private final List<int[]> pageAyahs = new ArrayList<int[]>();

  private Button playBtn;
  private Button reciterBtn;
  private Button continueBtn;
  private boolean reciting = false;
  private boolean reciteContinue = false;
  private int reciteSura, reciteAyah;
  private List<QuranWordInfo.WordTiming> reciteTimings;
  private final Handler reciteHandler = new Handler();
  private final Runnable recitePoll = new Runnable() {
    public void run() {
      if (!reciting) return;
      int pos = QuranAudio.position();
      if (pos >= 0 && reciteTimings != null && !reciteTimings.isEmpty()) {
        float sec = pos / 1000f;
        int wordId = 0;
        for (QuranWordInfo.WordTiming t : reciteTimings) {
          if (t.start <= sec) wordId = t.wordId;
          else break;
        }
        view.setHighlightedWord(reciteSura, reciteAyah, wordId);
      }
      reciteHandler.postDelayed(this, 180);
    }
  };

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

    android.widget.Button extras = Ui.btn(this, "معاني ومتشابهات وفوائد الآية", Store.dark(this) ? 0xFF343B4D : 0xFFE6DCC3, Store.tx(this));
    extras.setOnClickListener(v -> pickAyah());
    LinearLayout.LayoutParams el = new LinearLayout.LayoutParams(-1, Store.dp(this, 46));
    el.setMargins(Store.dp(this, 12), Store.dp(this, 2), Store.dp(this, 12), 0);
    root.addView(extras, el);

    buildReciterBar(root);

    final GestureDetector swipe = new GestureDetector(this, new GestureDetector.SimpleOnGestureListener() {
      public boolean onFling(MotionEvent e1, MotionEvent e2, float vx, float vy) {
        if (e1 == null || e2 == null) return false;
        float dx = e2.getX() - e1.getX();
        float dy = e2.getY() - e1.getY();
        if (Math.abs(dx) < 90 || Math.abs(dx) < Math.abs(dy)) return false;
        turn(dx < 0 ? 1 : -1);
        return true;
      }

      public boolean onSingleTapUp(MotionEvent e) {
        if (e == null) return false;
        int[] hit = view.wordAt(e.getX(), e.getY());
        if (hit == null || hit[0] <= 0 || hit[1] <= 0) return false;
        Intent it = new Intent(MushafActivity.this, WordSheet.class);
        it.putExtra("surah", hit[0]);
        it.putExtra("ayah", hit[1]);
        if (hit[2] > 0) it.putExtra("wordId", hit[2]);
        startActivity(it);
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

  private void buildReciterBar(LinearLayout root) {
    LinearLayout bar = new LinearLayout(this);
    bar.setOrientation(LinearLayout.HORIZONTAL);
    bar.setPadding(Store.dp(this, 12), Store.dp(this, 2), Store.dp(this, 12), Store.dp(this, 10));

    playBtn = Ui.btn(this, "▶ استماع", Store.theme(this)[2], Store.theme(this)[0]);
    playBtn.setOnClickListener(v -> {
      if (reciting) stopRecitation();
      else startRecitation();
    });
    LinearLayout.LayoutParams pl = new LinearLayout.LayoutParams(0, Store.dp(this, 50), 1f);
    pl.rightMargin = Store.dp(this, 6);
    bar.addView(playBtn, pl);

    reciterBtn = Ui.btn(this, QuranAudio.reciterLabel(this), Store.dark(this) ? 0xFF343B4D : 0xFFE6DCC3, Store.tx(this));
    reciterBtn.setOnClickListener(v -> {
      QuranAudio.toggleReciter(this);
      reciterBtn.setText(QuranAudio.reciterLabel(this));
      if (reciting) startRecitation();
    });
    LinearLayout.LayoutParams rl = new LinearLayout.LayoutParams(0, Store.dp(this, 50), 1f);
    rl.rightMargin = Store.dp(this, 6);
    bar.addView(reciterBtn, rl);

    continueBtn = Ui.btn(this, "استمرار: إيقاف", Store.dark(this) ? 0xFF343B4D : 0xFFE6DCC3, Store.tx(this));
    continueBtn.setOnClickListener(v -> {
      reciteContinue = !reciteContinue;
      continueBtn.setText(reciteContinue ? "استمرار: تشغيل" : "استمرار: إيقاف");
    });
    LinearLayout.LayoutParams cl = new LinearLayout.LayoutParams(0, Store.dp(this, 50), 1f);
    bar.addView(continueBtn, cl);

    root.addView(bar);
  }

  private void startRecitation() {
    if (pageAyahs.isEmpty()) return;
    int[] first = pageAyahs.get(0);
    playAyah(first[0], first[1]);
  }

  private void playAyah(int sura, int ayah) {
    reciteSura = sura;
    reciteAyah = ayah;
    reciting = true;
    if (playBtn != null) playBtn.setText("■ إيقاف");
    reciteTimings = QuranWordInfo.wordTimingsForAyah(this, sura, ayah, QuranAudio.reciter(this));
    view.setHighlightedWord(0, 0, 0);
    reciteHandler.removeCallbacks(recitePoll);
    reciteHandler.postDelayed(recitePoll, 180);
    QuranAudio.playAyah(this, sura, ayah, () -> onAyahFinished());
  }

  private void onAyahFinished() {
    reciteHandler.removeCallbacks(recitePoll);
    view.setHighlightedWord(0, 0, 0);
    if (!reciting) return;
    if (!reciteContinue) {
      reciting = false;
      if (playBtn != null) playBtn.setText("▶ استماع");
      return;
    }
    int next = -1;
    for (int i = 0; i < pageAyahs.size(); i++) {
      if (pageAyahs.get(i)[0] == reciteSura && pageAyahs.get(i)[1] == reciteAyah) {
        next = i + 1;
        break;
      }
    }
    if (next < 0 || next >= pageAyahs.size()) {
      reciting = false;
      if (playBtn != null) playBtn.setText("▶ استماع");
      return;
    }
    int[] k = pageAyahs.get(next);
    playAyah(k[0], k[1]);
  }

  private void stopRecitation() {
    reciting = false;
    reciteHandler.removeCallbacks(recitePoll);
    QuranAudio.stop();
    view.setHighlightedWord(0, 0, 0);
    if (playBtn != null) playBtn.setText("▶ استماع");
  }

  protected void onDestroy() {
    super.onDestroy();
    stopRecitation();
  }

  /** Let the reader pick one ayah of the current page, then open its mutashabih cards and benefits. */
  private void pickAyah() {
    List<WahyGlyphs.Line> lines = WahyGlyphs.page(this, page);
    final List<int[]> keys = new ArrayList<int[]>();
    final List<String> labels = new ArrayList<String>();
    for (WahyGlyphs.Line line : lines) {
      for (WahyGlyphs.Glyph g : line.glyphs) {
        if (g.sura <= 0 || g.ayah <= 0) continue;
        boolean seen = false;
        for (int[] k : keys) {
          if (k[0] == g.sura && k[1] == g.ayah) { seen = true; break; }
        }
        if (seen) continue;
        keys.add(new int[]{g.sura, g.ayah});
        String name = WahyGlyphs.surahName(this, g.sura);
        labels.add((name.length() > 0 ? name : "سورة " + g.sura) + " — الآية " + g.ayah);
      }
    }
    if (keys.isEmpty()) {
      new AlertDialog.Builder(this).setMessage("مفيش آيات في الصفحة دي.").setPositiveButton("تمام", null).show();
      return;
    }
    new AlertDialog.Builder(this)
        .setTitle("اختار آية من صفحة " + page)
        .setItems(labels.toArray(new String[0]), (d, which) -> {
          int[] k = keys.get(which);
          Intent it = new Intent(this, AyahExtrasActivity.class);
          it.putExtra("surah", k[0]);
          it.putExtra("ayah", k[1]);
          startActivity(it);
        })
        .show();
  }

  private void turn(int delta) {
    int target = page + delta;
    if (target < 1 || target > WahyGlyphs.PAGES) return;
    stopRecitation();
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
    pageAyahs.clear();
    int[] firstAyah = null;
    for (WahyGlyphs.Line line : lines) {
      for (WahyGlyphs.Glyph g : line.glyphs) {
        if (g.sura > 0) {
          if (surah.length() == 0) surah = WahyGlyphs.surahName(this, g.sura);
          if (g.ayah > 0) {
            boolean seen = false;
            for (int[] k : pageAyahs) {
              if (k[0] == g.sura && k[1] == g.ayah) { seen = true; break; }
            }
            if (!seen) {
              pageAyahs.add(new int[]{g.sura, g.ayah});
              if (firstAyah == null) firstAyah = new int[]{g.sura, g.ayah};
            }
          }
        }
      }
    }
    caption.setText((surah.length() > 0 ? "سورة " + surah + " — " : "") + "صفحة " + page + " من " + WahyGlyphs.PAGES);
    Store.p(this).edit().putInt("mushaf_page", page).apply();
    if (firstAyah != null) QuranNotes.saveLastRead(this, firstAyah[0], firstAyah[1]);
  }
}
