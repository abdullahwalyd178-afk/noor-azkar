package com.abdullah.unlockpic;

import android.app.Activity;
import android.app.TimePickerDialog;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.os.Bundle;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;

import java.util.Calendar;
import java.util.List;

/** All reminders in one page: prayer notifications, after-prayer azkar, the Quran wird, fasting and quiet mode. */
public class RemindersActivity extends Activity {
  private SharedPreferences sp;

  protected void onCreate(Bundle b) {
    super.onCreate(b);
    sp = Store.p(this);
    build();
  }

  protected void onResume() {
    super.onResume();
    build();
  }

  private void build() {
    final int[] T = Store.theme(this);
    LinearLayout root = Ui.page(this, "⏰ التذكيرات", -1);
    try {
      android.app.NotificationManager nmm = getSystemService(android.app.NotificationManager.class);
      if (android.os.Build.VERSION.SDK_INT >= 33 && checkSelfPermission("android.permission.POST_NOTIFICATIONS") != android.content.pm.PackageManager.PERMISSION_GRANTED)
        requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"}, 11);
      if (nmm != null && !nmm.areNotificationsEnabled())
        root.addView(Ui.tv(this, "⚠ الإشعارات مغلقة لهذا التطبيق، فلن تظهر التذكيرات. فعّلها من إعدادات الهاتف.", 14, 0xFFC0392B, true));
    } catch (Throwable e) { }
    root.addView(Ui.tv(this, "كل التذكيرات تتحدد على الجهاز بدون إنترنت. توقيتها غير دقيق: ممكن تتأخر دقائق بسبب توفير البطارية (Doze).", 12, Color.GRAY, false));

    // ---- prayer notifications ----
    LinearLayout pc = Ui.card(this, root, "إشعارات الصلوات");
    for (int i = 0; i < PrayerTimes.NAMES.length; i++) {
      if (i == PrayerCalc.SUNRISE) continue;
      final int k = i;
      Switch s = new Switch(this);
      s.setText("إشعار " + PrayerTimes.NAMES[i]);
      s.setTextColor(Store.tx(this));
      s.setChecked(sp.getBoolean("pn_" + Alarms.PRAYER_KEYS[i], true));
      s.setOnCheckedChangeListener((v, on) -> {
        sp.edit().putBoolean("pn_" + Alarms.PRAYER_KEYS[k], on).apply();
        Alarms.scheduleAll(this);
      });
      pc.addView(s);
    }
    pc.addView(Ui.tv(this, "أذكار بعد الصلاة: إشعار بعد الصلاة بدقائق، يفتح أذكار ما بعد الصلاة.", 13, Store.tx2(this), false));
    for (int i = 0; i < PrayerTimes.NAMES.length; i++) {
      if (i == PrayerCalc.SUNRISE) continue;
      final int k = i;
      Switch s = new Switch(this);
      s.setText("أذكار بعد " + PrayerTimes.NAMES[i]);
      s.setTextColor(Store.tx(this));
      s.setChecked(sp.getBoolean("pa_" + Alarms.PRAYER_KEYS[i], false));
      s.setOnCheckedChangeListener((v, on) -> {
        sp.edit().putBoolean("pa_" + Alarms.PRAYER_KEYS[k], on).apply();
        Alarms.scheduleAll(this);
      });
      pc.addView(s);
    }
    pc.addView(Ui.tv(this, "بعد الصلاة بكام دقيقة؟", 14, Store.tx(this), true));
    LinearLayout chips = new LinearLayout(this);
    chips.setLayoutDirection(android.view.View.LAYOUT_DIRECTION_RTL);
    for (final int mins : new int[]{5, 10, 15, 20, 30}) {
      Button b = Ui.btn(this, String.valueOf(mins), sp.getInt("pa_delay", 10) == mins ? T[2] : 0xFFE6DCC3, T[0]);
      b.setOnClickListener(v -> { sp.edit().putInt("pa_delay", mins).apply(); Alarms.scheduleAll(this); build(); });
      chips.addView(b, new LinearLayout.LayoutParams(0, Store.dp(this, 46), 1f));
    }
    pc.addView(chips);

    // ---- quran wird ----
    LinearLayout wc = Ui.card(this, root, "ورد القرآن");
    List<String> times = Alarms.wirdTimes(this);
    wc.addView(Ui.tv(this, "مواعيد التذكير: " + (times.isEmpty() ? "لا يوجد" : join(times)), 14, Store.tx2(this), false));
    Button open = Ui.btn(this, "افتح صفحة الورد", T[1], Color.WHITE);
    open.setOnClickListener(v -> startActivity(new Intent(this, WirdActivity.class)));
    wc.addView(open);
    wc.addView(Ui.tv(this, "من صفحة الورد تختار مواعيد التذكير، وتبدأ منين، وحجم الخط.", 12, Color.GRAY, false));

    // ---- fasting ----
    LinearLayout fc = Ui.card(this, root, "تذكير الصيام");
    Switch fs = new Switch(this);
    fs.setText("تذكير مساءً بالصيام");
    fs.setTextColor(Store.tx(this));
    fs.setChecked(sp.getBoolean("f_on", false));
    fs.setOnCheckedChangeListener((v, on) -> { sp.edit().putBoolean("f_on", on).apply(); Alarms.scheduleAll(this); });
    fc.addView(fs);
    final Button ftime = Ui.btn(this, "", 0xFFE6DCC3, T[0]);
    final Runnable flab = () -> ftime.setText(String.format(java.util.Locale.US, "وقت التذكير: %02d:%02d (اضغط للتغيير)", sp.getInt("f_h", 20), sp.getInt("f_m", 0)));
    flab.run();
    ftime.setOnClickListener(v -> new TimePickerDialog(this, (tp, h, m) -> {
      sp.edit().putInt("f_h", h).putInt("f_m", m).apply();
      flab.run();
      Alarms.scheduleAll(this);
    }, sp.getInt("f_h", 20), sp.getInt("f_m", 0), true).show());
    fc.addView(ftime);
    Calendar nowCal = Calendar.getInstance();
    int[] todayHijri = HijriDate.toHijri(nowCal.get(Calendar.YEAR), nowCal.get(Calendar.MONTH) + 1, nowCal.get(Calendar.DAY_OF_MONTH));
    fc.addView(Ui.tv(this, "ينبّهك بالاثنين والخميس والأيام البيض (13-15) وعرفة وعاشوراء. النهارده " + HijriDate.label(todayHijri)
        + ". التاريخ الهجري محسوب حسابيًا، وممكن يختلف يوم عن الرؤية، فاتأكد من تقويم بلدك.", 12, Color.GRAY, false));

    // ---- quiet mode ----
    LinearLayout qc = Ui.card(this, root, "وضع الهدوء");
    Switch qs = new Switch(this);
    qs.setText("إيقاف النوافذ والإشعارات في وقت محدد");
    qs.setTextColor(Store.tx(this));
    qs.setChecked(sp.getBoolean("q_on", false));
    qs.setOnCheckedChangeListener((v, on) -> { sp.edit().putBoolean("q_on", on).apply(); build(); });
    qc.addView(qs);
    qc.addView(timeRow("الفترة الأولى", "q1s", "q1e", 22 * 60, 6 * 60));
    qc.addView(timeRow("الفترة الثانية", "q2s", "q2e", 13 * 60, 15 * 60));
    Button clear2 = Ui.btn(this, "تعطيل الفترة الثانية", 0xFFE6DCC3, T[0]);
    clear2.setOnClickListener(v -> { sp.edit().putInt("q2s", 0).putInt("q2e", 0).apply(); build(); });
    qc.addView(clear2);
    qc.addView(Ui.tv(this, "في وضع الهدوء مفيش نافذة أذكار ولا إشعارات. لو الفترة بتعدّي منتصف الليل (زي 22:00 لـ 06:00) بيتفهم صح.", 12, Color.GRAY, false));

    // ---- daily azkar reminders (existing) ----
    LinearLayout c = Ui.card(this, root, "تذكير بالأذكار (إشعار)");
    c.addView(Ui.tv(this, "إشعار يومي يفتح القسم المناسب.", 12, Color.GRAY, false));
    for (int k = 0; k < 3; k++) {
      final int kk = k;
      final String key = Remind.KEYS[k];
      Switch sw = new Switch(this);
      sw.setText(Remind.NAMES[k]);
      sw.setTextColor(Store.tx(this));
      sw.setChecked(sp.getBoolean(key + "_on", false));
      final Button tb = Ui.btn(this, "", 0xFFE6DCC3, T[0]);
      final Runnable lab = () -> tb.setText(String.format(java.util.Locale.US, "الوقت: %02d:%02d (اضغط للتغيير)", sp.getInt(key + "_h", Remind.DEF_H[kk]), sp.getInt(key + "_m", Remind.DEF_M[kk])));
      lab.run();
      sw.setOnCheckedChangeListener((v, on) -> { sp.edit().putBoolean(key + "_on", on).apply(); Remind.schedule(this); });
      tb.setOnClickListener(v -> new TimePickerDialog(this, (tp, h, m) -> {
        sp.edit().putInt(key + "_h", h).putInt(key + "_m", m).apply();
        lab.run();
        Remind.schedule(this);
      }, sp.getInt(key + "_h", Remind.DEF_H[kk]), sp.getInt(key + "_m", Remind.DEF_M[kk]), true).show());
      c.addView(sw);
      c.addView(tb);
    }
    Ui.tint(root, this);
  }

