package com.abdullah.unlockpic;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

/**
 * Settings hub (WP5): a list of sections only — each row shows the section name, a short
 * description line, an icon and an arrow. No settings controls live on the hub itself.
 * Tapping a row opens that section's own page (SettingsSectionActivity, or RemindersActivity
 * for prayer/adhan settings, where the prayer toggles live). The system back button — and
 * the "رجوع للأقسام" button on each section page — returns here.
 *
 * The old single-page layout (all cards stacked in one long screen, in no clear order) was
 * replaced because it looked improvised: inconsistent cards, irregular spacing, elements
 * added to cards long after the card was created. Every setting still exists, on its
 * section page, with the same preference key, the same Arabic text and the same behaviour.
 */
public class SettingsActivity extends Activity {

  protected void onResume() { super.onResume(); build(); }

  /** Gradient banner shown above every settings page: optional back arrow, title, one-line subtitle. */
  static void banner(final android.app.Activity a, LinearLayout root, String title, String sub, boolean back) {
    int[] T = Store.theme(a);
    LinearLayout band = new LinearLayout(a);
    band.setOrientation(LinearLayout.HORIZONTAL);
    band.setGravity(Gravity.CENTER_VERTICAL);
    band.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
    band.setBackground(Store.grad(T[0], T[1], 0, a, 0, 0));
    band.setPadding(Store.dp(a, 18), Store.dp(a, 26), Store.dp(a, 18), Store.dp(a, 20));
    if (back) {
      TextView b = Ui.tv(a, "\u203A", 30, Color.WHITE, true);
      b.setPadding(Store.dp(a, 4), 0, Store.dp(a, 14), Store.dp(a, 4));
      b.setOnClickListener(v -> a.finish());
      band.addView(b);
    }
    TextView ic = Ui.tv(a, "\u2699", 24, Color.WHITE, false);
    ic.setGravity(Gravity.CENTER);
    ic.setBackground(Store.box(0x33FFFFFF, 26, a, 0, 0));
    LinearLayout.LayoutParams il = new LinearLayout.LayoutParams(Store.dp(a, 52), Store.dp(a, 52));
    il.setMargins(0, 0, Store.dp(a, 14), 0);
    band.addView(ic, il);
    LinearLayout tx = new LinearLayout(a);
    tx.setOrientation(LinearLayout.VERTICAL);
    tx.addView(Ui.tv(a, title, 22, Color.WHITE, true));
    if (sub != null && sub.length() > 0) {
      TextView st = Ui.tv(a, sub, 12, 0xCCFFFFFF, false);
      st.setPadding(0, Store.dp(a, 3), 0, 0);
      tx.addView(st);
    }
    band.addView(tx, new LinearLayout.LayoutParams(0, -2, 1f));
    try { ((LinearLayout) ((View) root.getParent()).getParent()).addView(band, 0); } catch (Exception ignored) { }
  }

  private void groupHeader(LinearLayout root, String title) {
    TextView h = Ui.tv(this, title, 13, Store.dark(this) ? Store.theme(this)[2] : Store.theme(this)[0], true);
    h.setPadding(Store.dp(this, 22), Store.dp(this, 16), Store.dp(this, 22), Store.dp(this, 0));
    root.addView(h);
  }

