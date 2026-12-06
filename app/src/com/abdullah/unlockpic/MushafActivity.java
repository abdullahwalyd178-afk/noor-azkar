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
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import java.util.ArrayList;
import java.util.List;

/** Mushaf pages (604) rendered from the bundled glyph database, swipe or buttons to turn. */
public class MushafActivity extends Activity {
  private MushafView view;
  private int page = 1;
  private Typeface markFace;

  private QuranIndex qi;

  /** Quarters (rub') per juz: 30 juz x 8 = 240 quarters. */
  private static final int QUARTERS_PER_JUZ = 8; // only for labelling a quarter with its juz
  private TextView titleView, pageNo, playBtn;
  private List<WahyGlyphs.Line> curLines = new ArrayList<WahyGlyphs.Line>();

  // Recitation (Muse's word sheet): the reciter bar plays the page's ayat and, for reciters with
  // word timings, highlights each word as it is recited.
  private final List<int[]> pageAyahs = new ArrayList<int[]>();
  private TextView reciterBtn, continueBtn;
  private boolean reciting = false;
  private boolean reciteContinue = false;
  private int reciteSura, reciteAyah;
  private int reciteRequest;
  private List<QuranWordInfo.WordTiming> reciteTimings;
  /** Alafasy word timings for the ayah being recited (packaged quran-align dataset). */
  private List<AyahTimings.Segment> reciteSegments;
  private List<Integer> reciteWordIds;
  private final Handler reciteHandler = new Handler();
  private final Runnable recitePoll = new Runnable() {
    public void run() {
      if (!reciting || isFinishing() || view == null) return;
      int pos = QuranAudio.position();
      if (pos < 0) {
        view.clearHighlight();
        reciteHandler.postDelayed(this, 180);
        return;
      }
      if (QuranAudio.playingAyah() != (qi == null ? -1 : qi.indexOf(reciteSura, reciteAyah))) {
        view.clearHighlight();
      } else if (reciteSegments != null && !reciteSegments.isEmpty() && wordHighlight()) {
        // Alafasy: the packaged word timings decide which words glow, from the player's position.
        int[] ids = AyahTimings.wordIdsAt(reciteSegments, reciteWordIds, pos);
        if (ids.length > 0) view.selectRange(reciteSura, reciteAyah, ids);
        else view.setHighlightedWord(reciteSura, reciteAyah, 0);
      } else if (reciteTimings != null && !reciteTimings.isEmpty()) {
        float sec = pos / 1000f;
        int wordId = 0;
        for (QuranWordInfo.WordTiming t : reciteTimings) {
          if (t.start <= sec) wordId = t.wordId;
          else break;
        }
        view.setHighlightedWord(reciteSura, reciteAyah, wordId);
      } else {
        view.setHighlightedWord(reciteSura, reciteAyah, 0);
      }
      reciteHandler.postDelayed(this, 180);
    }
  };

  private static LinearLayout.LayoutParams wlp(int w, int h, float wt) { return new LinearLayout.LayoutParams(w, h, wt); }

  private TextView iconBtn(String glyph, int color) {
    TextView t = new TextView(this);
    t.setText(glyph); t.setTextColor(color); t.setTextSize(22); t.setGravity(android.view.Gravity.CENTER);
    t.setMinWidth(Store.dp(this, 48)); t.setMinHeight(Store.dp(this, 48));
    return t;
  }

