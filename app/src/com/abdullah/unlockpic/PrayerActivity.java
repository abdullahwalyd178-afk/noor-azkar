package com.abdullah.unlockpic;
import android.app.Activity;
import android.content.*;
import android.graphics.*;
import android.os.Bundle;
import android.text.InputType;
import android.view.Gravity;
import android.widget.*;
import android.os.Handler;
import android.os.Looper;
public class PrayerActivity extends Activity {
  private final Handler countdownHandler = new Handler(Looper.getMainLooper());
  private TextView countdownView;
  private TextView nextNameView;
  private TextView ringLabelView;
  private RingView nextProgress;
  private final Runnable countdownTick = new Runnable() {
    public void run() { updateCountdown(); countdownHandler.postDelayed(this, 1000L); }
  };
  protected void onCreate(Bundle b) { super.onCreate(b); build(); }
  protected void onResume() { super.onResume(); countdownHandler.removeCallbacks(countdownTick); countdownHandler.post(countdownTick); }
  protected void onPause() { countdownHandler.removeCallbacks(countdownTick); super.onPause(); }

  /** The ring has two states (agreed design): count-UP green for 45 minutes after the adhan,
   * then countdown gold until the next prayer. */
  private static final long COUNT_UP_MS = 45L * 60L * 1000L;
  private static final int GREEN = 0xFF2E9E5B;
  private static final int GOLD = 0xFFE8A93D;

  /** Converts Western digits (0-9) in `s` to Arabic-Indic digits (٠-٩); other chars unchanged. */
  private static String toArabicIndic(String s) {
    StringBuilder sb = new StringBuilder(s.length());
    for (int i = 0; i < s.length(); i++) {
      char ch = s.charAt(i);
      if (ch >= '0' && ch <= '9') sb.append((char) ('\u0660' + (ch - '0')));
      else sb.append(ch);
    }
    return sb.toString();
  }

  private void updateCountdown() {
    if (countdownView == null) return;
    PrayerCalc.Next next = PrayerTimes.next(this);
    if (next == null) {
      countdownView.setText("--:--:--");
      if (nextNameView != null) nextNameView.setText("مواقيت الصلاة");
      return;
    }
    long now = System.currentTimeMillis();
    long prev = previousMillis(next);
    int curIdx = currentIndex(next);
    if (prev > 0 && now >= prev && now - prev < COUNT_UP_MS) {
      // count-up: the current prayer rang less than 45 minutes ago
      long el = now - prev;
      long minutes = el / 60000L, hours = minutes / 60L;
      minutes %= 60;
      countdownView.setText(toArabicIndic(String.format(java.util.Locale.US, "+%02d:%02d", hours, minutes)));
      if (nextNameView != null) {
        nextNameView.setText(PrayerTimes.NAMES[curIdx] + " — الآن");
        nextNameView.setTextColor(GREEN);
      }
      if (ringLabelView != null) ringLabelView.setText("من الأذان – بعد ٤٥ دقيقة يبدأ العد التنازلي");
      if (nextProgress != null) {
        nextProgress.setArcColor(GREEN);
        nextProgress.setProgress((int) Math.min(100, el * 100 / COUNT_UP_MS));
      }
      return;
    }
    long ms = Math.max(0L, next.millis - now);
    long seconds = ms / 1000L;
    long hours = seconds / 3600L, minutes = (seconds % 3600L) / 60L, secs = seconds % 60L;
    countdownView.setText(toArabicIndic(String.format(java.util.Locale.US, "-%02d:%02d:%02d", hours, minutes, secs)));
    if (nextNameView != null) {
      nextNameView.setText(PrayerTimes.NAMES[next.index] + (next.tomorrow ? " (غدًا)" : ""));
      nextNameView.setTextColor(Store.dark(this) ? Store.theme(this)[2] : Store.theme(this)[1]);
    }
    if (ringLabelView != null) ringLabelView.setText("متبقي على موعد الصلاة");
    if (nextProgress != null) {
      nextProgress.setArcColor(GOLD);
      if (prev > 0 && next.millis > prev) {
        int pct = (int) Math.max(0, Math.min(100, (now - prev) * 100 / (next.millis - prev)));
        nextProgress.setProgress(pct);
      }
    }
  }

