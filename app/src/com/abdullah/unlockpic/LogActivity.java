package com.abdullah.unlockpic;
import android.app.Activity;
import android.graphics.*;
import android.os.Bundle;
import android.widget.*;
import java.util.*;
public class LogActivity extends Activity {
  protected void onCreate(Bundle b) {
    super.onCreate(b);
    LinearLayout root = Ui.page(this, "🏆 سجل الإنجاز", -1);
    LinearLayout c = Ui.card(this, root, "آخر 7 أيام");
    Calendar cal = Calendar.getInstance(); int za = 0, ta = 0;
    for (int i = 0; i < 7; i++) {
      String d = new java.text.SimpleDateFormat("yyyy-MM-dd", Locale.US).format(cal.getTime());
      int z = Store.p(this).getInt("zd|" + d, 0), t = Store.p(this).getInt("td|" + d, 0); za += z; ta += t;
      c.addView(Ui.tv(this, d + "   أذكار مكتملة: " + z + "   تسبيح: " + t, 15, Store.tx(this), false));
      cal.add(Calendar.DAY_OF_YEAR, -1);
    }
    c.addView(Ui.tv(this, "المجموع الأسبوعي: أذكار " + za + " | تسبيح " + ta, 16, Store.dark(this) ? Store.theme(this)[2] : Store.theme(this)[1], true));
    c.addView(Ui.tv(this, "يُحسب من بدء هذه النسخة فقط.", 12, Color.GRAY, false));
  }
}