  private LinearLayout timeRow(String label, final String startKey, final String endKey, int defStart, int defEnd) {
    LinearLayout row = new LinearLayout(this);
    row.setGravity(android.view.Gravity.CENTER_VERTICAL);
    final Button from = Ui.btn(this, "", 0xFFE6DCC3, Store.tx(this));
    final Button to = Ui.btn(this, "", 0xFFE6DCC3, Store.tx(this));
    final Runnable lab = () -> {
      from.setText("من " + QuietHours.fmt(sp.getInt(startKey, defStart)));
      to.setText("إلى " + QuietHours.fmt(sp.getInt(endKey, defEnd)));
    };
    lab.run();
    from.setOnClickListener(v -> pick(sp.getInt(startKey, defStart), m -> { sp.edit().putInt(startKey, m).apply(); lab.run(); }));
    to.setOnClickListener(v -> pick(sp.getInt(endKey, defEnd), m -> { sp.edit().putInt(endKey, m).apply(); lab.run(); }));
    row.addView(from, new LinearLayout.LayoutParams(0, Store.dp(this, 50), 1f));
    row.addView(to, new LinearLayout.LayoutParams(0, Store.dp(this, 50), 1f));
    return row;
  }

  private interface Pick { void on(int minutes); }

  private void pick(int cur, final Pick p) {
    new TimePickerDialog(this, (tp, h, m) -> p.on(h * 60 + m), cur / 60, cur % 60, true).show();
  }

  private static String join(List<String> l) {
    StringBuilder b = new StringBuilder();
    for (String s : l) { if (b.length() > 0) b.append(" • "); b.append(s); }
    return b.toString();
  }
}
