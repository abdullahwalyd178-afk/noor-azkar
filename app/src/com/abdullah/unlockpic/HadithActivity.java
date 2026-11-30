package com.abdullah.unlockpic;
import android.app.Activity;
import android.content.*;
import android.graphics.*;
import android.os.Bundle;
import android.text.*;
import android.text.TextUtils;
import android.view.*;
import android.widget.*;
import org.json.*;
public class HadithActivity extends Activity {
  private LinearLayout list;
  private JSONArray a;
  private EditText searchInput;
  private boolean q; private String topic = "";
  protected void onResume() {
    super.onResume();
    if (searchInput != null) render(searchInput.getText().toString());
  }
  protected void onCreate(Bundle b) {
    super.onCreate(b);
    q = getIntent().getIntExtra("m", 0) == 1;
    LinearLayout root = Ui.page(this, q ? "الأربعون القدسية" : "الأربعون النووية", -1);
    try { a = new JSONArray(Store.asset(this, "hadith_v2.json")); } catch (Exception e) { a = new JSONArray(); }
    final EditText s = new EditText(this); searchInput = s; s.setHint("ابحث بالنص أو الراوي أو المصدر");
    s.setSingleLine(true);
    s.setTextSize(15 * Store.fs(this));
    s.setPadding(Store.dp(this, 15), Store.dp(this, 12), Store.dp(this, 15), Store.dp(this, 12));
    s.setBackground(Store.box(Store.cardBg(this), 15, this, Store.dark(this) ? 0xFF394354 : 0xFFE8E5DC, 1));
    LinearLayout.LayoutParams sl = new LinearLayout.LayoutParams(-1, -2); sl.setMargins(Store.dp(this, 14), Store.dp(this, 10), Store.dp(this, 14), 0);
    root.addView(s, sl);
    String last = Store.p(this).getString("hlast" + (q ? "q" : "n"), "");
    if (last.length() > 0) {
      final String id = last;
      Button lb = Ui.btn(this, "↩ متابعة من آخر قراءة", Store.theme(this)[2], Store.theme(this)[0]);
      LinearLayout.LayoutParams ll = (LinearLayout.LayoutParams) lb.getLayoutParams(); ll.setMargins(Store.dp(this, 14), Store.dp(this, 8), Store.dp(this, 14), 0);
      lb.setOnClickListener(v -> { Intent i = new Intent(this, HadithDetailActivity.class); i.putExtra("id", id); startActivity(i); });
      root.addView(lb);
    }
    try {
      JSONArray tp = new JSONArray(Store.asset(this, "topics.json"));
      HorizontalScrollView hs = new HorizontalScrollView(this); LinearLayout row = new LinearLayout(this);
      String[] all = new String[tp.length() + 1]; all[0] = "الكل"; for (int i = 0; i < tp.length(); i++) all[i + 1] = tp.getString(i);
      for (final String tn : all) {
        TextView ch = Ui.tv(this, tn, 13, Store.tx(this), true);
        ch.setBackground(Store.box(Store.dark(this) ? 0xFF343B4D : 0xFFE6DCC3, 16, this, 0, 0));
        ch.setPadding(Store.dp(this, 12), Store.dp(this, 6), Store.dp(this, 12), Store.dp(this, 6));
        LinearLayout.LayoutParams cp = new LinearLayout.LayoutParams(-2, -2); cp.setMargins(Store.dp(this, 4), Store.dp(this, 8), Store.dp(this, 4), 0);
        ch.setOnClickListener(v -> { topic = tn.equals("الكل") ? "" : tn; render(searchInput.getText().toString()); });
        row.addView(ch, cp);
      }
      hs.addView(row); root.addView(hs);
      root.addView(Ui.tv(this, "التصنيف حسب الموضوع آلي تقريبي بالكلمات المفتاحية وليس من عالم، وقد يخطئ.", 11, Color.GRAY, false));
    } catch (Exception e) {}
    TextView hint = Ui.tv(this, "النصوص من hadith-api المفتوحة، والأحكام من الدرر السنية بالمطابقة الآلية (راجع التفاصيل). اضغط الحديث لعرض التخريج والأحكام.", 12, Color.GRAY, false);
    hint.setPadding(Store.dp(this, 18), Store.dp(this, 10), Store.dp(this, 18), 0);
    root.addView(hint);
    list = new LinearLayout(this); list.setOrientation(LinearLayout.VERTICAL);
    root.addView(list);
    s.addTextChangedListener(new TextWatcher() {
      public void beforeTextChanged(CharSequence x, int y, int z, int w) {}
      public void onTextChanged(CharSequence x, int y, int z, int w) {}
      public void afterTextChanged(Editable e) { render(e.toString()); }
    });
    Ui.tint(root, this);
    render("");
  }
  static String norm(String s) {
    return s.replaceAll("[\\u064B-\\u065F\\u0670\\u0640]", "").replace('أ', 'ا').replace('إ', 'ا').replace('آ', 'ا').replace('ى', 'ي').replace('ة', 'ه');
  }
  private void render(String qs) {
    list.removeAllViews();
    String key = norm(qs.trim());
    final int[] T = Store.theme(this);
    int shown = 0;
    for (int i = 0; i < a.length(); i++) {
      final JSONObject o = a.optJSONObject(i);
      if (o == null) continue;
      String kind = o.optString("kind");
      if (q ? kind.equals("nawawi") : !kind.equals("nawawi")) continue;
      if (topic.length() > 0) { JSONArray tps = o.optJSONArray("topics"); boolean ok = false; if (tps != null) for (int k = 0; k < tps.length(); k++) if (topic.equals(tps.optString(k))) ok = true; if (!ok) continue; }
      if (key.length() > 0) {
        StringBuilder sb = new StringBuilder(o.optString("text")).append(' ').append(o.optString("takhrij")).append(' ').append(o.optString("narrator"));
        JSONArray g = o.optJSONArray("grades");
        if (g != null) for (int k = 0; k < g.length(); k++) sb.append(' ').append(g.optJSONObject(k).optString("src")).append(' ').append(g.optJSONObject(k).optString("who"));
        if (!norm(sb.toString()).contains(key)) continue;
      }
      shown++;
      LinearLayout c = new LinearLayout(this);
      c.setOrientation(LinearLayout.VERTICAL);
      c.setBackground(Store.box(Store.cardBg(this), 20, this, Store.dark(this) ? 0xFF394354 : 0xFFE8E5DC, 1));
      c.setElevation(Store.dp(this, 1));
      int p = Store.dp(this, 16); c.setPadding(p, p, p, p);
      LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
      lp.setMargins(Store.dp(this, 16), Store.dp(this, 9), Store.dp(this, 16), 0);
      String head = "الحديث " + o.optInt("num") + (kind.equals("nabawi") ? "  (نبوي)" : "") + (Store.isFav(this, o.optString("id")) ? "  ★" : "");
      c.addView(Ui.tv(this, head, 15, Store.dark(this) ? T[2] : T[1], true));
      TextView nr = Ui.tv(this, o.optString("narrator").length() > 0 ? "الراوي: " + o.optString("narrator") : "", 12, Color.GRAY, false);
      if (o.optString("narrator").length() > 0) c.addView(nr);
      TextView t = Ui.tv(this, o.optString("text"), 17, Store.tx(this), false);
      t.setLineSpacing(0, 1.3f); t.setMaxLines(4); t.setEllipsize(TextUtils.TruncateAt.END);
      c.addView(t);
      final String id = o.optString("id");
      c.setOnClickListener(v -> { Store.p(this).edit().putString("hlast" + (q ? "q" : "n"), id).apply(); Intent it = new Intent(this, HadithDetailActivity.class); it.putExtra("id", id); startActivity(it); });
      t.setOnClickListener(v -> c.performClick());
      list.addView(c, lp);
    }
    if (shown == 0) list.addView(Ui.tv(this, "لا نتائج", 15, Color.GRAY, false));
    list.addView(new View(this), new LinearLayout.LayoutParams(-1, Store.dp(this, 24)));
  }
}