  protected void onCreate(Bundle state) {
    super.onCreate(state);
    MushafSkin.apply(this);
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
    playBtn.setOnClickListener(v -> { if (reciting) stopRecitation(); else startRecitation(); });
    marks.setOnClickListener(v -> showSaved());
    pageNo = Ui.tv(this, "", 13, 0xFFFFFFFF, false);
    pageNo.setGravity(android.view.Gravity.CENTER);
    // The khatma mark sits in the middle of the bar and lifts the plan sheet over the page.
    View khatma = Icons.star(this, "", gold, barBg);
    khatma.setOnClickListener(v -> startActivity(new Intent(this, KhatmaActivity.class)));
    khatma.setContentDescription("الختمة");
    nav.addView(prev, wlp(-2, -2, 0f));
    nav.addView(marks, wlp(0, -2, 1f));
    nav.addView(playBtn, wlp(0, -2, 1f));
    nav.addView(khatma, wlp(Store.dp(this, 30), Store.dp(this, 30), 1f));
    nav.addView(pageNo, wlp(0, -2, 1.3f));
    nav.addView(search, wlp(0, -2, 1f));
    nav.addView(next, wlp(-2, -2, 0f));
    root.addView(nav, wlp(-1, -2, 0f));
    buildReciterBar(root);
    setContentView(root);

    final GestureDetector swipe = new GestureDetector(this, new GestureDetector.SimpleOnGestureListener() {
      public boolean onDown(MotionEvent e) { return true; }
      public boolean onSingleTapUp(MotionEvent e) {
        WahyGlyphs.Glyph g = view.hit(e.getX(), e.getY());
        if (g == null || g.sura <= 0 || g.ayah <= 0) return false;
        view.select(g.sura, g.ayah, g.isWord() ? g.wordId : 0);
        // WordSheet is the in-page bottom sheet (a plain class now), not an activity.
        final WahyGlyphs.Glyph tapped = g;
        Typeface face;
        synchronized (faceCache) { face = faceCache.get(page); }
        if (face == null) face = MushafFonts.page(MushafActivity.this, page);
        WordSheet.show(MushafActivity.this, tapped, face, page, qi, new WordSheet.Nav() {
          public void open(int surah, int ayah) {
            int pg = WahyGlyphs.pageOf(MushafActivity.this, surah, ayah);
            if (pg > 0) { page = pg; pendingSel = new int[]{surah, ayah}; render(); }
          }
          public void saved() { showSaved(); }
        });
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
        "الثيم: " + MushafSkin.THEME_NAMES[MushafSkin.theme(this)],
        "النص العادي والاستماع", "الهايلايت كلمة بكلمة: " + (wordHighlight() ? "مفعّل" : "متوقف"),
        "معاني ومتشابهات وفوائد الآية", "خطة ورد القرآن", "الختمات"};
    new AlertDialog.Builder(this).setItems(items, (d, w) -> {
      if (w == 0) pickReciter();
      else if (w == 1) pickTheme();
      else if (w == 2) {
        Intent it = new Intent(this, QuranReaderActivity.class);
        it.putExtra("text", true);
        it.putExtra("page", page);
        startActivity(it);
      } else if (w == 3) {
        Store.p(this).edit().putBoolean("mushaf_word_highlight", !wordHighlight()).apply();
        view.clearHighlight();
        Toast.makeText(this, wordHighlight() ? "الهايلايت كلمة بكلمة مفعّل" : "الهايلايت كلمة بكلمة متوقف",
            Toast.LENGTH_SHORT).show();
        if (reciting) playAyah(reciteSura, reciteAyah);
      } else if (w == 4) pickAyah();
      else if (w == 5) startActivity(new Intent(this, WirdActivity.class));
      else startActivity(new Intent(this, KhatmaActivity.class));
    }).show();
  }

  /** Word-by-word highlighting is on unless it was turned off; it only works for Alafasy. */
  private boolean wordHighlight() {
    return Store.p(this).getBoolean("mushaf_word_highlight", true);
  }

  private void pickTheme() {
    new AlertDialog.Builder(this).setTitle("الثيم")
        .setSingleChoiceItems(MushafSkin.THEME_NAMES, MushafSkin.theme(this), (d, w) -> {
          MushafSkin.setTheme(this, w);
          d.dismiss();
          recreate();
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

  /** Reciter bar: play / pause the page, switch reciter, and keep playing past the page. */
  private void buildReciterBar(LinearLayout root) {
    LinearLayout bar = new LinearLayout(this);
    bar.setOrientation(LinearLayout.HORIZONTAL);
    bar.setPadding(Store.dp(this, 12), Store.dp(this, 2), Store.dp(this, 12), Store.dp(this, 10));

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
    bar.addView(continueBtn, new LinearLayout.LayoutParams(0, Store.dp(this, 50), 1f));

    root.addView(bar);
  }

  private void startRecitation() {
    if (pageAyahs.isEmpty()) return;
    int[] first = pageAyahs.get(0);
    playAyah(first[0], first[1]);
  }

  private void playAyah(int sura, int ayah) {
    CrashLog.nav("المصحف: تلاوة " + sura + ":" + ayah);
    reciteSura = sura;
    reciteAyah = ayah;
    reciting = true;
    if (playBtn != null) playBtn.setText("\u25A0");
    final int request = ++reciteRequest;
    reciteTimings = null;
    reciteSegments = null;
    reciteWordIds = null;
    if (QuranAudio.REC_ALAFASY.equals(QuranAudio.reciter(this)) && wordHighlight()) {
      // The timings file is read off the UI thread; until it arrives the ayah highlight is used.
      final int wantSura = sura, wantAyah = ayah;
      new Thread(new Runnable() {
        public void run() {
          List<Integer> ids = WahyGlyphs.wordIdsForAyah(MushafActivity.this, wantSura, wantAyah);
          List<AyahTimings.Segment> all = AyahTimings.forAyah(MushafActivity.this, wantSura, wantAyah);
          final List<AyahTimings.Segment> usable = new ArrayList<AyahTimings.Segment>();
          for (AyahTimings.Segment s : all) if (AyahTimings.fits(s, ids.size())) usable.add(s);
          final List<Integer> wordIds = ids;
          runOnUiThread(new Runnable() {
            public void run() {
              if (!reciting || request != reciteRequest || !wordHighlight() || isFinishing() || isDestroyed()) return;
              if (wordIds.isEmpty() || usable.isEmpty()) return;
              reciteWordIds = wordIds;
              reciteSegments = usable;
              reciteTimings = null; // the packaged timings win over the Wahy columns for Alafasy
            }
          });
        }
      }).start();
    }
    view.setHighlightedWord(0, 0, 0);
    reciteHandler.removeCallbacks(recitePoll);
    reciteHandler.postDelayed(recitePoll, 180);
    QuranAudio.playAyah(this, sura, ayah, () -> onAyahFinished());
  }

  private void onAyahFinished() {
    reciteHandler.removeCallbacks(recitePoll);
    view.clearHighlight();
    if (!reciting) return;
    if (!reciteContinue) {
      reciting = false;
      if (playBtn != null) playBtn.setText("\u25B6");
      return;
    }
    int next = -1;
    for (int i = 0; i < pageAyahs.size(); i++) {
      if (pageAyahs.get(i)[0] == reciteSura && pageAyahs.get(i)[1] == reciteAyah) { next = i + 1; break; }
    }
    if (next < 0 || next >= pageAyahs.size()) {
      reciting = false;
      if (playBtn != null) playBtn.setText("\u25B6");
      return;
    }
    int[] k = pageAyahs.get(next);
    playAyah(k[0], k[1]);
  }

  private void stopRecitation() {
    reciting = false;
    reciteRequest++;
    reciteHandler.removeCallbacks(recitePoll);
    QuranAudio.stop();
    view.clearHighlight();
    reciteSegments = null;
    reciteWordIds = null;
    if (playBtn != null) playBtn.setText("\u25B6");
  }

  protected void onStop() {
    super.onStop();
    stopRecitation();
  }

  protected void onDestroy() {
    super.onDestroy();
    stopRecitation();
  }

  /** Saved panel: last read, notes and bookmarked ayat as cards over the mushaf colours. */
  // Saved-panel state: tab, folder filter, and multi-select for the edit/delete bar.
  private int savedTab = 0;
  private String savedFolder = "";
  private boolean savedEdit = false;
  private final java.util.LinkedHashSet<String> savedSel = new java.util.LinkedHashSet<String>();

  private void showSaved() {
    savedSel.clear();
    savedEdit = false;
    final android.app.Dialog dlg = new android.app.Dialog(this);
    dlg.requestWindowFeature(android.view.Window.FEATURE_NO_TITLE);

    LinearLayout root = new LinearLayout(this);
    root.setOrientation(LinearLayout.VERTICAL);
    root.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
    root.setBackground(Store.box(MushafSkin.PAPER, 22, this, 0, 0));
    int pd = Store.dp(this, 12);
    root.setPadding(pd, pd, pd, pd);

    // Tool row: back arrow on the right, then list / edit / new folder.
    LinearLayout tools = new LinearLayout(this);
    tools.setGravity(android.view.Gravity.CENTER_VERTICAL);
    TextView tClose = MushafSkin.round(this, "\u2192", MushafSkin.CARD, MushafSkin.GREEN);
    tClose.setOnClickListener(v -> dlg.dismiss());
    TextView tList = MushafSkin.round(this, "\u2630", MushafSkin.CARD, MushafSkin.GREEN);
    tList.setOnClickListener(v -> { dlg.dismiss(); showSurahList(); });
    TextView tPen = MushafSkin.round(this, "\u270E", MushafSkin.CARD, MushafSkin.GREEN);
    TextView tFolder = MushafSkin.round(this, "\uFF0B", MushafSkin.CARD, MushafSkin.GREEN);
    tools.addView(tClose, MushafSkin.lp(-2, -2, 0f));
    tools.addView(new View(this), MushafSkin.lp(0, -2, 1f));
    tools.addView(tList, MushafSkin.lp(-2, -2, 0f));
    tools.addView(tPen, MushafSkin.lp(-2, -2, 0f));
    tools.addView(tFolder, MushafSkin.lp(-2, -2, 0f));
    root.addView(tools, MushafSkin.lp(-1, -2, 0f));

    // Category tabs: icon card, label, and a green underline for the active one.
    final String[] tabNames = {"آخر قراءة", "الملاحظات", "آيات علّمت"};
    final String[] tabIcons = {"\u2691", "\u270E", "\u2605"};
    LinearLayout tabRow = new LinearLayout(this);
    tabRow.setGravity(android.view.Gravity.CENTER_VERTICAL);
    final List<TextView> tabLabels = new ArrayList<TextView>();
    final List<View> tabBars = new ArrayList<View>();
    for (int i = 0; i < tabNames.length; i++) {
      LinearLayout one = new LinearLayout(this);
      one.setOrientation(LinearLayout.VERTICAL);
      one.setGravity(android.view.Gravity.CENTER);
      one.setBackground(Store.box(MushafSkin.CARD, 14, this, MushafSkin.HAIR, 1));
      one.setPadding(0, Store.dp(this, 9), 0, 0);
      TextView ic = MushafSkin.tv(this, tabIcons[i], 17, MushafSkin.GREEN, false);
      ic.setGravity(android.view.Gravity.CENTER);
      TextView lb = MushafSkin.tv(this, tabNames[i], 12, MushafSkin.MUTED, true);
      lb.setGravity(android.view.Gravity.CENTER);
      View bar = new View(this);
      bar.setBackgroundColor(MushafSkin.GREEN);
      LinearLayout.LayoutParams bl = new LinearLayout.LayoutParams(Store.dp(this, 44), Store.dp(this, 3));
      bl.topMargin = Store.dp(this, 6);
      one.addView(ic, MushafSkin.lp(-1, -2, 0f));
      one.addView(lb, MushafSkin.lp(-1, -2, 0f));
      one.addView(bar, bl);
      LinearLayout.LayoutParams ol = MushafSkin.lp(0, -2, 1f);
      ol.leftMargin = Store.dp(this, 4);
      ol.rightMargin = Store.dp(this, 4);
      ol.topMargin = Store.dp(this, 8);
      tabRow.addView(one, ol);
      tabLabels.add(lb);
      tabBars.add(bar);
    }
    root.addView(tabRow, MushafSkin.lp(-1, -2, 0f));

    // Green toolbar: surah name + sort on the right, delete and edit on the left.
    final LinearLayout toolbar = new LinearLayout(this);
    toolbar.setGravity(android.view.Gravity.CENTER_VERTICAL);
    toolbar.setBackground(Store.box(MushafSkin.BAND, 14, this, 0, 0));
    toolbar.setPadding(Store.dp(this, 10), Store.dp(this, 6), Store.dp(this, 10), Store.dp(this, 6));
    final TextView del = MushafSkin.tv(this, "\u2212", 18, 0xFFB3261E, true);
    del.setGravity(android.view.Gravity.CENTER);
    del.setBackground(Store.box(0xFFFFFFFF, 18, this, 0, 0));
    del.setMinWidth(Store.dp(this, 34));
    del.setMinHeight(Store.dp(this, 34));
    final TextView edit = MushafSkin.tv(this, "\u270E", 15, MushafSkin.GREEN, false);
    edit.setGravity(android.view.Gravity.CENTER);
    edit.setBackground(Store.box(0xFFFFFFFF, 18, this, 0, 0));
    edit.setMinWidth(Store.dp(this, 34));
    edit.setMinHeight(Store.dp(this, 34));
    toolbar.addView(MushafSkin.tv(this, "السورة", 13, MushafSkin.GOLD2, true), MushafSkin.lp(0, -2, 1f));
    toolbar.addView(MushafSkin.tv(this, "\u21C5", 16, MushafSkin.GOLD2, false), MushafSkin.lp(-2, -2, 0f));
    toolbar.addView(del, MushafSkin.lp(-2, -2, 0f));
    toolbar.addView(edit, MushafSkin.lp(-2, -2, 0f));
    LinearLayout.LayoutParams tbl = MushafSkin.lp(-1, -2, 0f);
    tbl.topMargin = Store.dp(this, 8);
    root.addView(toolbar, tbl);

    // Folder chips: الكل + user folders + a "+" chip that creates one.
    final LinearLayout chipHost = new LinearLayout(this);
    chipHost.setOrientation(LinearLayout.HORIZONTAL);
    chipHost.setGravity(android.view.Gravity.CENTER_VERTICAL);
    android.widget.HorizontalScrollView chipScroll = new android.widget.HorizontalScrollView(this);
    chipScroll.setHorizontalScrollBarEnabled(false);
    chipScroll.addView(chipHost);
    LinearLayout.LayoutParams csl = MushafSkin.lp(-1, -2, 0f);
    csl.topMargin = Store.dp(this, 8);
    root.addView(chipScroll, csl);

    final LinearLayout content = new LinearLayout(this);
    content.setOrientation(LinearLayout.VERTICAL);
    final android.widget.ScrollView sv = new android.widget.ScrollView(this);
    sv.addView(content);
    root.addView(sv, MushafSkin.lp(-1, 0, 1f));

    final Runnable[] draw = new Runnable[1];
    draw[0] = () -> {
      for (int i = 0; i < tabLabels.size(); i++) {
        boolean on = i == savedTab;
        tabLabels.get(i).setTextColor(on ? MushafSkin.GREEN : MushafSkin.MUTED);
        tabBars.get(i).setBackgroundColor(on ? MushafSkin.GREEN : 0x00000000);
      }
      edit.setText(savedEdit ? "\u2713" : "\u270E");
      edit.setTextColor(savedEdit ? 0xFFFFFFFF : MushafSkin.GREEN);
      edit.setBackground(Store.box(savedEdit ? MushafSkin.GREEN2 : 0xFFFFFFFF, 18, this, 0, 0));

      chipHost.removeAllViews();
      List<String> folders = MushafStore.folders(this);
      List<String> chips = new ArrayList<String>();
      chips.add("");
      chips.addAll(folders);
      for (String f : chips) {
        boolean on = f.equals(savedFolder);
        TextView chip = MushafSkin.tv(this, f.length() == 0 ? "كل العلامات" : f, 12,
            on ? MushafSkin.CARD : MushafSkin.GREEN, true);
        chip.setBackground(Store.box(on ? MushafSkin.GREEN : MushafSkin.CARD, 20, this,
            on ? 0 : MushafSkin.HAIR, on ? 0 : 1));
        chip.setPadding(Store.dp(this, 12), Store.dp(this, 6), Store.dp(this, 12), Store.dp(this, 6));
        chip.setOnClickListener(v -> { savedFolder = f; draw[0].run(); });
        LinearLayout.LayoutParams cl = MushafSkin.lp(-2, -2, 0f);
        cl.leftMargin = Store.dp(this, 4);
        chipHost.addView(chip, cl);
      }
      TextView plus = MushafSkin.tv(this, "\uFF0B", 14, MushafSkin.GREEN, true);
      plus.setBackground(Store.box(MushafSkin.MINT, 20, this, 0, 0));
      plus.setPadding(Store.dp(this, 12), Store.dp(this, 6), Store.dp(this, 12), Store.dp(this, 6));
      plus.setOnClickListener(v -> askFolderName(draw[0]));
      LinearLayout.LayoutParams pl = MushafSkin.lp(-2, -2, 0f);
      pl.leftMargin = Store.dp(this, 4);
      chipHost.addView(plus, pl);

      content.removeAllViews();
      List<int[]> cards = new ArrayList<int[]>();
      int[] last = MushafStore.lastRead(this);
      List<String> bms = MushafStore.bookmarks(this);
      if (savedTab == 0) {
        if (last != null) cards.add(new int[]{last[0], last[1], last[2]});
      } else {
        for (String k : bms) {
          String[] v = k.split(":");
          int s = Integer.parseInt(v[0]), a = Integer.parseInt(v[1]);
          if (savedTab == 1 && MushafStore.note(this, s, a).length() == 0) continue;
          String folder = MushafStore.folderOf(this, s, a);
          if (savedFolder.length() > 0 && !savedFolder.equals(folder)) continue;
          cards.add(new int[]{s, a, WahyGlyphs.pageOf(this, s, a)});
        }
      }
      if (cards.isEmpty()) {
        content.addView(MushafSkin.tv(this, savedTab == 0
            ? "لسه مفتحتش صفحة من المصحف."
            : (savedTab == 1 ? "مفيش ملاحظات محفوظة." : "لسه مفيش آيات متعلّمة. اضغط على كلمة في آية واختار العلامة."),
            13, MushafSkin.MUTED, false));
        return;
      }
      for (int[] c : cards) content.addView(savedCard(c[0], c[1], c[2], savedTab == 0, draw[0]));
    };

    for (int i = 0; i < tabLabels.size(); i++) {
      final int k = i;
      tabLabels.get(i).setOnClickListener(v -> { savedTab = k; savedEdit = false; savedSel.clear(); draw[0].run(); });
    }
    tabRow.setOnClickListener(v -> { });
    edit.setOnClickListener(v -> {
      savedEdit = !savedEdit;
      savedSel.clear();
      draw[0].run();
    });
    del.setOnClickListener(v -> {
      if (savedSel.isEmpty()) {
        android.widget.Toast.makeText(this, "اختار الآيات الأول بالقلم، وبعدين امسح.", android.widget.Toast.LENGTH_SHORT).show();
        return;
      }
      for (String k : new ArrayList<String>(savedSel)) {
        String[] parts = k.split(":");
        MushafStore.toggleBookmark(this, Integer.parseInt(parts[0]), Integer.parseInt(parts[1]));
        MushafStore.setFolder(this, Integer.parseInt(parts[0]), Integer.parseInt(parts[1]), "");
      }
      savedSel.clear();
      draw[0].run();
    });
    tFolder.setOnClickListener(v -> askFolderName(draw[0]));
    tPen.setOnClickListener(v -> {
      savedEdit = !savedEdit;
      savedSel.clear();
      draw[0].run();
    });

    draw[0].run();
    dlg.setContentView(root);
    android.view.Window w = dlg.getWindow();
    if (w != null) {
      w.setBackgroundDrawable(new android.graphics.drawable.ColorDrawable(0));
      w.setGravity(android.view.Gravity.END);
      w.setLayout((int) (getResources().getDisplayMetrics().widthPixels * 0.88f),
          (int) (getResources().getDisplayMetrics().heightPixels * 0.94f));
      w.setDimAmount(0.3f);
    }
    dlg.show();
  }

  private void askFolderName(Runnable after) {
    final android.widget.EditText in = new android.widget.EditText(this);
    in.setHint("اسم المجلد");
    in.setSingleLine(true);
    in.setTextSize(14);
    in.setPadding(Store.dp(this, 16), Store.dp(this, 8), Store.dp(this, 16), Store.dp(this, 8));
    new AlertDialog.Builder(this)
        .setTitle("مجلد جديد")
        .setView(in)
        .setPositiveButton("حفظ", (d, w) -> {
          MushafStore.addFolder(this, in.getText().toString());
          after.run();
        })
        .setNegativeButton("إلغاء", null)
        .show();
  }

  /** One saved ayah: number badge, verse, note/folder chips, and where it lives in the mushaf. */
  private View savedCard(int surah, int ayah, int pg, boolean isLast, Runnable redraw) {
    final String key = surah + ":" + ayah;
    LinearLayout card = MushafSkin.card(this, 16);
    card.setPadding(Store.dp(this, 12), Store.dp(this, 10), Store.dp(this, 12), Store.dp(this, 10));
    if (savedEdit && savedSel.contains(key)) card.setBackground(Store.box(0xFFF1F7EC, 16, this, MushafSkin.GREEN, 2));

    LinearLayout topRow = new LinearLayout(this);
    topRow.setGravity(android.view.Gravity.CENTER_VERTICAL);
    LinearLayout names = new LinearLayout(this);
    names.setOrientation(LinearLayout.VERTICAL);
    names.addView(MushafSkin.tv(this, "سورة " + WahyGlyphs.surahName(this, surah), 14, MushafSkin.GREEN, true));
    names.addView(MushafSkin.tv(this, "الآية " + ayah + (isLast ? " • آخر قراءة" : ""), 11, MushafSkin.MUTED, false));
    topRow.addView(names, MushafSkin.lp(0, -2, 1f));
    TextView badge = MushafSkin.tv(this, String.valueOf(ayah), 13, 0xFFFFFFFF, true);
    badge.setGravity(android.view.Gravity.CENTER);
    badge.setBackground(Store.box(MushafSkin.GREEN, 17, this, 0, 0));
    badge.setMinWidth(Store.dp(this, 34));
    badge.setMinHeight(Store.dp(this, 34));
    topRow.addView(badge, MushafSkin.lp(-2, Store.dp(this, 34), 0f));
    card.addView(topRow);

    String verse = "";
    if (qi != null) for (int i = 0; i < qi.count; i++) if (qi.surah[i] == surah && qi.ayah[i] == ayah) { verse = qi.text[i]; break; }
    if (verse.length() > 220) verse = verse.substring(0, 220) + "…";
    TextView body = MushafSkin.tv(this, verse, 17, MushafSkin.INK, false);
    body.setTypeface(MushafSkin.naskh());
    body.setLineSpacing(0, 1.7f);
    body.setPadding(0, Store.dp(this, 8), 0, Store.dp(this, 6));
    card.addView(body);

    String note = MushafStore.note(this, surah, ayah);
    String folder = MushafStore.folderOf(this, surah, ayah);
    if (note.length() > 0 || folder.length() > 0) {
      LinearLayout chips = new LinearLayout(this);
      chips.setGravity(android.view.Gravity.CENTER_VERTICAL);
      if (note.length() > 0) {
        TextView n = MushafSkin.tv(this, note, 12, MushafSkin.GREEN, false);
        n.setBackground(Store.box(MushafSkin.MINT, 10, this, 0, 0));
        n.setPadding(Store.dp(this, 8), Store.dp(this, 5), Store.dp(this, 8), Store.dp(this, 5));
        chips.addView(n, MushafSkin.lp(-2, -2, 0f));
      }
      if (folder.length() > 0) {
        TextView f = MushafSkin.tv(this, "\uD83D\uDCC1 " + folder, 11, MushafSkin.GREEN, false);
        f.setBackground(Store.box(MushafSkin.MINT, 10, this, 0, 0));
        f.setPadding(Store.dp(this, 8), Store.dp(this, 5), Store.dp(this, 8), Store.dp(this, 5));
        LinearLayout.LayoutParams fl = MushafSkin.lp(-2, -2, 0f);
        fl.rightMargin = Store.dp(this, 6);
        chips.addView(f, fl);
      }
      card.addView(chips);
    }

    LinearLayout foot = new LinearLayout(this);
    foot.setGravity(android.view.Gravity.CENTER_VERTICAL);
    foot.setPadding(0, Store.dp(this, 8), 0, 0);
    foot.addView(MushafSkin.tv(this, "الصفحة " + pg, 11, MushafSkin.MUTED, false), MushafSkin.lp(0, -2, 1f));
    if (!isLast) {
      TextView mv = MushafSkin.tv(this, "المجلد", 11, MushafSkin.GREEN, true);
      mv.setPadding(Store.dp(this, 8), 0, Store.dp(this, 8), 0);
      mv.setOnClickListener(v -> pickFolder(surah, ayah, redraw));
      foot.addView(mv, MushafSkin.lp(-2, -2, 0f));
      TextView dl = MushafSkin.tv(this, "حذف", 11, 0xFF9B2C2C, true);
      dl.setPadding(Store.dp(this, 8), 0, 0, 0);
      dl.setOnClickListener(v -> {
        MushafStore.toggleBookmark(this, surah, ayah);
        MushafStore.setFolder(this, surah, ayah, "");
        redraw.run();
      });
      foot.addView(dl, MushafSkin.lp(-2, -2, 0f));
    }
    card.addView(foot);

    card.setOnClickListener(v -> {
      if (savedEdit) {
        if (!savedSel.remove(key)) savedSel.add(key);
        redraw.run();
        return;
      }
      int target = pg > 0 ? pg : WahyGlyphs.pageOf(this, surah, ayah);
      if (target > 0) { page = target; pendingSel = new int[]{surah, ayah}; render(); }
    });
    LinearLayout.LayoutParams l = MushafSkin.lp(-1, -2, 0f);
    l.bottomMargin = Store.dp(this, 8);
    card.setLayoutParams(l);
    return card;
  }

  private void pickFolder(final int surah, final int ayah, Runnable after) {
    final List<String> folders = MushafStore.folders(this);
    final List<String> opts = new ArrayList<String>();
    opts.add("بدون مجلد");
    opts.addAll(folders);
    new AlertDialog.Builder(this)
        .setTitle("حط الآية في مجلد")
        .setItems(opts.toArray(new String[0]), (d, w) -> {
          MushafStore.setFolder(this, surah, ayah, w == 0 ? "" : opts.get(w));
          after.run();
        })
        .show();
  }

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

  /**
   * Surah index, drawn like the reference app: a السور/الأرباع toggle with a gold selected pill,
   * a beige search field with the lens on the right, then tall cards. Each card runs right to left:
   * star number badge, surah name in naskh, the ayah and page counts in olive, the play arrow, the
   * kaaba. The surah that is open now gets a green border and the pale green fill.
   */
  private void showSurahList() {
    if (qi == null) { showPageJump(); return; }
    final android.app.Dialog dlg = new android.app.Dialog(this);
    dlg.requestWindowFeature(android.view.Window.FEATURE_NO_TITLE);

    LinearLayout root = new LinearLayout(this);
    root.setOrientation(LinearLayout.VERTICAL);
    root.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
    root.setBackground(Store.box(MushafSkin.PAPER, 24, this, 0, 0));
    int pd = Store.dp(this, 14);
    root.setPadding(pd, Store.dp(this, 8), pd, Store.dp(this, 8));

    LinearLayout closeRow = new LinearLayout(this);
    closeRow.setGravity(android.view.Gravity.START);
    TextView close = MushafSkin.tv(this, "\u2715", 18, MushafSkin.MUTED, false);
    close.setGravity(android.view.Gravity.CENTER);
    close.setMinWidth(Store.dp(this, 40));
    close.setMinHeight(Store.dp(this, 36));
    close.setOnClickListener(v -> dlg.dismiss());
    closeRow.addView(close, MushafSkin.lp(-2, -2, 0f));
    root.addView(closeRow, MushafSkin.lp(-1, -2, 0f));

    // Toggle: السور / الأرباع, the selected one on a gold pill.
    final LinearLayout seg = new LinearLayout(this);
    seg.setOrientation(LinearLayout.HORIZONTAL);
    seg.setBackground(Store.box(MushafSkin.MINT, 22, this, 0, 0));
    seg.setPadding(Store.dp(this, 4), Store.dp(this, 4), Store.dp(this, 4), Store.dp(this, 4));
    final TextView[] tabs = new TextView[2];
    for (int i = 0; i < 2; i++) {
      final TextView tb = MushafSkin.tv(this, i == 0 ? "السور" : "الأرباع", 15, MushafSkin.MUTED, true);
      tb.setGravity(android.view.Gravity.CENTER);
      tb.setPadding(0, Store.dp(this, 9), 0, Store.dp(this, 9));
      seg.addView(tb, MushafSkin.lp(0, -2, 1f));
      tabs[i] = tb;
    }
    LinearLayout.LayoutParams segL = MushafSkin.lp(-1, -2, 0f);
    segL.topMargin = Store.dp(this, 6);
    root.addView(seg, segL);

    // Search field: beige, lens on the right, hint on the right.
    LinearLayout searchRow = new LinearLayout(this);
    searchRow.setGravity(android.view.Gravity.CENTER_VERTICAL);
    searchRow.setBackground(Store.box(MushafSkin.CARD, 16, this, MushafSkin.HAIR, 1));
    searchRow.setPadding(Store.dp(this, 12), Store.dp(this, 2), Store.dp(this, 12), Store.dp(this, 2));
    TextView lens = MushafSkin.tv(this, "\uD83D\uDD0D", 15, MushafSkin.GREEN2, false);
    lens.setGravity(android.view.Gravity.CENTER);
    searchRow.addView(lens, MushafSkin.lp(-2, -2, 0f));
    final android.widget.EditText search = new android.widget.EditText(this);
    search.setHint("ابحث عن سورة");
    search.setSingleLine(true);
    search.setTextSize(14);
    search.setGravity(android.view.Gravity.START | android.view.Gravity.CENTER_VERTICAL);
    search.setTextColor(MushafSkin.INK);
    search.setHintTextColor(MushafSkin.MUTED);
    search.setBackgroundColor(0x00000000);
    search.setPadding(Store.dp(this, 8), Store.dp(this, 8), 0, Store.dp(this, 8));
    searchRow.addView(search, MushafSkin.lp(0, -2, 1f));
    LinearLayout.LayoutParams sl = MushafSkin.lp(-1, -2, 0f);
    sl.topMargin = Store.dp(this, 10);
    root.addView(searchRow, sl);

    final List<Integer> shown = new ArrayList<Integer>();
    for (int i = 1; i <= QuranIndex.SURAHS; i++) shown.add(i);
    final List<Integer> quarterShown = new ArrayList<Integer>();
    for (int q = 1; q <= QuranQuarters.COUNT; q++) quarterShown.add(q);
    final int[] tab = {0};

    final android.widget.ListView lv = new android.widget.ListView(this);
    lv.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
    lv.setDivider(new android.graphics.drawable.ColorDrawable(0x00000000));
    lv.setDividerHeight(0);
    lv.setSelector(new android.graphics.drawable.ColorDrawable(0x00000000));
    lv.setCacheColorHint(0x00000000);
    lv.setBackgroundColor(MushafSkin.PAPER);
    lv.setPadding(0, Store.dp(this, 8), 0, Store.dp(this, 8));
    final android.widget.BaseAdapter adapter = new android.widget.BaseAdapter() {
      public int getCount() { return tab[0] == 0 ? shown.size() : quarterShown.size(); }
      public Object getItem(int i) { return tab[0] == 0 ? shown.get(i) : quarterShown.get(i); }
      public long getItemId(int i) { return tab[0] == 0 ? shown.get(i) : quarterShown.get(i); }
      public View getView(int pos, View cv, android.view.ViewGroup parent) {
        LinearLayout holder = new LinearLayout(MushafActivity.this);
        holder.setOrientation(LinearLayout.VERTICAL);
        holder.setPadding(0, 0, 0, Store.dp(MushafActivity.this, 10));
        holder.addView(tab[0] == 0 ? surahCard(shown.get(pos)) : quarterCard(quarterShown.get(pos)),
            MushafSkin.lp(-1, -2, 0f));
        return holder;
      }
    };
    lv.setAdapter(adapter);
    lv.setOnItemClickListener((p, v, pos, id) -> {
      dlg.dismiss();
      if (tab[0] == 0) {
        int s = shown.get(pos);
        int pg = Math.max(1, Math.min(WahyGlyphs.PAGES, qi.pageOfSurah(s)));
        page = pg;
        pendingSel = new int[]{s, 1};
      } else {
        page = Math.max(1, Math.min(WahyGlyphs.PAGES, quarterStartPage(quarterShown.get(pos))));
        pendingSel = null;
      }
      render();
    });
    root.addView(lv, MushafSkin.lp(-1, 0, 1f));

    final Runnable paint = () -> {
      for (int i = 0; i < 2; i++) {
        boolean on = tab[0] == i;
        tabs[i].setTextColor(on ? MushafSkin.INK : MushafSkin.MUTED);
        tabs[i].setBackground(Store.box(on ? MushafSkin.GOLD : 0x00000000, 18, MushafActivity.this, 0, 0));
      }
    };
    for (int i = 0; i < 2; i++) {
      final int k = i;
      tabs[i].setOnClickListener(v -> {
        tab[0] = k;
        paint.run();
        adapter.notifyDataSetChanged();
      });
    }
    paint.run();

    search.addTextChangedListener(new android.text.TextWatcher() {
      public void beforeTextChanged(CharSequence c, int a, int b, int d) { }
      public void onTextChanged(CharSequence c, int a, int b, int d) { }
      public void afterTextChanged(android.text.Editable e) {
        String q = Store.normArabic(e.toString()).trim();
        shown.clear();
        for (int i = 1; i <= QuranIndex.SURAHS; i++) {
          if (q.length() == 0
              || Store.normArabic(qi.surahLabel(i)).contains(q)
              || String.valueOf(i).equals(q)) shown.add(i);
        }
        quarterShown.clear();
        for (int qq = 1; qq <= QuranQuarters.COUNT; qq++) {
          if (q.length() == 0 || quarterMatches(qq, q)) quarterShown.add(qq);
        }
        adapter.notifyDataSetChanged();
      }
    });

    dlg.setContentView(root);
    android.view.Window w = dlg.getWindow();
    if (w != null) {
      w.setBackgroundDrawable(new android.graphics.drawable.ColorDrawable(0));
      w.setGravity(android.view.Gravity.BOTTOM);
      w.setLayout(-1, (int) (getResources().getDisplayMetrics().heightPixels * 0.86f));
      w.setDimAmount(0.3f);
    }
    dlg.show();
  }

  /** The surah that is open on the visible page, or 0 when the page has none. */
  private int currentSurah() {
    if (qi == null) return 0;
    int i = qi.lastOnPage(page);
    return (i >= 0 && i < qi.count) ? qi.surah[i] : 0;
  }

  /**
   * Quarters (rub') are computed from the juz data: each juz is split into 8 contiguous
   * quarters by ayah count (as even as possible). These are COMPUTED boundaries, not the
   * traditional mushaf rub' table (a separate fixed dataset not bundled here).
   * Quarter q (1..240) is in juz (q-1)/8+1, position (q-1)%8 within that juz.
   */
  private int juzStartIndex(int juz) {
    for (int i = 0; i < qi.count; i++) if (qi.juz[i] == juz) return i;
    return 0;
  }

  private int juzEndIndex(int juz) {
    for (int i = qi.count - 1; i >= 0; i--) if (qi.juz[i] == juz) return i;
    return qi.count - 1;
  }

  /**
   * Global ayah index of the first ayah of quarter q (1-based, 1..240).
   *
   * These are the traditional rub' al-hizb boundaries (QuranQuarters), not an even split of each
   * juz: 30 juz x 2 hizb x 4 quarters, taken from the standard juz/hizb tree.
   */
  private int quarterStartIndex(int q) {
    int i = QuranQuarters.startIndex(qi, q);
    return i < 0 ? 0 : i;
  }

  /** Global ayah index of the last ayah of quarter q (1-based, 1..240). */
  private int quarterEndIndex(int q) {
    int i = QuranQuarters.endIndex(qi, q);
    return i < 0 ? quarterStartIndex(q) : i;
  }

  /** Start page of quarter q (1-based, 1..240). */
  private int quarterStartPage(int q) {
    return qi.page[quarterStartIndex(q)];
  }

  /** Ayah count of quarter q (1-based, 1..240). */
  private int quarterAyahCount(int q) {
    return quarterEndIndex(q) - quarterStartIndex(q) + 1;
  }

  /** Whether quarter q matches the (normalized) search query: number, label, or start surah. */
  private boolean quarterMatches(int q, String query) {
    if (String.valueOf(q).equals(query)) return true;
    if (Store.normArabic("الربع " + q).contains(query)) return true;
    int s = qi.surah[quarterStartIndex(q)];
    return Store.normArabic(qi.surahLabel(s)).contains(query);
  }

  /** One index row: star badge, name, ayah and page counts, plane, kaaba. */
  private View surahCard(int s) {
    boolean cur = currentSurah() == s;
    LinearLayout card = new LinearLayout(this);
    card.setOrientation(LinearLayout.HORIZONTAL);
    card.setGravity(android.view.Gravity.CENTER_VERTICAL);
    card.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
    card.setMinimumHeight(Store.dp(this, 84));
    card.setBackground(Store.box(cur ? MushafSkin.MINT : MushafSkin.CARD, 20, this,
        cur ? MushafSkin.GREEN : 0, cur ? 2 : 0));
    card.setPadding(Store.dp(this, 10), Store.dp(this, 12), Store.dp(this, 12), Store.dp(this, 12));

    View star = Icons.star(this, String.valueOf(s), MushafSkin.GREEN, MushafSkin.CARD);
    card.addView(star, MushafSkin.lp(Store.dp(this, 38), Store.dp(this, 38), 0f));

    TextView name = MushafSkin.tv(this, qi.surahLabel(s), 21, MushafSkin.INK, false);
    Typeface nk = MushafSkin.naskh();
    if (nk != null) name.setTypeface(nk);
    name.setSingleLine(true);
    LinearLayout.LayoutParams nl = MushafSkin.lp(0, -2, 1f);
    nl.setMargins(Store.dp(this, 10), 0, Store.dp(this, 8), 0);
    card.addView(name, nl);

    LinearLayout meta = new LinearLayout(this);
    meta.setOrientation(LinearLayout.VERTICAL);
    meta.setGravity(android.view.Gravity.CENTER);
    meta.addView(MushafSkin.tv(this, "الآيات " + qi.ayahCount[s], 12, MushafSkin.GREEN2, false));
    TextView pg = MushafSkin.tv(this, "الصفحة " + qi.pageOfSurah(s), 12, MushafSkin.GREEN2, false);
    pg.setPadding(0, Store.dp(this, 3), 0, 0);
    meta.addView(pg);
    card.addView(meta, MushafSkin.lp(-2, -2, 0f));

    View play = Icons.play(this, MushafSkin.MINT, MushafSkin.GREEN);
    LinearLayout.LayoutParams pl = MushafSkin.lp(Store.dp(this, 32), Store.dp(this, 32), 0f);
    pl.setMargins(Store.dp(this, 12), 0, Store.dp(this, 10), 0);
    card.addView(play, pl);

    card.addView(Icons.kaaba(this), MushafSkin.lp(Store.dp(this, 26), Store.dp(this, 26), 0f));
    return card;
  }

  /** One quarter row, same card shape, for the second tab. */
  private View quarterCard(int q) {
    LinearLayout card = new LinearLayout(this);
    card.setOrientation(LinearLayout.HORIZONTAL);
    card.setGravity(android.view.Gravity.CENTER_VERTICAL);
    card.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
    card.setMinimumHeight(Store.dp(this, 84));
    card.setBackground(Store.box(MushafSkin.CARD, 20, this, 0, 0));
    card.setPadding(Store.dp(this, 10), Store.dp(this, 12), Store.dp(this, 12), Store.dp(this, 12));

    card.addView(Icons.star(this, String.valueOf(q), MushafSkin.GREEN, MushafSkin.CARD),
        MushafSkin.lp(Store.dp(this, 38), Store.dp(this, 38), 0f));
    TextView name = MushafSkin.tv(this, "الربع " + q, 21, MushafSkin.INK, false);
    Typeface nk = MushafSkin.naskh();
    if (nk != null) name.setTypeface(nk);
    LinearLayout.LayoutParams nl = MushafSkin.lp(0, -2, 1f);
    nl.setMargins(Store.dp(this, 10), 0, Store.dp(this, 8), 0);
    card.addView(name, nl);
    LinearLayout meta = new LinearLayout(this);
    meta.setOrientation(LinearLayout.VERTICAL);
    meta.setGravity(android.view.Gravity.CENTER);
    meta.addView(MushafSkin.tv(this, "الآيات " + quarterAyahCount(q), 12, MushafSkin.GREEN2, false));
    TextView pg = MushafSkin.tv(this, "الصفحة " + quarterStartPage(q), 12, MushafSkin.GREEN2, false);
    pg.setPadding(0, Store.dp(this, 3), 0, 0);
    meta.addView(pg);
    card.addView(meta, MushafSkin.lp(-2, -2, 0f));
    View play = Icons.play(this, MushafSkin.MINT, MushafSkin.GREEN);
    LinearLayout.LayoutParams pl = MushafSkin.lp(Store.dp(this, 32), Store.dp(this, 32), 0f);
    pl.setMargins(Store.dp(this, 12), 0, Store.dp(this, 10), 0);
    card.addView(play, pl);
    return card;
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

  private final java.util.HashMap<Integer, Typeface> faceCache = new java.util.HashMap<Integer, Typeface>();
  private int renderToken = 0;
  private int[] pendingSel;

  private void render() {
    if (reciting) stopRecitation();
    CrashLog.nav("المصحف: صفحة " + page);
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
        pageAyahs.clear();
        int[] firstAyah = null;
        for (WahyGlyphs.Line line : lines) {
          for (WahyGlyphs.Glyph g : line.glyphs) {
            if (g.sura <= 0) continue;
            if (surah.length() == 0) surah = WahyGlyphs.surahName(this, g.sura);
            if (g.ayah <= 0) continue;
            boolean seen = false;
            for (int[] k : pageAyahs) { if (k[0] == g.sura && k[1] == g.ayah) { seen = true; break; } }
            if (!seen) {
              pageAyahs.add(new int[]{g.sura, g.ayah});
              if (firstAyah == null) firstAyah = new int[]{g.sura, g.ayah};
            }
          }
        }
        if (firstAyah != null) QuranNotes.saveLastRead(this, firstAyah[0], firstAyah[1]);
        titleView.setText(surah.length() > 0 ? "سورة " + surah : "المصحف الشريف");
      });
    }).start();
  }
}
