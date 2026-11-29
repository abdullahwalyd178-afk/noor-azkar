package com.abdullah.unlockpic;
import android.app.Activity;
import android.content.*;
import android.graphics.*;
import android.os.Bundle;
import android.text.InputType;
import android.widget.*;
public class PrayerActivity extends Activity {
  protected void onCreate(Bundle b) { super.onCreate(b); build(); }
  private void build() {
    final SharedPreferences sp = Store.p(this);
    LinearLayout root = Ui.page(this, "🕌 مواقيت الصلاة", -1);
    double[] t = PrayerTimes.today(this);
    java.util.Calendar k = java.util.Calendar.getInstance();
    double now = k.get(java.util.Calendar.HOUR_OF_DAY) + k.get(java.util.Calendar.MINUTE) / 60.0;
    int nx = -1; for (int i = 0; i < 6; i++) if (t[i] > now && nx < 0) nx = i;
    String where = sp.getBoolean("pcustom", false) ? "إحداثيات يدوية" : PrayerTimes.CITY[sp.getInt("city", 0)];
    LinearLayout c = Ui.card(this, root, "اليوم - " + where);
    for (int i = 0; i < 6; i++) {
      TextView r = Ui.tv(this, PrayerTimes.NAMES[i] + "      " + PrayerTimes.fmt(t[i]) + (i == nx ? "   ◂ التالية" : ""), 19, i == nx ? (Store.dark(this) ? Store.theme(this)[2] : Store.theme(this)[1]) : Store.tx(this), i == nx);
      r.setPadding(0, Store.dp(this, 8), 0, Store.dp(this, 8)); c.addView(r);
    }
    c.addView(Ui.tv(this, "حساب فلكي بدون إنترنت بطريقة الهيئة المصرية العامة للمساحة (فجر 19.5° وعشاء 17.5°، العصر ظل المثل). قورن بنتائج aladhan.org فكانت متطابقة تقريبًا (فرق دقيقة أحيانًا). قد تختلف عن التقويم الرسمي بدقيقة أو اثنتين؛ تحقق من التقويم المحلي.", 11, Color.GRAY, false));
    LinearLayout cc = Ui.card(this, root, "اختر المدينة");
    for (int i = 0; i < PrayerTimes.CITY.length; i++) {
      final int kk = i;
      Button bt = Ui.btn(this, PrayerTimes.CITY[i] + (!sp.getBoolean("pcustom", false) && sp.getInt("city", 0) == i ? "  ✓" : ""), Store.dark(this) ? 0xFF343B4D : 0xFFE6DCC3, Store.tx(this));
      bt.setOnClickListener(v -> { sp.edit().putInt("city", kk).putBoolean("pcustom", false).apply(); root_rebuild(); });
      cc.addView(bt);
    }
    LinearLayout cu = Ui.card(this, root, "إحداثيات يدوية");
    final EditText la = new EditText(this), lo = new EditText(this);
    la.setHint("خط العرض مثل 30.01"); lo.setHint("خط الطول مثل 31.20");
    la.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL | InputType.TYPE_NUMBER_FLAG_SIGNED);
    lo.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL | InputType.TYPE_NUMBER_FLAG_SIGNED);
    cu.addView(la); cu.addView(lo);
    Button sv = Ui.btn(this, "استخدم هذه الإحداثيات", Store.theme(this)[2], Store.theme(this)[0]);
    sv.setOnClickListener(v -> { try {
      double a = Double.parseDouble(la.getText().toString().trim()), o = Double.parseDouble(lo.getText().toString().trim());
      if (a < -66 || a > 66 || o < -180 || o > 180) throw new Exception();
      sp.edit().putLong("plat", Double.doubleToLongBits(a)).putLong("plng", Double.doubleToLongBits(o)).putBoolean("pcustom", true).apply(); root_rebuild();
    } catch (Exception e) { Toast.makeText(this, "أرقام غير صحيحة (العرض حتى 66)", Toast.LENGTH_SHORT).show(); } });
    cu.addView(sv);
    Ui.tint(root, this);
  }
  private void root_rebuild() { build(); }
}
