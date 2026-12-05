package com.abdullah.unlockpic;

import android.app.Activity;
import android.app.Dialog;
import android.graphics.Typeface;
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
 * reading chips. Nothing is generated: the meaning tab shows only what Quranpedia lists, and the
 * three grammar tabs say plainly that no verified source is bundled yet.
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

  public static void show(final Activity a, final WahyGlyphs.Glyph g, final Typeface pageFace,
                          final int page, final QuranIndex qi, final Nav nav) {
    MushafSkin.apply(a);
    final String word = WahyGlyphs.wordArabic(a, g.wordId);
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
    final Runnable draw = () -> {
      body.removeAllViews();
      if (tab[0] == 0) renderMeaning(a, body, g, word);
      else renderMissing(a, body, tab[0]);
      if (tab[0] == 0) {
        TextView src = MushafSkin.tv(a, "المصدر: الموسوعة القرآنية Quranpedia.net (غريب القرآن)", 10, MushafSkin.MUTED, false);
        src.setPadding(0, Store.dp(a, 6), 0, 0);
        body.addView(src);
      }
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

  /** The three tabs with no bundled, licensed data say so instead of inventing an answer. */
  private static void renderMissing(Activity a, LinearLayout body, int tab) {
    String[] what = {"", "التصريف", "الإعراب", "القراءات"};
    body.addView(MushafSkin.tv(a, "قسم " + what[tab] + " — غير متاح بعد", 14, INK, true));
    TextView note = MushafSkin.tv(a,
        "مفيش مصدر مفتوح الترخيص للقسم ده، ومش هنستخدم بيانات مرخّصة بـ GPL ولا نكتب شرح من عندنا. "
            + "لما يتوفر مصدر نضيف الترخيص، هيتضاف هنا بنصه وأصله.",
        12, MushafSkin.MUTED, false);
    note.setPadding(0, Store.dp(a, 6), 0, 0);
    note.setLineSpacing(0, 1.4f);
    body.addView(note);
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
