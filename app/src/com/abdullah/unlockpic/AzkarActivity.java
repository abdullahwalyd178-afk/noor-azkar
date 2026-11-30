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
    root = Ui.page(this, "الأذكار والأدعية", 1);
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
    LinearLayout cats = Ui.card(this, root, "تصفّح حسب القسم");
    cats.addView(Ui.tv(this, "اختر الذكر المناسب للموقف أو الوقت.", 13, Store.tx2(this), false));
    try {
      JSONObject cn = new JSONObject(Store.asset(this, "azkar_v2.json")).getJSONObject("cats");
      java.util.Iterator<String> it = cn.keys();
      LinearLayout categoryRow = null;
      int column = 0;
      while (it.hasNext()) {
        final String k = it.next();
        if (k.equals("me")) continue;
        if (column == 0) {
          categoryRow = new LinearLayout(this);
          categoryRow.setOrientation(LinearLayout.HORIZONTAL);
          LinearLayout.LayoutParams rowLp = new LinearLayout.LayoutParams(-1, -2);
          rowLp.topMargin = Store.dp(this, 8);
          cats.addView(categoryRow, rowLp);
        }
        LinearLayout tile = Ui.tile(this, "۞", cn.getString(k), T[0], T[1], Color.WHITE);
        tile.setOnClickListener(v -> Ui.openCat(this, k, false));
        LinearLayout.LayoutParams tileLp = new LinearLayout.LayoutParams(0, -2, 1f);
        tileLp.setMargins(Store.dp(this, 4), Store.dp(this, 3), Store.dp(this, 4), Store.dp(this, 3));
        categoryRow.addView(tile, tileLp);
        column = (column + 1) % 2;
      }
      if (column == 1 && categoryRow != null) {
        View spacer = new View(this);
        categoryRow.addView(spacer, new LinearLayout.LayoutParams(0, Store.dp(this, 1), 1f));
      }
    } catch (Exception ex) {}
    LinearLayout add = Ui.card(this, root, "أذكار النوافذ الصغيرة");
    add.addView(Ui.tv(this, "أدر الأذكار التي تظهر في النافذة المنبثقة، أو أضف ذكرًا من اختيارك. يمكنك ضبط عدد مرات التكرار لكل ذكر.", 13, Store.tx2(this), false));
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
      row.setBackground(Store.box(Store.cardBg(this), 18, this,
          Store.dark(this) ? 0xFF394354 : 0xFFE8E5DC, 1));
      row.setElevation(Store.dp(this, 1));
      int pd = Store.dp(this, 15);
      row.setPadding(pd, pd, pd, pd);
      LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
      lp.setMargins(Store.dp(this, 14), Store.dp(this, 8), Store.dp(this, 14), 0);
      TextView zekrText = Ui.tv(this, o.optString("t"), 17, Store.tx(this), false);
      zekrText.setLineSpacing(0, 1.3f);
      row.addView(zekrText);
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

