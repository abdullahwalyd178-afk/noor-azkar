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
    LinearLayout root = Ui.page(this, favOnly ? "المحفوظات" : "البحث في الأذكار والأحاديث", 3);
    try { H = new JSONArray(Store.asset(this, "hadith_v2.json")); Z = new JSONObject(Store.asset(this, "azkar_v2.json")).getJSONArray("items"); } catch (Exception e) { H = new JSONArray(); Z = new JSONArray(); }
    final EditText s = new EditText(this); s.setHint("ابحث بكلمة أو عبارة"); s.setSingleLine(true);
    s.setTextSize(15 * Store.fs(this));
    s.setPadding(Store.dp(this, 15), Store.dp(this, 12), Store.dp(this, 15), Store.dp(this, 12));
    s.setBackground(Store.box(Store.cardBg(this), 15, this, Store.dark(this) ? 0xFF394354 : 0xFFE8E5DC, 1));
    LinearLayout.LayoutParams sl = new LinearLayout.LayoutParams(-1, -2); sl.setMargins(Store.dp(this, 14), Store.dp(this, 10), Store.dp(this, 14), 0);
    root.addView(s, sl);
    Button switchView = Ui.btn(this, favOnly ? "البحث في كل الأذكار والأحاديث" : "عرض المحفوظات ☆", Store.theme(this)[1], Color.WHITE);
    switchView.setOnClickListener(v -> startActivity(new Intent(this, SearchActivity.class).putExtra("fav", !favOnly)));
    LinearLayout.LayoutParams switchLp = new LinearLayout.LayoutParams(-1, Store.dp(this, 44));
    switchLp.setMargins(Store.dp(this, 14), Store.dp(this, 6), Store.dp(this, 14), 0);
    root.addView(switchView, switchLp);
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
    String key = Store.normArabic(q.trim());
    if (!favOnly && key.length() < 2) { list.addView(Ui.tv(this, "اكتب حرفين على الأقل", 14, Color.GRAY, false)); return; }
    int shown = 0;
    for (int i = 0; i < H.length() && shown < 60; i++) {
      final JSONObject o = H.optJSONObject(i);
      String id = o.optString("id");
      String searchable = o.optString("text") + " " + o.optString("narrator") + " " + o.optString("takhrij") + " " + o.optString("note") + " " + arrayText(o.optJSONArray("topics")) + " " + gradeSearchText(o) + " " + partsSearchText(o) + " " + arrayText(o.optJSONArray("grade_scope"));
      boolean textMatch = key.length() == 0 || Store.normArabic(searchable).contains(key);
      boolean hit = favOnly ? Store.isFav(this, id) && textMatch : key.length() >= 2 && textMatch;
      if (!hit) continue; shown++;
      String k = o.optString("kind");
      add((k.equals("nawawi") ? "نووية " : (k.equals("qudsi") ? "قدسية " : "نبوي ملحق بالمجموعة (ليس قدسيًا) ")) + o.optInt("num"), o.optString("text"), v -> { Intent it = new Intent(this, HadithDetailActivity.class); it.putExtra("id", id); startActivity(it); });
    }
    for (int i = 0; i < Z.length() && shown < 60; i++) {
      final JSONObject o = Z.optJSONObject(i);
      final String cat = o.optString("cat"); final String zid = o.optString("id");
      if (!favOnly && o.optString("duplicate_of").length() > 0) continue;
      String zekrText = o.optString("text") + " " + o.optString("ev") + " " + catName(cat) + " " + o.optString("quran_ref") + " " + o.optString("quran_check") + " " + gradeSearchText(o);
      boolean textMatch = key.length() == 0 || Store.normArabic(zekrText).contains(key);
      boolean hit = favOnly ? Store.isFav(this, "zekr:" + zid) && textMatch : textMatch;
      if (!hit) continue; shown++;
      boolean inMorning = Store.normArabic(o.optString("text")).contains(key);
      boolean inEvening = !o.isNull("ev") && o.optString("ev").length() > 0 && Store.normArabic(o.optString("ev")).contains(key);
      final boolean evOpen = key.length() > 0 && !inMorning && inEvening; // evening wording matched only: open the evening page
      add("ذكر (" + catName(cat) + (evOpen ? " - المساء" : "") + ")", evOpen ? o.optString("ev") : o.optString("text"), v -> { Intent it = new Intent(this, ZekrActivity.class); it.putExtra("cat", cat); it.putExtra("ev", evOpen); it.putExtra("zid", zid); startActivity(it); });
    }
    if (shown == 0) list.addView(Ui.tv(this, favOnly ? "لا توجد عناصر محفوظة بعد. افتح ذكرًا أو حديثًا واضغط ☆" : "لا نتائج مطابقة", 14, Color.GRAY, false));
  }
  private String gradeSearchText(JSONObject item) {
    StringBuilder out = new StringBuilder();
    JSONArray grades = item.optJSONArray("grades");
    if (grades == null) return "";
    for (int i = 0; i < grades.length(); i++) {
      JSONObject grade = grades.optJSONObject(i);
      if (grade == null) continue;
      out.append(' ').append(grade.optString("who"))
          .append(' ').append(grade.optString("src"))
          .append(' ').append(grade.optString("page"))
          .append(' ').append(grade.optString("grade"))
          .append(' ').append(grade.optString("rawi"));
    }
    return out.toString();
  }
  private String arrayText(JSONArray values) {
    if (values == null) return "";
    StringBuilder out = new StringBuilder();
    for (int i = 0; i < values.length(); i++) out.append(' ').append(values.optString(i));
    return out.toString();
  }
  private String partsSearchText(JSONObject item) {
    JSONArray parts = item.optJSONArray("parts");
    if (parts == null) return "";
    StringBuilder out = new StringBuilder();
    for (int i = 0; i < parts.length(); i++) {
      JSONObject part = parts.optJSONObject(i);
      if (part == null) continue;
      out.append(' ').append(part.optString("label"))
          .append(' ').append(part.optString("narrator"))
          .append(' ').append(part.optString("source_as_recorded"))
          .append(' ').append(part.optString("kind"));
    }
    return out.toString();
  }
  private JSONObject cats;
  private String catName(String cat) { try { if (cats == null) cats = new JSONObject(Store.asset(this, "azkar_v2.json")).getJSONObject("cats"); return cats.optString(cat, cat); } catch (Exception e) { return cat; } }
  private void add(String head, String text, View.OnClickListener l) {
    LinearLayout c = new LinearLayout(this); c.setOrientation(LinearLayout.VERTICAL);
    c.setBackground(Store.box(Store.cardBg(this), 20, this, Store.dark(this) ? 0xFF394354 : 0xFFE8E5DC, 1));
    c.setElevation(Store.dp(this, 1));
    int p = Store.dp(this, 16); c.setPadding(p, p, p, p);
    LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2); lp.setMargins(Store.dp(this, 16), Store.dp(this, 8), Store.dp(this, 16), 0);
    c.addView(Ui.tv(this, head, 14, Store.dark(this) ? Store.theme(this)[2] : Store.theme(this)[1], true));
    TextView t = Ui.tv(this, text, 16, Store.tx(this), false); t.setMaxLines(3); t.setEllipsize(TextUtils.TruncateAt.END); t.setLineSpacing(0, 1.3f);
    c.addView(t); c.setOnClickListener(l); t.setOnClickListener(l);
    list.addView(c, lp);
  }
}
