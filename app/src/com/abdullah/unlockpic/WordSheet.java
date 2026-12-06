package com.abdullah.unlockpic;

import android.app.Activity;
import android.app.Dialog;
import android.graphics.Typeface;
import android.text.SpannableStringBuilder;
import android.text.Spanned;
import android.text.style.ForegroundColorSpan;
import android.view.Gravity;
import android.view.View;
import android.view.Window;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

/**
 * Bottom sheet opened by tapping a word in the mushaf. It follows the same cream-and-green shape as
 * the page: a green band naming the surah and ayah, the word itself in the page face, four tabs
 * (meaning, tasreef, i3rab, qira'at), then the actions (listen, search, note, tafsir) and the
 * reading chips. Nothing is generated: every tab shows only what its bundled source lists.
 *
 * Data (all bundled, no network except the reciter audio stream):
 * المعنى — word_meanings_v1.json via WahyContent (Quranpedia, غريب القرآن);
 * التصريف — QAC morphology (QuranWordInfo.morphology; Quranic Arabic Corpus, GPL);
 * الإعراب — MASAQ (QuranWordInfo.masaq; CC BY NC 3.0) + earab prose (QuranWordInfo.earab);
 * القراءات — Quranpedia qiraat + full Warsh text (QuranWordInfo.qiraat / warshText).
 * The reciter bar plays the ayah with AyahAudio (Alafasy by default; Yasser al-Dosari selectable).
 */
public final class WordSheet {
  private WordSheet() {}

  private static final int CREAM = MushafSkin.PAPER, GREEN = MushafSkin.GREEN, INK = MushafSkin.INK,
      SOFT = MushafSkin.MINT, CARD = MushafSkin.CARD;

  /** Lets the sheet jump the reader or open the saved panel. */
  public interface Nav {
    void open(int surah, int ayah);
    void saved();
  }

  /** Meanings of one ayah whose phrase contains the word (normalised, token match). */
  static List<String[]> forWord(List<String[]> ayahEntries, String word) {
    List<String[]> out = new ArrayList<String[]>();
    String w = Store.normArabic(word == null ? "" : word).trim();
    if (w.length() == 0) return out;
    for (String[] e : ayahEntries) {
      String phrase = Store.normArabic(e[1]);
      if (w.length() <= 3) { // short particles (لا، في، من) only match when the phrase is that word alone
        if (phrase.trim().equals(w)) out.add(e);
        continue;
      }
      for (String tok : phrase.split("\\s+")) {
        if (tok.equals(w)) { out.add(e); break; }
      }
    }
    return out;
  }

  public static void show(Activity a, WahyGlyphs.Glyph g, Typeface pageFace, int page) {
    show(a, g, pageFace, page, null, null);
  }

  /** Opens the sheet; any failure inside a tab shows a message instead of taking the app down. */
  public static void show(final Activity a, final WahyGlyphs.Glyph g, final Typeface pageFace,
                          final int page, final QuranIndex qi, final Nav nav) {
    if (a == null || g == null || a.isFinishing() || a.isDestroyed()) return;
    CrashLog.nav("ورقة الكلمة: " + g.sura + ":" + g.ayah + (g.isWord() ? " كلمة" : " آية"));
    try {
      showSheet(a, g, pageFace, page, qi, nav);
    } catch (Throwable error) {
      CrashLog.handled(a, error);
      try {
        android.widget.Toast.makeText(a, "تعذّر فتح ورقة الكلمة", android.widget.Toast.LENGTH_SHORT).show();
      } catch (Throwable ignored) {
      }
    }
  }

