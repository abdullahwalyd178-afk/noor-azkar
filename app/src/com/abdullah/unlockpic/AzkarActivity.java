package com.abdullah.unlockpic;
import android.app.Activity;
import android.graphics.*;
import android.os.Bundle;
import android.text.*;
import android.view.*;
import android.widget.*;
import org.json.*;
public class AzkarActivity extends Activity {
  private LinearLayout root, list;
  private JSONArray a;
  protected void onResume() { super.onResume(); build(); }
  private void build() {
    final int[] T = Store.theme(this);
    root = Ui.page(this, "📿 الأذكار والأدعية", 1);
    a = Store.azkar(this);
    LinearLayout top = new LinearLayout(this);
    LinearLayout.LayoutParams tl = new LinearLayout.LayoutParams(-1, -2);
    tl.setMargins(Store.dp(this, 10), Store.dp(this, 10), Store.dp(this, 10), 0);
    LinearLayout m = Ui.tile(this, "☀", "أذكار الصباح", 0xFFFFD35C, 0xFFFF9F43, 0xFF4A2A00);
    LinearLayout e = Ui.tile(this, "🌙", "أذكار المساء", 0xFF7C6CF0, 0xFF3B3A9E, Color.WHITE);
    m.setOnClickListener(v -> Ui.openCat(this, "me", false));
    e.setOnClickListener(v -> Ui.openCat(this, "me", true));
    LinearLayout.LayoutParams l1 = new LinearLayout.LayoutParams(0, -2, 1f); l1.setMargins(4, 4, 4, 4);
    top.addView(m, l1); top.addView(e, l1);
    root.addView(top, tl);
    LinearLayout cats = Ui.card(this, root, "أقسام الأذكار");
    try {
      JSONObject cn = new JSONObject(Store.asset(this, "azkar_v2.json")).getJSONObject("cats");
      java.util.Iterator<String> it = cn.keys();
      while (it.hasNext()) {
        final String k = it.next();
        if (k.equals("me")) continue;
        Button cb = Ui.btn(this, cn.getString(k), Store.dark(this) ? 0xFF343B4D : 0xFFE6DCC3, Store.tx(this));
        cb.setOnClickListener(v -> Ui.openCat(this, k, false));
        cats.addView(cb);
      }
    } catch (Exception ex) {}
    LinearLayout add = Ui.card(this, root, "أذكار وأدعية النوافذ الصغيرة");
    add.addView(Ui.tv(this, "الرقم = عدد مرات ظهور الذكر في كل دورة. المفتاح للتفعيل/الإيقاف. تقدر تضيف ذكرك أو دعاءك.", 13, Color.DKGRAY, false));
    final EditText et = new EditText(this); et.setHint("اكتب ذكر أو دعاء جديد");
    add.addView(et);
    Button ab = Ui.btn(this, "إضافة", T[2], T[0]); add.addView(ab);
    ab.setOnClickListener(v -> {
      String t = et.getText().toString().trim();
      if (t.length() == 0) return;
      try { a.put(new JSONObject().put("t", t).put("n", 1).put("on", true).put("b", false)); } catch (Exception ex) {}
      Store.saveAzkar(this, a); ZekrWidget.refresh(this); et.setText(""); render(); });
    list = new LinearLayout(this); list.setOrientation(LinearLayout.VERTICAL);
    root.addView(list);
    render();
    Ui.tint(root, this);
  }
  private void render() {
    list.removeAllViews();
    final int[] T = Store.theme(this);
    for (int i = 0; i < a.length(); i++) {
      final int idx = i;
      final JSONObject o = a.optJSONObject(i);
      if (o == null) continue;
      LinearLayout row = new LinearLayout(this);
      row.setOrientation(LinearLayout.VERTICAL);
      row.setBackground(Store.box(Store.cardBg(this), 16, this, 0xFFE3D9B8, 1));
      int pd = Store.dp(this, 12);
      row.setPadding(pd, pd, pd, pd);
      LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
      lp.setMargins(Store.dp(this, 14), Store.dp(this, 8), Store.dp(this, 14), 0);
      row.addView(Ui.tv(this, o.optString("t"), 17, Store.dark(this) ? 0xFFEDEDF2 : T[0], false));
      LinearLayout ctl = new LinearLayout(this); ctl.setGravity(Gravity.CENTER_VERTICAL);
      Switch sw = new Switch(this); sw.setChecked(o.optBoolean("on", true));
      sw.setOnCheckedChangeListener((v, c) -> { try { o.put("on", c); } catch (Exception ex) {} Store.saveAzkar(this, a); ZekrWidget.refresh(this); });
      ctl.addView(sw, new LinearLayout.LayoutParams(0, -2, 1f));
      ctl.addView(new TextView(this) {{ setText("مرات:"); }});
      EditText n = new EditText(this); n.setInputType(InputType.TYPE_CLASS_NUMBER); n.setText(String.valueOf(o.optInt("n", 1)));
      n.setMinWidth(Store.dp(this, 56)); n.setGravity(Gravity.CENTER);
      n.addTextChangedListener(new TextWatcher() {
        public void beforeTextChanged(CharSequence s, int x, int y, int z) {}
        public void onTextChanged(CharSequence s, int x, int y, int z) {}
        public void afterTextChanged(Editable ed) {
          int v = 1; try { v = Integer.parseInt(ed.toString()); } catch (Exception ex) {}
          try { o.put("n", Math.max(1, Math.min(50, v))); } catch (Exception ex) {}
          Store.saveAzkar(AzkarActivity.this, a); } });
      ctl.addView(n);
      n.setOnFocusChangeListener((v, hasFocus) -> { if (!hasFocus) ZekrWidget.refresh(this); });
      if (!o.optBoolean("b", false)) {
        Button del = new Button(this); del.setText("حذف"); del.setAllCaps(false);
        del.setOnClickListener(v -> {
          JSONArray na = new JSONArray();
          for (int k = 0; k < a.length(); k++) if (k != idx) na.put(a.opt(k));
          a = na; Store.saveAzkar(this, a); ZekrWidget.refresh(this); render(); });
        ctl.addView(del);
      }
      row.addView(ctl);
      list.addView(row, lp);
    }
    list.addView(new View(this), new LinearLayout.LayoutParams(-1, Store.dp(this, 16)));
  }
}
