package com.abdullah.unlockpic;

import android.app.Activity;
import android.content.Intent;
import android.database.Cursor;
import android.graphics.Color;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import org.json.JSONArray;
import org.json.JSONObject;

/**
 * Hadith index: books and chapters, narrators, topics. Every row opens the
 * existing reader or search; nothing here changes any hadith text.
 */
public class HadithHubActivity extends Activity {
  private LinearLayout tabs;
  private LinearLayout list;
  private String tab = "books";

  protected void onCreate(Bundle b) {
    super.onCreate(b);
    LinearLayout all = new LinearLayout(this);
    all.setOrientation(LinearLayout.VERTICAL);
    all.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
    all.setBackgroundColor(Ui0.bgColor(this));
    TextView band = Ui0.band(this, "\u2630  فهارس الأحاديث");
    band.setTextSize(23);
    band.setPadding(Ui0.dp(this, 22), Ui0.dp(this, 28), Ui0.dp(this, 22), Ui0.dp(this, 22));
    all.addView(band);
    tabs = new LinearLayout(this);
    tabs.setBackgroundColor(Ui0.cardColor(this));
    all.addView(tabs);
    ScrollView sv = new ScrollView(this);
    list = new LinearLayout(this);
    list.setOrientation(LinearLayout.VERTICAL);
    list.setPadding(0, 0, 0, Ui0.dp(this, 16));
    sv.addView(list);
    all.addView(sv, new LinearLayout.LayoutParams(-1, 0, 1f));
    HadithBar.attach(this, all);
    setContentView(all);
    render();
  }

  private void render() {
    tabs.removeAllViews();
    String[][] defs = {{"books", "الكتب والأبواب"}, {"rawi", "الراوي"}, {"topic", "الموضوع"}};
    for (final String[] d : defs) {
      boolean on = d[0].equals(tab);
      TextView t = Ui0.tv(this, d[1], 14, on ? Color.WHITE : Ui0.tx2Color(this), on);
      t.setGravity(Gravity.CENTER);
      t.setPadding(0, Ui0.dp(this, 14), 0, Ui0.dp(this, 14));
      t.setBackgroundColor(on ? Ui0.accColor(this) : Ui0.cardColor(this));
      t.setOnClickListener(v -> {
        tab = d[0];
        render();
      });
      tabs.addView(t, new LinearLayout.LayoutParams(0, -2, 1f));
    }
    list.removeAllViews();
    if ("rawi".equals(tab)) rawi();
    else if ("topic".equals(tab)) topics();
    else books();
  }

  private void section(String s) {
    TextView t = Ui0.tv(this, s, 13, Ui0.tx2Color(this), true);
    t.setBackgroundColor(Ui0.lineColor(this));
    t.setPadding(Ui0.dp(this, 20), Ui0.dp(this, 9), Ui0.dp(this, 20), Ui0.dp(this, 9));
    list.addView(t);
  }

  private void row(String num, String title, String sub, final Runnable go) {
    LinearLayout r = new LinearLayout(this);
    r.setGravity(Gravity.CENTER_VERTICAL);
    r.setPadding(Ui0.dp(this, 16), Ui0.dp(this, 13), Ui0.dp(this, 16), Ui0.dp(this, 13));
    TextView badge = Ui0.tv(this, num, 14, Color.WHITE, true);
    badge.setGravity(Gravity.CENTER);
    badge.setBackground(Ui0.round(Ui0.accColor(this), 10, 0, this));
    r.addView(badge, new LinearLayout.LayoutParams(Ui0.dp(this, 38), Ui0.dp(this, 38)));
    LinearLayout mid = new LinearLayout(this);
    mid.setOrientation(LinearLayout.VERTICAL);
    mid.setPadding(Ui0.dp(this, 14), 0, Ui0.dp(this, 8), 0);
    mid.addView(Ui0.tv(this, title, 17, Ui0.txColor(this), true));
    if (sub != null && sub.length() > 0) mid.addView(Ui0.tv(this, sub, 12, Ui0.tx2Color(this), false));
    r.addView(mid, new LinearLayout.LayoutParams(0, -2, 1f));
    r.addView(Ui0.tv(this, "\u2039", 22, Ui0.tx2Color(this), false));
    r.setOnClickListener(v -> go.run());
    list.addView(r);
    View h = new View(this);
    h.setBackgroundColor(Ui0.lineColor(this));
    list.addView(h, new LinearLayout.LayoutParams(-1, Math.max(1, Ui0.dp(this, 0.5f))));
  }

  private void books() {
    section("المجموعات");
    row("\u2460", "الأربعون النووية", "42 حديثًا", () -> startActivity(new Intent(this, HadithLibraryActivity.class).putExtra("collection", "nawawi")));
    row("\u2461", "الأحاديث القدسية", "", () -> startActivity(new Intent(this, HadithLibraryActivity.class).putExtra("collection", "qudsi")));
    section("رياض الصالحين · الكتب");
    try {
      JSONObject doc = new JSONObject(Store.asset(this, "riyad_v1.json"));
      JSONArray bk = doc.optJSONArray("books");
      for (int i = 0; bk != null && i < bk.length(); i++) {
        JSONObject o = bk.getJSONObject(i);
        final int n = o.optInt("n");
        row(String.valueOf(n), o.optString("title"), o.optInt("count") + " حديث · أرقام " + o.optInt("first") + "–" + o.optInt("last"),
            () -> startActivity(new Intent(this, RiyadReader.class).putExtra("book", n)));
      }
    } catch (Exception e) {
      list.addView(Ui0.tv(this, "تعذّر تحميل الفهرس", 14, 0xFFB00020, false));
    }
  }

  private void rawi() {
    section("أكثر الرواة في رياض الصالحين");
    try {
      Cursor c = RiyadDb.get(this).rawQuery("select rawy_name, count(*) n from content where rawy_name is not null and trim(rawy_name) <> '' group by rawy_name order by n desc limit 60", null);
      int k = 0;
      while (c.moveToNext()) {
        final String name = RiyadDb.str(c, "rawy_name");
        k++;
        row(String.valueOf(k), name, RiyadDb.str(c, "n") + " حديث", () -> startActivity(new Intent(this, HadithLibraryActivity.class).putExtra("q", name)));
      }
      c.close();
    } catch (Exception e) {
      list.addView(Ui0.tv(this, "تعذّر تحميل الرواة", 14, 0xFFB00020, false));
    }
  }

  private void topics() {
    section("المواضيع (للأربعين والقدسية)");
    try {
      JSONArray tp = new JSONArray(Store.asset(this, "topics.json"));
      for (int i = 0; i < tp.length(); i++) {
        final String name = tp.getString(i);
        row(String.valueOf(i + 1), name, "", () -> startActivity(new Intent(this, HadithLibraryActivity.class).putExtra("topic", name)));
      }
    } catch (Exception e) {
      list.addView(Ui0.tv(this, "تعذّر تحميل المواضيع", 14, 0xFFB00020, false));
    }
  }
}