  private void build() {
    LinearLayout root = Ui.page(this, null, 4);
    banner(this, root, "المزيد والإعدادات", "اضبط الأذان والأذكار والمظهر في مكان واحد", false);
    String[][][] groups = {
      {{"الأساسيات"},
       {"\u26A1", "التشغيل", "تشغيل أو إيقاف خدمة الأذكار", "power"},
       {"\uD83D\uDD4C", "الصلاة والأذان", "الأذان عند كل صلاة، شاشة الأذان الكاملة، إسكات الأذان بقلب الموبايل", "adhan"},
       {"\uD83D\uDCAC", "الأذكار الصغيرة والنافذة", "نافذة ذكر كل فترة: حجمها ومكانها وما يظهر فيها", "popup"}},
      {{"الواجهة"},
       {"\uD83D\uDD14", "شاشة القفل", "الذكر لما تفتح الهاتف واختيار الصورة", "lock"},
       {"\uD83C\uDFA8", "المظهر والقراءة", "الوضع الليلي والدافئ وحجم الخط", "appearance"}},
      {{"النظام"},
       {"\uD83D\uDCBE", "النسخ الاحتياطي", "احفظ إعداداتك أو استعدها على نفس الجهاز", "backup"},
       {"\u2B06", "التحديث", "التحقق من إصدار جديد وتنزيله", "update"},
       {"\uD83D\uDD10", "الصلاحيات", "الظهور فوق التطبيقات والبطارية", "permissions"}},
      {{"عن التطبيق"},
       {"\u2139", "الحقوق والمصادر", "مصادر البيانات والشكر لأصحابها", "about"}},
    };
    for (String[][] g : groups) {
      groupHeader(root, g[0][0]);
      LinearLayout card = Ui.card(this, root, null);
      card.setPadding(Store.dp(this, 14), Store.dp(this, 6), Store.dp(this, 14), Store.dp(this, 6));
      for (int i = 1; i < g.length; i++) {
        final String sec = g[i][3];
        card.addView(sectionRow(g[i][0], g[i][1], g[i][2], () -> openSection(sec)));
        if (i < g.length - 1) {
          View line = new View(this);
          line.setBackgroundColor(Store.dark(this) ? 0xFF394354 : 0xFFE8E5DC);
          LinearLayout.LayoutParams ll = new LinearLayout.LayoutParams(-1, Math.max(1, Store.dp(this, 0.7f)));
          ll.setMargins(Store.dp(this, 58), 0, Store.dp(this, 4), 0);
          card.addView(line, ll);
        }
      }
    }
    root.addView(new View(this), new LinearLayout.LayoutParams(-1, Store.dp(this, 16)));
    Ui.tint(root, this);
  }

  /** Opens a section page. Prayer/adhan settings live in RemindersActivity (with the prayer toggles). */
  private void openSection(String sec) {
    if ("adhan".equals(sec)) { startActivity(new Intent(this, RemindersActivity.class)); return; }
    if ("about".equals(sec)) { startActivity(new Intent(this, About.class)); return; }
    Intent i = new Intent(this, SettingsSectionActivity.class);
    i.putExtra("sec", sec);
    startActivity(i);
  }

  /** One settings section: round icon on the right (RTL), title, one-line description, chevron on the left. */
  private LinearLayout sectionRow(String icon, String title, String desc, Runnable onClick) {
    final int[] T = Store.theme(this);
    LinearLayout row = new LinearLayout(this);
    row.setId(View.generateViewId()); // generated ids only — never hardcoded (test_structure.py)
    row.setOrientation(LinearLayout.HORIZONTAL);
    row.setGravity(Gravity.CENTER_VERTICAL);
    row.setMinimumHeight(Store.dp(this, 62));
    row.setPadding(0, Store.dp(this, 8), 0, Store.dp(this, 8));
    TextView ic = Ui.tv(this, icon, 17, Color.WHITE, false);
    ic.setGravity(Gravity.CENTER);
    ic.setBackground(Store.box(T[1], 22, this, 0, 0));
    LinearLayout.LayoutParams il = new LinearLayout.LayoutParams(Store.dp(this, 44), Store.dp(this, 44));
    il.setMargins(Store.dp(this, 2), 0, Store.dp(this, 14), 0);
    row.addView(ic, il);
    LinearLayout texts = new LinearLayout(this);
    texts.setOrientation(LinearLayout.VERTICAL);
    TextView t1 = Ui.tv(this, title, 15, Store.tx(this), true);
    TextView t2 = Ui.tv(this, desc, 11, Store.tx2(this), false);
    t2.setPadding(0, Store.dp(this, 2), 0, 0);
    texts.addView(t1);
    texts.addView(t2);
    row.addView(texts, new LinearLayout.LayoutParams(0, -2, 1f));
    TextView chev = Ui.tv(this, "\u2039", 24, Store.tx2(this), false);
    chev.setPadding(Store.dp(this, 8), 0, Store.dp(this, 4), 0);
    row.addView(chev);
    row.setOnClickListener(v -> onClick.run());
    return row;
  }

}
