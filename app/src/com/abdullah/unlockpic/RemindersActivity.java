package com.abdullah.unlockpic;

import android.app.Activity;
import android.app.TimePickerDialog;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.net.Uri;
import android.os.Bundle;
import android.provider.Settings;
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
    LinearLayout root = Ui.page(this, null, -1);
    SettingsActivity.banner(this, root, "الصلاة والأذان والتذكيرات", "الأذان وشاشته الكاملة وتذكيرات الصلاة", true);
    try {
      android.app.NotificationManager nmm = getSystemService(android.app.NotificationManager.class);
      if (android.os.Build.VERSION.SDK_INT >= 33 && checkSelfPermission("android.permission.POST_NOTIFICATIONS") != android.content.pm.PackageManager.PERMISSION_GRANTED)
        requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"}, 11);
      if (nmm != null && !nmm.areNotificationsEnabled())
        root.addView(Ui.tv(this, "⚠ الإشعارات مغلقة لهذا التطبيق، فلن تظهر التذكيرات. فعّلها من إعدادات الهاتف.", 14, 0xFFC0392B, true));
    } catch (Throwable e) { }
    root.addView(Ui.tv(this, "كل التذكيرات تتحدد على الجهاز بدون إنترنت. التذكيرات العادية توقيتها غير دقيق: ممكن تتأخر دقائق بسبب توفير البطارية (Doze). إشعارات الصلوات والأذان منبّهات دقيقة بتشتغل في وقتها.", 12, Color.GRAY, false));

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
      s.setChecked(sp.getBoolean("pa_" + Alarms.PRAYER_KEYS[i], true));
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

    // ---- adhan ----
    // The adhan settings live here, with the prayer toggles: the adhan sounds only for a prayer
    // whose notification (pn_<prayer>) is on, and only while the adhan switch below is on.
    // See docs/ADHAN.md. The Settings hub ("الصلاة والأذان") opens this screen.
    LinearLayout ac = Ui.card(this, root, "الأذان");
    ac.addView(Ui.tv(this, "الأذان يشتغل على صوت المنبّه، فبيسمع حتى لو التليفون صامت، وبيتجاهل وضع الهدوء. لازم يكون إشعار الصلاة نفسها شغّال فوق، وإلا مش هيتأذن لها.", 12, Color.GRAY, false));
    Switch ad = new Switch(this);
    ad.setText("الأذان عند كل صلاة");
    ad.setTextColor(Store.tx(this));
    ad.setChecked(sp.getBoolean("adhan_on", true));
    ad.setOnCheckedChangeListener((v, on) -> { sp.edit().putBoolean("adhan_on", on).apply(); Alarms.scheduleAll(this); });
    ac.addView(ad);
    Switch fsc = new Switch(this);
    fsc.setText("شاشة الأذان بكامل الشاشة");
    fsc.setTextColor(Store.tx(this));
    fsc.setChecked(sp.getBoolean("adhan_fullscreen", true));
    fsc.setOnCheckedChangeListener((v, on) -> sp.edit().putBoolean("adhan_fullscreen", on).apply());
    ac.addView(fsc);
    ac.addView(Ui.tv(this, "لما الأذان يبدأ، الصفحة دي تفتح لوحدها فوق قفل الشاشة: اسم الصلاة، وقتها، عدّاد الإقامة، وزرار إيقاف. لو التليفون رفض يفتحها (إعدادات أندرويد بتمنع الشاشات الكاملة لتطبيقات مش المنبّه)، الأذان هيشتغل والإشعار هيفضل موجود وتقدر تفتح منه.", 12, Color.GRAY, false));
    Switch flip = new Switch(this);
    flip.setText("إسكات الأذان بقلب الموبايل على وشه");
    flip.setTextColor(Store.tx(this));
    flip.setChecked(sp.getBoolean("flip_silence", true));
    flip.setOnCheckedChangeListener((v, on) -> sp.edit().putBoolean("flip_silence", on).apply());
    ac.addView(flip);
    ac.addView(Ui.tv(this, "لو شغّلت الخيار ده، وهو شغّال افتراضيًا: وأنت بتسمع الأذان، اقلب الموبايل على وشه على سطح مستوي فيسكت.", 12, Color.GRAY, false));
    ac.addView(Ui.tv(this, "صوت الأذان:", 13, Store.tx2(this), false));
    for (int si = 0; si < AdhanPlan.STYLES.length; si++) {
      final String st = AdhanPlan.STYLES[si];
      Button stb = Ui.btn(this, AdhanPlan.STYLE_NAMES_AR[si] + (AdhanPlan.styleOrDefault(sp.getString("adhan_style", AdhanPlan.DEFAULT_STYLE)).equals(st) ? "  ✓" : ""), Store.dark(this) ? 0xFF343B4D : 0xFFE6DCC3, Store.tx(this));
      stb.setOnClickListener(v -> { sp.edit().putString("adhan_style", st).apply(); build(); });
      ac.addView(stb);
    }
    ac.addView(Ui.tv(this, "المؤذن:", 13, Store.tx2(this), false));
    for (int vi = 1; vi <= 2; vi++) {
      final int vv = vi;
      Button vb = Ui.btn(this, "المؤذن " + vi + (sp.getInt("adhan_voice", AdhanPlan.DEFAULT_VOICE) == vi ? "  ✓" : ""), Store.dark(this) ? 0xFF343B4D : 0xFFE6DCC3, Store.tx(this));
      vb.setOnClickListener(v -> { sp.edit().putInt("adhan_voice", vv).apply(); build(); });
      ac.addView(vb);
    }
    ac.addView(Ui.tv(this, "عشان الأذان يشتغل في وقته: «عدم الإزعاج» ممكن يكتم صوت المنبّه إلا لو سمحت للتطبيق كاستثناء، وتحسين البطارية ممكن يأخر المنبّهات الدقيقة على بعض الأجهزة، ولازم إذن المنبّه الدقيق وإذن العرض بملء الشاشة (أندرويد 14+) يكونوا مسموحين.", 12, Color.GRAY, false));
    Button dnd = Ui.btn(this, "استثناء «عدم الإزعاج»", 0xFFE6DCC3, T[0]);
    dnd.setOnClickListener(v -> { try { startActivity(new Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS)); } catch (Throwable e) { openAppDetails(); } });
    ac.addView(dnd);
    Button bat = Ui.btn(this, "إلغاء تحسين البطارية للتطبيق", 0xFFE6DCC3, T[0]);
    bat.setOnClickListener(v -> { try { startActivity(new Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, Uri.parse("package:" + getPackageName()))); } catch (Throwable e) { openAppDetails(); } });
    ac.addView(bat);
    Button exact = Ui.btn(this, "السماح بالمنبّهات الدقيقة", 0xFFE6DCC3, T[0]);
    exact.setOnClickListener(v -> { try {
      // Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM (API 31); string literal so this still compiles below API 31.
      if (android.os.Build.VERSION.SDK_INT >= 31) startActivity(new Intent("android.settings.REQUEST_SCHEDULE_EXACT_ALARM", Uri.parse("package:" + getPackageName())));
      else openAppDetails();
    } catch (Throwable e) { openAppDetails(); } });
    ac.addView(exact);
    Button fsi = Ui.btn(this, "السماح بالعرض بملء الشاشة", 0xFFE6DCC3, T[0]);
    fsi.setOnClickListener(v -> { try {
      // Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT (API 34); string literal so this still compiles below API 34.
      if (android.os.Build.VERSION.SDK_INT >= 34) startActivity(new Intent("android.settings.MANAGE_APP_USE_FULL_SCREEN_INTENT", Uri.parse("package:" + getPackageName())));
      else openAppDetails();
    } catch (Throwable e) { openAppDetails(); } });
    ac.addView(fsi);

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
    fs.setChecked(sp.getBoolean("f_on", true));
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

    // ---- Surat al-Kahf (Friday) ----
    LinearLayout kc = Ui.card(this, root, "سورة الكهف يوم الجمعة");
    Switch ks = new Switch(this);
    ks.setText("منبّه سورة الكهف");
    ks.setTextColor(Store.tx(this));
    ks.setChecked(sp.getBoolean("kahf_on", true));
    ks.setOnCheckedChangeListener((v, on) -> { sp.edit().putBoolean("kahf_on", on).apply(); Alarms.scheduleAll(this); });
    kc.addView(ks);
    final Button ktime = Ui.btn(this, "", 0xFFE6DCC3, T[0]);
    final Runnable klab = () -> ktime.setText(String.format(java.util.Locale.US, "أول منبّه: %02d:%02d (اضغط للتغيير)", sp.getInt("kahf_h", 9), sp.getInt("kahf_m", 0)));
    klab.run();
    ktime.setOnClickListener(v -> new TimePickerDialog(this, (tp, h, m) -> {
      sp.edit().putInt("kahf_h", h).putInt("kahf_m", m).apply();
      klab.run();
      Alarms.scheduleAll(this);
    }, sp.getInt("kahf_h", 9), sp.getInt("kahf_m", 0), true).show());
    kc.addView(ktime);
    Button openKahf = Ui.btn(this, "افتح سورة الكهف", T[1], Color.WHITE);
    openKahf.setOnClickListener(v -> startActivity(new Intent(this, KahfActivity.class)));
    kc.addView(openKahf);
    kc.addView(Ui.tv(this, "منبّه حقيقي (setAlarmClock) بيرنّ على قناة المنبّه، يعني بيصوّت حتى لو صوت الإشعارات مقفول، وبيعرض شاشة منبّه بملء الشاشة فيها إيقاف وتأجيل. بيفضل يرنّ كل 3 ساعات يوم الجمعة لحد ما تخلّصها، وآخر تنبيه قبل 9 مساءً.", 12, Color.GRAY, false));

    // ---- alarm style and azkar after prayers ----
    LinearLayout ac2 = Ui.card(this, root, "شكل التنبيه وأذكار بعد الصلاة");
    Switch aa = new Switch(this);
    aa.setText("كل التذكيرات تبقى منبّه حقيقي (صوت المنبّه)");
    aa.setTextColor(Store.tx(this));
    aa.setChecked(sp.getBoolean("alarm_all", true));
    aa.setOnCheckedChangeListener((v, on) -> { sp.edit().putBoolean("alarm_all", on).apply(); Alarms.scheduleAll(this); });
    ac2.addView(aa);
    ac2.addView(Ui.tv(this, "لما يكون مقفول، التذكيرات بتيجي كإشعار عادي (أهدى). لما يتفتح، بتزوّد صوت منبّه على قناة المنبّه.", 12, Color.GRAY, false));
    Switch am = new Switch(this);
    am.setText("أذكار الصباح بعد الفجر");
    am.setTextColor(Store.tx(this));
    am.setChecked(sp.getBoolean("az_morning", true));
    am.setOnCheckedChangeListener((v, on) -> { sp.edit().putBoolean("az_morning", on).apply(); Alarms.scheduleAll(this); });
    ac2.addView(am);
    Switch ae = new Switch(this);
    ae.setText("أذكار المساء بعد العصر");
    ae.setTextColor(Store.tx(this));
    ae.setChecked(sp.getBoolean("az_evening", true));
    ae.setOnCheckedChangeListener((v, on) -> { sp.edit().putBoolean("az_evening", on).apply(); Alarms.scheduleAll(this); });
    ac2.addView(ae);
    ac2.addView(Ui.tv(this, "بعد الصلاة بكام دقيقة؟", 13, Store.tx(this), true));
    LinearLayout azchips = new LinearLayout(this);
    azchips.setLayoutDirection(android.view.View.LAYOUT_DIRECTION_RTL);
    for (final int mins : new int[]{10, 20, 30, 60}) {
      Button b = Ui.btn(this, String.valueOf(mins), sp.getInt("az_delay", 20) == mins ? T[2] : 0xFFE6DCC3, T[0]);
      b.setOnClickListener(v -> { sp.edit().putInt("az_delay", mins).apply(); Alarms.scheduleAll(this); build(); });
      azchips.addView(b, new LinearLayout.LayoutParams(0, Store.dp(this, 46), 1f));
    }
    ac2.addView(azchips);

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

  private void openAppDetails() {
    try { startActivity(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:" + getPackageName()))); } catch (Throwable e) { }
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
