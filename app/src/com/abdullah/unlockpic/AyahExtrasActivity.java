package com.abdullah.unlockpic;

import android.app.Activity;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.graphics.Color;
import android.os.Bundle;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import org.json.JSONObject;

import java.util.List;

/**
 * One ayah's mutashabih cards (the same wording elsewhere and the difference between them) and its
 * ayah benefits, both read from the bundled Wahy-derived files. Reached from the mushaf screen by
 * picking an ayah of the page.
 */
public class AyahExtrasActivity extends Activity {
  private int surah = 1, ayah = 1;
  private String surahName = "";

  protected void onCreate(Bundle state) {
    super.onCreate(state);
    surah = Math.max(1, getIntent().getIntExtra("surah", 1));
    ayah = Math.max(1, getIntent().getIntExtra("ayah", 1));
    surahName = WahyGlyphs.surahName(this, surah);
    // The three Wahy files behind this screen are 2.3 MB, 1.2 MB and 2 MB of JSON. Parsing them
    // inside onCreate stalled the screen on the way in, so they are parsed on a worker thread
    // first (WahyContent keeps them in a static cache) and the page is built once they are ready.
    final LinearLayout root = Ui.page(this, "معاني ومتشابهات وفوائد الآية", 1);
    final TextView wait = Ui.tv(this, "بيفتح المحتوى…", 15, Store.tx2(this), false);
    wait.setPadding(Store.dp(this, 18), Store.dp(this, 18), Store.dp(this, 18), Store.dp(this, 18));
    root.addView(wait);
    new Thread(new Runnable() {
      public void run() {
        try {
          WahyContent.mutashabih(AyahExtrasActivity.this);
          WahyContent.fawaid(AyahExtrasActivity.this);
          WahyContent.meaningsDoc(AyahExtrasActivity.this);
        } catch (Throwable error) {
          CrashLog.handled(AyahExtrasActivity.this, error);
        }
        runOnUiThread(new Runnable() {
          public void run() {
            root.removeAllViews();
            build(root);
          }
        });
      }
    }, "ayah-extras-load").start();
  }

