package com.abdullah.unlockpic;
import android.app.Activity;
import android.graphics.*;
import android.os.Bundle;
import android.view.*;
import android.widget.*;
import org.json.*;
public class DeedsActivity extends Activity {
  private JSONArray a;
  protected void onResume() { super.onResume(); build(); }
  private void build() {
    final int[] T = Store.theme(this);
    LinearLayout root = Ui.page(this, "✅ أعمالي الخاصة", -1);
    a = Store.deeds(this);
    int done = 0;
    for (int i = 0; i < a.length(); i++) if (a.optJSONObject(i).optBoolean("d")) done++;
    LinearLayout pc = Ui.card(this, root, "تقدّم اليوم");
    final TextView pt = Ui.tv(this, "", 16, Color.DKGRAY, false);
    pc.addView(pt);
    final ProgressBar pb = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
    final Runnable prog = () -> { int dn = 0; for (int k = 0; k < a.length(); k++) if (a.optJSONObject(k).optBoolean("d")) dn++;
      pt.setText(dn + " من " + a.length() + (dn == a.length() && dn > 0 ? "  🎉 ما شاء الله" : "")); pb.setMax(Math.max(1, a.length())); pb.setProgress(dn); };
    prog.run();
    pb.getProgressDrawable().setColorFilter(0xFF2E9E5B, PorterDuff.Mode.SRC_IN);
    pc.addView(pb);
    pc.addView(Ui.tv(this, "القائمة بتترجع من الأول كل يوم.", 12, Color.GRAY, false));
    LinearLayout lc = Ui.card(this, root, null);
    for (int i = 0; i < a.length(); i++) {
      final int idx = i;
      final JSONObject o = a.optJSONObject(i);
      LinearLayout row = new LinearLayout(this); row.setGravity(Gravity.CENTER_VERTICAL);
      CheckBox cb = new CheckBox(this); cb.setText(o.optString("t")); cb.setTextSize(17); cb.setChecked(o.optBoolean("d"));
      cb.setOnCheckedChangeListener((v, c) -> { try { o.put("d", c); } catch (Exception e) {} Store.saveDeeds(this, a); prog.run(); });
      row.addView(cb, new LinearLayout.LayoutParams(0, -2, 1f));
      TextView del = Ui.tv(this, "✕", 18, Color.GRAY, true); del.setPadding(24, 12, 24, 12);
      del.setOnClickListener(v -> { JSONArray na = new JSONArray(); for (int k = 0; k < a.length(); k++) if (k != idx) na.put(a.opt(k));
        a = na; Store.saveDeeds(this, a); build(); });
      row.addView(del);
      lc.addView(row);
    }
    LinearLayout ac = Ui.card(this, root, "أضف عمل جديد");
    final EditText et = new EditText(this); et.setHint("مثال: ورد القرآن");
    ac.addView(et);
    Button ab = Ui.btn(this, "إضافة", T[2], T[0]); ac.addView(ab);
    ab.setOnClickListener(v -> { String t = et.getText().toString().trim(); if (t.length() == 0) return;
      try { a.put(new JSONObject().put("t", t).put("d", false)); } catch (Exception e) {}
      Store.saveDeeds(this, a); build(); });
    root.addView(new View(this), new LinearLayout.LayoutParams(-1, Store.dp(this, 16)));
  }
}

