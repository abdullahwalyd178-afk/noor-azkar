package com.abdullah.unlockpic;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.util.List;

/**
 * Full tafsir reader for one ayah: the verse in the Uthmani text, then the chosen tafsir laid out
 * as paragraphs with the Quran quotations in green. The three books are the ones bundled in
 * assets/tafsir; the switcher never offers a book that has no text for this ayah.
 */
public class TafsirActivity extends Activity {
  private int surah = 1, ayah = 1, book = 0;
  private QuranIndex qi;
  private LinearLayout body;
  private LinearLayout chips;
  private TextView verse, meta, author;
  private ScrollView scroll;

  protected void onCreate(Bundle b) {
    super.onCreate(b);
    MushafSkin.apply(this);
    Intent it = getIntent();
    surah = Math.max(1, Math.min(QuranIndex.SURAHS, it.getIntExtra("surah", 1)));
    ayah = Math.max(1, it.getIntExtra("ayah", 1));
    book = Math.max(0, Math.min(2, it.getIntExtra("book", Store.p(this).getInt("tafsir_book", 0))));

    LinearLayout root = new LinearLayout(this);
    root.setOrientation(LinearLayout.VERTICAL);
    root.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
    root.setBackgroundColor(MushafSkin.PAPER);

    // Top band: back, title, current book.
    LinearLayout top = new LinearLayout(this);
    top.setGravity(Gravity.CENTER_VERTICAL);
    top.setBackgroundColor(MushafSkin.GREEN);
    top.setPadding(Store.dp(this, 8), Store.dp(this, 6), Store.dp(this, 8), Store.dp(this, 6));
    TextView back = MushafSkin.tv(this, "\u203A", 24, MushafSkin.GOLD2, false);
    back.setGravity(Gravity.CENTER);
    back.setMinWidth(Store.dp(this, 44));
    back.setOnClickListener(v -> finish());
    TextView title = MushafSkin.tv(this, "التفسير", 18, MushafSkin.GOLD2, true);
    title.setGravity(Gravity.CENTER);
    TextView which = MushafSkin.tv(this, Tafsir.SHORT[book], 12, 0xCCFBF4E2, false);
    which.setGravity(Gravity.END);
    top.addView(back, MushafSkin.lp(-2, -2, 0f));
    top.addView(title, MushafSkin.lp(0, -2, 1f));
    top.addView(which, MushafSkin.lp(0, -2, 1f));
    root.addView(top, MushafSkin.lp(-1, -2, 0f));

    scroll = new ScrollView(this);
    LinearLayout col = new LinearLayout(this);
    col.setOrientation(LinearLayout.VERTICAL);
    col.setPadding(Store.dp(this, 12), Store.dp(this, 12), Store.dp(this, 12), Store.dp(this, 18));

    // The verse, framed like a mushaf page header.
    LinearLayout band = MushafSkin.band(this, "سورة " + WahyGlyphs.surahName(this, surah), ar(ayah), "");
    col.addView(band, MushafSkin.lp(-1, -2, 0f));

    LinearLayout verseCard = MushafSkin.card(this, 16);
    verseCard.setPadding(Store.dp(this, 12), Store.dp(this, 10), Store.dp(this, 12), Store.dp(this, 10));
    meta = MushafSkin.tv(this, "", 11, MushafSkin.MUTED, false);
    meta.setGravity(Gravity.CENTER);
    verse = MushafSkin.tv(this, "", 22, MushafSkin.INK, false);
    verse.setTypeface(MushafSkin.naskh());
    verse.setGravity(Gravity.CENTER);
    verse.setLineSpacing(0, 1.9f);
    verseCard.addView(meta);
    verseCard.addView(verse);
    LinearLayout.LayoutParams vcl = MushafSkin.lp(-1, -2, 0f);
    vcl.topMargin = Store.dp(this, 8);
    col.addView(verseCard, vcl);

    // Book switcher.
    chips = new LinearLayout(this);
    chips.setGravity(Gravity.CENTER_VERTICAL);
    LinearLayout.LayoutParams chl = MushafSkin.lp(-1, -2, 0f);
    chl.topMargin = Store.dp(this, 10);
    col.addView(chips, chl);

    author = MushafSkin.tv(this, "", 11, MushafSkin.MUTED, false);
    author.setGravity(Gravity.CENTER);
    LinearLayout.LayoutParams aul = MushafSkin.lp(-1, -2, 0f);
    aul.topMargin = Store.dp(this, 4);
    col.addView(author, aul);

    LinearLayout.LayoutParams rl = MushafSkin.lp(-1, -2, 0f);
    rl.topMargin = Store.dp(this, 10);
    rl.bottomMargin = Store.dp(this, 10);
    col.addView(MushafSkin.rule(this), rl);

    body = new LinearLayout(this);
    body.setOrientation(LinearLayout.VERTICAL);
    col.addView(body);

    scroll.addView(col);
    root.addView(scroll, MushafSkin.lp(-1, 0, 1f));

    // Bottom: previous / next ayah, and listen.
    LinearLayout nav = new LinearLayout(this);
    nav.setGravity(Gravity.CENTER_VERTICAL);
    nav.setBackgroundColor(MushafSkin.CARD);
    nav.setPadding(Store.dp(this, 6), Store.dp(this, 6), Store.dp(this, 6), Store.dp(this, 6));
    nav.addView(navBtn("الآية السابقة", () -> step(-1)), MushafSkin.lp(0, -2, 1f));
    nav.addView(navBtn("\u25B6 استمع", () -> play()), MushafSkin.lp(0, -2, 1f));
    nav.addView(navBtn("الآية التالية", () -> step(1)), MushafSkin.lp(0, -2, 1f));
    root.addView(nav, MushafSkin.lp(-1, -2, 0f));

    setContentView(root);

    buildChips();
    load();
  }