  /** Absolute time of the prayer that comes before `next`, or -1 when it cannot be computed. */
  private long previousMillis(PrayerCalc.Next next) {
    int day = next.tomorrow ? 1 : 0;
    for (int i = next.index - 1; i >= 0; i--) {
      if (i == 1) continue; // sunrise is not one of the five prayers
      long m = PrayerTimes.millisFor(this, day, i);
      if (m > 0) return m;
    }
    return PrayerTimes.millisFor(this, day - 1, 5); // before Fajr: yesterday's Isha
  }

  /** Index of the prayer that comes before `next` (sunrise skipped); 5 (Isha) before Fajr. */
  private int currentIndex(PrayerCalc.Next next) {
    for (int i = next.index - 1; i >= 0; i--) {
      if (i == 1) continue;
      return i;
    }
    return 5;
  }

  /** Formats an absolute time as the app's h:mm ص/م string, in the prayer timezone. */
  private String fmtMillis(long ms) {
    java.util.Calendar c = java.util.Calendar.getInstance(java.util.TimeZone.getTimeZone(PrayerTimes.zone(this)));
    c.setTimeInMillis(ms);
    return PrayerTimes.fmt(c.get(java.util.Calendar.HOUR_OF_DAY) + c.get(java.util.Calendar.MINUTE) / 60.0);
  }

