package com.abdullah.unlockpic;
import android.app.Activity;
import android.content.*;
import android.graphics.*;
import android.net.Uri;
import android.os.*;
import android.provider.Settings;
import android.view.*;
import android.widget.*;
public class SalawatActivity extends Activity {
  // Texts checked against the Sahih al-Bukhari / Jami at-Tirmidhi Arabic texts (hadith-api, fawazahmed0). See README.
  static final String[][] F = {
    {"الصيغة الإبراهيمية (رواية كعب بن عجرة)",
     "اللَّهُمَّ صَلِّ عَلَى مُحَمَّدٍ، وَعَلَى آلِ مُحَمَّدٍ، كَمَا صَلَّيْتَ عَلَى إِبْرَاهِيمَ وَعَلَى آلِ إِبْرَاهِيمَ، إِنَّكَ حَمِيدٌ مَجِيدٌ، اللَّهُمَّ بَارِكْ عَلَى مُحَمَّدٍ، وَعَلَى آلِ مُحَمَّدٍ، كَمَا بَارَكْتَ عَلَى إِبْرَاهِيمَ، وَعَلَى آلِ إِبْرَاهِيمَ، إِنَّكَ حَمِيدٌ مَجِيدٌ",
     "صحيح البخاري، حديث 3370 (كعب بن عجرة رضي الله عنه)"},
    {"رواية أخرى لكعب بن عجرة",
     "اللَّهُمَّ صَلِّ عَلَى مُحَمَّدٍ، وَعَلَى آلِ مُحَمَّدٍ، كَمَا صَلَّيْتَ عَلَى آلِ إِبْرَاهِيمَ، إِنَّكَ حَمِيدٌ مَجِيدٌ، اللَّهُمَّ بَارِكْ عَلَى مُحَمَّدٍ، وَعَلَى آلِ مُحَمَّدٍ، كَمَا بَارَكْتَ عَلَى آلِ إِبْرَاهِيمَ، إِنَّكَ حَمِيدٌ مَجِيدٌ",
     "صحيح البخاري، حديث 6357 (كعب بن عجرة رضي الله عنه)"},
    {"رواية أبي حميد الساعدي",
     "اللَّهُمَّ صَلِّ عَلَى مُحَمَّدٍ وَأَزْوَاجِهِ وَذُرِّيَّتِهِ، كَمَا صَلَّيْتَ عَلَى آلِ إِبْرَاهِيمَ، وَبَارِكْ عَلَى مُحَمَّدٍ وَأَزْوَاجِهِ وَذُرِّيَّتِهِ، كَمَا بَارَكْتَ عَلَى آلِ إِبْرَاهِيمَ، إِنَّكَ حَمِيدٌ مَجِيدٌ",
     "صحيح البخاري، حديث 3369 (أبو حميد الساعدي رضي الله عنه)"}
  };
  private int sel;
  protected void onCreate(Bundle b) {
    super.onCreate(b);
    final SharedPreferences sp = Store.p(this);
    final int[] T = Store.theme(this);
    LinearLayout root = Ui.page(this, "🌙 الصلاة على النبي ﷺ", -1);
    sel = Math.min(sp.getInt("sal_f", 0), F.length - 1);
    LinearLayout vc = Ui.card(this, root, "قال الله تعالى");
    TextView v = Ui.tv(this, "إِنَّ ٱللَّهَ وَمَلَـٰٓئِكَتَهُۥ يُصَلُّونَ عَلَى ٱلنَّبِىِّ ۚ يَـٰٓأَيُّهَا ٱلَّذِينَ ءَامَنُوا۟ صَلُّوا۟ عَلَيْهِ وَسَلِّمُوا۟ تَسْلِيمًا", 18, Store.tx(this), false);
    v.setLineSpacing(0, 1.3f); vc.addView(v);
    vc.addView(Ui.tv(this, "سورة الأحزاب، الآية 56 (النص من api.alquran.cloud، رسم عثماني)", 12, Color.GRAY, false));
    final LinearLayout fc = Ui.card(this, root, "الصيغة");
    final TextView name = Ui.tv(this, "", 16, Store.dark(this) ? T[2] : T[0], true);
    final TextView txt = Ui.tv(this, "", 22, Store.tx(this), false); txt.setLineSpacing(0, 1.4f); txt.setGravity(Gravity.CENTER);
    final TextView src = Ui.tv(this, "", 12, Color.GRAY, false);
    fc.addView(name); fc.addView(txt); fc.addView(src);
    final TextView big = Ui.tv(this, "", 56, Color.WHITE, true); big.setGravity(Gravity.CENTER);
    android.graphics.drawable.GradientDrawable g = new android.graphics.drawable.GradientDrawable(android.graphics.drawable.GradientDrawable.Orientation.TL_BR, new int[]{T[1], T[0]});
    g.setShape(android.graphics.drawable.GradientDrawable.OVAL); g.setStroke(Store.dp(this, 5), T[2]); big.setBackground(g);
    int sz = Store.dp(this, 200);
    LinearLayout.LayoutParams bl = new LinearLayout.LayoutParams(sz, sz); bl.gravity = Gravity.CENTER_HORIZONTAL; bl.topMargin = Store.dp(this, 16);
    root.addView(big, bl);
    final TextView st = Ui.tv(this, "", 14, Color.GRAY, false); st.setGravity(Gravity.CENTER);
    st.setPadding(0, Store.dp(this, 10), 0, Store.dp(this, 6));
    root.addView(st);
    final Runnable upd = () -> {
      name.setText(F[sel][0]); txt.setText(F[sel][1]); src.setText("المصدر: " + F[sel][2]);
      String today = Store.today(); int wk = 0; java.util.Calendar c = java.util.Calendar.getInstance();
      for (int i = 0; i < 7; i++) { wk += sp.getInt("sal|" + new java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US).format(c.getTime()), 0); c.add(java.util.Calendar.DAY_OF_YEAR, -1); }
      big.setText(String.valueOf(sp.getInt("sal|" + today, 0)));
      st.setText("اليوم: " + sp.getInt("sal|" + today, 0) + "  |  آخر 7 أيام: " + wk + "  |  الإجمالي: " + sp.getInt("sal_total", 0));
    };
    upd.run();
    final Vibrator vb = getSystemService(Vibrator.class);
    big.setOnClickListener(x -> {
      String dk = "sal|" + Store.today();
      sp.edit().putInt(dk, sp.getInt(dk, 0) + 1).putInt("sal_total", sp.getInt("sal_total", 0) + 1).apply(); upd.run();
      if (sp.getBoolean("tvib", true)) try { vb.vibrate(VibrationEffect.createOneShot(25, VibrationEffect.DEFAULT_AMPLITUDE)); } catch (Exception e) {} });
    Button ch = Ui.btn(this, "غيّر الصيغة", 0xFFE6DCC3, T[0]);
    ch.setOnClickListener(x -> { sel = (sel + 1) % F.length; sp.edit().putInt("sal_f", sel).apply(); upd.run(); });
    root.addView(ch);
    LinearLayout fd = Ui.card(this, root, "فضل الصلاة على النبي ﷺ");
    TextView ft = Ui.tv(this, "قَالَ رَسُولُ اللَّهِ صلى الله عليه وسلم: «مَنْ صَلَّى عَلَيَّ صَلَاةً صَلَّى اللَّهُ عَلَيْهِ بِهَا عَشْرًا»", 17, Store.tx(this), false);
    ft.setLineSpacing(0, 1.3f); fd.addView(ft);
    fd.addView(Ui.tv(this, "رواه أبو هريرة رضي الله عنه. جامع الترمذي حديث 485 (قال الترمذي: حسن صحيح؛ وصححه الألباني كما في قاعدة بيانات hadith-api). لا نضيف أي فضل غير موثق.", 12, Color.GRAY, false));
    Button bat = Ui.btn(this, "🔋 إعدادات البطارية (لضمان عمل التذكيرات)", 0xFFE6DCC3, T[0]);
    bat.setOnClickListener(x -> {
      try { startActivity(new Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)); }
      catch (Exception e) { try { startActivity(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:" + getPackageName()))); } catch (Exception e2) {} } });
    root.addView(bat);
    root.addView(new View(this), new LinearLayout.LayoutParams(-1, Store.dp(this, 20)));
  }
}

