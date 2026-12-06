package com.abdullah.unlockpic;
import android.app.Activity;
import android.content.*;
import android.graphics.*;
import android.os.Bundle;
import android.provider.Settings;
import android.view.*;
import android.widget.*;
import org.json.*;
import java.util.Calendar;
public class MainActivity extends Activity {
  static final int[] LEVELS = {20, 45, 90, 240};
  static final String[] LEVEL_NAMES = {"عالي", "متوسط", "منخفض", "نادر"};
  protected void onCreate(Bundle b) {
    super.onCreate(b);
    if (android.os.Build.VERSION.SDK_INT >= 33)
      requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"}, 1);
    autoUpdateCheck();
    try { WirdReminder.schedule(this); } catch (Throwable ignored) { }
    maybeWirdSheet();
  }

  /** The update card appears at most once a day; a failure is silent and simply waits for tomorrow. */
  static final long UPDATE_INTERVAL_MS = 24L * 60L * 60L * 1000L;

  /** Version of a newer release, or 0 when there is nothing to show. */
  private int updateAvailable = 0;

  /** Looks for a newer GitHub release once a day and shows a small card; nothing is downloaded. */
  private void autoUpdateCheck() {
    final SharedPreferences sp = Store.p(this);
    long last = sp.getLong("upd_last", 0L);
    if (System.currentTimeMillis() - last < UPDATE_INTERVAL_MS) {
      int pending = sp.getInt("upd_seen", 0);
      if (pending > Update.localVersionCode(this)) updateAvailable = pending;
      return;
    }
    Update.check(this, (newer, remote, apkUrl, err) -> {
      // Offline, rate-limited or a malformed answer: no error UI, no retry loop, try again tomorrow.
      sp.edit().putLong("upd_last", System.currentTimeMillis()).apply();
      if (err != null || !newer) return;
      sp.edit().putInt("upd_seen", remote).apply();
      if (sp.getInt("upd_asked", 0) >= remote) return;
      updateAvailable = remote;
      build();
    });
  }

  private TextView cd; private TextView cd2; private long cdTarget;
  private final android.os.Handler hh = new android.os.Handler(android.os.Looper.getMainLooper());
  private final Runnable cdTick = new Runnable() { public void run() {
    if (cd != null && cdTarget > 0) {
      long s = Math.max(0, (cdTarget - System.currentTimeMillis()) / 1000);
      cd.setText(Num.latin(String.format(java.util.Locale.US, "%02d:%02d:%02d", s / 3600, (s % 3600) / 60, s % 60)));
      if (cd2 != null) cd2.setText(Num.latin(String.format(java.util.Locale.US, "%02d:%02d:%02d", s / 3600, (s % 3600) / 60, s % 60)));
      if (s == 0) { build(); return; }
    }
    hh.postDelayed(this, 1000);
  } };
  protected void onResume() { super.onResume(); build(); hh.removeCallbacks(cdTick); hh.post(cdTick); }

  protected void onPause() { super.onPause(); hh.removeCallbacks(cdTick); }
  /** After a crash: offer the report so it can be sent, or drop it. Nothing is sent on its own. */
  private void addCrashCard(LinearLayout root) {
    try {
      LinearLayout card = Ui.card(this, root, "آخر مرة اتقفل التطبيق بخطأ");
      String text = CrashLog.text(this);
      String first = "";
      for (String line : text.split("\n")) {
        if (line.startsWith("versionCode") || line.startsWith("last screen")) { first = first + line + "\n"; }
      }
      card.addView(Ui.tv(this, first + "تقدر تشارك التقرير عشان نعرف السبب.", 13, Store.tx(this), false));
      Button send = Ui.btn(this, "مشاركة تقرير الخطأ", Store.theme(this)[2], Store.theme(this)[0]);
      send.setOnClickListener(v -> CrashLog.share(this));
      card.addView(send);
      TextView drop = Ui.tv(this, "مسح التقرير", 13, Color.GRAY, false);
      drop.setGravity(Gravity.CENTER);
      drop.setPadding(Store.dp(this, 8), Store.dp(this, 10), Store.dp(this, 8), 0);
      drop.setOnClickListener(v -> { CrashLog.clear(this); build(); });
      card.addView(drop);
    } catch (Throwable ignored) {
    }
  }

  /** One small card in the app's own colours: a newer release exists, open its page in the browser. */
  private void addUpdateCard(LinearLayout root, final int version) {
    LinearLayout card = Ui.card(this, root, "فيه إصدار جديد");
    card.addView(Ui.tv(this, "نسخة أحدث من التطبيق (v" + Num.latin(String.valueOf(version))
        + "). تفتح صفحة الإصدار في المتصفح وتنزّلها من هناك.", 14, Store.tx(this), false));
    Button open = Ui.btn(this, "افتح صفحة الإصدار", Store.theme(this)[2], Store.theme(this)[0]);
    open.setOnClickListener(v -> Update.openReleasePage(this));
    card.addView(open);
    TextView later = Ui.tv(this, "لاحقًا", 13, Color.GRAY, false);
    later.setGravity(Gravity.CENTER);
    later.setPadding(Store.dp(this, 8), Store.dp(this, 10), Store.dp(this, 8), 0);
    later.setOnClickListener(v -> {
      Store.p(this).edit().putInt("upd_asked", version).apply();
      updateAvailable = 0;
      build();
    });
    card.addView(later);
  }