  private static void showSheet(final Activity a, final WahyGlyphs.Glyph g, final Typeface pageFace,
                                final int page, final QuranIndex qi, final Nav nav) {
    MushafSkin.apply(a);
    final String word = WahyGlyphs.wordArabic(a, g.wordId);
    // 1-based number of the tapped word inside its ayah — the key the morphology / MASAQ
    // data uses. Computed once here (a glyph-DB lookup), not on every tab tap. -1 when the
    // tapped glyph is not a word or the position cannot be resolved; the tabs then say so.
    final int wordNo = g.isWord() ? QuranWordInfo.wordNumberInAyah(a, g.sura, g.ayah, g.wordId) : -1;
    MushafStore.setLastRead(a, g.sura, g.ayah, page);
    final Dialog dlg = new Dialog(a);
    dlg.setOnDismissListener(d -> AyahAudio.stop());
    dlg.requestWindowFeature(Window.FEATURE_NO_TITLE);

    LinearLayout root = new LinearLayout(a);
    root.setOrientation(LinearLayout.VERTICAL);
    root.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
    root.setBackground(Store.box(CREAM, 24, a, 0, 0));
    int pd = Store.dp(a, 10);
    root.setPadding(pd, pd, pd, Store.dp(a, 8));

    String surah = WahyGlyphs.surahName(a, g.sura);
    int juz = qi == null ? 0 : juzOf(qi, g.sura, g.ayah);
    root.addView(MushafSkin.band(a, "سورة " + surah, String.valueOf(g.ayah),
        juz > 0 ? "الجزء " + juz + " • صفحة " + page : "صفحة " + page), MushafSkin.lp(-1, -2, 0f));

    // The word, in the same face as the page it was tapped on.
    LinearLayout wordCard = MushafSkin.card(a, 14);
    wordCard.setPadding(Store.dp(a, 8), Store.dp(a, 6), Store.dp(a, 8), Store.dp(a, 6));
    if (g.isWord()) {
      TextView big = new TextView(a);
      big.setText(g.code);
      big.setTypeface(pageFace == null ? Typeface.SERIF : pageFace);
      big.setTextSize(40);
      big.setTextColor(INK);
      big.setGravity(Gravity.CENTER);
      big.setIncludeFontPadding(false);
      wordCard.addView(big);
      TextView sub = MushafSkin.tv(a, "\u0643\u0644\u0645\u0629 \u0645\u0646 \u0627\u0644\u0622\u064a\u0629 " + g.ayah, 11, MushafSkin.MUTED, false);
      sub.setGravity(Gravity.CENTER);
      wordCard.addView(sub);
    } else {
      TextView ref = MushafSkin.tv(a, "الآية " + g.ayah + " من سورة " + surah, 18, INK, true);
      ref.setGravity(Gravity.CENTER);
      wordCard.addView(ref);
    }
    LinearLayout.LayoutParams wcl = MushafSkin.lp(-1, -2, 0f);
    wcl.topMargin = Store.dp(a, 8);
    root.addView(wordCard, wcl);

    // Tabs, in the order the reference app uses.
    final String[] TAB_NAMES = {"المعنى", "التصريف", "الإعراب", "القراءات"};
    final LinearLayout tabs = new LinearLayout(a);
    tabs.setGravity(Gravity.CENTER_VERTICAL);
    final List<TextView> tabViews = new ArrayList<TextView>();
    for (int i = 0; i < TAB_NAMES.length; i++) {
      TextView t = MushafSkin.tv(a, TAB_NAMES[i], 13, GREEN, true);
      t.setGravity(Gravity.CENTER);
      t.setPadding(0, Store.dp(a, 8), 0, Store.dp(a, 8));
      final int k = i;
      t.setOnClickListener(v -> { mark(tabViews, k); });
      LinearLayout.LayoutParams tl = MushafSkin.lp(0, -2, 1f);
      tl.setMargins(Store.dp(a, 2), 0, Store.dp(a, 2), 0);
      tabs.addView(t, tl);
      tabViews.add(t);
    }
    LinearLayout.LayoutParams tbl = MushafSkin.lp(-1, -2, 0f);
    tbl.topMargin = Store.dp(a, 8);
    root.addView(tabs, tbl);

    // Content + the round action buttons on the edge, like the reference.
    LinearLayout mid = new LinearLayout(a);
    mid.setGravity(Gravity.TOP);
    final LinearLayout body = new LinearLayout(a);
    body.setOrientation(LinearLayout.VERTICAL);
    body.setPadding(Store.dp(a, 10), Store.dp(a, 8), Store.dp(a, 10), Store.dp(a, 8));
    body.setBackground(Store.box(CARD, 14, a, MushafSkin.HAIR, 1));
    ScrollView sv = new ScrollView(a);
    sv.addView(body);
    mid.addView(sv, MushafSkin.lp(0, Store.dp(a, 208), 1f));

    LinearLayout side = new LinearLayout(a);
    side.setOrientation(LinearLayout.VERTICAL);
    side.setGravity(Gravity.CENTER_HORIZONTAL);
    TextView sPlay = MushafSkin.round(a, "\u25B6", GREEN, 0xFFFFFFFF);
    final TextView sMark = MushafSkin.round(a, MushafStore.isBookmarked(a, g.sura, g.ayah) ? "\u2B50" : "\uD83D\uDD16", SOFT, GREEN);
    TextView sTafsir = MushafSkin.round(a, "\uD83D\uDCD6", SOFT, GREEN);
    side.addView(sPlay, sideLp(a));
    side.addView(sMark, sideLp(a));
    side.addView(sTafsir, sideLp(a));
    mid.addView(side, MushafSkin.lp(-2, -2, 0f));
    LinearLayout.LayoutParams ml = MushafSkin.lp(-1, -2, 0f);
    ml.topMargin = Store.dp(a, 8);
    root.addView(mid, ml);

    sPlay.setOnClickListener(v -> {
      if (AyahAudio.isPlaying()) { AyahAudio.stop(); sPlay.setText("\u25B6"); return; }
      sPlay.setText("\u25A0");
      List<int[]> one = new ArrayList<int[]>();
      one.add(new int[]{g.sura, g.ayah});
      AyahAudio.playList(a, one, 0, new AyahAudio.Listener() {
        public void onAyah(int s, int ay) { }
        public void onDone() { a.runOnUiThread(() -> sPlay.setText("\u25B6")); }
      });
    });
    sMark.setOnClickListener(v -> {
      boolean on = MushafStore.toggleBookmark(a, g.sura, g.ayah);
      sMark.setText(on ? "\u2B50" : "\uD83D\uDD16");
    });
    sTafsir.setOnClickListener(v -> openTafsir(a, g, dlg));

    LinearLayout.LayoutParams rl = MushafSkin.lp(-1, -2, 0f);
    rl.topMargin = Store.dp(a, 10);
    root.addView(MushafSkin.rule(a), rl);

    // Reading chips: last read and the first bookmark.
    LinearLayout chips = new LinearLayout(a);
    chips.setGravity(Gravity.CENTER_VERTICAL);
    int[] last = MushafStore.lastRead(a);
    if (last != null) chips.addView(chip(a, "\uD83D\uDD16", "آخر قراءة",
        WahyGlyphs.surahName(a, last[0]) + ": " + last[1], () -> {
          if (nav != null) { dlg.dismiss(); nav.open(last[0], last[1]); }
        }), MushafSkin.lp(0, -2, 1f));
    List<String> bms = MushafStore.bookmarks(a);
    if (!bms.isEmpty()) {
      String[] v = bms.get(0).split(":");
      final int bs = Integer.parseInt(v[0]), ba = Integer.parseInt(v[1]);
      chips.addView(chip(a, "\u2B50", "علامة",
          WahyGlyphs.surahName(a, bs) + ": " + ba, () -> {
            if (nav != null) { dlg.dismiss(); nav.open(bs, ba); }
          }), MushafSkin.lp(0, -2, 1f));
    }
    chips.addView(chip(a, "\uD83D\uDCDA", "المحفوظات", String.valueOf(bms.size()) + " علامة", () -> {
      if (nav != null) { dlg.dismiss(); nav.saved(); }
    }), MushafSkin.lp(0, -2, 1f));
    LinearLayout.LayoutParams cl = MushafSkin.lp(-1, -2, 0f);
    cl.topMargin = Store.dp(a, 8);
    root.addView(chips, cl);

    // Note and tafsir.
    LinearLayout acts = new LinearLayout(a);
    TextView bNote = wideBtn(a, "\uD83D\uDCDD", "ملاحظة");
    TextView bTaf = wideBtn(a, "\uD83D\uDCD6", "تفاسير");
    acts.addView(bNote, weighted(a));
    acts.addView(bTaf, weighted(a));
    LinearLayout.LayoutParams al = MushafSkin.lp(-1, -2, 0f);
    al.topMargin = Store.dp(a, 6);
    root.addView(acts, al);
    bNote.setOnClickListener(v -> {
      final android.widget.EditText in = new android.widget.EditText(a);
      in.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
      in.setTextColor(INK);
      in.setText(MushafStore.note(a, g.sura, g.ayah));
      new android.app.AlertDialog.Builder(a).setTitle("ملاحظتي على الآية " + g.ayah).setView(in)
          .setPositiveButton("حفظ", (d, w) -> MushafStore.setNote(a, g.sura, g.ayah, in.getText().toString()))
          .setNegativeButton("إلغاء", null).show();
    });
    bTaf.setOnClickListener(v -> openTafsir(a, g, dlg));

    // Bottom row: reciter, this ayah, continue through the surah.
    LinearLayout bottom = new LinearLayout(a);
    bottom.setGravity(Gravity.CENTER_VERTICAL);
    TextView reciter = MushafSkin.tv(a, "\uD83C\uDFA4 " + MushafStore.RECITER_NAMES[MushafStore.reciter(a)], 12, GREEN, true);
    reciter.setGravity(Gravity.CENTER);
    reciter.setBackground(Store.box(SOFT, 14, a, 0, 0));
    reciter.setPadding(Store.dp(a, 8), Store.dp(a, 9), Store.dp(a, 8), Store.dp(a, 9));
    reciter.setOnClickListener(v -> {
      new android.app.AlertDialog.Builder(a).setTitle("اختار القارئ")
          .setSingleChoiceItems(MushafStore.RECITER_NAMES, MushafStore.reciter(a), (d, w) -> {
            MushafStore.setReciter(a, w);
            AyahAudio.stop();
            reciter.setText("\uD83C\uDFA4 " + MushafStore.RECITER_NAMES[w]);
            d.dismiss();
          }).show();
    });
    TextView bAyah = MushafSkin.tv(a, "\u25B6 آية", 13, 0xFFFFFFFF, true);
    bAyah.setGravity(Gravity.CENTER);
    bAyah.setBackground(Store.box(GREEN, 14, a, 0, 0));
    bAyah.setPadding(0, Store.dp(a, 9), 0, Store.dp(a, 9));
    bAyah.setOnClickListener(v -> {
      List<int[]> one = new ArrayList<int[]>();
      one.add(new int[]{g.sura, g.ayah});
      AyahAudio.playList(a, one, 0, new AyahAudio.Listener() {
        public void onAyah(int s, int ay) { }
        public void onDone() { }
      });
    });
    TextView bGo = MushafSkin.tv(a, "\u25B6 استمرار", 13, GREEN, true);
    bGo.setGravity(Gravity.CENTER);
    bGo.setBackground(Store.box(CARD, 14, a, MushafSkin.HAIR, 1));
    bGo.setPadding(0, Store.dp(a, 9), 0, Store.dp(a, 9));
    bGo.setOnClickListener(v -> {
      List<int[]> list = new ArrayList<int[]>();
      int max = qi == null ? g.ayah : Math.max(g.ayah, qi.ayahCount[g.sura]);
      for (int ay = g.ayah; ay <= max; ay++) list.add(new int[]{g.sura, ay});
      AyahAudio.playList(a, list, 0, new AyahAudio.Listener() {
        public void onAyah(int s, int ay) { }
        public void onDone() { }
      });
    });
    bottom.addView(reciter, MushafSkin.lp(0, -2, 1.6f));
    bottom.addView(bAyah, MushafSkin.lp(0, -2, 1f));
    bottom.addView(bGo, MushafSkin.lp(0, -2, 1f));
    LinearLayout.LayoutParams bl = MushafSkin.lp(-1, -2, 0f);
    bl.topMargin = Store.dp(a, 6);
    root.addView(bottom, bl);

    // ---- tab content ----
    final Runnable[] render = new Runnable[1];
    final int[] tab = {0};
    // Each tab loads its own data first (morphology index, MASAQ, earab, qiraat), which is a few
    // megabytes of file and database work. It runs on a worker thread with a visible loading line,
    // because doing it inline froze the sheet for seconds and could hit an ANR.
    final Runnable draw = () -> {
      final int tabIndex = tab[0];
      CrashLog.nav("ورقة الكلمة: تاب " + TAB_NAMES[tabIndex]);
      body.removeAllViews();
      body.addView(MushafSkin.tv(a, "جاري التحميل…", 13, MushafSkin.MUTED, false));
      new Thread(new Runnable() {
        public void run() {
          preload(a, tabIndex, g, wordNo, word);
          a.runOnUiThread(new Runnable() {
            public void run() {
              if (tab[0] != tabIndex || a.isFinishing() || a.isDestroyed()) return;
              body.removeAllViews();
              try {
                if (tabIndex == 0) renderMeaning(a, body, g, word);
                else if (tabIndex == 1) renderSarf(a, body, g, wordNo);
                else if (tabIndex == 2) renderIrab(a, body, g, wordNo);
                else renderQiraat(a, body, g, word);
                if (tabIndex == 0) {
                  TextView src = MushafSkin.tv(a, "المصدر: الموسوعة القرآنية Quranpedia.net (غريب القرآن)", 10, MushafSkin.MUTED, false);
                  src.setPadding(0, Store.dp(a, 6), 0, 0);
                  body.addView(src);
                }
              } catch (Throwable error) {
                CrashLog.handled(a, error);
                body.removeAllViews();
                body.addView(MushafSkin.tv(a, "تعذّر تحميل هذا التبويب. جرّب مرة تانية.", 14, INK, false));
              }
            }
          });
        }
      }).start();
    };
    render[0] = draw;
    for (int i = 0; i < tabViews.size(); i++) {
      final int k = i;
      tabViews.get(i).setOnClickListener(v -> { tab[0] = k; mark(tabViews, k); draw.run(); });
    }
    mark(tabViews, 0);
    draw.run();

    dlg.setContentView(root);
    Window w = dlg.getWindow();
    if (w != null) {
      w.setBackgroundDrawable(new android.graphics.drawable.ColorDrawable(0));
      w.setGravity(Gravity.BOTTOM);
      w.setLayout(-1, -2);
      w.setDimAmount(0.3f);
    }
    dlg.show();
  }

