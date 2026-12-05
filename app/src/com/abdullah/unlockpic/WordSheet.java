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
 * Bottom sheet opened by tapping a word in the mushaf. Tab 1 shows the word meaning from the
 * bundled Quranpedia gharib data (only entries whose phrase contains the tapped word), tab 2 the
 * tafsir of the ayah (Muyassar, Ibn Kathir, Saadi). Nothing is generated: when the sources list no
 * meaning for the word, the sheet says so and offers the ayah's listed meanings.
 */
public final class WordSheet {
  private WordSheet() {}

  private static final int CREAM = 0xFFFBF3DC, GREEN = 0xFF2E7D4F, INK = 0xFF1B1B1B, SOFT = 0xFFF1E6C4;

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

  public static void show(final Activity a, final WahyGlyphs.Glyph g, final Typeface pageFace, final int page) {
    final String word = WahyGlyphs.wordArabic(a, g.wordId);
    MushafStore.setLastRead(a, g.sura, g.ayah, page);
    final Dialog dlg = new Dialog(a);
    dlg.setOnDismissListener(d -> AyahAudio.stop());
    dlg.requestWindowFeature(Window.FEATURE_NO_TITLE);
    LinearLayout root = new LinearLayout(a);
    root.setOrientation(LinearLayout.VERTICAL);
    root.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
    root.setBackground(Store.box(CREAM, 22, a, 0, 0));
    int pd = Store.dp(a, 14);
    root.setPadding(pd, pd, pd, pd);

    String surah = WahyGlyphs.surahName(a, g.sura);
    TextView head = txt(a, "سورة " + surah + "  •  الآية " + g.ayah + "  •  صفحة " + page, 15, GREEN, true);
    head.setBackground(Store.box(0xFFDDEBD6, 14, a, 0, 0));
    head.setPadding(pd, Store.dp(a, 8), pd, Store.dp(a, 8));
    root.addView(head, lp(-1, -2, 0));

    if (g.isWord()) {
      TextView big = new TextView(a);
      big.setText(g.code);
      big.setTypeface(pageFace == null ? Typeface.SERIF : pageFace);
      big.setTextSize(44);
      big.setTextColor(INK);
      big.setGravity(Gravity.CENTER);
      big.setIncludeFontPadding(false);
      big.setBackground(Store.box(0xFFFFFCF2, 14, a, 0, 0));
      big.setPadding(pd, Store.dp(a, 6), pd, Store.dp(a, 6));
      LinearLayout.LayoutParams bl = lp(-1, -2, 0);
      bl.topMargin = Store.dp(a, 8);
      root.addView(big, bl);
    }

    final LinearLayout tabs = new LinearLayout(a);
    final TextView tMean = tab(a, "المعنى");
    final TextView tTaf = tab(a, "التفسير");
    tabs.addView(tMean, lp(0, -2, 1));
    tabs.addView(tTaf, lp(0, -2, 1));
    LinearLayout.LayoutParams tl = lp(-1, -2, 0);
    tl.topMargin = Store.dp(a, 10);
    root.addView(tabs, tl);

    LinearLayout acts = new LinearLayout(a);
    final TextView bPlay = action(a, "▶ استمع");
    final TextView bMark = action(a, MushafStore.isBookmarked(a, g.sura, g.ayah) ? "🔖 علّمت" : "🔖 علامة");
    final TextView bNote = action(a, MushafStore.note(a, g.sura, g.ayah).length() > 0 ? "📝 ملاحظتي" : "📝 ملاحظة");
    acts.addView(bPlay, lp(0, -2, 1)); acts.addView(bMark, lp(0, -2, 1)); acts.addView(bNote, lp(0, -2, 1));
    LinearLayout.LayoutParams al = lp(-1, -2, 0);
    al.topMargin = Store.dp(a, 8);
    root.addView(acts, al);
    bPlay.setOnClickListener(v -> {
      if (AyahAudio.isPlaying()) { AyahAudio.stop(); bPlay.setText("▶ استمع"); return; }
      List<int[]> one = new ArrayList<int[]>();
      one.add(new int[]{g.sura, g.ayah});
      AyahAudio.playList(a, one, 0, new AyahAudio.Listener() {
        public void onAyah(int s, int ay) { a.runOnUiThread(() -> bPlay.setText("■ إيقاف")); }
        public void onDone() { a.runOnUiThread(() -> bPlay.setText("▶ استمع")); }
      });
    });
    bMark.setOnClickListener(v -> bMark.setText(MushafStore.toggleBookmark(a, g.sura, g.ayah) ? "🔖 علّمت" : "🔖 علامة"));
    bNote.setOnClickListener(v -> {
      final android.widget.EditText in = new android.widget.EditText(a);
      in.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
      in.setText(MushafStore.note(a, g.sura, g.ayah));
      new android.app.AlertDialog.Builder(a).setTitle("ملاحظتي على الآية " + g.ayah).setView(in)
          .setPositiveButton("حفظ", (d, w) -> {
            MushafStore.setNote(a, g.sura, g.ayah, in.getText().toString());
            bNote.setText(MushafStore.note(a, g.sura, g.ayah).length() > 0 ? "📝 ملاحظتي" : "📝 ملاحظة");
          }).setNegativeButton("إلغاء", null).show();
    });

    final LinearLayout body = new LinearLayout(a);
    body.setOrientation(LinearLayout.VERTICAL);
    ScrollView sv = new ScrollView(a);
    sv.addView(body);
    LinearLayout.LayoutParams sl = lp(-1, Store.dp(a, 280), 0);
    sl.topMargin = Store.dp(a, 8);
    root.addView(sv, sl);

    final Runnable meaning = () -> {
      mark(tMean, true); mark(tTaf, false);
      body.removeAllViews();
      JSONObject doc = WahyContent.meaningsDoc(a);
      List<String[]> all = WahyContent.meanings(doc, g.sura, g.ayah);
      List<String[]> mine = g.isWord() ? forWord(all, word) : new ArrayList<String[]>();
      if (!mine.isEmpty()) {
        for (String[] e : mine) addEntry(a, body, e);
      } else {
        body.addView(txt(a, g.isWord()
            ? "لا يوجد معنى مسجّل لهذه الكلمة بعينها في المصدر. هذه المعاني المسجّلة لكلمات الآية:"
            : "المعاني المسجّلة لكلمات الآية:", 14, 0xFF6B5B3A, false));
        if (all.isEmpty()) body.addView(txt(a, "لا توجد معانٍ مسجّلة لهذه الآية في المصدر.", 14, 0xFF6B5B3A, false));
        for (String[] e : all) addEntry(a, body, e);
      }
      body.addView(txt(a, "المصدر: الموسوعة القرآنية Quranpedia.net (غريب القرآن)", 11, 0xFF8A7A55, false));
    };
    final int[] chosen = {0};
    final Runnable tafsir = new Runnable() {
      public void run() {
        mark(tMean, false); mark(tTaf, true);
        body.removeAllViews();
        LinearLayout chips = new LinearLayout(a);
        for (int i = 0; i < Tafsir.KEYS.length; i++) {
          final int k = i;
          TextView c = txt(a, Tafsir.NAMES[i], 13, i == chosen[0] ? 0xFFFFFFFF : GREEN, true);
          c.setGravity(Gravity.CENTER);
          c.setBackground(Store.box(i == chosen[0] ? GREEN : SOFT, 14, a, 0, 0));
          c.setPadding(Store.dp(a, 6), Store.dp(a, 8), Store.dp(a, 6), Store.dp(a, 8));
          c.setOnClickListener(v -> { chosen[0] = k; this.run(); });
          LinearLayout.LayoutParams cl = lp(0, -2, 1);
          cl.setMargins(Store.dp(a, 3), 0, Store.dp(a, 3), 0);
          chips.addView(c, cl);
        }
        body.addView(chips, lp(-1, -2, 0));
        final TextView out = txt(a, "جارٍ التحميل…", 16, INK, false);
        out.setLineSpacing(0, 1.5f);
        out.setPadding(0, Store.dp(a, 10), 0, 0);
        body.addView(out);
        final int pick = chosen[0];
        new Thread(() -> {
          final String t = Tafsir.forAyah(a, Tafsir.KEYS[pick], g.sura, g.ayah);
          a.runOnUiThread(() -> out.setText(t.length() > 0 ? t : "لا يوجد نص لهذا التفسير في هذه الآية."));
        }).start();
      }
    };
    tMean.setOnClickListener(v -> meaning.run());
    tTaf.setOnClickListener(v -> tafsir.run());
    meaning.run();

    dlg.setContentView(root);
    Window w = dlg.getWindow();
    if (w != null) {
      w.setBackgroundDrawable(new android.graphics.drawable.ColorDrawable(0));
      w.setGravity(Gravity.BOTTOM);
      w.setLayout(-1, -2);
      w.setDimAmount(0.25f);
    }
    dlg.show();
  }

