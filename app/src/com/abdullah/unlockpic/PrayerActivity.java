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
  private TextView countLabel;
  private ArcView nextProgress;
  private final Runnable countdownTick = new Runnable() {
    public void run() { updateCountdown(); countdownHandler.postDelayed(this, 1000L); }
  };
  protected void onCreate(Bundle b) { super.onCreate(b); build(); }
  protected void onResume() { super.onResume(); countdownHandler.removeCallbacks(countdownTick); countdownHandler.post(countdownTick); }
  protected void onPause() { countdownHandler.removeCallbacks(countdownTick); super.onPause(); }
  private void updateCountdown() {
    if (countdownView == null) return;
    PrayerCalc.Next next = PrayerTimes.next(this);
    if (next == null) {
      countdownView.setText("--:--:--");
      if (nextNameView != null) nextNameView.setText("مواقيت الصلاة");
      return;
    }
    long now = System.currentTimeMillis();
    int window = Math.max(5, Store.p(this).getInt("after_min", 45));
    long lastAdhan = previousMillis(next);
    boolean countingUp = lastAdhan > 0 && now - lastAdhan <= window * 60000L;
    if (countingUp) {
      // Just after the adhan: count up, with a plus, until the window closes.
      long passed = (now - lastAdhan) / 1000L;
      countdownView.setText("+" + String.format(java.util.Locale.US, "%02d:%02d",
          passed / 60L, passed % 60L));
      countdownView.setTextColor(MushafSkin.GREEN);
      if (countLabel != null) countLabel.setText("من الأذان — بعد " + window + " دقيقة يبدأ العد التنازلي");
    } else {
      long ms = Math.max(0L, next.millis - now);
      long seconds = ms / 1000L;
      long hours = seconds / 3600L, minutes = (seconds % 3600L) / 60L, secs = seconds % 60L;
      countdownView.setText("\u2212" + String.format(java.util.Locale.US, "%02d:%02d:%02d", hours, minutes, secs));
      countdownView.setTextColor(MushafSkin.GOLD2);
      if (countLabel != null) countLabel.setText("متبقي على موعد الصلاة");
    }
    if (nextNameView != null) {
      nextNameView.setText(PrayerTimes.NAMES[next.index] + (next.tomorrow ? " (غدًا)" : ""));
    }
    if (nextProgress != null) {
      long prev = previousMillis(next);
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

  private void build() {
    MushafSkin.apply(this);
    final SharedPreferences sp = Store.p(this);
    LinearLayout root = Ui.page(this, "مواقيت الصلاة", 2);
    PrayerCalc.Result res = PrayerTimes.today(this);
    double[] t = res.t;
    PrayerCalc.Next pnx = PrayerTimes.next(this);
    int nx = pnx == null ? -1 : pnx.index; // sunrise is never "next"; after Isha it is tomorrow's Fajr
    LinearLayout nextCard = Ui.card(this, root, "الصلاة القادمة");
    int ringCol = Store.dark(this) ? Store.theme(this)[2] : Store.theme(this)[1];
    nextNameView = Ui.tv(this, "—", 26, ringCol, true);
    nextNameView.setGravity(Gravity.CENTER);
    nextCard.addView(nextNameView);
    nextProgress = new ArcView(this, Store.dark(this) ? 0x33FFFFFF : 0x22000000, ringCol);
    FrameLayout ringBox = new FrameLayout(this);
    ringBox.addView(nextProgress, new FrameLayout.LayoutParams(-1, -1));
    LinearLayout inner = new LinearLayout(this);
    inner.setOrientation(LinearLayout.VERTICAL);
    inner.setGravity(Gravity.CENTER);
    countdownView = Ui.tv(this, "--:--:--", 34, Store.tx(this), true);
    countdownView.setGravity(Gravity.CENTER);
    inner.addView(countdownView);
    countLabel = Ui.tv(this, "متبقي على موعد الصلاة", 12, Color.GRAY, false);
    countLabel.setGravity(Gravity.CENTER);
    inner.addView(countLabel);
    ringBox.addView(inner, new FrameLayout.LayoutParams(-1, -1));
    LinearLayout.LayoutParams rl = new LinearLayout.LayoutParams(Store.dp(this, 230), Store.dp(this, 230));
    rl.gravity = Gravity.CENTER_HORIZONTAL;
    rl.topMargin = Store.dp(this, 8);
    rl.bottomMargin = Store.dp(this, 6);
    nextCard.addView(ringBox, rl);
    String where = sp.getBoolean("pcustom", false)
        ? (sp.getString("pname", "").length() > 0 ? sp.getString("pname", "") : "إحداثيات يدوية")
        : PrayerTimes.CITY[PrayerTimes.cityIndex(this)];
    LinearLayout c = Ui.card(this, root, "اليوم - " + where);
    for (int i = 0; i < 6; i++) {
      if (i == 1) continue; // sunrise is not one of the five prayers
      LinearLayout row = new LinearLayout(this);
      row.setGravity(Gravity.CENTER_VERTICAL);
      row.setLayoutDirection(android.view.View.LAYOUT_DIRECTION_RTL);
      boolean cur = i == nx;
      row.setBackground(Store.box(cur ? MushafSkin.MINT : 0x00000000, 18, this, 0, 0));
      row.setPadding(Store.dp(this, 10), Store.dp(this, 10), Store.dp(this, 10), Store.dp(this, 10));
      TextView icon = Ui.tv(this, i >= 3 ? "\u263D" : "\u2600", 20, i >= 3 ? MushafSkin.GREEN : MushafSkin.GOLD, false);
      icon.setGravity(Gravity.CENTER);
      row.addView(icon, new LinearLayout.LayoutParams(Store.dp(this, 34), -2));
      LinearLayout col = new LinearLayout(this);
      col.setOrientation(LinearLayout.VERTICAL);
      col.addView(Ui.tv(this, PrayerTimes.NAMES[i], 17, MushafSkin.INK, true));
      int prevIdx = i == 0 ? 5 : i - 1;
      String range = PrayerTimes.fmt(t[prevIdx]) + " — " + PrayerTimes.fmt(t[i])
          + (res.flag[i] == PrayerCalc.F_ADJUSTED ? " *" : "");
      col.addView(Ui.tv(this, range, 12, MushafSkin.MUTED, false));
      LinearLayout.LayoutParams cl = new LinearLayout.LayoutParams(0, -2, 1f);
      cl.setMargins(Store.dp(this, 10), 0, 0, 0);
      row.addView(col, cl);
      TextView at = Ui.tv(this, PrayerTimes.fmt(t[i]), 17, cur ? MushafSkin.GREEN : MushafSkin.INK, true);
      row.addView(at);
      LinearLayout.LayoutParams rl2 = new LinearLayout.LayoutParams(-1, -2);
      rl2.bottomMargin = Store.dp(this, 6);
      c.addView(row, rl2);
    }
    MushafSkin.applyFont(c);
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
    LinearLayout wc = Ui.card(this, root, "عدّاد ما بعد الأذان");
    final int afterNow = sp.getInt("after_min", 45);
    wc.addView(Ui.tv(this, "بعد الأذان يعدّ التطبيق تصاعديًا بعلامة + لمدة " + afterNow
        + " دقيقة، وبعدها يتحول للعد التنازلي بعلامة − للصلاة اللي بعدها.", 12, Color.GRAY, false));
    LinearLayout wrow = new LinearLayout(this);
    wrow.setGravity(Gravity.CENTER_VERTICAL);
    Button wMinus = Ui.btn(this, "− 5", Store.dark(this) ? 0xFF343B4D : 0xFFE6DCC3, Store.tx(this));
    Button wPlus = Ui.btn(this, "+ 5", Store.dark(this) ? 0xFF343B4D : 0xFFE6DCC3, Store.tx(this));
    wMinus.setOnClickListener(v -> {
      sp.edit().putInt("after_min", Math.max(5, sp.getInt("after_min", 45) - 5)).apply();
      root_rebuild();
    });
    wPlus.setOnClickListener(v -> {
      sp.edit().putInt("after_min", Math.min(120, sp.getInt("after_min", 45) + 5)).apply();
      root_rebuild();
    });
    wrow.addView(wMinus, new LinearLayout.LayoutParams(0, -2, 1f));
    wrow.addView(wPlus, new LinearLayout.LayoutParams(0, -2, 1f));
    wc.addView(wrow);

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

  /** The time arc: a half circle with tick marks, the passed part in green and a knob on the next prayer. */
  private static final class ArcView extends android.view.View {
    private final Paint track = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint tick = new Paint(Paint.ANTI_ALIAS_FLAG);
    private int progress = 0;

    ArcView(android.content.Context c, int trackColor, int fillColor) {
      super(c);
      track.setStyle(Paint.Style.STROKE);
      track.setStrokeWidth(Store.dp(c, 8));
      track.setColor(trackColor);
      fill.setStyle(Paint.Style.STROKE);
      fill.setStrokeWidth(Store.dp(c, 8));
      fill.setColor(fillColor);
      tick.setStrokeWidth(Store.dp(c, 1));
      tick.setColor(trackColor);
    }

    void setProgress(int pct) {
      progress = Math.max(0, Math.min(100, pct));
      invalidate();
    }

    @Override protected void onDraw(Canvas cv) {
      float pad = Store.dp(getContext(), 12);
      float r = Math.min(getWidth() / 2f, getHeight()) - pad;
      float cx = getWidth() / 2f, cy = getHeight() - pad;
      RectF box = new RectF(cx - r, cy - r, cx + r, cy + r);
      cv.drawArc(box, 180, 180, false, track);
      cv.drawArc(box, 180, 180f * progress / 100f, false, fill);
      for (int i = 0; i <= 10; i++) {
        double a = Math.toRadians(180 + i * 18);
        float x0 = cx + (r - Store.dp(getContext(), 14)) * (float) Math.cos(a);
        float y0 = cy + (r - Store.dp(getContext(), 14)) * (float) Math.sin(a);
        float x1 = cx + (r + Store.dp(getContext(), 2)) * (float) Math.cos(a);
        float y1 = cy + (r + Store.dp(getContext(), 2)) * (float) Math.sin(a);
        cv.drawLine(x0, y0, x1, y1, tick);
      }
      double pa = Math.toRadians(180 + 1.8 * progress);
      float px = cx + r * (float) Math.cos(pa), py = cy + r * (float) Math.sin(pa);
      Paint knob = new Paint(Paint.ANTI_ALIAS_FLAG);
      knob.setColor(fill.getColor());
      cv.drawCircle(px, py, Store.dp(getContext(), 8), knob);
      knob.setColor(0xFFFFFFFF);
      cv.drawCircle(px, py, Store.dp(getContext(), 3), knob);
    }
  }
}