  private static void openTafsir(Activity a, WahyGlyphs.Glyph g, Dialog dlg) {
    android.content.Intent it = new android.content.Intent(a, TafsirActivity.class);
    it.putExtra("surah", g.sura);
    it.putExtra("ayah", g.ayah);
    dlg.dismiss();
    a.startActivity(it);
  }

  private static int juzOf(QuranIndex qi, int surah, int ayah) {
    for (int i = 0; i < qi.count; i++) if (qi.surah[i] == surah && qi.ayah[i] == ayah) return qi.juz[i];
    return 0;
  }

  private static void mark(List<TextView> tabs, int on) {
    for (int i = 0; i < tabs.size(); i++) {
      TextView t = tabs.get(i);
      boolean active = i == on;
      t.setTextColor(active ? 0xFFFFFFFF : MushafSkin.MUTED);
      t.setBackground(Store.box(active ? GREEN : 0x00000000, 13, t.getContext(), 0, 0));
    }
  }

  private static LinearLayout.LayoutParams sideLp(Activity a) {
    LinearLayout.LayoutParams l = new LinearLayout.LayoutParams(Store.dp(a, 40), Store.dp(a, 40));
    l.setMargins(Store.dp(a, 6), Store.dp(a, 4), 0, Store.dp(a, 4));
    return l;
  }