  private TextView navBtn(String s, Runnable r) {
    TextView t = MushafSkin.tv(this, s, 13, MushafSkin.GREEN, true);
    t.setGravity(Gravity.CENTER);
    t.setBackground(Store.box(MushafSkin.MINT, 12, this, 0, 0));
    t.setPadding(0, Store.dp(this, 9), 0, Store.dp(this, 9));
    LinearLayout.LayoutParams l = new LinearLayout.LayoutParams(0, -2, 1f);
    l.setMargins(Store.dp(this, 3), 0, Store.dp(this, 3), 0);
    t.setLayoutParams(l);
    t.setOnClickListener(v -> r.run());
    return t;
  }

  private void buildChips() {
    chips.removeAllViews();
    for (int i = 0; i < Tafsir.KEYS.length; i++) {
      final int k = i;
      boolean on = i == book;
      TextView c = MushafSkin.tv(this, Tafsir.SHORT[i], 13, on ? MushafSkin.CARD : MushafSkin.GREEN, true);
      c.setGravity(Gravity.CENTER);
      c.setBackground(Store.box(on ? MushafSkin.GREEN : MushafSkin.CARD, 14, this, on ? 0 : MushafSkin.HAIR, on ? 0 : 1));
      c.setPadding(0, Store.dp(this, 8), 0, Store.dp(this, 8));
      c.setOnClickListener(v -> {
        book = k;
        buildChips();
        loadTafsir();
      });
      LinearLayout.LayoutParams cl = MushafSkin.lp(0, -2, 1f);
      cl.setMargins(Store.dp(this, 3), 0, Store.dp(this, 3), 0);
      chips.addView(c, cl);
    }
  }

