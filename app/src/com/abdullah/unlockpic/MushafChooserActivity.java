package com.abdullah.unlockpic;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

/**
 * The screen before the mushaf: pick the look and the reciter, jump to a page, or carry on from the
 * last ayah read. It only chooses — the page itself is still MushafActivity, unchanged.
 */
public class MushafChooserActivity extends Activity {

  private LinearLayout root;
  private TextView lastWhere;

  protected void onCreate(Bundle b) {
    super.onCreate(b);
    MushafSkin.apply(this);
    build();
    nameOfLastRead();
  }

  private TextView tv(String s, float sp, int color, boolean bold) {
    TextView t = new TextView(this);
    t.setText(Num.latin(s));
    t.setTextSize(sp);
    t.setTextColor(color);
    t.setTypeface(MushafSkin.ui(this, bold));
    t.setTextDirection(View.TEXT_DIRECTION_FIRST_STRONG);
    t.setIncludeFontPadding(true);
    return t;
  }

  private LinearLayout card() {
    LinearLayout c = new LinearLayout(this);
    c.setOrientation(LinearLayout.VERTICAL);
    c.setBackground(Store.box(MushafSkin.CARD, 22, this, MushafSkin.HAIR, 1));
    int p = Store.dp(this, 16);
    c.setPadding(p, p, p, p);
    LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
    lp.setMargins(Store.dp(this, 14), Store.dp(this, 8), Store.dp(this, 14), 0);
    c.setLayoutParams(lp);
    root.addView(c);
    return c;
  }