  private static LinearLayout.LayoutParams weighted(Activity a) {
    LinearLayout.LayoutParams l = new LinearLayout.LayoutParams(0, -2, 1f);
    l.setMargins(Store.dp(a, 3), 0, Store.dp(a, 3), 0);
    return l;
  }

  private static TextView wideBtn(Activity a, String glyph, String label) {
    TextView t = MushafSkin.tv(a, glyph + "  " + label, 14, GREEN, true);
    t.setGravity(Gravity.CENTER);
    t.setBackground(Store.box(CARD, 14, a, MushafSkin.HAIR, 1));
    t.setPadding(0, Store.dp(a, 11), 0, Store.dp(a, 11));
    return t;
  }

  private static LinearLayout chip(Activity a, String glyph, String title, String sub, Runnable run) {
    LinearLayout l = new LinearLayout(a);
    l.setOrientation(LinearLayout.VERTICAL);
    l.setGravity(Gravity.CENTER);
    l.setBackground(Store.box(CARD, 13, a, MushafSkin.HAIR, 1));
    l.setPadding(Store.dp(a, 4), Store.dp(a, 7), Store.dp(a, 4), Store.dp(a, 7));
    TextView g = MushafSkin.tv(a, glyph, 15, GREEN, false);
    g.setGravity(Gravity.CENTER);
    TextView t = MushafSkin.tv(a, title, 11, INK, true);
    t.setGravity(Gravity.CENTER);
    TextView s = MushafSkin.tv(a, sub, 10, MushafSkin.MUTED, false);
    s.setGravity(Gravity.CENTER);
    l.addView(g); l.addView(t); l.addView(s);
    l.setOnClickListener(v -> run.run());
    return l;
  }