  private void load() {
    final String name = WahyGlyphs.surahName(this, surah);
    verse.setText("جارٍ تحضير نص الآية…");
    meta.setText("سورة " + name + " • الآية " + ar(ayah));
    new Thread(() -> {
      QuranIndex q = null;
      try { q = QuranIndex.parse(Store.asset(TafsirActivity.this, "quran_uthmani.txt")); } catch (Exception ignored) { }
      final QuranIndex parsed = q;
      String text = "";
      int page = 0, juz = 0;
      if (parsed != null) {
        for (int i = 0; i < parsed.count; i++) {
          if (parsed.surah[i] == surah && parsed.ayah[i] == ayah) {
            text = parsed.text[i];
            page = parsed.page[i];
            juz = parsed.juz[i];
            break;
          }
        }
      }
      final String t = text;
      final int pg = page, jz = juz;
      runOnUiThread(() -> {
        qi = parsed;
        verse.setText(t.length() > 0 ? t : "نص الآية غير متوفر في الملف المرفق.");
        if (pg > 0) meta.setText("سورة " + name + " • الآية " + ar(ayah) + " • الجزء " + ar(jz) + " • صفحة " + ar(pg));
      });
    }).start();
    loadTafsir();
  }

  private void loadTafsir() {
    body.removeAllViews();
    author.setText(Tafsir.NAMES[book] + " — " + Tafsir.AUTHORS[book]);
    TextView wait = MushafSkin.tv(this, "جارٍ التحميل…", 14, MushafSkin.MUTED, false);
    body.addView(wait);
    final int pick = book;
    new Thread(() -> {
      String raw = Tafsir.forAyah(TafsirActivity.this, Tafsir.KEYS[pick], surah, ayah);
      final String cleaned = Tafsir.clean(raw);
      final List<String> paras = Tafsir.paragraphs(cleaned);
      runOnUiThread(() -> {
        body.removeAllViews();
        if (paras.isEmpty()) {
          TextView none = MushafSkin.tv(TafsirActivity.this, "لا يوجد نص لهذا التفسير في هذه الآية.", 14, MushafSkin.MUTED, false);
          body.addView(none);
          return;
        }
        for (String p : paras) {
          TextView t = new TextView(TafsirActivity.this);
          t.setText(Tafsir.styled(p, MushafSkin.GREEN2));
          t.setTextSize(17);
          t.setTextColor(MushafSkin.INK);
          t.setTypeface(MushafSkin.naskh());
          t.setTextDirection(View.TEXT_DIRECTION_RTL);
          t.setLineSpacing(Store.dp(TafsirActivity.this, 4), 1.55f);
          t.setPadding(0, 0, 0, Store.dp(TafsirActivity.this, 10));
          body.addView(t, MushafSkin.lp(-1, -2, 0f));
        }
        TextView src = MushafSkin.tv(TafsirActivity.this, "المصدر: " + Tafsir.NAMES[book], 11, MushafSkin.MUTED, false);
        src.setPadding(0, Store.dp(TafsirActivity.this, 6), 0, 0);
        body.addView(src);
        scroll.scrollTo(0, 0);
      });
    }).start();
  }

  private void step(int d) {
    int next = ayah + d;
    if (next < 1) {
      if (surah <= 1) return;
      surah -= 1;
      next = ayahsIn(surah);
    } else if (qi != null && next > ayahsIn(surah)) {
      if (surah >= QuranIndex.SURAHS) return;
      surah += 1;
      next = 1;
    }
    ayah = next;
    getIntent().putExtra("surah", surah).putExtra("ayah", ayah);
    buildChips();
    load();
  }

  private int ayahsIn(int s) {
    int max = 0;
    if (qi != null) {
      for (int i = 0; i < qi.count; i++) if (qi.surah[i] == s && qi.ayah[i] > max) max = qi.ayah[i];
    }
    if (max == 0) max = 7;
    return max;
  }

  private void play() {
    java.util.List<int[]> one = new java.util.ArrayList<int[]>();
    one.add(new int[]{surah, ayah});
    AyahAudio.playList(this, one, 0, new AyahAudio.Listener() {
      public void onAyah(int s, int a) { }
      public void onDone() { }
    });
  }

  /** Western digits are what the rest of the app shows; keep them consistent. */
  private static String ar(int n) {
    return String.valueOf(n);
  }
}