  private void build() {
    final SharedPreferences sp = Store.p(this);
    int[] T = Store.theme(this);
    LinearLayout root = Ui.page(this, null, 0);
    CrashLog.nav("الرئيسية");
    if (CrashLog.has(this)) addCrashCard(root);
    if (updateAvailable > 0) addUpdateCard(root, updateAvailable);
    final boolean morning = Calendar.getInstance().get(Calendar.HOUR_OF_DAY) >= 4 && Calendar.getInstance().get(Calendar.HOUR_OF_DAY) < 15;
    // top bar: greeting + settings
    LinearLayout bar = new LinearLayout(this);
    bar.setGravity(Gravity.CENTER_VERTICAL);
    bar.setPadding(Store.dp(this, 20), Store.dp(this, 26), Store.dp(this, 14), Store.dp(this, 4));
    LinearLayout tt = new LinearLayout(this); tt.setOrientation(LinearLayout.VERTICAL);
    tt.addView(Ui.tv(this, morning ? "صباح الخير" : "مساء الخير", 14, Color.GRAY, false));
    tt.addView(Ui.tv(this, "نور الأذكار", 26, Store.dark(this) ? T[2] : T[0], true));
    bar.addView(tt, new LinearLayout.LayoutParams(0, -2, 1f));
    TextView gear = Ui.tv(this, "⚙", 26, Store.tx(this), false);
    gear.setContentDescription("الإعدادات");
    gear.setPadding(Store.dp(this, 12), Store.dp(this, 6), Store.dp(this, 12), Store.dp(this, 6));
    gear.setOnClickListener(v -> Ui.go(this, 4));
    bar.addView(gear);
    root.addView(bar);
    // date/location header: city + Gregorian + Hijri (arithmetic calendar — see HijriDate)
    try {
      java.util.Calendar nowCal = java.util.Calendar.getInstance();
      int[] hij = HijriDate.toHijri(nowCal.get(java.util.Calendar.YEAR), nowCal.get(java.util.Calendar.MONTH) + 1, nowCal.get(java.util.Calendar.DAY_OF_MONTH));
      LinearLayout hc = Ui.card(this, root, null);
      hc.addView(Ui.tv(this, "📍 " + PrayerTimes.CITY[PrayerTimes.cityIndex(this)], 16, Store.tx(this), true));
      hc.addView(Ui.tv(this, new java.text.SimpleDateFormat("EEEE، d MMMM yyyy", new java.util.Locale("ar", "EG")).format(nowCal.getTime()), 14, Store.tx2(this), false));
      hc.addView(Ui.tv(this, HijriDate.label(hij), 14, Store.tx2(this), false));
      hc.addView(Ui.tv(this, "التاريخ الهجري حسابي وقد يختلف يومًا عن الرؤية.", 11, Color.GRAY, false));
    } catch (Exception e) {}
    // now/next prayer cards + prayer chips + today's achievement + timeline + khatmah session + reading follow-up
    try {
      double[] pt = PrayerTimes.today(this).t;
      PrayerCalc.Next pnx = PrayerTimes.next(this);
      int nx = pnx == null ? -1 : pnx.index; // never the sunrise; after Isha this is tomorrow's Fajr
      long nowMs = System.currentTimeMillis();
      int cur = currentPrayerIdx(this, nowMs);
      long curMs = cur < 0 ? -1 : PrayerTimes.millisFor(this, 0, cur);
      if (curMs < 0 && cur == 5) curMs = PrayerTimes.millisFor(this, -1, 5); // before Fajr: last night's Isha
      String todayKey = Store.today();
      // now / next row
      LinearLayout nn = new LinearLayout(this);
      nn.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
      LinearLayout.LayoutParams nnl = new LinearLayout.LayoutParams(-1, -2);
      nnl.setMargins(Store.dp(this, 14), Store.dp(this, 8), Store.dp(this, 14), 0);
      LinearLayout nowC = new LinearLayout(this); nowC.setOrientation(LinearLayout.VERTICAL);
      nowC.setBackground(Store.grad(T[0], T[1], 26, this, T[2], 1));
      nowC.setPadding(Store.dp(this, 16), Store.dp(this, 14), Store.dp(this, 16), Store.dp(this, 12));
      nowC.addView(Ui.tv(this, "الآن", 14, 0xCCFFFFFF, false));
      nowC.addView(Ui.tv(this, cur < 0 ? "—" : PrayerTimes.NAMES[cur], 24, Color.WHITE, true));
      nowC.addView(Ui.tv(this, curMs < 0 ? "" : fmtMillis(this, curMs), 15, 0xCCFFFFFF, false));
      nowC.addView(Ui.tv(this, curMs < 0 ? "" : "بدأت منذ " + durText(nowMs - curMs), 13, 0xCCFFFFFF, false));
      nowC.addView(Ui.tv(this, nx < 0 ? "" : "حتى " + PrayerTimes.NAMES[nx] + " " + fmtMillis(this, pnx.millis), 13, 0xCCFFFFFF, false));
      nowC.setOnClickListener(v -> startActivity(new Intent(this, PrayerActivity.class)));
      LinearLayout nextC = new LinearLayout(this); nextC.setOrientation(LinearLayout.VERTICAL);
      nextC.setBackground(Store.box(Store.cardBg(this), 26, this, Store.dark(this) ? 0xFF394354 : 0xFFE8E5DC, 1));
      nextC.setPadding(Store.dp(this, 16), Store.dp(this, 14), Store.dp(this, 16), Store.dp(this, 12));
      nextC.addView(Ui.tv(this, "القادمة", 14, Store.tx2(this), false));
      nextC.addView(Ui.tv(this, nx < 0 ? "غير متاح" : PrayerTimes.NAMES[nx] + (pnx.tomorrow ? " (غدًا)" : ""), 24, Store.tx(this), true));
      nextC.addView(Ui.tv(this, nx < 0 ? "" : fmtMillis(this, pnx.millis), 15, Store.tx2(this), false));
      cd = Ui.tv(this, "--:--:--", 26, T[0], true);
      nextC.addView(cd);
      nextC.addView(Ui.tv(this, "متبقي على موعد الصلاة", 13, Store.tx2(this), false));
      cdTarget = pnx == null ? 0 : pnx.millis;
      nextC.setOnClickListener(v -> startActivity(new Intent(this, PrayerActivity.class)));
      nn.addView(nowC, new LinearLayout.LayoutParams(0, -2, 1f));
      nn.addView(nextC, new LinearLayout.LayoutParams(0, -2, 1f));
      root.addView(nn, nnl);
      // prayer chips: tap a prayer to mark it prayed (lightweight per-day log)
      LinearLayout chc = Ui.card(this, root, "صلوات اليوم");
      LinearLayout chipsRow = new LinearLayout(this);
      chipsRow.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
      for (int k = 0; k < FIVE.length; k++) {
        final int idx = FIVE[k];
        boolean prayed = isPrayed(this, todayKey, idx);
        boolean isCur = idx == cur;
        LinearLayout chip = new LinearLayout(this); chip.setOrientation(LinearLayout.VERTICAL); chip.setGravity(Gravity.CENTER);
        chip.setBackground(Store.box(prayed ? 0xFF2E9E5B : (isCur ? T[2] : (Store.dark(this) ? 0xFF343B4D : 0xFFEFE8D8)), 16, this, isCur && !prayed ? T[0] : 0, isCur && !prayed ? 2 : 0));
        chip.setPadding(Store.dp(this, 4), Store.dp(this, 8), Store.dp(this, 4), Store.dp(this, 8));
        chip.addView(Ui.tv(this, PrayerTimes.NAMES[idx] + (prayed ? " ✓" : ""), 13, prayed || isCur ? Color.WHITE : Store.tx(this), true));
        chip.addView(Ui.tv(this, PrayerTimes.fmt(pt[idx]), 12, prayed || isCur ? Color.WHITE : Store.tx2(this), false));
        chip.setOnClickListener(v -> { togglePrayed(todayKey, idx); build(); });
        LinearLayout.LayoutParams cl2 = new LinearLayout.LayoutParams(0, -2, 1f);
        cl2.setMargins(Store.dp(this, 3), 0, Store.dp(this, 3), 0);
        chipsRow.addView(chip, cl2);
      }
      chc.addView(chipsRow);
      chc.addView(Ui.tv(this, "اضغط على الصلاة لتعليمها كمؤدَّاة", 12, Color.GRAY, false));
      // today's achievement + timeline
      int doneP = prayedCount(this, todayKey);
      LinearLayout ac = Ui.card(this, root, "إنجاز اليوم");
      ac.addView(Ui.tv(this, doneP + " من 5 صلوات", 15, Store.tx(this), true));
      ProgressBar apb = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
      apb.setMax(5); apb.setProgress(doneP);
      apb.getProgressDrawable().setColorFilter(T[2], PorterDuff.Mode.SRC_IN);
      ac.addView(apb);
      LinearLayout tl = new LinearLayout(this);
      tl.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
      LinearLayout.LayoutParams tll = new LinearLayout.LayoutParams(-1, -2); tll.topMargin = Store.dp(this, 12);
      for (int k = 0; k < FIVE.length; k++) {
        int idx = FIVE[k];
        LinearLayout col = new LinearLayout(this); col.setOrientation(LinearLayout.VERTICAL); col.setGravity(Gravity.CENTER);
        boolean prayed = isPrayed(this, todayKey, idx);
        boolean isCur = idx == cur;
        col.addView(Ui.tv(this, prayed ? "●" : "○", 18, prayed ? 0xFF2E9E5B : (isCur ? T[0] : Store.tx2(this)), true));
        col.addView(Ui.tv(this, PrayerTimes.NAMES[idx], 12, isCur ? T[0] : Store.tx2(this), isCur));
        tl.addView(col, new LinearLayout.LayoutParams(0, -2, 1f));
      }
      ac.addView(tl, tll);
      // khatmah session today
      LinearLayout kc = Ui.card(this, root, "📖 جلسة الختمة اليوم");
      int[] wp = Wird.planPages(this);
      if (wp == null) {
        kc.addView(Ui.tv(this, "لسه مبدأتش وردك. اضغط عشان تختار بدايتك وعدد الأيام.", 14, Color.DKGRAY, false));
      } else {
        int[] wst = Wird.statuses(this, Store.today(), wp[2]);
        int rd = WirdProgress.readCount(wst);
        kc.addView(Ui.tv(this, "صفحة " + wp[0] + " – " + wp[1] + "  •  قرأت " + rd + " من " + wp[2] + " أجزاء", 14, Color.DKGRAY, false));
        ProgressBar kpb = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
        kpb.setMax(wp[2]); kpb.setProgress(rd);
        kpb.getProgressDrawable().setColorFilter(T[2], PorterDuff.Mode.SRC_IN);
        kc.addView(kpb);
        kc.addView(Ui.tv(this, "التذكير القادم: " + nextWirdTime(), 13, Store.tx2(this), false));
      }
      kc.setOnClickListener(v -> startActivity(new Intent(this, WirdActivity.class)));
      // reading follow-up: last-read position from the Quran screen
      LinearLayout fc = Ui.card(this, root, "📖 متابعة القراءة");
      int[] lr = QuranNotes.lastRead(this);
      if (lr == null) {
        fc.addView(Ui.tv(this, "لسه مقريتش من المصحف. ابدأ من الفاتحة.", 14, Color.DKGRAY, false));
      } else {
        QuranIndex qi = Wird.q(this);
        int total = 0;
        for (int i = 0; i < qi.count; i++) if (qi.surah[i] == lr[0]) total++;
        fc.addView(Ui.tv(this, qi.surahLabel(lr[0]) + " آية " + lr[1] + "  •  " + lr[1] + "/" + total, 15, Store.tx(this), true));
        fc.addView(Ui.tv(this, "اضغط للمتابعة من حيث توقفت.", 13, Store.tx2(this), false));
      }
      fc.setOnClickListener(v -> {
        Intent i = new Intent(this, QuranReaderActivity.class);
        if (lr != null) { i.putExtra("surah", lr[0]); i.putExtra("ayah", lr[1]); }
        startActivity(i);
      });
    } catch (Exception e) {}
    // main destinations first: riyad, the mushaf, tajweed and hifz are one tap from the top
    LinearLayout top = new LinearLayout(this);
    LinearLayout.LayoutParams tl = new LinearLayout.LayoutParams(-1, -2);
    tl.setMargins(Store.dp(this, 10), Store.dp(this, 6), Store.dp(this, 10), 0);
    root.addView(top, tl);
    addTile(top, "\uD83D\uDCD7", "رياض الصالحين", 0xFF9BD1A6, 0xFF3E8E5A, 0xFF0B2C18, () -> startActivity(new Intent(this, HadithHubActivity.class)));
    addTile(top, "\uD83D\uDCD6", "المصحف", 0xFF9BD1A6, 0xFF3E8E5A, 0xFF0B2C18, () -> startActivity(new Intent(this, MushafChooserActivity.class)));
    addTile(top, "\uD83C\uDF93", "تعلم التجويد", 0xFFE8D9A8, 0xFFB08A3E, 0xFF2B2410, () -> startActivity(new Intent(this, TajweedHome.class)));
    addTile(top, "\uD83D\uDCDD", "الحفظ والمراجعة", 0xFFFFD35C, 0xFFE0A500, 0xFF3A2A00, () -> startActivity(new Intent(this, HifzActivity.class)));
    // Quran wird card (reads only the stored plan: the text itself is loaded in the wird screen)
    try {
      int[] wp = Wird.planPages(this);
      LinearLayout wc = Ui.card(this, root, "📖 ورد القرآن اليوم");
      if (wp == null) {
        wc.addView(Ui.tv(this, "لسه مبدأتش وردك. اضغط عشان تختار بدايتك وعدد الأيام.", 14, Color.DKGRAY, false));
      } else {
        int[] wst = Wird.statuses(this, Store.today(), wp[2]);
        wc.addView(Ui.tv(this, "صفحة " + wp[0] + " – " + wp[1] + "  •  قرأت " + WirdProgress.readCount(wst) + " من " + wp[2] + " أجزاء", 14, Color.DKGRAY, false));
        ProgressBar wpr = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
        wpr.setMax(wp[2]); wpr.setProgress(WirdProgress.readCount(wst));
        wpr.getProgressDrawable().setColorFilter(T[2], PorterDuff.Mode.SRC_IN);
        wc.addView(wpr);
      }
      wc.setOnClickListener(v -> startActivity(new Intent(this, WirdActivity.class)));
    } catch (Throwable e) {}
    // daily wird: 5 groups
    try {
      JSONArray ZI = new JSONObject(Store.asset(this, "azkar_v2.json")).getJSONArray("items");
      String[][] grp = {{"me", "m", "الصباح"}, {"me", "e", "المساء"}, {"sleep", "m", "النوم"}, {"after_prayer", "m", "بعد الصلاة"}, {"quran", "m", "الآيات"}};
      int doneG = 0;
      for (String[] g0 : grp) {
        int tot = 0, dn = 0;
        for (int i = 0; i < ZI.length(); i++) { JSONObject zo = ZI.getJSONObject(i); if (!g0[0].equals(zo.optString("cat"))) continue; if (zo.optString("duplicate_of").length() > 0) continue; String ep = zo.optString("evening_policy"); if (g0[0].equals("me") && g0[1].equals("e") && ("morning_only".equals(ep) || "daily_general".equals(ep))) continue; tot++; if (Store.zget(this, zo.optString("id") + g0[1]) == 0) dn++; }
        if (tot > 0 && dn == tot) doneG++;
      }
      LinearLayout wg = Ui.card(this, root, "وردك اليوم");
      wg.addView(Ui.tv(this, doneG + " من " + grp.length + " مجموعات (الصباح، المساء، النوم، بعد الصلاة، الآيات)", 14, Color.DKGRAY, false));
      ProgressBar wgb = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
      wgb.setMax(grp.length); wgb.setProgress(doneG);
      wgb.getProgressDrawable().setColorFilter(T[2], PorterDuff.Mode.SRC_IN);
      wg.addView(wgb);
    } catch (Exception e) {}
    LinearLayout q1 = new LinearLayout(this), q2 = new LinearLayout(this), q3 = new LinearLayout(this);
    LinearLayout.LayoutParams ql = new LinearLayout.LayoutParams(-1, -2);
    ql.setMargins(Store.dp(this, 10), Store.dp(this, 8), Store.dp(this, 10), 0);
    root.addView(q1, ql); root.addView(q2, ql); root.addView(q3, ql);
    addTile(q1, "☀", "أذكار الصباح", 0, 0, 0, () -> Ui.openCat(this, "me", false));
    addTile(q1, "🌙", "أذكار المساء", 0, 0, 0, () -> Ui.openCat(this, "me", true));
    addTile(q2, "🔎", "البحث", 0, 0, 0, () -> startActivity(new Intent(this, SearchActivity.class)));
    addTile(q2, "★", "المفضلة", 0, 0, 0, () -> startActivity(new Intent(this, SearchActivity.class).putExtra("fav", true)));
    addTile(q2, "🤲", "اسأل الإسلام", 0, 0, 0, () -> startActivity(new Intent(this, AskActivity.class)));
    addTile(q3, "🧭", "القبلة", 0, 0, 0, () -> startActivity(new Intent(this, QiblaActivity.class)));
    addTile(q3, "📿", "تسبيح", 0, 0, 0, () -> startActivity(new Intent(this, TasbeehActivity.class)));
    addTile(q3, "🎨", "تغيير الشكل", 0, 0, 0, () -> startActivity(new Intent(this, ThemeActivity.class)));
    // control card: on/off and frequency of the small popups
    LinearLayout cc0 = Ui.card(this, root, "الأذكار الصغيرة");
    int cur = sp.getInt("interval", 45);
    cc0.addView(Ui.tv(this, "معدل الظهور: كل " + cur + " دقيقة تقريبًا", 15, Color.DKGRAY, false));
    LinearLayout chips = new LinearLayout(this);
    chips.setBackground(Store.box(Store.dark(this) ? 0xFF343B4D : 0xFFE6DCC3, 26, this, 0, 0));
    chips.setPadding(Store.dp(this, 4), Store.dp(this, 4), Store.dp(this, 4), Store.dp(this, 4));
    LinearLayout.LayoutParams cl = new LinearLayout.LayoutParams(-1, -2); cl.topMargin = Store.dp(this, 10);
    cc0.addView(chips, cl);
    for (int i = 0; i < 4; i++) {
      final int k = i;
      boolean sel = cur == LEVELS[i];
      TextView c = Ui.tv(this, LEVEL_NAMES[i], 15, sel ? T[0] : Store.tx(this), true);
      c.setGravity(Gravity.CENTER);
      c.setPadding(0, Store.dp(this, 9), 0, Store.dp(this, 9));
      if (sel) c.setBackground(Store.box(T[2], 22, this, 0, 0));
      c.setOnClickListener(v -> { sp.edit().putInt("interval", LEVELS[k]).apply(); reload(); build(); });
      chips.addView(c, new LinearLayout.LayoutParams(0, -2, 1f));
    }
    // WP4: the lock-screen azkar service defaults to ON (was false). The three
    // read sites below (label, toggle, reload) all use the new default; the
    // toggle still turns it off when the user asks. Note: nothing starts the
    // service in onCreate, so on a truly fresh install the button reads
    // "إيقاف" before the service has actually started (boot / first toggle).
    boolean on = sp.getBoolean("on", true);
    Button pw = Ui.btn(this, on ? "⏸ إيقاف التطبيق" : "▶ تشغيل", T[1], Color.WHITE);
    cc0.addView(pw);
    pw.setOnClickListener(v -> toggle());
    // current wird card + category circles
    try {
      JSONArray ZI = new JSONObject(Store.asset(this, "azkar_v2.json")).getJSONArray("items");
      int tot = 0, dn = 0; String sfx = morning ? "m" : "e";
      for (int i = 0; i < ZI.length(); i++) { JSONObject zo = ZI.getJSONObject(i); if (!"me".equals(zo.optString("cat"))) continue; tot++; if (Store.zget(this, zo.optString("id") + sfx) == 0) dn++; }
      LinearLayout wc = Ui.card(this, root, (morning ? "ورد الصباح" : "ورد المساء") + " اليوم");
      ProgressBar wb = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
      wb.setMax(Math.max(1, tot)); wb.setProgress(dn);
      wb.getProgressDrawable().setColorFilter(Store.theme(this)[2], PorterDuff.Mode.SRC_IN);
      wc.addView(Ui.tv(this, "أنجزت " + dn + " من " + tot + " ذكرًا", 15, Color.DKGRAY, false));
      wc.addView(wb);
      wc.setOnClickListener(v -> Ui.openCat(this, "me", !morning));
      String[][] cc = {{"sleep", "🌙", "النوم"}, {"after_prayer", "🕌", "بعد الصلاة"}, {"food", "🍽", "الطعام"}, {"travel", "🧳", "السفر"}, {"mosque", "🕋", "المسجد"}, {"home", "🏠", "المنزل"}, {"distress", "🤲", "الكرب"}, {"dua", "✨", "أدعية"}, {"quran", "📖", "آيات"}, {"toilet", "🚿", "الخلاء"}, {"waking", "☀", "الاستيقاظ"}, {"wudu", "💧", "الوضوء"}, {"adhan", "📣", "الأذان"}};
      HorizontalScrollView hs = new HorizontalScrollView(this); hs.setHorizontalScrollBarEnabled(false);
      LinearLayout cr = new LinearLayout(this);
      for (final String[] c0 : cc) {
        LinearLayout it = new LinearLayout(this); it.setOrientation(LinearLayout.VERTICAL); it.setGravity(Gravity.CENTER);
        TextView ic = Ui.tv(this, c0[1], 26, Color.WHITE, false); ic.setGravity(Gravity.CENTER);
        ic.setBackground(Store.grad(Store.theme(this)[1], Store.theme(this)[0], 40, this, Store.theme(this)[2], 2));
        it.addView(ic, new LinearLayout.LayoutParams(Store.dp(this, 62), Store.dp(this, 62)));
        TextView lb = Ui.tv(this, c0[2], 12, Color.DKGRAY, true); lb.setGravity(Gravity.CENTER); it.addView(lb);
        it.setOnClickListener(v -> Ui.openCat(this, c0[0], false));
        LinearLayout.LayoutParams ip = new LinearLayout.LayoutParams(Store.dp(this, 76), -2); ip.setMargins(Store.dp(this, 4), Store.dp(this, 12), Store.dp(this, 4), 0);
        cr.addView(it, ip);
      }
      hs.addView(cr); root.addView(hs);
    } catch (Exception e) {}
    // deeds card
    JSONArray d = Store.deeds(this);
    int done = 0;
    for (int i = 0; i < d.length(); i++) if (d.optJSONObject(i) != null && d.optJSONObject(i).optBoolean("d")) done++;
    LinearLayout dc = Ui.card(this, root, "✅ أعمالي الخاصة");
    ProgressBar pb = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
    pb.setMax(Math.max(1, d.length())); pb.setProgress(done);
    pb.getProgressDrawable().setColorFilter(0xFF2E9E5B, PorterDuff.Mode.SRC_IN);
    dc.addView(Ui.tv(this, "أنجزت " + done + " من " + d.length() + " اليوم", 15, Color.DKGRAY, false));
    dc.addView(pb);
    dc.setOnClickListener(v -> startActivity(new Intent(this, DeedsActivity.class)));
    // tiles grid
    LinearLayout.LayoutParams rl = new LinearLayout.LayoutParams(-1, -2);
    rl.setMargins(Store.dp(this, 10), Store.dp(this, 4), Store.dp(this, 10), 0);
    LinearLayout r3 = new LinearLayout(this);
    root.addView(r3, rl);
    // WP3: the two old tiles (Nawawi / Qudsi, via HadithActivity "m" 0/1) are
    // replaced by one tile that opens the unified library; the per-collection
    // filters live inside the library, and HadithActivity forwards old
    // intents there, so nothing that pointed at the old screens is orphaned.
    addTile(r3, "📖", "مكتبة الأحاديث", 0xFF5CC8E8, 0xFF2A8FBF, 0xFF06293A, () -> startActivity(new Intent(this, HadithHubActivity.class)));
    LinearLayout r5 = new LinearLayout(this), r6 = new LinearLayout(this);
    root.addView(r5, rl); root.addView(r6, rl);
    addTile(r5, "⏰", "التذكيرات", 0xFF7FD8D8, 0xFF2AA3A3, 0xFF063333, () -> startActivity(new Intent(this, RemindersActivity.class)));
    addTile(r5, "🏆", "سجل الإنجاز", 0xFFFFD35C, 0xFFE0A500, 0xFF3A2A00, () -> startActivity(new Intent(this, LogActivity.class)));
    addTile(r6, "📚", "مصطلحات الحديث", 0xFFA9B8FF, 0xFF5C6FD6, Color.WHITE, () -> startActivity(new Intent(this, GlossaryActivity.class)));
    addTile(r6, "🧩", "ودجت: اضغط مطولًا على الشاشة الرئيسية", 0xFFCFCFCF, 0xFF8E8E8E, 0xFF222222, () -> Toast.makeText(this, "من الشاشة الرئيسية: اضغط مطولًا > الودجات > نور الأذكار", Toast.LENGTH_LONG).show());
    addTile(r6, "\uD83D\uDCC4", "قارئ PDF", 0xFFF3C98B, 0xFFD89A3F, 0xFF3A2506, () -> startActivity(new Intent(this, PdfActivity.class)));
    LinearLayout r7 = new LinearLayout(this); root.addView(r7, rl);
    addTile(r7, "🕋", "سورة الكهف", 0xFFA9B8FF, 0xFF5C6FD6, Color.WHITE, () -> startActivity(new Intent(this, KahfActivity.class)));
    addTile(r7, "🌙", "الصلاة على النبي ﷺ", 0xFF8EC5FF, 0xFF3F7FD8, Color.WHITE, () -> startActivity(new Intent(this, SalawatActivity.class)));
    addTile(r7, "🔋", "إعدادات البطارية", 0xFFE8E0C8, 0xFFB5A77A, 0xFF2B2410, () -> { try { startActivity(new Intent(android.provider.Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)); } catch (Exception e) {} });
    try {
      JSONArray H = new JSONArray(Assets.text(this, "hadith_v2.json"));
      java.util.Calendar cal = java.util.Calendar.getInstance();
      int di = (cal.get(java.util.Calendar.YEAR) * 366 + cal.get(java.util.Calendar.DAY_OF_YEAR)) % 42;
      final JSONObject dayH = H.getJSONObject(di);
      LinearLayout dh = Ui.card(this, root, "📖 حديث اليوم (الأربعون النووية " + dayH.optInt("num") + ")");
      TextView ht = Ui.tv(this, dayH.optString("text"), 16, Store.tx(this), false); ht.setMaxLines(5); ht.setEllipsize(android.text.TextUtils.TruncateAt.END); ht.setLineSpacing(0, 1.3f);
      dh.addView(ht);
      dh.setOnClickListener(v -> startActivity(new Intent(this, HadithDetailActivity.class).putExtra("id", dayH.optString("id"))));
    } catch (Exception e) {}
    root.addView(new View(this), new LinearLayout.LayoutParams(-1, Store.dp(this, 20)));
  }
  private void addTile(LinearLayout row, String ic, String lb, int c1, int c2, int tc, final Runnable r) {
    LinearLayout t = new LinearLayout(this);
    t.setOrientation(LinearLayout.VERTICAL);
    t.setGravity(Gravity.CENTER);
    int stroke = Store.dark(this) ? 0xFF343B4D : 0xFFE3D9B8;
    boolean colorful = c1 != 0 && c2 != 0;
    t.setBackground(colorful ? Store.grad(c1, c2, 18, this, stroke, 1)
        : Store.box(Store.cardBg(this), 18, this, stroke, 1));
    int pad = Store.dp(this, 12);
    t.setPadding(pad, pad, pad, pad);
    int foreground = colorful ? ColorContrast.ensureContrast(tc, c1, c2) : Store.tx(this);
    TextView icon = Ui.tv(this, ic, 30, foreground, false);
    icon.setGravity(Gravity.CENTER);
    icon.setBackgroundColor(Color.TRANSPARENT);
    t.addView(icon);
    TextView label = Ui.tv(this, lb, 14, foreground, true);
    label.setGravity(Gravity.CENTER);
    label.setBackgroundColor(Color.TRANSPARENT);
    label.setMaxLines(2);
    t.addView(label);
    t.setContentDescription(lb);
    t.setOnClickListener(v -> r.run());
    LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, Store.dp(this, 104), 1f);
    lp.setMargins(Store.dp(this, 4), Store.dp(this, 4), Store.dp(this, 4), Store.dp(this, 4));
    row.addView(t, lp);
  }
  // Prayer log: one flag per prayer per day ("plog|yyyy-MM-dd|idx" = 1 when prayed). The five
  // daily prayers only (index 1 is sunrise, never logged).
  private static final int[] FIVE = {0, 2, 3, 4, 5};
  private static String plogKey(String date, int idx) { return "plog|" + date + "|" + idx; }
  private static boolean isPrayed(android.content.Context c, String date, int idx) { return Store.p(c).getInt(plogKey(date, idx), 0) == 1; }
  private static int prayedCount(android.content.Context c, String date) { int n = 0; for (int idx : FIVE) if (isPrayed(c, date, idx)) n++; return n; }
  private void togglePrayed(String date, int idx) { Store.p(this).edit().putInt(plogKey(date, idx), isPrayed(this, date, idx) ? 0 : 1).apply(); }
  /** The prayer in progress now: the last of the five whose time has passed today (last night's Isha before Fajr). */
  private static int currentPrayerIdx(android.content.Context c, long nowMs) {
    int cur = -1;
    for (int idx : FIVE) {
      long m = PrayerTimes.millisFor(c, 0, idx);
      if (m >= 0 && m <= nowMs) cur = idx;
    }
    if (cur < 0) cur = 5;
    return cur;
  }
  /** Clock time of an absolute millis in the place's own zone ("3:12 م"). */
  private static String fmtMillis(android.content.Context c, long ms) {
    java.util.Calendar k = java.util.Calendar.getInstance(java.util.TimeZone.getTimeZone(PrayerTimes.zone(c)));
    k.setTimeInMillis(ms);
    int hh = k.get(java.util.Calendar.HOUR_OF_DAY), mm = k.get(java.util.Calendar.MINUTE);
    int h12 = hh % 12 == 0 ? 12 : hh % 12;
    return h12 + ":" + String.format(java.util.Locale.US, "%02d", mm) + (hh < 12 ? " ص" : " م");
  }
  /** Duration in millis as "H:MM" ("4:12"). */
  private static String durText(long ms) {
    long m = Math.max(0, ms / 60000);
    return (m / 60) + ":" + String.format(java.util.Locale.US, "%02d", m % 60);
  }
  /** The next wird reminder today, or tomorrow's first one when today's have passed. */
  private String nextWirdTime() {
    java.util.List<String> ts = Alarms.wirdTimes(this);
    if (ts.isEmpty()) return "لا يوجد تذكير";
    java.util.Calendar now = java.util.Calendar.getInstance();
    int nowMin = now.get(java.util.Calendar.HOUR_OF_DAY) * 60 + now.get(java.util.Calendar.MINUTE);
    for (String t : ts) {
      int m = QuietHours.parse(t);
      if (m >= 0 && m >= nowMin) return PrayerTimes.fmt(m / 60.0);
    }
    return PrayerTimes.fmt(QuietHours.parse(ts.get(0)) / 60.0) + " (غدًا)";
  }
  private void toggle() {
    SharedPreferences sp = Store.p(this);
    if (!sp.getBoolean("on", true)) {
      if (!Settings.canDrawOverlays(this)) { Toast.makeText(this, "اسمح بالظهور فوق التطبيقات من الإعدادات", Toast.LENGTH_LONG).show(); Ui.go(this, 4); return; }
      sp.edit().putBoolean("on", true).apply();
      startForegroundService(new Intent(this, WatchService.class));
    } else {
      sp.edit().putBoolean("on", false).apply();
      stopService(new Intent(this, WatchService.class));
    }
    build();
  }
  private void reload() {
    if (Store.p(this).getBoolean("on", true)) startForegroundService(new Intent(this, WatchService.class));
  }

  /** "وردك النهاردة": the active plan, today's ayah, the portion bar and the done button. */
  private View wirdCard() {
    final Khatma k = Khatma.active(this);
    if (k == null) return null;
    QuranIndex qi;
    try { qi = QuranIndex.parse(Store.asset(this, "quran_uthmani.txt")); } catch (Exception e) { return null; }
    MushafSkin.apply(this);
    final String today = Khatma.today();
    final int[] portion = k.portion(qi, today);
    final boolean done = Khatma.doneOn(this, k.id, today);
    int pct = k.percent(qi, this);

    LinearLayout card = new LinearLayout(this);
    card.setOrientation(LinearLayout.VERTICAL);
    card.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
    card.setBackground(Store.box(MushafSkin.CARD, 22, this, MushafSkin.HAIR, 1));
    card.setPadding(Store.dp(this, 16), Store.dp(this, 14), Store.dp(this, 16), Store.dp(this, 14));
    LinearLayout.LayoutParams cl = new LinearLayout.LayoutParams(-1, -2);
    cl.setMargins(Store.dp(this, 14), Store.dp(this, 10), Store.dp(this, 14), 0);
    card.setLayoutParams(cl);

    LinearLayout head = new LinearLayout(this);
    head.setGravity(Gravity.CENTER_VERTICAL);
    head.addView(Ui.tv(this, "وردك النهاردة", 13, MushafSkin.MUTED, false), new LinearLayout.LayoutParams(0, -2, 1f));
    head.addView(Ui.tv(this, k.name, 14, MushafSkin.GREEN, true));
    card.addView(head);

    TextView where = Ui.tv(this, qi.surahName[qi.surah[portion[0]]] + " " + qi.ayah[portion[0]] + " — " + k.portionNumber(today) + " من " + k.days, 20, MushafSkin.INK, true);
    where.setPadding(0, Store.dp(this, 6), 0, Store.dp(this, 8));
    card.addView(where);

    // Portion bar: green from the start side, the rest pale.
    LinearLayout bar = new LinearLayout(this);
    bar.setOrientation(LinearLayout.HORIZONTAL);
    bar.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
    bar.setBackground(Store.box(MushafSkin.MINT, 8, this, 0, 0));
    int filled = Math.max(2, Math.min(100, pct));
    View on = new View(this);
    on.setBackground(Store.box(MushafSkin.GREEN, 8, this, 0, 0));
    View off = new View(this);
    bar.addView(on, new LinearLayout.LayoutParams(0, Store.dp(this, 8), filled));
    bar.addView(off, new LinearLayout.LayoutParams(0, Store.dp(this, 8), 100 - filled));
    card.addView(bar, new LinearLayout.LayoutParams(-1, Store.dp(this, 8)));

    TextView stat = Ui.tv(this, pct + "% • " + (done ? "تم ورد النهاردة" : "لسه فاضل " + (portion[1] - portion[0] + 1) + " آية"),
        12, done ? MushafSkin.GREEN : MushafSkin.MUTED, false);
    stat.setPadding(0, Store.dp(this, 8), 0, Store.dp(this, 10));
    card.addView(stat);

    TextView btn = Ui.tv(this, done ? "\u2713 تم الورد" : "\u2713 أتممت الورد", 15, MushafSkin.CARD, true);
    btn.setGravity(Gravity.CENTER);
    btn.setBackground(Store.box(done ? MushafSkin.GREEN2 : MushafSkin.GREEN, 18, this, 0, 0));
    btn.setPadding(0, Store.dp(this, 10), 0, Store.dp(this, 10));
    btn.setOnClickListener(v -> {
      boolean now = !Khatma.doneOn(this, k.id, today);
      Khatma.setDone(this, k.id, today, now);
      build();
    });
    card.addView(btn);

    card.setOnClickListener(v -> startActivity(new android.content.Intent(this, KhatmaActivity.class)));
    return card;
  }

  /** The first time the app opens each day with the portion unfinished, ask about it once. */
  private void maybeWirdSheet() {
    final Khatma k = Khatma.active(this);
    if (k == null) return;
    final String today = Khatma.today();
    if (Khatma.doneOn(this, k.id, today)) return;
    if (today.equals(Store.p(this).getString("wird_sheet_day", ""))) return;
    QuranIndex qi;
    try { qi = QuranIndex.parse(Store.asset(this, "quran_uthmani.txt")); } catch (Exception e) { return; }
    int[] portion = k.portion(qi, today);
    Store.p(this).edit().putString("wird_sheet_day", today).apply();
    final int sura = qi.surah[portion[0]], aya = qi.ayah[portion[0]];
    new android.app.AlertDialog.Builder(this)
        .setTitle("وردك النهاردة")
        .setMessage(k.name + "\n" + qi.surahName[sura] + " " + aya)
        .setPositiveButton("افتح الورد", (d, w) -> {
          android.content.Intent it = new android.content.Intent(this, MushafActivity.class);
          it.putExtra("surah", sura);
          it.putExtra("ayah", aya);
          startActivity(it);
        })
        .setNegativeButton("أجّله", null)
        .show();
  }
}

