package com.abdullah.unlockpic;
import android.app.*;
import android.content.*;
import android.graphics.*;
import android.os.Bundle;
import android.widget.*;
public class RemindersActivity extends Activity {
  protected void onCreate(Bundle b) {
    super.onCreate(b);
    final SharedPreferences sp = Store.p(this);
    LinearLayout root = Ui.page(this, "⏰ التذكيرات", -1);
    LinearLayout c = Ui.card(this, root, "تذكير بالأذكار (إشعار)");
    c.addView(Ui.tv(this, "إشعار يومي يفتح القسم المناسب. اسمح بالإشعارات من إعدادات الهاتف إن لم تظهر. قد توقف بعض أنظمة الهاتف الإشعارات في وضع توفير البطارية.", 12, Color.GRAY, false));
    for (int k = 0; k < 3; k++) {
      final int kk = k; final String key = Remind.KEYS[k];
      Switch sw = new Switch(this); sw.setText(Remind.NAMES[k]); sw.setTextColor(Store.tx(this));
      sw.setChecked(sp.getBoolean(key + "_on", false));
      final Button tb = Ui.btn(this, "", 0xFFE6DCC3, Store.theme(this)[0]);
      final Runnable lab = () -> tb.setText(String.format("الوقت: %02d:%02d (اضغط للتغيير)", sp.getInt(key + "_h", Remind.DEF_H[kk]), sp.getInt(key + "_m", Remind.DEF_M[kk])));
      lab.run();
      sw.setOnCheckedChangeListener((v, on) -> { sp.edit().putBoolean(key + "_on", on).apply(); Remind.schedule(this); });
      tb.setOnClickListener(v -> new TimePickerDialog(this, (tp, h, m) -> { sp.edit().putInt(key + "_h", h).putInt(key + "_m", m).apply(); lab.run(); Remind.schedule(this); },
          sp.getInt(key + "_h", Remind.DEF_H[kk]), sp.getInt(key + "_m", Remind.DEF_M[kk]), true).show());
      c.addView(sw); c.addView(tb);
    }
  }
}
