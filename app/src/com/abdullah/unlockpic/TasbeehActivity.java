package com.abdullah.unlockpic;
import android.app.Activity;
import android.content.*;
import android.graphics.*;
import android.os.*;
import android.view.*;
import android.widget.*;
public class TasbeehActivity extends Activity {
  static final String[] PH = {"سُبْحَانَ اللَّهِ", "الْحَمْدُ لِلَّهِ", "اللَّهُ أَكْبَرُ", "لَا إِلَهَ إِلَّا اللَّهُ", "أَسْتَغْفِرُ اللَّهَ", "اللَّهُمَّ صَلِّ عَلَى مُحَمَّدٍ"};
  private int count;
  protected void onCreate(Bundle b) {
    super.onCreate(b);
    final SharedPreferences sp = Store.p(this);
    final int[] T = Store.theme(this);
    LinearLayout root = Ui.page(this, "السبحة", -1);
    count = sp.getInt("tc", 0);
    final TextView phrase = Ui.tv(this, sp.getString("tcustom", "").length() > 0 ? sp.getString("tcustom", "") : PH[sp.getInt("tp", 0)], 28, Store.dark(this) ? T[2] : T[0], true);
    phrase.setGravity(Gravity.CENTER); phrase.setPadding(0, Store.dp(this, 24), 0, Store.dp(this, 8));
    LinearLayout phraseCard = Ui.card(this, root, "الذكر الحالي");
    phraseCard.addView(phrase);
    final TextView sub = Ui.tv(this, "", 15, Store.tx2(this), false); sub.setGravity(Gravity.CENTER);
    LinearLayout countCard = Ui.card(this, root, "اضغط على الدائرة للتسبيح");
    countCard.addView(sub);
    final TextView big = Ui.tv(this, "", 64, Color.WHITE, true); big.setGravity(Gravity.CENTER);
    GradientDrawable_set(big, T);
    int sz = Store.dp(this, 230);
    LinearLayout.LayoutParams bl = new LinearLayout.LayoutParams(sz, sz); bl.gravity = Gravity.CENTER_HORIZONTAL; bl.topMargin = Store.dp(this, 24);
    countCard.addView(big, bl);
    final TextView st = Ui.tv(this, "", 13, Color.GRAY, false); st.setGravity(Gravity.CENTER);
    final Runnable stats = () -> {
      int wk = 0; java.util.Calendar c = java.util.Calendar.getInstance(); StringBuilder h = new StringBuilder();
      for (int i = 0; i < 7; i++) { String d = new java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US).format(c.getTime()); int v = sp.getInt("td|" + d, 0); wk += v; if (i < 3) h.append(d.substring(5)).append(": ").append(v).append("   "); c.add(java.util.Calendar.DAY_OF_YEAR, -1); }
      st.setText("اليوم: " + sp.getInt("td|" + Store.today(), 0) + "  |  آخر 7 أيام: " + wk + "\n" + h);
    };
    final Runnable upd = () -> { big.setText(String.valueOf(count)); int t = sp.getInt("tt", 33);
      sub.setText(t > 0 ? "الهدف " + t + (count >= t ? "  ✓ مبروك" : "") : "بدون هدف"); };
    upd.run(); stats.run();
    final Vibrator vb = getSystemService(Vibrator.class);
    big.setOnClickListener(v -> { count++; String dk = "td|" + Store.today(); sp.edit().putInt("tc", count).putInt(dk, sp.getInt(dk, 0) + 1).apply(); upd.run(); stats.run();
      int t = sp.getInt("tt", 33);
      if (sp.getBoolean("tvib", true)) try { vb.vibrate(VibrationEffect.createOneShot(t > 0 && count % t == 0 ? 300 : 25, VibrationEffect.DEFAULT_AMPLITUDE)); } catch (Exception e) {} });
    LinearLayout row = new LinearLayout(this); row.setGravity(Gravity.CENTER);
    int[] tg = {33, 100, 1000, 0};
    for (final int t : tg) {
      Button x = new Button(this); x.setText(t == 0 ? "∞" : String.valueOf(t)); x.setAllCaps(false);
      x.setOnClickListener(v -> { sp.edit().putInt("tt", t).apply(); upd.run(); });
      row.addView(x);
    }
    LinearLayout statsCard = Ui.card(this, root, "إحصائيات التسبيح");
    statsCard.addView(st);
    Switch vs = new Switch(this); vs.setText("اهتزاز"); vs.setChecked(sp.getBoolean("tvib", true)); vs.setTextColor(Store.tx(this));
    vs.setOnCheckedChangeListener((x, c2) -> sp.edit().putBoolean("tvib", c2).apply());
    LinearLayout optionsCard = Ui.card(this, root, "إعدادات السبحة");
    optionsCard.addView(vs);
    final EditText ce = new EditText(this); ce.setHint("اكتب ذكرًا مخصصًا (اختياري)"); ce.setText(sp.getString("tcustom", "")); ce.setTextColor(Store.tx(this));
    ce.setPadding(Store.dp(this, 14), Store.dp(this, 12), Store.dp(this, 14), Store.dp(this, 12));
    ce.setBackground(Store.box(Store.bg(this), 14, this, Store.dark(this) ? 0xFF394354 : 0xFFE8E5DC, 1));
    Button cs = Ui.btn(this, "حفظ الذكر الخاص", 0xFFE6DCC3, T[0]);
    cs.setOnClickListener(v -> { String x = ce.getText().toString().trim(); sp.edit().putString("tcustom", x).putInt("tc", 0).apply(); count = 0; phrase.setText(x.length() > 0 ? x : PH[sp.getInt("tp", 0)]); upd.run(); });
    optionsCard.addView(ce); optionsCard.addView(cs);
    LinearLayout.LayoutParams rl = new LinearLayout.LayoutParams(-1, -2); rl.topMargin = Store.dp(this, 20);
    LinearLayout targetsCard = Ui.card(this, root, "اختر هدف التكرار");
    targetsCard.addView(row, rl);
    Button ch = Ui.btn(this, "غيّر الذكر", 0xFFE6DCC3, T[0]);
    ch.setOnClickListener(v -> { int n = (sp.getInt("tp", 0) + 1) % PH.length; sp.edit().putInt("tp", n).putInt("tc", 0).putString("tcustom", "").apply(); count = 0; phrase.setText(PH[n]); upd.run(); });
    Button rs = Ui.btn(this, "تصفير", 0xFFE6DCC3, T[0]);
    rs.setOnClickListener(v -> { count = 0; sp.edit().putInt("tc", 0).apply(); upd.run(); });
    LinearLayout.LayoutParams ml = new LinearLayout.LayoutParams(-1, Store.dp(this, 48)); ml.setMargins(Store.dp(this, 14), Store.dp(this, 8), Store.dp(this, 14), 0);
    ch.setLayoutParams(ml); rs.setLayoutParams(ml);
    targetsCard.addView(ch); targetsCard.addView(rs);
  }
  private void GradientDrawable_set(TextView t, int[] T) {
    android.graphics.drawable.GradientDrawable g = new android.graphics.drawable.GradientDrawable(android.graphics.drawable.GradientDrawable.Orientation.TL_BR, new int[]{T[1], T[0]});
    g.setShape(android.graphics.drawable.GradientDrawable.OVAL); g.setStroke(Store.dp(this, 5), T[2]);
    t.setBackground(g);
  }
}

