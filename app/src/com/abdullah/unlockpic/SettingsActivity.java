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

  private void build() {
    LinearLayout root = Ui.page(this, "المزيد والإعدادات", 4);
    LinearLayout hub = Ui.card(this, root, "الأقسام");
    String[][] rows = {
      {"\u26A1", "التشغيل", "تشغيل أو إيقاف خدمة الأذكار", "power"},
      {"\uD83D\uDD4C", "الصلاة والأذان", "الأذان عند كل صلاة، إشعارات الصلوات، وأذكار بعد الصلاة", "adhan"},
      {"\uD83D\uDCAC", "الأذكار الصغيرة والنافذة", "نافذة ذكر كل فترة: تشغيلها وحجمها ومكانها وما يظهر فيها", "popup"},
      {"\uD83D\uDD14", "شاشة القفل", "الذكر لما تفتح الهاتف واختيار الصورة", "lock"},
      {"\uD83C\uDFA8", "المظهر والقراءة", "الوضع الليلي والدافئ وحجم الخط", "appearance"},
      {"\uD83D\uDCBE", "النسخ الاحتياطي", "احفظ إعداداتك أو استعدها على نفس الجهاز", "backup"},
      {"\u2B06", "التحديث", "التحقق من إصدار جديد وتنزيله", "update"},
      {"\uD83D\uDD10", "الصلاحيات", "الظهور فوق التطبيقات والبطارية", "permissions"},
    };
    for (int i = 0; i < rows.length; i++) {
      final String sec = rows[i][3];
      hub.addView(sectionRow(rows[i][0], rows[i][1], rows[i][2], () -> openSection(sec)));
      if (i < rows.length - 1) {
        View line = new View(this);
        line.setBackgroundColor(Store.dark(this) ? 0xFF394354 : 0xFFE8E5DC);
        LinearLayout.LayoutParams ll = new LinearLayout.LayoutParams(-1, Math.max(1, Store.dp(this, 0.7f)));
        ll.setMargins(Store.dp(this, 4), 0, Store.dp(this, 4), 0);
        hub.addView(line, ll);
      }
    }
    Ui.tint(root, this);
  }

  /** Opens a section page. Prayer/adhan settings live in RemindersActivity (with the prayer toggles). */
  private void openSection(String sec) {
    if ("adhan".equals(sec)) { startActivity(new Intent(this, RemindersActivity.class)); return; }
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