  private void build(LinearLayout root) {
    root.addView(Ui.tv(this, "سورة " + (surahName.length() > 0 ? surahName : String.valueOf(surah)) + " — الآية " + ayah,
        20, Store.dark(this) ? Store.theme(this)[2] : Store.theme(this)[1], true));

    JSONObject mut = WahyContent.mutashabih(this);
    JSONObject faw = WahyContent.fawaid(this);

    List<String[]> meanings = WahyContent.meanings(WahyContent.meaningsDoc(this), surah, ayah);
    LinearLayout wc = Ui.card(this, root, "معاني الكلمات");
    if (meanings.isEmpty()) {
      wc.addView(Ui.tv(this, "مفيش معاني كلمات مسجّلة للآية دي في المصادر.", 14, Color.GRAY, false));
    } else {
      String lastBook = null;
      for (String[] m : meanings) {
        if (!m[0].equals(lastBook)) {
          lastBook = m[0];
          TextView bt = Ui.tv(this, "من كتاب: " + m[0], 12, Color.GRAY, true);
          bt.setPadding(0, Store.dp(this, 10), 0, Store.dp(this, 2));
          wc.addView(bt);
        }
        TextView row = Ui.tv(this, m[1] + " : " + m[2], 15, Store.tx(this), false);
        row.setLineSpacing(0, 1.4f);
        row.setTextIsSelectable(true);
        row.setPadding(0, Store.dp(this, 4), 0, Store.dp(this, 4));
        wc.addView(row);
      }
      wc.addView(Ui.tv(this, "المصدر: الموسوعة القرآنية quranpedia.net — خدمة غريب القرآن (نسخة 2026-12-01). النصوص كما هي من الكتب.", 11, Color.GRAY, false));
    }

    List<WahyContent.Card> cards = WahyContent.cardsForAyah(mut, surah, ayah);
    LinearLayout mc = Ui.card(this, root, "المتشابهات");
    if (cards.isEmpty()) {
      mc.addView(Ui.tv(this, "مفيش متشابهات مسجّلة للآية دي.", 14, Color.GRAY, false));
    } else {
      mc.addView(Ui.tv(this, cards.size() + (cards.size() == 1 ? " بطاقة" : " بطاقات") + " بتشمل الآية دي.", 12, Color.GRAY, false));
      for (WahyContent.Card card : cards) {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(0, Store.dp(this, 10), 0, Store.dp(this, 10));
        box.addView(Ui.tv(this, "الموضع الأساسي: سورة " + label(card.baseSurah) + " — الآية " + card.baseAyah
            + " (كلمات " + card.baseFromIndex + "–" + card.baseToIndex + ")", 14, Store.tx(this), true));
        if (!card.places.isEmpty()) {
          StringBuilder sb = new StringBuilder("مواضع تانية لنفس الصيغة:");
          for (int[] p : card.places) {
            sb.append("\n• سورة ").append(label(p[0])).append(" — الآية ").append(p[1])
                .append(" (كلمات ").append(p[2]).append("–").append(p[3]).append(")");
          }
          TextView places = Ui.tv(this, sb.toString(), 14, Store.tx(this), false);
          places.setLineSpacing(0, 1.35f);
          box.addView(places);
        }
        if (card.distinction.length() > 0) {
          TextView d = Ui.tv(this, "الفرق: " + card.distinction, 15, Store.tx(this), false);
          d.setLineSpacing(0, 1.4f);
          d.setTextIsSelectable(true);
          box.addView(d);
        } else {
          box.addView(Ui.tv(this, "مفيش شرح فرق مسجّل للبطاقة دي.", 12, Color.GRAY, false));
        }
        mc.addView(box);
      }
    }

    List<WahyContent.Fawaid> fawaid = WahyContent.fawaidForAyah(faw, surahName, ayah);
    LinearLayout fc = Ui.card(this, root, "من فوائد الآية");
    if (fawaid.isEmpty()) {
      fc.addView(Ui.tv(this, "مفيش فوائد مسجّلة للآية دي.", 14, Color.GRAY, false));
    } else {
      for (WahyContent.Fawaid f : fawaid) {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(0, Store.dp(this, 8), 0, Store.dp(this, 8));
        TextView b = Ui.tv(this, f.benefit, 15, Store.tx(this), false);
        b.setLineSpacing(0, 1.4f);
        b.setTextIsSelectable(true);
        box.addView(b);
        StringBuilder meta = new StringBuilder();
        if (f.speaker.length() > 0) meta.append("القائل: ").append(f.speaker);
        if (f.source.length() > 0) meta.append(meta.length() > 0 ? " · " : "").append(f.source);
        if (f.partPage.length() > 0) meta.append(meta.length() > 0 ? " · " : "").append(f.partPage);
        if (meta.length() > 0) box.addView(Ui.tv(this, meta.toString(), 12, Color.GRAY, false));
        if (f.category.length() > 0 || f.type.length() > 0) {
          box.addView(Ui.tv(this, (f.category.length() > 0 ? f.category : "") + (f.type.length() > 0 ? " · " + f.type : ""), 11, Color.GRAY, false));
        }
        fc.addView(box);
      }
    }

    fc.addView(Ui.tv(this, "المصدر: ملفات محتوى وحي (متشابهات وفوائد الآيات)، والفائدة منقولة كما هي.", 11, Color.GRAY, false));
    TextView copy = Ui.btn(this, "نسخ الكل", Store.theme(this)[2], Store.theme(this)[0]);
    copy.setOnClickListener(v -> {
      String all = collect(cards, fawaid);
      try {
        ClipboardManager cm = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
        cm.setPrimaryClip(ClipData.newPlainText("ayah", all));
        Toast.makeText(this, "اتنسخ", Toast.LENGTH_SHORT).show();
      } catch (Throwable ignored) { }
    });
    LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, Store.dp(this, 50));
    lp.topMargin = Store.dp(this, 8);
    root.addView(copy, lp);
  }

  private String label(int s) {
    String n = WahyGlyphs.surahName(this, s);
    return n.length() > 0 ? n : String.valueOf(s);
  }

  private String collect(List<WahyContent.Card> cards, List<WahyContent.Fawaid> fawaid) {
    StringBuilder sb = new StringBuilder();
    sb.append("سورة ").append(surahName).append(" — الآية ").append(ayah).append("\n\n");
    for (WahyContent.Card card : cards) {
      sb.append("الموضع الأساسي: سورة ").append(label(card.baseSurah)).append(" — الآية ").append(card.baseAyah).append('\n');
      for (int[] p : card.places) {
        sb.append("• سورة ").append(label(p[0])).append(" — الآية ").append(p[1]).append('\n');
      }
      if (card.distinction.length() > 0) sb.append("الفرق: ").append(card.distinction).append('\n');
      sb.append('\n');
    }
    for (WahyContent.Fawaid f : fawaid) {
      sb.append(f.benefit).append('\n');
      if (f.speaker.length() > 0) sb.append("القائل: ").append(f.speaker).append('\n');
      if (f.source.length() > 0) sb.append("المصدر: ").append(f.source).append(' ').append(f.partPage).append('\n');
      sb.append('\n');
    }
    return sb.toString().trim();
  }
}