  /**
   * Warms whatever one tab needs, off the UI thread. The render methods then read cached data.
   * A failure is recorded and the render shows its own "no data" text.
   */
  private static void preload(Activity a, int tabIndex, WahyGlyphs.Glyph g, int wordNo, String word) {
    try {
      if (tabIndex == 0) {
        WahyContent.meaningsDoc(a);
      } else if (tabIndex == 1) {
        QuranWordInfo.morphology(a, g.sura, g.ayah, wordNo);
      } else if (tabIndex == 2) {
        QuranWordInfo.masaq(a, g.sura, g.ayah, wordNo);
        QuranWordInfo.earab(a, g.sura, g.ayah);
      } else {
        QuranWordInfo.qiraat(a, g.sura, g.ayah);
        QuranWordInfo.warshText(a, g.sura, g.ayah);
      }
    } catch (Throwable error) {
      CrashLog.handled(a, error);
    }
  }

  /** Meaning tab: only the entries the source lists for this ayah. */
  private static void renderMeaning(Activity a, LinearLayout body, WahyGlyphs.Glyph g, String word) {
    JSONObject doc = WahyContent.meaningsDoc(a);
    List<String[]> all = WahyContent.meanings(doc, g.sura, g.ayah);
    List<String[]> mine = g.isWord() ? forWord(all, word) : new ArrayList<String[]>();
    if (!mine.isEmpty()) {
      for (String[] e : mine) addEntry(a, body, e);
      return;
    }
    body.addView(MushafSkin.tv(a, g.isWord()
        ? "لا يوجد معنى مسجّل لهذه الكلمة بعينها في المصدر. هذه المعاني المسجّلة لكلمات الآية:"
        : "المعاني المسجّلة لكلمات الآية:", 13, MushafSkin.MUTED, false));
    if (all.isEmpty()) {
      body.addView(MushafSkin.tv(a, "لا توجد معانٍ مسجّلة لهذه الآية في المصدر.", 13, MushafSkin.MUTED, false));
      return;
    }
    for (String[] e : all) addEntry(a, body, e);
  }