  private static void addEntry(Activity a, LinearLayout body, String[] e) {
    TextView t = txt(a, e[1] + "\n" + e[2], 16, INK, false);
    t.setLineSpacing(0, 1.4f);
    t.setPadding(Store.dp(a, 10), Store.dp(a, 8), Store.dp(a, 10), Store.dp(a, 8));
    t.setBackground(Store.box(0xFFFFFCF2, 12, a, 0, 0));
    LinearLayout.LayoutParams l = lp(-1, -2, 0);
    l.bottomMargin = Store.dp(a, 6);
    body.addView(t, l);
    if (e[0] != null && e[0].length() > 0) body.addView(txt(a, "— " + e[0], 11, 0xFF8A7A55, false));
  }

  private static TextView action(Activity a, String s) {
    TextView t = txt(a, s, 14, GREEN, true);
    t.setGravity(Gravity.CENTER);
    t.setBackground(Store.box(SOFT, 14, a, 0, 0));
    t.setPadding(0, Store.dp(a, 9), 0, Store.dp(a, 9));
    LinearLayout.LayoutParams l = new LinearLayout.LayoutParams(0, -2, 1);
    l.setMargins(Store.dp(a, 3), 0, Store.dp(a, 3), 0);
    t.setLayoutParams(l);
    return t;
  }

  private static TextView tab(Activity a, String s) {
    TextView t = txt(a, s, 15, GREEN, true);
    t.setGravity(Gravity.CENTER);
    t.setPadding(0, Store.dp(a, 10), 0, Store.dp(a, 10));
    return t;
  }

  private static void mark(TextView t, boolean on) {
    t.setTextColor(on ? 0xFFFFFFFF : GREEN);
    t.setBackground(Store.box(on ? GREEN : SOFT, 14, t.getContext(), 0, 0));
  }

  private static TextView txt(Activity a, String s, int sp, int color, boolean bold) {
    TextView t = Ui.tv(a, s, sp, color, bold);
    t.setTextDirection(View.TEXT_DIRECTION_RTL);
    return t;
  }

  private static LinearLayout.LayoutParams lp(int w, int h, float wt) {
    return new LinearLayout.LayoutParams(w, h, wt);
  }
}
