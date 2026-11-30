package com.abdullah.unlockpic;
import android.app.Activity;
import android.content.*;
import android.graphics.*;
import android.os.Bundle;
import android.text.*;
import android.view.*;
import android.widget.*;
import org.json.*;
public class SearchActivity extends Activity {
  private LinearLayout list; private JSONArray H, Z; private boolean favOnly;
  protected void onCreate(Bundle b) {
    super.onCreate(b);
    favOnly = getIntent().getBooleanExtra("fav", false);
    LinearLayout root = Ui.page(this, favOnly ? "★ المفضلة" : "🔎 بحث في الأحاديث والأذكار", -1);
    try { H = new JSONArray(Store.asset(this, "hadith_v2.json")); Z = new JSONObject(Store.asset(this, "azkar_v2.json")).getJSONArray("items"); } catch (Exception e) { H = new JSONArray(); Z = new JSONArray(); }
    final EditText s = new EditText(this); s.setHint("اكتب كلمة (بدون تشكيل)"); s.setSingleLine(true);
    LinearLayout.LayoutParams sl = new LinearLayout.LayoutParams(-1, -2); sl.setMargins(Store.dp(this, 14), Store.dp(this, 10), Store.dp(this, 14), 0);
    if (!favOnly) root.addView(s, sl);
    list = new LinearLayout(this); list.setOrientation(LinearLayout.VERTICAL); root.addView(list);
    s.addTextChangedListener(new TextWatcher() {
      public void beforeTextChanged(CharSequence x, int y, int z, int w) {}
      public void onTextChanged(CharSequence x, int y, int z, int w) {}
      public void afterTextChanged(Editable e) { render(e.toString()); } });
    Ui.tint(root, this);
    render("");
  }
  protected void onResume() { super.onResume(); if (favOnly && list != null) render(""); }
  private void render(String q) {
    list.removeAllViews();
    String key = HadithActivity.norm(q.trim());
    if (!favOnly && key.length() < 2) { list.addView(Ui.tv(this, "اكتب حرفين على الأقل", 14, Color.GRAY, false)); return; }
    int shown = 0;
    for (int i = 0; i < H.length() && shown < 60; i++) {
      final JSONObject o = H.optJSONObject(i);
      String id = o.optString("id");
      boolean hit = favOnly ? Store.isFav(this, id) : HadithActivity.norm(o.optString("text") + " " + o.optString("narrator")).contains(key);
      if (!hit) continue; shown++;
      String k = o.optString("kind");
      add((k.equals("nawawi") ? "نووية " : (k.equals("qudsi") ? "قدسية " : "نبوي (خارج الأربعين) ")) + o.optInt("num"), o.optString("text"), v -> { Intent it = new Intent(this, HadithDetailActivity.class); it.putExtra("id", id); startActivity(it); });
    }
    if (!favOnly) for (int i = 0; i < Z.length() && shown < 60; i++) {
      final JSONObject o = Z.optJSONObject(i);
      boolean inMorning = HadithActivity.norm(o.optString("text")).contains(key);
      boolean inEvening = !o.isNull("ev") && o.optString("ev").length() > 0 && HadithActivity.norm(o.optString("ev")).contains(key);
      if (!inMorning && !inEvening) continue; shown++;
      final String cat = o.optString("cat"); final String zid = o.optString("id");
      final boolean evOpen = !inMorning && inEvening; // evening wording matched only: open the evening page
      add("ذكر (" + catName(cat) + (evOpen ? " - المساء" : "") + ")", evOpen ? o.optString("ev") : o.optString("text"), v -> { Intent it = new Intent(this, ZekrActivity.class); it.putExtra("cat", cat); it.putExtra("ev", evOpen); it.putExtra("zid", zid); startActivity(it); });
    }
    if (shown == 0) list.addView(Ui.tv(this, favOnly ? "لا توجد مفضلة بعد. افتح حديثًا واضغط ☆" : "لا نتائج", 14, Color.GRAY, false));
  }
  private JSONObject cats;
  private String catName(String cat) { try { if (cats == null) cats = new JSONObject(Store.asset(this, "azkar_v2.json")).getJSONObject("cats"); return cats.optString(cat, cat); } catch (Exception e) { return cat; } }
  private void add(String head, String text, View.OnClickListener l) {
    LinearLayout c = new LinearLayout(this); c.setOrientation(LinearLayout.VERTICAL);
    c.setBackground(Store.box(Store.cardBg(this), 16, this, Store.dark(this) ? 0xFF343B4D : 0xFFE3D9B8, 1));
    int p = Store.dp(this, 12); c.setPadding(p, p, p, p);
    LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2); lp.setMargins(Store.dp(this, 14), Store.dp(this, 8), Store.dp(this, 14), 0);
    c.addView(Ui.tv(this, head, 14, Store.dark(this) ? Store.theme(this)[2] : Store.theme(this)[1], true));
    TextView t = Ui.tv(this, text, 16, Store.tx(this), false); t.setMaxLines(3); t.setEllipsize(TextUtils.TruncateAt.END); t.setLineSpacing(0, 1.3f);
    c.addView(t); c.setOnClickListener(l); t.setOnClickListener(l);
    list.addView(c, lp);
  }
}