  /** التصريف tab: QAC morphology of the tapped word (root, lemma, type, per-segment rows). */
  private static void renderSarf(Activity a, LinearLayout body, WahyGlyphs.Glyph g, int wordNo) {
    LinearLayout card = MushafSkin.card(a, 12);
    card.setPadding(Store.dp(a, 10), Store.dp(a, 8), Store.dp(a, 10), Store.dp(a, 8));
    LinearLayout.LayoutParams l = MushafSkin.lp(-1, -2, 0f);
    l.bottomMargin = Store.dp(a, 6);
    body.addView(card, l);
    if (wordNo <= 0) {
      card.addView(MushafSkin.tv(a, "تعذّر تحديد رقم الكلمة داخل الآية، فمفيش بيانات صرف معروضة.",
          13, MushafSkin.MUTED, false));
    } else {
      List<QuranWordData.Segment> segs = QuranWordInfo.morphology(a, g.sura, g.ayah, wordNo);
      if (segs.isEmpty()) {
        card.addView(MushafSkin.tv(a, "مفيش بيانات صرف للكلمة دي في المصدر (Quranic Arabic Corpus).",
            13, MushafSkin.MUTED, false));
      } else {
        QuranWordData.Segment stem = QuranWordData.stemSegment(segs);
        if (stem != null) {
          String root = QuranWordData.rootOf(stem);
          String lemma = QuranWordData.lemmaOf(stem);
          if (root.length() > 0) addRow(a, card, "الجذر", root);
          if (lemma.length() > 0) addRow(a, card, "الصيغة", lemma);
          String type = QuranWordData.wordType(stem);
          if (type.length() > 0) addRow(a, card, "نوع الكلمة", type);
        }
        for (QuranWordData.Segment s : segs) {
          String desc = QuranWordData.posLabel(s.pos);
          String form = "";
          for (String part : s.features.split("\\|", -1)) {
            String f = QuranWordData.formLabel(part);
            if (f.length() > 0) { form = f; break; }
          }
          if (form.length() > 0) desc = form + "، " + desc;
          addRow(a, card, s.token, desc);
        }
      }
    }
    addSource(a, card, "المصدر: Quranic Arabic Corpus — morphology (رخصة GPL).");
  }

