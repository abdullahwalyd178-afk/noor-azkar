package com.abdullah.unlockpic;

import android.app.Activity;
import android.graphics.Color;
import android.os.Bundle;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

/**
 * Tafsir of one ayah in three books: al-Muyassar, al-Saadi, Ibn Kathir.
 * Texts come from the bundled per-surah gzip set (app/assets/tafsir/<book>/<surah>.gz); the
 * original per-book JSON dumps now live in data/tafsir/ as source copies only, because three
 * copies of the same text pushed the APK past 220 MB.
 */
public class TafsirActivity extends Activity {
  private int surah = 1, ayah = 1;
  private String surahName = "";
  private LinearLayout content;
  private Button[] tabBtns;
  private int activeTab = 0;
  private static final String[] BOOKS = {"muyassar", "saady", "katheer"};
  private static final String[] LABELS = {"الميسر", "السعدي", "ابن كثير"};

  protected void onCreate(Bundle state) {
    super.onCreate(state);
    surah = Math.max(1, getIntent().getIntExtra("surah", 1));
    ayah = Math.max(1, getIntent().getIntExtra("ayah", 1));
    surahName = WahyGlyphs.surahName(this, surah);
    build();
  }

  private void build() {
    LinearLayout root = Ui.page(this, "تفاسير الآية", -1);
    root.addView(Ui.tv(this, "سورة " + (surahName.length() > 0 ? surahName : String.valueOf(surah))
        + " — الآية " + ayah, 20, Store.dark(this) ? Store.theme(this)[2] : Store.theme(this)[1], true));
    String text = QuranWordInfo.ayahText(this, surah, ayah);
    if (text.length() > 0) {
      TextView t = Ui.tv(this, text, 18, Store.tx(this), false);
      t.setLineSpacing(0, 1.5f);
      t.setTextIsSelectable(true);
      root.addView(t);
    }

    LinearLayout tabs = new LinearLayout(this);
    tabs.setOrientation(LinearLayout.HORIZONTAL);
    tabs.setPadding(Store.dp(this, 12), Store.dp(this, 10), Store.dp(this, 12), 0);
    tabBtns = new Button[LABELS.length];
    for (int i = 0; i < LABELS.length; i++) {
      final int k = i;
      Button b = new Button(this);
      b.setText(LABELS[i]);
      b.setAllCaps(false);
      b.setTextSize(15);
      b.setOnClickListener(v -> showTab(k));
      LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, Store.dp(this, 46), 1f);
      lp.setMargins(Store.dp(this, 3), 0, Store.dp(this, 3), 0);
      tabs.addView(b, lp);
      tabBtns[i] = b;
    }
    root.addView(tabs);

    content = new LinearLayout(this);
    content.setOrientation(LinearLayout.VERTICAL);
    root.addView(content);
    showTab(0);
  }

  private void showTab(int k) {
    activeTab = k;
    for (int i = 0; i < tabBtns.length; i++) {
      boolean on = i == activeTab;
      tabBtns[i].setBackground(Store.box(
          on ? Store.theme(this)[2] : Store.cardBg(this), 12, this,
          on ? 0 : (Store.dark(this) ? 0xFF394354 : 0xFFE8E5DC), 1));
      tabBtns[i].setTextColor(on ? Store.theme(this)[0] : Store.tx(this));
    }
    content.removeAllViews();
    LinearLayout card = Ui.card(this, content, "تفسير " + LABELS[k]);
    // The text is a per-surah gzip that has to be unzipped and parsed. Doing that here froze the
    // screen for a moment on long surahs, so it runs on its own thread and fills the card after.
    final TextView body = Ui.tv(this, "بيفتح التفسير…", 14, Color.GRAY, false);
    card.addView(body);
    card.addView(Ui.tv(this, "المصدر: islamic-data-assets — tafser (" + LABELS[k] + ").",
        11, Color.GRAY, false));
    final int want = k;
    new Thread(new Runnable() {
      public void run() {
        final String raw = QuranWordInfo.tafsir(TafsirActivity.this, BOOKS[want], surah, ayah);
        runOnUiThread(new Runnable() {
          public void run() {
            if (activeTab != want) return;
            if (raw == null || raw.length() == 0) {
              body.setText("التفسير مش متاح للآية دي في المصدر.");
              return;
            }
            body.setTextColor(Store.tx(TafsirActivity.this));
            body.setTextSize(15);
            body.setLineSpacing(0, 1.45f);
            body.setTextIsSelectable(true);
            body.setText(QuranWordData.stripHtml(raw));
          }
        });
      }
    }, "tafsir-" + BOOKS[want]).start();
  }
}