  private void build() {
    root = new LinearLayout(this);
    root.setOrientation(LinearLayout.VERTICAL);
    root.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
    root.setBackgroundColor(MushafSkin.PAPER);

    // header
    LinearLayout h = new LinearLayout(this);
    h.setOrientation(LinearLayout.HORIZONTAL);
    h.setGravity(Gravity.CENTER_VERTICAL);
    h.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
    h.setPadding(Store.dp(this, 16), Store.dp(this, 16), Store.dp(this, 16), Store.dp(this, 16));
    h.setBackground(Store.grad(MushafSkin.BAND, MushafSkin.GREEN, 0, this, 0, 0));
    TextView back = tv("→", 20, MushafSkin.GOLD2, true);
    back.setPadding(Store.dp(this, 8), Store.dp(this, 4), Store.dp(this, 8), Store.dp(this, 4));
    back.setOnClickListener(v -> finish());
    h.addView(back);
    LinearLayout mid = new LinearLayout(this);
    mid.setOrientation(LinearLayout.VERTICAL);
    mid.setLayoutParams(new LinearLayout.LayoutParams(0, -2, 1f));
    mid.setPadding(Store.dp(this, 8), 0, 0, 0);
    mid.addView(tv("المصحف", 21, MushafSkin.GOLD2, true));
    mid.addView(tv("اختر المظهر والقارئ وافتح من حيث وقفت", 11, MushafSkin.MINT, false));
    h.addView(mid);
    root.addView(h);

    android.widget.ScrollView sv = new android.widget.ScrollView(this);
    sv.setFillViewport(true);
    LinearLayout page = new LinearLayout(this);
    page.setOrientation(LinearLayout.VERTICAL);
    page.setPadding(0, Store.dp(this, 4), 0, Store.dp(this, 24));
    sv.addView(page);
    root.addView(sv, new LinearLayout.LayoutParams(-1, 0, 1f));

    LinearLayout outer = root;
    root = page;

    // continue reading
    LinearLayout c1 = card();
    c1.addView(tv("متابعة القراءة", 14, MushafSkin.GREEN, true));
    lastWhere = tv("", 16, MushafSkin.INK, true);
    lastWhere.setPadding(0, Store.dp(this, 6), 0, 0);
    c1.addView(lastWhere);
    TextView go = tv("افتح من هنا", 13, MushafSkin.CARD, true);
    go.setBackground(Store.box(MushafSkin.GREEN, 18, this, 0, 0));
    go.setGravity(Gravity.CENTER);
    go.setPadding(0, Store.dp(this, 10), 0, Store.dp(this, 10));
    LinearLayout.LayoutParams glp = new LinearLayout.LayoutParams(-1, -2);
    glp.topMargin = Store.dp(this, 10);
    go.setLayoutParams(glp);
    go.setOnClickListener(v -> openLast());
    c1.addView(go);

    // themes
    LinearLayout c2 = card();
    c2.addView(tv("مظهر المصحف", 14, MushafSkin.GREEN, true));
    LinearLayout themes = new LinearLayout(this);
    themes.setOrientation(LinearLayout.VERTICAL);
    themes.setPadding(0, Store.dp(this, 8), 0, 0);
    int cur = MushafSkin.theme(this);
    for (int i = 0; i < MushafSkin.THEME_NAMES.length; i++) {
      final int k = i;
      TextView chip = tv(MushafSkin.THEME_NAMES[i], 12, i == cur ? MushafSkin.CARD : MushafSkin.INK, i == cur);
      chip.setGravity(Gravity.CENTER);
      chip.setBackground(Store.box(i == cur ? MushafSkin.GREEN : MushafSkin.MINT, 14, this, 0, 0));
      chip.setPadding(0, Store.dp(this, 8), 0, Store.dp(this, 8));
      LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
      lp.topMargin = Store.dp(this, 4);
      chip.setLayoutParams(lp);
      chip.setOnClickListener(v -> {
        MushafSkin.setTheme(this, k);
        recreate();
      });
      themes.addView(chip);
    }
    c2.addView(themes);

    // reciter
    LinearLayout c3 = card();
    c3.addView(tv("القارئ", 14, MushafSkin.GREEN, true));
    int cr = MushafStore.reciter(this);
    for (int i = 0; i < MushafStore.RECITER_NAMES.length; i++) {
      final int k = i;
      TextView row = tv((i == cr ? "✓ " : "") + MushafStore.RECITER_NAMES[i], 12, i == cr ? MushafSkin.GREEN : MushafSkin.INK, i == cr);
      row.setPadding(0, Store.dp(this, 7), 0, Store.dp(this, 7));
      row.setOnClickListener(v -> {
        MushafStore.setReciter(this, k);
        recreate();
      });
      c3.addView(row);
    }

    // jump to page
    LinearLayout c4 = card();
    c4.addView(tv("افتح صفحة", 14, MushafSkin.GREEN, true));
    LinearLayout r = new LinearLayout(this);
    r.setOrientation(LinearLayout.HORIZONTAL);
    r.setGravity(Gravity.CENTER_VERTICAL);
    r.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
    r.setPadding(0, Store.dp(this, 8), 0, 0);
    final EditText num = new EditText(this);
    num.setInputType(InputType.TYPE_CLASS_NUMBER);
    num.setHint("1 - " + MushafFonts.PAGES);
    num.setTextSize(15);
    num.setTextColor(MushafSkin.INK);
    num.setHintTextColor(MushafSkin.MUTED);
    num.setBackground(Store.box(MushafSkin.MINT, 12, this, MushafSkin.HAIR, 1));
    num.setPadding(Store.dp(this, 12), Store.dp(this, 8), Store.dp(this, 12), Store.dp(this, 8));
    num.setLayoutParams(new LinearLayout.LayoutParams(0, -2, 1f));
    r.addView(num);
    TextView ok = tv("افتح", 13, MushafSkin.CARD, true);
    ok.setGravity(Gravity.CENTER);
    ok.setBackground(Store.box(MushafSkin.GREEN, 16, this, 0, 0));
    ok.setPadding(Store.dp(this, 18), Store.dp(this, 10), Store.dp(this, 18), Store.dp(this, 10));
    LinearLayout.LayoutParams okp = new LinearLayout.LayoutParams(-2, -2);
    okp.leftMargin = Store.dp(this, 8);
    ok.setLayoutParams(okp);
    ok.setOnClickListener(v -> {
      String s = num.getText().toString().trim();
      int p;
      try { p = Integer.parseInt(s); } catch (Exception e) { p = 0; }
      if (p < 1 || p > MushafFonts.PAGES) {
        Toast.makeText(this, "اكتب رقم صفحة من 1 إلى " + MushafFonts.PAGES, Toast.LENGTH_SHORT).show();
        return;
      }
      openPage(p);
    });
    r.addView(ok);
    c4.addView(r);

    root = outer;

    // primary button
    TextView open = tv("افتح المصحف", 15, MushafSkin.CARD, true);
    open.setGravity(Gravity.CENTER);
    open.setBackground(Store.box(MushafSkin.GREEN, 20, this, 0, 0));
    open.setPadding(0, Store.dp(this, 14), 0, Store.dp(this, 14));
    LinearLayout.LayoutParams olp = new LinearLayout.LayoutParams(-1, -2);
    olp.setMargins(Store.dp(this, 16), Store.dp(this, 14), Store.dp(this, 16), 0);
    open.setLayoutParams(olp);
    open.setOnClickListener(v -> openPage(Store.p(this).getInt("mushaf_page", 1)));
    outer.addView(open);

    setContentView(outer);
  }

  private void nameOfLastRead() {
    final int[] lr = MushafStore.lastRead(this);
    if (lr == null) {
      lastWhere.setText("لسه ما فتحتش المصحف — نبدأ من الفاتحة");
      return;
    }
    lastWhere.setText("صفحة " + lr[2] + " · آية " + lr[1]);
    new Thread(() -> {
      String name = "";
      try {
        QuranIndex qi = QuranIndex.parse(Store.asset(this, "quran_uthmani.txt"));
        if (lr[0] >= 1 && lr[0] < qi.surahName.length) name = qi.surahName[lr[0]];
      } catch (Throwable ignored) { }
      final String n = name;
      if (n.length() == 0) return;
      runOnUiThread(() -> lastWhere.setText("سورة " + n + " · آية " + lr[1] + " · صفحة " + lr[2]));
    }).start();
  }

  private void openLast() {
    int[] lr = MushafStore.lastRead(this);
    if (lr == null) { openPage(1); return; }
    Intent it = new Intent(this, MushafActivity.class);
    it.putExtra("page", lr[2]);
    it.putExtra("surah", lr[0]);
    it.putExtra("ayah", lr[1]);
    startActivity(it);
  }

  private void openPage(int page) {
    Intent it = new Intent(this, MushafActivity.class);
    it.putExtra("page", Math.max(1, Math.min(MushafFonts.PAGES, page)));
    startActivity(it);
  }
}