  /** الإعراب tab: MASAQ per-segment i'rab of the tapped word, plus the prose i'rab of the whole ayah. */
  private static void renderIrab(Activity a, LinearLayout body, WahyGlyphs.Glyph g, int wordNo) {
    LinearLayout card = MushafSkin.card(a, 12);
    card.setPadding(Store.dp(a, 10), Store.dp(a, 8), Store.dp(a, 10), Store.dp(a, 8));
    LinearLayout.LayoutParams l = MushafSkin.lp(-1, -2, 0f);
    l.bottomMargin = Store.dp(a, 6);
    body.addView(card, l);
    if (wordNo <= 0) {
      card.addView(MushafSkin.tv(a, "تعذّر تحديد رقم الكلمة داخل الآية، فمفيش إعراب معروض.",
          13, MushafSkin.MUTED, false));
    } else {
      List<QuranWordInfo.MasaqRow> rows = QuranWordInfo.masaq(a, g.sura, g.ayah, wordNo);
      if (rows.isEmpty()) {
        card.addView(MushafSkin.tv(a, "مفيش إعراب مسجّل للكلمة دي في قاعدة MASAQ.",
            13, MushafSkin.MUTED, false));
      } else {
        for (QuranWordInfo.MasaqRow r : rows) {
          StringBuilder desc = new StringBuilder();
          if (r.tag.length() > 0) desc.append(QuranWordData.tagLabel(r.tag));
          if (r.role.length() > 0) {
            if (desc.length() > 0) desc.append("، ");
            desc.append(QuranWordData.roleLabel(r.role));
          }
          if (r.caseMood.length() > 0) {
            if (desc.length() > 0) desc.append("، ");
            desc.append(QuranWordData.masaqCaseLabel(r.caseMood));
            if (r.caseMarker.length() > 0) desc.append(" (").append(r.caseMarker).append(")");
          }
          if (r.gloss.length() > 0) {
            if (desc.length() > 0) desc.append(" — ");
            desc.append(r.gloss);
          }
          addRow(a, card, r.segmented.length() > 0 ? r.segmented : r.word, desc.toString());
        }
      }
    }
    addSource(a, card, "المصدر: MASAQ (رخصة CC BY NC 3.0).");

    // Prose i'rab of the whole ayah (per-ayah, not per-word).
    LinearLayout pc = MushafSkin.card(a, 12);
    pc.setPadding(Store.dp(a, 10), Store.dp(a, 8), Store.dp(a, 10), Store.dp(a, 8));
    LinearLayout.LayoutParams pl = MushafSkin.lp(-1, -2, 0f);
    pl.bottomMargin = Store.dp(a, 6);
    body.addView(pc, pl);
    pc.addView(MushafSkin.tv(a, "إعراب الآية كاملة", 14, INK, true));
    String prose = QuranWordInfo.earab(a, g.sura, g.ayah);
    if (prose.length() == 0) {
      pc.addView(MushafSkin.tv(a, "مفيش إعراب نصّي للآية دي في المصدر.", 13, MushafSkin.MUTED, false));
    } else {
      TextView t = MushafSkin.tv(a, prose, 14, INK, false);
      t.setLineSpacing(0, 1.4f);
      t.setTextIsSelectable(true);
      pc.addView(t);
    }
    addSource(a, pc, "المصدر: islamic-data-assets — earab (إعراب الآية كاملة، مش الكلمة بعينها).");
  }

