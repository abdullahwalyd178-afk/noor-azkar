package com.abdullah.unlockpic;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.graphics.Typeface;
import android.os.Bundle;
import android.view.GestureDetector;
import android.view.MotionEvent;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.List;

/** Mushaf pages (604) rendered from the bundled glyph database, swipe or buttons to turn. */
public class MushafActivity extends Activity {
  private MushafView view;
  private int page = 1;
  private Typeface markFace;

  private QuranIndex qi;
  private TextView titleView, pageNo, playBtn;
  private List<WahyGlyphs.Line> curLines = new ArrayList<WahyGlyphs.Line>();

  private static LinearLayout.LayoutParams wlp(int w, int h, float wt) { return new LinearLayout.LayoutParams(w, h, wt); }

  private TextView iconBtn(String glyph, int color) {
    TextView t = new TextView(this);
    t.setText(glyph); t.setTextColor(color); t.setTextSize(22); t.setGravity(android.view.Gravity.CENTER);
    t.setMinWidth(Store.dp(this, 48)); t.setMinHeight(Store.dp(this, 48));
    return t;
  }

  protected void onCreate(Bundle state) {
    super.onCreate(state);
    boolean dark = Store.dark(this);
    int barBg = dark ? 0xFF0F1713 : 0xFF0B5D3B;
    int gold = 0xFFF1D77B;
    int pageBg = dark ? 0xFF14171C : 0xFFFFFCF4;
    int requested = getIntent().getIntExtra("page", 0);
    if (requested <= 0) requested = Store.p(this).getInt("mushaf_page", 1);
    page = Math.max(1, Math.min(WahyGlyphs.PAGES, requested));
    try { qi = QuranIndex.parse(Store.asset(this, "quran_uthmani.txt")); } catch (Exception e) { qi = null; }

    LinearLayout root = new LinearLayout(this);
    root.setOrientation(LinearLayout.VERTICAL);
    root.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
    root.setBackgroundColor(pageBg);

    // Top bar (RTL: first item is on the right): index, bookmarks, title, night, settings.
    LinearLayout top = new LinearLayout(this);
    top.setGravity(android.view.Gravity.CENTER_VERTICAL);
    top.setBackgroundColor(barBg);
    top.setPadding(Store.dp(this, 6), Store.dp(this, 4), Store.dp(this, 6), Store.dp(this, 4));
    TextView list = iconBtn("\u2630", gold);
    list.setOnClickListener(v -> showSurahList());
    TextView saved = iconBtn("\uD83D\uDD16", gold);
    saved.setOnClickListener(v -> showSaved());
    titleView = Ui.tv(this, "", 17, gold, true);
    titleView.setGravity(android.view.Gravity.CENTER);
    titleView.setOnClickListener(v -> showPageJump());
    TextView moon = iconBtn("\u263E", gold);
    moon.setOnClickListener(v -> {
      boolean n = !Store.p(this).getBoolean("mushaf_night", false);
      Store.p(this).edit().putBoolean("mushaf_night", n).apply();
      view.setNight(n);
    });
    TextView gear = iconBtn("\u2699", gold);
    gear.setOnClickListener(v -> showMenu());
    top.addView(list, wlp(-2, -2, 0f));
    top.addView(saved, wlp(-2, -2, 0f));
    top.addView(titleView, wlp(0, -2, 1f));
    top.addView(moon, wlp(-2, -2, 0f));
    top.addView(gear, wlp(-2, -2, 0f));
    root.addView(top, wlp(-1, -2, 0f));

    view = new MushafView(this);
    view.setNight(Store.p(this).getBoolean("mushaf_night", false));
    LinearLayout.LayoutParams lp = wlp(-1, 0, 1f);
    lp.setMargins(Store.dp(this, 4), Store.dp(this, 2), Store.dp(this, 4), 0);
    root.addView(view, lp);

    // Bottom bar: next, search, play page, bookmarks, previous (RTL order: previous is right).
    LinearLayout nav = new LinearLayout(this);
    nav.setGravity(android.view.Gravity.CENTER_VERTICAL);
    nav.setBackgroundColor(barBg);
    nav.setPadding(Store.dp(this, 8), Store.dp(this, 2), Store.dp(this, 8), Store.dp(this, 2));
    TextView prev = iconBtn("\u203A", gold);
    TextView next = iconBtn("\u2039", gold);
    TextView search = iconBtn("\uD83D\uDD0D", 0xFFFFFFFF);
    playBtn = iconBtn("\u25B6", 0xFFFFFFFF);
    TextView marks = iconBtn("\u2606", 0xFFFFFFFF);
    prev.setOnClickListener(v -> turn(-1));
    next.setOnClickListener(v -> turn(1));
    search.setOnClickListener(v -> showSearch());
    playBtn.setOnClickListener(v -> togglePagePlay());
    marks.setOnClickListener(v -> showSaved());
    pageNo = Ui.tv(this, "", 13, 0xFFFFFFFF, false);
    pageNo.setGravity(android.view.Gravity.CENTER);
    nav.addView(prev, wlp(-2, -2, 0f));
    nav.addView(marks, wlp(0, -2, 1f));
    nav.addView(playBtn, wlp(0, -2, 1f));
    nav.addView(pageNo, wlp(0, -2, 1.3f));
    nav.addView(search, wlp(0, -2, 1f));
    nav.addView(next, wlp(-2, -2, 0f));
    root.addView(nav, wlp(-1, -2, 0f));
    setContentView(root);

    final GestureDetector swipe = new GestureDetector(this, new GestureDetector.SimpleOnGestureListener() {
      public boolean onDown(MotionEvent e) { return true; }
      public boolean onSingleTapUp(MotionEvent e) {
        WahyGlyphs.Glyph g = view.hit(e.getX(), e.getY());
        if (g == null) return false;
        view.select(g.sura, g.ayah, g.isWord() ? g.wordId : 0);
        Typeface tf;
        synchronized (faceCache) { tf = faceCache.get(page); }
        WordSheet.show(MushafActivity.this, g, tf, page);
        return true;
      }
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
      // Never leave the reader blank: fall back to the plain-text reader.
      Intent it = new Intent(this, QuranReaderActivity.class);
      it.putExtra("text", true);
      it.putExtra("page", page);
      startActivity(it);
      finish();
      return;
    }
    render();
  }

  private void showMenu() {
    final String[] items = {"القارئ: " + MushafStore.RECITER_NAMES[MushafStore.reciter(this)],
        "النص العادي والاستماع", "معاني ومتشابهات وفوائد الآية", "خطة ورد القرآن"};
    new AlertDialog.Builder(this).setItems(items, (d, w) -> {
      if (w == 0) pickReciter();
      else if (w == 1) {
        Intent it = new Intent(this, QuranReaderActivity.class);
        it.putExtra("text", true);
        it.putExtra("page", page);
        startActivity(it);
      } else if (w == 2) pickAyah();
      else startActivity(new Intent(this, WirdActivity.class));
    }).show();
  }

  private void pickReciter() {
    new AlertDialog.Builder(this).setTitle("اختار القارئ")
        .setSingleChoiceItems(MushafStore.RECITER_NAMES, MushafStore.reciter(this), (d, w) -> {
          MushafStore.setReciter(this, w);
          AyahAudio.stop();
          d.dismiss();
        }).show();
  }

  /** Play every ayah that starts on this page, one after another. */
  private void togglePagePlay() {
    if (AyahAudio.isPlaying()) { AyahAudio.stop(); playBtn.setText("\u25B6"); return; }
    List<int[]> list = new ArrayList<int[]>();
    int[] seen = null;
    for (WahyGlyphs.Line line : curLines) for (WahyGlyphs.Glyph g : line.glyphs) {
      if (g.sura <= 0 || g.ayah <= 0) continue;
      if (seen != null && seen[0] == g.sura && seen[1] == g.ayah) continue;
      seen = new int[]{g.sura, g.ayah};
      list.add(seen);
    }
    if (list.isEmpty()) return;
    playBtn.setText("\u25A0");
    AyahAudio.playList(this, list, 0, new AyahAudio.Listener() {
      public void onAyah(int s, int a) { runOnUiThread(() -> { view.select(s, a, 0); MushafStore.setLastRead(MushafActivity.this, s, a, page); }); }
      public void onDone() { runOnUiThread(() -> { playBtn.setText("\u25B6"); view.select(0, 0, 0); }); }
    });
  }

  /** Last read, bookmarks (with notes marked) in one list. */
  private void showSaved() {
    final List<int[]> targets = new ArrayList<int[]>();
    final List<String> labels = new ArrayList<String>();
    int[] last = MushafStore.lastRead(this);
    if (last != null) {
      targets.add(last);
      labels.add("آخر قراءة: " + WahyGlyphs.surahName(this, last[0]) + " " + last[1]);
    }
    for (String k : MushafStore.bookmarks(this)) {
      String[] v = k.split(":");
      int s = Integer.parseInt(v[0]), a = Integer.parseInt(v[1]);
      targets.add(new int[]{s, a, 0});
      labels.add("🔖 " + WahyGlyphs.surahName(this, s) + " " + a + (MushafStore.note(this, s, a).length() > 0 ? "  📝" : ""));
    }
    if (targets.isEmpty()) {
      new AlertDialog.Builder(this).setMessage("لسه مفيش علامات. اضغط على كلمة في آية واختار «علامة».").setPositiveButton("تمام", null).show();
      return;
    }
    new AlertDialog.Builder(this).setTitle("المحفوظات")
        .setItems(labels.toArray(new String[0]), (d, w) -> {
          int[] t = targets.get(w);
          int pg = t[2] > 0 ? t[2] : WahyGlyphs.pageOf(this, t[0], t[1]);
          if (pg > 0) { page = pg; render(); }
        }).show();
  }

  /** Text search over the Uthmani text; tap a result to jump to its page. */
  private void showSearch() {
    if (qi == null) return;
    final android.widget.EditText in = new android.widget.EditText(this);
    in.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
    in.setHint("اكتب كلمة أو جزء آية");
    new AlertDialog.Builder(this).setTitle("بحث في القرآن").setView(in)
        .setPositiveButton("بحث", (d, w) -> {
          String q = in.getText().toString().trim();
          if (q.length() < 2) return;
          final List<Integer> hits = new ArrayList<Integer>();
          final List<String> labels = new ArrayList<String>();
          for (int i = 0; i < qi.count && hits.size() < 60; i++) {
            if (ArabicSearch.contains(q, qi.text[i])) {
              hits.add(i);
              String t = qi.text[i];
              labels.add(qi.ref(i) + "\n" + (t.length() > 90 ? t.substring(0, 90) + "…" : t));
            }
          }
          if (hits.isEmpty()) {
            new AlertDialog.Builder(this).setMessage("مفيش نتيجة.").setPositiveButton("تمام", null).show();
            return;
          }
          new AlertDialog.Builder(this).setTitle(hits.size() + (hits.size() >= 60 ? "+ نتيجة" : " نتيجة"))
              .setItems(labels.toArray(new String[0]), (d2, k) -> {
                int i = hits.get(k);
                int pg = WahyGlyphs.pageOf(this, qi.surah[i], qi.ayah[i]);
                if (pg > 0) { page = pg; pendingSel = new int[]{qi.surah[i], qi.ayah[i]}; render(); }
              }).show();
        }).setNegativeButton("إلغاء", null).show();
  }

  private void showPageJump() {
    final android.widget.EditText in = new android.widget.EditText(this);
    in.setInputType(android.text.InputType.TYPE_CLASS_NUMBER);
    in.setHint("1 - " + WahyGlyphs.PAGES);
    in.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
    new AlertDialog.Builder(this).setTitle("\u0627\u0630\u0647\u0628 \u0625\u0644\u0649 \u0635\u0641\u062D\u0629").setView(in)
        .setPositiveButton("\u0627\u0630\u0647\u0628", (d, w) -> {
          try {
            int n = Integer.parseInt(in.getText().toString().trim());
            if (n >= 1 && n <= WahyGlyphs.PAGES) { page = n; render(); }
          } catch (NumberFormatException ignored) { }
        }).setNegativeButton("\u0625\u0644\u063A\u0627\u0621", null).show();
  }

  /** Dark bottom-sheet style surah list. */
  private void showSurahList() {
    if (qi == null) { showPageJump(); return; }
    final android.app.Dialog dlg = new android.app.Dialog(this);
    dlg.requestWindowFeature(android.view.Window.FEATURE_NO_TITLE);
    final int n = QuranIndex.SURAHS;
    final String[] rows = new String[n];
    for (int s = 1; s <= n; s++) rows[s - 1] = s + "   " + qi.surahLabel(s) + "   \u2022   \u0635 " + qi.pageOfSurah(s);
    android.widget.ListView lv = new android.widget.ListView(this);
    lv.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
    lv.setBackgroundColor(0xFF14171C);
    lv.setDivider(new android.graphics.drawable.ColorDrawable(0xFF2A303A));
    lv.setDividerHeight(1);
    lv.setAdapter(new android.widget.ArrayAdapter<String>(this, android.R.layout.simple_list_item_1, rows) {
      public View getView(int pos, View cv, android.view.ViewGroup parent) {
        TextView t = (TextView) super.getView(pos, cv, parent);
        t.setTextColor(0xFFEDE7DA); t.setTextSize(17); t.setGravity(android.view.Gravity.CENTER_VERTICAL | android.view.Gravity.RIGHT);
        t.setPadding(Store.dp(MushafActivity.this, 18), Store.dp(MushafActivity.this, 10), Store.dp(MushafActivity.this, 18), Store.dp(MushafActivity.this, 10));
        t.setBackgroundColor(0xFF14171C);
        return t;
      }
    });
    lv.setOnItemClickListener((p, v, pos, id) -> { dlg.dismiss(); page = Math.max(1, Math.min(WahyGlyphs.PAGES, qi.pageOfSurah(pos + 1))); render(); });
    dlg.setContentView(lv);
    android.view.Window w = dlg.getWindow();
    if (w != null) {
      w.setBackgroundDrawable(new android.graphics.drawable.ColorDrawable(0xFF14171C));
      w.setGravity(android.view.Gravity.BOTTOM);
      w.setLayout(-1, (int) (getResources().getDisplayMetrics().heightPixels * 0.72f));
    }
    dlg.show();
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
    page = target;
    render();
  }

  private final java.util.HashMap<Integer, Typeface> faceCache = new java.util.HashMap<Integer, Typeface>();
  private int renderToken = 0;
  private int[] pendingSel;

  private void render() {
    final int want = page;
    final int token = ++renderToken;
    pageNo.setText("صفحة " + want + " / " + WahyGlyphs.PAGES);
    Store.p(this).edit().putInt("mushaf_page", want).apply();
    new Thread(() -> {
      final List<WahyGlyphs.Line> lines = WahyGlyphs.page(this, want);
      curLines = lines;
      Typeface face;
      synchronized (faceCache) {
        face = faceCache.get(want);
        if (face == null) {
          face = MushafFonts.page(this, want);
          if (faceCache.size() > 6) faceCache.clear();
          faceCache.put(want, face);
        }
      }
      final Typeface pf = face;
      final Typeface mk = markFace != null ? markFace : MushafFonts.markers(this);
      markFace = mk;
      runOnUiThread(() -> {
        if (token != renderToken || isFinishing()) return; // a newer page was requested
        view.setPage(want, lines, pf, mk);
        if (pendingSel != null) { view.select(pendingSel[0], pendingSel[1], 0); pendingSel = null; } else view.select(0, 0, 0);
        String surah = "";
        for (WahyGlyphs.Line line : lines) {
          for (WahyGlyphs.Glyph g : line.glyphs) {
            if (g.sura > 0) { surah = WahyGlyphs.surahName(this, g.sura); break; }
          }
          if (surah.length() > 0) break;
        }
        titleView.setText(surah.length() > 0 ? "سورة " + surah : "المصحف الشريف");
      });
    }).start();
  }
}