  private void build() {
    final SharedPreferences sp = Store.p(this);
    LinearLayout root = Ui.page(this, "مواقيت الصلاة", 3);
    PrayerCalc.Result res = PrayerTimes.today(this);
    double[] t = res.t;
    PrayerCalc.Next pnx = PrayerTimes.next(this);
    int nx = pnx == null ? -1 : pnx.index; // sunrise is never "next"; after Isha it is tomorrow's Fajr
    int cur = pnx == null ? -1 : currentIndex(pnx);
    // ---- date header: weekday + Hijri (arithmetic calendar) + Gregorian + city ----
    java.util.Calendar cal = java.util.Calendar.getInstance();
    int[] hij = HijriDate.toHijri(cal.get(java.util.Calendar.YEAR), cal.get(java.util.Calendar.MONTH) + 1, cal.get(java.util.Calendar.DAY_OF_MONTH));
    String[] wd = {"الأحد", "الاثنين", "الثلاثاء", "الأربعاء", "الخميس", "الجمعة", "السبت"};
    String[] am = {"يناير", "فبراير", "مارس", "أبريل", "مايو", "يونيو", "يوليو", "أغسطس", "سبتمبر", "أكتوبر", "نوفمبر", "ديسمبر"};
    String where = sp.getBoolean("pcustom", false)
        ? (sp.getString("pname", "").length() > 0 ? sp.getString("pname", "") : "إحداثيات يدوية")
        : PrayerTimes.CITY[PrayerTimes.cityIndex(this)];
    TextView dateView = Ui.tv(this, wd[cal.get(java.util.Calendar.DAY_OF_WEEK) - 1] + "، " + HijriDate.label(hij)
        + "  •  " + cal.get(java.util.Calendar.DAY_OF_MONTH) + " " + am[cal.get(java.util.Calendar.MONTH)] + " " + cal.get(java.util.Calendar.YEAR)
        + "  •  " + where, 15, Store.tx2(this), true);
    dateView.setGravity(Gravity.CENTER);
    dateView.setPadding(Store.dp(this, 16), Store.dp(this, 10), Store.dp(this, 16), 0);
    root.addView(dateView);
    TextView hijNote = Ui.tv(this, "التاريخ الهجري حسابي تقريبي، وقد يختلف يومًا عن الرؤية.", 11, Color.GRAY, false);
    hijNote.setGravity(Gravity.CENTER);
    hijNote.setPadding(Store.dp(this, 16), Store.dp(this, 2), Store.dp(this, 16), 0);
    root.addView(hijNote);
    LinearLayout nextCard = Ui.card(this, root, "الصلاة القادمة");
    int ringCol = Store.dark(this) ? Store.theme(this)[2] : Store.theme(this)[1];
    nextNameView = Ui.tv(this, "—", 26, ringCol, true);
    nextNameView.setGravity(Gravity.CENTER);
    nextCard.addView(nextNameView);
    nextProgress = new RingView(this, Store.dark(this) ? 0x33FFFFFF : 0x22000000, GOLD);
    FrameLayout ringBox = new FrameLayout(this);
    ringBox.addView(nextProgress, new FrameLayout.LayoutParams(-1, -1));
    LinearLayout inner = new LinearLayout(this);
    inner.setOrientation(LinearLayout.VERTICAL);
    inner.setGravity(Gravity.CENTER);
    countdownView = Ui.tv(this, "--:--:--", 34, Store.tx(this), true);
    countdownView.setGravity(Gravity.CENTER);
    inner.addView(countdownView);
    ringLabelView = Ui.tv(this, "متبقي على موعد الصلاة", 12, Color.GRAY, false);
    ringLabelView.setGravity(Gravity.CENTER);
    inner.addView(ringLabelView);
    ringBox.addView(inner, new FrameLayout.LayoutParams(-1, -1));
    LinearLayout.LayoutParams rl = new LinearLayout.LayoutParams(Store.dp(this, 230), Store.dp(this, 230));
    rl.gravity = Gravity.CENTER_HORIZONTAL;
    rl.topMargin = Store.dp(this, 8);
    rl.bottomMargin = Store.dp(this, 6);
    nextCard.addView(ringBox, rl);
    // ---- sunrise / sunset chips ----
    LinearLayout sun = new LinearLayout(this);
    sun.setGravity(Gravity.CENTER);
    TextView sr = Ui.tv(this, "🌅 الشروق " + PrayerTimes.fmt(t[1]), 14, Store.tx(this), true);
    sr.setBackground(Store.box(Store.cardBg(this), 16, this, Store.dark(this) ? 0xFF394354 : 0xFFE8E5DC, 1));
    sr.setPadding(Store.dp(this, 14), Store.dp(this, 8), Store.dp(this, 14), Store.dp(this, 8));
    TextView ss = Ui.tv(this, "🌇 الغروب " + PrayerTimes.fmt(t[4]), 14, Store.tx(this), true);
    ss.setBackground(Store.box(Store.cardBg(this), 16, this, Store.dark(this) ? 0xFF394354 : 0xFFE8E5DC, 1));
    ss.setPadding(Store.dp(this, 14), Store.dp(this, 8), Store.dp(this, 14), Store.dp(this, 8));
    LinearLayout.LayoutParams srl = new LinearLayout.LayoutParams(-2, -2);
    srl.setMargins(Store.dp(this, 6), Store.dp(this, 2), Store.dp(this, 6), Store.dp(this, 2));
    sun.addView(sr, srl);
    sun.addView(ss, srl);
    root.addView(sun);
    LinearLayout c = Ui.card(this, root, "اليوم - " + where);
    for (int i = 0; i < 6; i++) {
      if (i == 1) continue; // sunrise is a chip above, not a ranged row
      // each prayer is valid until the next one starts (Isha until tomorrow's Fajr)
      String end = (i == 5) ? fmtMillis(PrayerTimes.millisFor(this, 1, 0)) : PrayerTimes.fmt(t[i + 1]);
      boolean isCur = i == cur, isNx = i == nx;
      TextView r = Ui.tv(this, PrayerTimes.NAMES[i] + "      " + PrayerTimes.fmt(t[i]) + " – " + end + (isNx ? (pnx.tomorrow ? "   ◂ التالية (غدًا)" : "   ◂ التالية") : "") + (res.flag[i] == PrayerCalc.F_ADJUSTED ? "  *" : ""), 19, isCur ? GREEN : (isNx ? (Store.dark(this) ? Store.theme(this)[2] : Store.theme(this)[1]) : Store.tx(this)), isCur || isNx);
      r.setPadding(Store.dp(this, 10), Store.dp(this, 8), Store.dp(this, 10), Store.dp(this, 8));
      if (isCur) r.setBackground(Store.box(Store.dark(this) ? 0xFF1E3A2A : 0xFFEAF3E8, 12, this, GREEN, 1));
      c.addView(r);
    }
    boolean cust = sp.getBoolean("pcustom", false);
    String note = "حساب فلكي بدون إنترنت. الطريقة: " + PrayerCalc.METHOD_NAMES[PrayerTimes.method(this)] + "؛ المنطقة الزمنية: " + PrayerTimes.zone(this) + (cust ? (sp.getString("pzone", "").length() > 0 ? " (مدينة من قاعدة بيانات صلاتك)" : " (إحداثيات يدوية: منطقة الجهاز)") : "")
      + ". قد تختلف عن التقويم الرسمي بدقيقة أو اثنتين؛ تحقق من التقويم المحلي."
      + (hasAdj(res) ? " * الوقت معدّل بطريقة خطوط العرض العالية (حسب الليل)." : "")
      + (hasUndef(res) ? " «غير متاح»: الوقت غير موجود فلكيًا في هذا المكان والتاريخ." : "");
    c.addView(Ui.tv(this, note, 11, Color.GRAY, false));
    LinearLayout gc = Ui.card(this, root, "موقعي (GPS)");
    gc.addView(Ui.tv(this, "يحدد الموقع من الجهاز ويحسب المواقيت عليه. الحساب كله على الجهاز، مفيش إنترنت. الطريقة تتحدد تلقائيًا حسب البلد وتقدر تغيّرها تحت.", 12, Color.GRAY, false));
    final TextView gstat = Ui.tv(this, "", 13, Store.tx2(this), false);
    Button gb = Ui.btn(this, "📍 استخدم موقعي الحالي", Store.theme(this)[2], Store.theme(this)[0]);
    gb.setOnClickListener(v -> {
      if (!LocFix.granted(this)) { LocFix.request(this); gstat.setText("اسمح بالوصول للموقع، وبعدها اضغط الزر تاني."); return; }
      gstat.setText("بجيب الموقع...");
      LocFix.get(this, new LocFix.Callback() {
        public void onLocation(double la, double lo, float acc, String src) {
          sp.edit().putLong("plat", Double.doubleToLongBits(la)).putLong("plng", Double.doubleToLongBits(lo))
              .putBoolean("pcustom", true).putInt("pmethod", -1).apply();
          Toast.makeText(PrayerActivity.this, "تم تحديد الموقع (" + src + "، دقة ±" + Math.round(acc) + " متر)", Toast.LENGTH_SHORT).show();
          Geo.resolve(PrayerActivity.this, la, lo, (name, online) -> {
            sp.edit().putString("pname", name).putBoolean("pname_online", online).apply();
            Toast.makeText(PrayerActivity.this, "موقعك: " + name + (online ? "" : " (من غير إنترنت)"), Toast.LENGTH_LONG).show();
            build();
          });
        }
        public void onError(String msg) { gstat.setText(msg); }
      });
    });
    gc.addView(gb);
    gc.addView(gstat);
    LinearLayout mc = Ui.card(this, root, "طريقة الحساب");
    String[] mn = {"تلقائي (حسب المدينة)", PrayerCalc.METHOD_NAMES[0], PrayerCalc.METHOD_NAMES[1], PrayerCalc.METHOD_NAMES[2]};
    for (int i = 0; i < mn.length; i++) {
      final int mv = i - 1;
      Button mb = Ui.btn(this, mn[i] + (sp.getInt("pmethod", -1) == mv ? "  ✓" : ""), Store.dark(this) ? 0xFF343B4D : 0xFFE6DCC3, Store.tx(this));
      mb.setOnClickListener(v -> { sp.edit().putInt("pmethod", mv).apply(); root_rebuild(); });
      mc.addView(mb);
    }
    LinearLayout cc = Ui.card(this, root, "اختر المدينة");
    for (int i = 0; i < PrayerTimes.CITY.length; i++) {
      final int kk = i;
      Button bt = Ui.btn(this, PrayerTimes.CITY[i] + (!sp.getBoolean("pcustom", false) && sp.getInt("city", 0) == i ? "  ✓" : ""), Store.dark(this) ? 0xFF343B4D : 0xFFE6DCC3, Store.tx(this));
      bt.setOnClickListener(v -> { sp.edit().putInt("city", kk).putBoolean("pcustom", false).apply(); root_rebuild(); });
      cc.addView(bt);
    }
    // ---- search the Salatuk city database (218,034 cities, offline) ----
    LinearLayout sc = Ui.card(this, root, "بحث في مدن العالم (صلاتك)");
    sc.addView(Ui.tv(this, "بحث في قاعدة بيانات صلاتك (218 ألف مدينة) بالعربي أو الإنجليزي. اختيار مدينة يحدد الإحداثيات والمنطقة الزمنية وطريقة الحساب تلقائيًا.", 12, Color.GRAY, false));
    final EditText sq = new EditText(this);
    sq.setHint("اكتب اسم المدينة، مثل: الجيزة أو Cairo");
    sc.addView(sq);
    final TextView sstat = Ui.tv(this, "", 13, Store.tx2(this), false);
    final LinearLayout sres = new LinearLayout(this);
    sres.setOrientation(LinearLayout.VERTICAL);
    Button sb = Ui.btn(this, "بحث", Store.theme(this)[2], Store.theme(this)[0]);
    sb.setOnClickListener(v -> {
      final String q = sq.getText().toString().trim();
      if (q.length() < 2) { sstat.setText("اكتب حرفين على الأقل."); return; }
      sstat.setText("ببحث...");
      sres.removeAllViews();
      new Thread(new Runnable() {
        public void run() {
          final java.util.List<SalatukDb.City> found = SalatukDb.search(PrayerActivity.this, q, 8);
          runOnUiThread(new Runnable() {
            public void run() {
              if (found.isEmpty()) {
                sstat.setText(SalatukDb.bundled(PrayerActivity.this)
                    ? "مفيش نتيجة مطابقة."
                    : "البحث في قاعدة المدن مش متاح. استخدم قائمة المدن أو الإحداثيات اليدوية.");
                return;
              }
              sstat.setText("اختار المدينة:");
              for (final SalatukDb.City city : found) {
                Button rb = Ui.btn(PrayerActivity.this, city.displayName(), Store.dark(PrayerActivity.this) ? 0xFF343B4D : 0xFFE6DCC3, Store.tx(PrayerActivity.this));
                rb.setOnClickListener(v2 -> {
                  sp.edit().putLong("plat", Double.doubleToLongBits(city.lat)).putLong("plng", Double.doubleToLongBits(city.lng))
                      .putBoolean("pcustom", true).putString("pname", city.displayName())
                      .putString("pzone", city.timezone).putInt("pmethod", SalatukDb.mapMethod(city.calcMethod)).apply();
                  Alarms.scheduleAll(PrayerActivity.this);
                  PrayerCountdownService.ensureRunning(PrayerActivity.this);
                  Toast.makeText(PrayerActivity.this, "تم اختيار " + city.displayName(), Toast.LENGTH_SHORT).show();
                  root_rebuild();
                });
                sres.addView(rb);
              }
            }
          });
        }
      }).start();
    });
    sc.addView(sb);
    sc.addView(sstat);
    sc.addView(sres);
    LinearLayout cu = Ui.card(this, root, "إحداثيات يدوية");
    final EditText la = new EditText(this), lo = new EditText(this);
    la.setHint("خط العرض مثل 30.01"); lo.setHint("خط الطول مثل 31.20");
    la.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL | InputType.TYPE_NUMBER_FLAG_SIGNED);
    lo.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL | InputType.TYPE_NUMBER_FLAG_SIGNED);
    cu.addView(la); cu.addView(lo);
    Button sv = Ui.btn(this, "استخدم هذه الإحداثيات", Store.theme(this)[2], Store.theme(this)[0]);
    sv.setOnClickListener(v -> { try {
      double a = Double.parseDouble(la.getText().toString().trim()), o = Double.parseDouble(lo.getText().toString().trim());
      if (Double.isNaN(a) || Double.isInfinite(a) || Double.isNaN(o) || Double.isInfinite(o) || a < -90 || a > 90 || o < -180 || o > 180) throw new Exception();
      sp.edit().putLong("plat", Double.doubleToLongBits(a)).putLong("plng", Double.doubleToLongBits(o)).putBoolean("pcustom", true).apply(); root_rebuild();
    } catch (Exception e) { Toast.makeText(this, "أرقام غير صحيحة (العرض من -90 إلى 90 والطول من -180 إلى 180)", Toast.LENGTH_SHORT).show(); } });
    cu.addView(sv);
    // ---- adhan + persistent countdown ----
    LinearLayout ac = Ui.card(this, root, "الأذان والعدّاد");
    ac.addView(Ui.tv(this, "الأذان يشتغل على صوت المنبّه، فبيسمع حتى لو التليفون صامت. ملاحظات مهمة: «عدم الإزعاج» ممكن يكتمه إلا لو سمحت للتطبيق كاستثناء، والبطارية ممكن تأخره على بعض الأجهزة — راجع إعدادات عدم الإزعاج والبطارية.", 12, Color.GRAY, false));
    Button ab = Ui.btn(this, "الأذان عند كل صلاة  " + (sp.getBoolean("adhan_on", true) ? "✓" : "✗"), Store.dark(this) ? 0xFF343B4D : 0xFFE6DCC3, Store.tx(this));
    ab.setOnClickListener(v -> { sp.edit().putBoolean("adhan_on", !sp.getBoolean("adhan_on", true)).apply(); Alarms.scheduleAll(PrayerActivity.this); root_rebuild(); });
    ac.addView(ab);
    ac.addView(Ui.tv(this, "صوت الأذان:", 13, Store.tx2(this), false));
    for (int si = 0; si < AdhanPlan.STYLES.length; si++) {
      final String st = AdhanPlan.STYLES[si];
      Button stb = Ui.btn(this, AdhanPlan.STYLE_NAMES_AR[si] + (sp.getString("adhan_style", AdhanPlan.DEFAULT_STYLE).equals(st) ? "  ✓" : ""), Store.dark(this) ? 0xFF343B4D : 0xFFE6DCC3, Store.tx(this));
      stb.setOnClickListener(v -> { sp.edit().putString("adhan_style", st).apply(); root_rebuild(); });
      ac.addView(stb);
    }
    ac.addView(Ui.tv(this, "المؤذن:", 13, Store.tx2(this), false));
    for (int vi = 1; vi <= 2; vi++) {
      final int vv = vi;
      Button vb = Ui.btn(this, "المؤذن " + vi + (sp.getInt("adhan_voice", 1) == vi ? "  ✓" : ""), Store.dark(this) ? 0xFF343B4D : 0xFFE6DCC3, Store.tx(this));
      vb.setOnClickListener(v -> { sp.edit().putInt("adhan_voice", vv).apply(); root_rebuild(); });
      ac.addView(vb);
    }
    Button cb = Ui.btn(this, "إشعار العدّاد الثابت  " + (sp.getBoolean("countdown_on", true) ? "✓" : "✗"), Store.dark(this) ? 0xFF343B4D : 0xFFE6DCC3, Store.tx(this));
    cb.setOnClickListener(v -> {
      boolean on = !sp.getBoolean("countdown_on", true);
      sp.edit().putBoolean("countdown_on", on).apply();
      if (on) PrayerCountdownService.ensureRunning(PrayerActivity.this); else PrayerCountdownService.stop(PrayerActivity.this);
      root_rebuild();
    });
    ac.addView(cb);
    Ui.tint(root, this);
  }
  private static boolean hasAdj(PrayerCalc.Result r) { for (int f : r.flag) if (f == PrayerCalc.F_ADJUSTED) return true; return false; }
  private static boolean hasUndef(PrayerCalc.Result r) { for (int f : r.flag) if (f == PrayerCalc.F_UNDEFINED) return true; return false; }
  private void root_rebuild() { build(); }
  public void onRequestPermissionsResult(int req, String[] perms, int[] res) {
    super.onRequestPermissionsResult(req, perms, res);
    if (req == LocFix.REQ) Toast.makeText(this, LocFix.granted(this) ? "تم السماح بالموقع، اضغط زر الموقع." : "لم يُسمح بالموقع، تقدر تحدد المدينة يدويًا.", Toast.LENGTH_LONG).show();
  }
}