  /** القراءات tab: Quranpedia variant readings covering the tapped word, plus the Warsh text of the ayah. */
  private static void renderQiraat(Activity a, LinearLayout body, WahyGlyphs.Glyph g, String word) {
    LinearLayout card = MushafSkin.card(a, 12);
    card.setPadding(Store.dp(a, 10), Store.dp(a, 8), Store.dp(a, 10), Store.dp(a, 8));
    LinearLayout.LayoutParams l = MushafSkin.lp(-1, -2, 0f);
    l.bottomMargin = Store.dp(a, 6);
    body.addView(card, l);
    List<QuranWordInfo.QiraatGroup> groups = QuranWordInfo.qiraat(a, g.sura, g.ayah);
    if (groups.isEmpty()) {
      // A parse failure must not look like "this ayah has no variants".
      boolean failed = QuranWordInfo.qiraatError() != null;
      card.addView(MushafSkin.tv(a, failed
          ? "تعذّر قراءة ملف القراءات (صيغة غير متوقعة)، مش معناها إن الآية ملهاش قراءات."
          : "مفيش قراءات مسجّلة للآية دي في المصدر.", 13, MushafSkin.MUTED, false));
    } else {
      for (QuranWordInfo.QiraatGroup grp : groups) {
        boolean match = QuranWordData.phraseMatchesWord(grp.phrase, word);
        TextView ph = MushafSkin.tv(a, (match ? "◂ " : "") + grp.phrase, 15, INK, match);
        ph.setPadding(0, Store.dp(a, 8), 0, Store.dp(a, 2));
        card.addView(ph);
        for (QuranWordInfo.QiraatVariant v : grp.variants) {
          StringBuilder sb = new StringBuilder();
          sb.append("«").append(v.text).append("»");
          if (!v.rawis.isEmpty()) {
            sb.append("\n");
            for (int i = 0; i < v.rawis.size(); i++) {
              if (i > 0) sb.append("، ");
              sb.append(v.rawis.get(i));
            }
          }
          TextView row = MushafSkin.tv(a, sb.toString(), 14, MushafSkin.MUTED, false);
          row.setLineSpacing(0, 1.35f);
          row.setPadding(Store.dp(a, 8), Store.dp(a, 2), 0, Store.dp(a, 4));
          card.addView(row);
        }
      }
    }
    addSource(a, card, "المصدر: الموسوعة القرآنية quranpedia.net — القراءات.");

    // Warsh text of the ayah, words that differ from Hafs highlighted gold.
    LinearLayout wc = MushafSkin.card(a, 12);
    wc.setPadding(Store.dp(a, 10), Store.dp(a, 8), Store.dp(a, 10), Store.dp(a, 8));
    LinearLayout.LayoutParams wl = MushafSkin.lp(-1, -2, 0f);
    wl.bottomMargin = Store.dp(a, 6);
    body.addView(wc, wl);
    wc.addView(MushafSkin.tv(a, "نص الآية برواية ورش عن نافع", 14, INK, true));
    String warsh = QuranWordInfo.warshText(a, g.sura, g.ayah);
    String hafs = QuranWordInfo.ayahText(a, g.sura, g.ayah);
    if (warsh == null || warsh.length() == 0) {
      boolean failed = QuranWordInfo.warshError() != null;
      wc.addView(MushafSkin.tv(a, failed
          ? "تعذّر قراءة ملف مصحف ورش (صيغة غير متوقعة)، مش معناها إن الآية مش موجودة."
          : "نص ورش مش متاح للآية دي في المصدر.", 13, MushafSkin.MUTED, false));
    } else {
      boolean[] diff = QuranWordData.warshDiff(hafs, warsh);
      TextView t;
      if (diff == null) {
        t = MushafSkin.tv(a, warsh, 16, INK, false);
        wc.addView(MushafSkin.tv(a, "عدد كلمات النصين مختلف، فالكلمات المختلفة مش مميّزة.",
            12, MushafSkin.MUTED, false));
      } else {
        SpannableStringBuilder sb = new SpannableStringBuilder();
        List<String> words = QuranWordData.words(warsh);
        int gold = Store.dark(a) ? 0xFFFFD27A : 0xFF8A5B2A;
        for (int i = 0; i < words.size(); i++) {
          int start = sb.length();
          sb.append(words.get(i));
          if (i < diff.length && diff[i]) {
            sb.setSpan(new ForegroundColorSpan(gold), start, sb.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
          }
          if (i + 1 < words.size()) sb.append(' ');
        }
        t = MushafSkin.tv(a, "", 16, INK, false);
        t.setText(sb);
      }
      t.setLineSpacing(0, 1.5f);
      t.setTextIsSelectable(true);
      wc.addView(t);
      wc.addView(MushafSkin.tv(a, "الكلمات المميّزة باللون الذهبي مختلفة عن رواية حفص.",
          12, MushafSkin.MUTED, false));
    }
    addSource(a, wc, "المصدر: الموسوعة القرآنية quranpedia.net — مصحف ورش.");
  }

  /** One labelled row inside a card: a bold head line + a body line below it. */
  private static void addRow(Activity a, LinearLayout card, String head, String body) {
    TextView h = MushafSkin.tv(a, head, 15, INK, true);
    h.setPadding(0, Store.dp(a, 6), 0, 0);
    card.addView(h);
    if (body != null && body.length() > 0) {
      TextView b = MushafSkin.tv(a, body, 14, MushafSkin.MUTED, false);
      b.setLineSpacing(0, 1.35f);
      b.setTextIsSelectable(true);
      card.addView(b);
    }
  }

  /** A small grey source line at the bottom of a card. */
  private static void addSource(Activity a, LinearLayout card, String text) {
    TextView s = MushafSkin.tv(a, text, 10, MushafSkin.MUTED, false);
    s.setPadding(0, Store.dp(a, 6), 0, 0);
    card.addView(s);
  }

  private static void addEntry(Activity a, LinearLayout body, String[] e) {
    LinearLayout card = MushafSkin.card(a, 12);
    card.setPadding(Store.dp(a, 10), Store.dp(a, 8), Store.dp(a, 10), Store.dp(a, 8));
    TextView phrase = MushafSkin.tv(a, e[1], 15, GREEN, true);
    TextView meaning = MushafSkin.tv(a, e[2], 14, INK, false);
    meaning.setLineSpacing(0, 1.4f);
    card.addView(phrase);
    card.addView(meaning);
    if (e[0] != null && e[0].length() > 0) card.addView(MushafSkin.tv(a, "— " + e[0], 10, MushafSkin.MUTED, false));
    LinearLayout.LayoutParams l = MushafSkin.lp(-1, -2, 0f);
    l.bottomMargin = Store.dp(a, 6);
    body.addView(card, l);
  }
}
