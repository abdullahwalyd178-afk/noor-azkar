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

  /** A failed check retries after about half an hour instead of burning the whole 12-hour window. */
  static final long CHECK_RETRY_AFTER_FAIL = 11L * 60L * 60L * 1000L + 30L * 60L * 1000L;

  /** Looks for a newer GitHub release once every 12 hours, and offers to install it. */
  private void autoUpdateCheck() {
    final SharedPreferences sp = Store.p(this);
    long last = sp.getLong("upd_last", 0L);
    if (System.currentTimeMillis() - last < 12L * 60L * 60L * 1000L) return;
    Update.check(this, (newer, remote, apkUrl, err) -> {
      if (err != null) {
        // Offline, or GitHub refused the call: try again in ~30 minutes, not after 12 hours.
        sp.edit().putLong("upd_last", System.currentTimeMillis() - CHECK_RETRY_AFTER_FAIL).apply();
        return;
      }
      sp.edit().putLong("upd_last", System.currentTimeMillis()).apply();
      if (!newer) return;
      if (sp.getInt("upd_asked", 0) >= remote) return;
      sp.edit().putInt("upd_asked", remote).apply();
      new android.app.AlertDialog.Builder(this)
          .setTitle("في نسخة جديدة v" + remote)
          .setMessage("تنزّلها وتثبّتها من جوه التطبيق؟ الملف ممكن يكون كبير، فالأفضل تكون على واي فاي. أندرويد هيسألك تدوس \"تثبيت\" في الآخر، وأول مرة هيسألك تسمح للتطبيق بتثبيت تطبيقات.")
          .setPositiveButton("نزّل وثبّت", (d, w) -> startUpdateFromHome(remote, apkUrl))
          .setNegativeButton("لاحقًا", null)
          .show();
    });
  }

  private void startUpdateFromHome(final int version, final String apkUrl) {
    if (!Update.canInstall(this)) {
      Update.rememberPending(this, version, apkUrl);
      Toast.makeText(this, "اسمح للتطبيق بتثبيت التطبيقات، والتنزيل هيكمّل لوحده لما ترجع للتطبيق.", Toast.LENGTH_LONG).show();
      Update.askInstallPermission(this);
      return;
    }
    final android.app.ProgressDialog pd = new android.app.ProgressDialog(this);
    pd.setProgressStyle(android.app.ProgressDialog.STYLE_HORIZONTAL);
    pd.setMessage("بنزّل التحديث...");
    pd.setCancelable(false);
    pd.setMax(100);
    pd.show();
    Update.download(this, apkUrl, version, new Update.Progress() {
      public void onProgress(int percent, long bytes) {
        if (percent >= 0) pd.setProgress(percent);
        else pd.setMessage("بنزّل التحديث... " + (bytes / (1024 * 1024)) + " ميجا");
      }
      public void onDone(java.io.File apk, String error) {
        try { pd.dismiss(); } catch (Throwable ignored) { }
        if (error != null) { Toast.makeText(MainActivity.this, error, Toast.LENGTH_LONG).show(); return; }
        Update.install(MainActivity.this, apk);
      }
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
  protected void onResume() { super.onResume(); build(); resumePendingUpdate(); hh.removeCallbacks(cdTick); hh.post(cdTick); }

  /** After the user allows "install unknown apps", continue the update without pressing anything again. */
  private void resumePendingUpdate() {
    final int version = Update.pendingVersion(this);
    final String apkUrl = Update.pendingUrl(this);
    if (version <= 0 || apkUrl.length() == 0) return;
    if (!Update.canInstall(this)) return;
    Update.clearPending(this);
    startUpdateFromHome(version, apkUrl);
  }
  protected void onPause() { super.onPause(); hh.removeCallbacks(cdTick); }
  private void build() {
    final SharedPreferences sp = Store.p(this);
    int[] T = Store.theme(this);
    LinearLayout root = Ui.page(this, null, 0);
    final boolean morning = Calendar.getInstance().get(Calendar.HOUR_OF_DAY) >= 4 && Calendar.getInstance().get(Calendar.HOUR_OF_DAY) < 15;
    // ---- header: sky + mosque + lanterns, with the live prayer block on top of it ----
    FrameLayout hf = new FrameLayout(this);
    hf.addView(new HomeHero(this), new FrameLayout.LayoutParams(-1, Store.dp(this, 250)));
    LinearLayout ov = new LinearLayout(this);
    ov.setOrientation(LinearLayout.VERTICAL);
    ov.setGravity(Gravity.END);
    ov.setPadding(Store.dp(this, 20), Store.dp(this, 16), Store.dp(this, 20), Store.dp(this, 12));
    boolean darkH = Store.dark(this);
    int inkH = darkH ? 0xFFF4EEDB : 0xFF1E2D26, ink2H = darkH ? 0xB3D8E4D6 : 0xB32C3A32;
    ov.addView(Ui.tv(this, morning ? "صباح الخير، عبدالله" : "مساء الخير، عبدالله", 15, ink2H, false));
    try {
      Calendar now = Calendar.getInstance();
      String hj = HijriDate.label(HijriDate.toHijri(now.get(Calendar.YEAR), now.get(Calendar.MONTH) + 1, now.get(Calendar.DAY_OF_MONTH)));
      String gr = new java.text.SimpleDateFormat("d MMMM yyyy", new java.util.Locale("ar", "EG")).format(now.getTime());
      ov.addView(Ui.tv(this, Num.latin(gr + " · " + hj), 12, ink2H, false));
    } catch (Throwable ignored) { }
    PrayerCalc.Next hnx = PrayerTimes.next(this);
    int hidx = hnx == null ? -1 : hnx.index;
    ov.addView(Ui.tv(this, hidx < 0 ? "غير متاح" : PrayerTimes.NAMES[hidx] + (hnx.tomorrow ? " (غدًا)" : ""), 34, inkH, true));
    try {
      double[] ht = PrayerTimes.today(this).t;
      if (hidx >= 0) ov.addView(Ui.tv(this, Num.latin(PrayerTimes.fmt(ht[hidx])), 22, darkH ? 0xFFE8C98A : 0xFF8A6B28, false));
    } catch (Throwable ignored) { }
    cd = Ui.tv(this, "--:--:--", 26, darkH ? 0xFFE8C98A : 0xFF8A6B28, true);
    ov.addView(cd);
    ov.addView(Ui.tv(this, "متبقي على موعد الصلاة", 12, ink2H, false));
    cdTarget = hnx == null ? 0 : hnx.millis;
    hf.addView(ov, new FrameLayout.LayoutParams(-1, -2, Gravity.TOP));
    hf.setOnClickListener(v -> startActivity(new Intent(this, PrayerActivity.class)));
    LinearLayout.LayoutParams hfl = new LinearLayout.LayoutParams(-1, -2);
    hfl.setMargins(Store.dp(this, 10), Store.dp(this, 8), Store.dp(this, 10), 0);
    root.addView(hf, hfl);
    // five prayer times, the current one highlighted
    try {
      double[] pt = PrayerTimes.today(this).t;
      LinearLayout ps = new LinearLayout(this);
      ps.setBackground(Store.box(darkH ? 0x22000000 : 0x22FFFFFF, 18, this, 0, 0));
      ps.setPadding(Store.dp(this, 4), Store.dp(this, 10), Store.dp(this, 4), Store.dp(this, 10));
      for (int i = 0; i < 6; i++) {
        if (i == 1) continue;
        LinearLayout col = new LinearLayout(this); col.setOrientation(LinearLayout.VERTICAL); col.setGravity(Gravity.CENTER);
        boolean curP = i == hidx;
        col.addView(Ui.tv(this, PrayerTimes.NAMES[i], 13, curP ? Store.theme(this)[2] : Store.tx2(this), true));
        col.addView(Ui.tv(this, Num.latin(PrayerTimes.fmt(pt[i])), 12, Store.tx(this), curP));
        if (curP) {
          col.setBackground(Store.box(darkH ? 0x33FFFFFF : 0x14000000, 14, this, 0, 0));
        }
        ps.addView(col, new LinearLayout.LayoutParams(0, -2, 1f));
      }
      LinearLayout.LayoutParams psl = new LinearLayout.LayoutParams(-1, -2);
      psl.setMargins(Store.dp(this, 14), Store.dp(this, 10), Store.dp(this, 14), 0);
      ps.setOnClickListener(v -> startActivity(new Intent(this, PrayerActivity.class)));
      root.addView(ps, psl);
    } catch (Exception e) { }
    // ---- now / next cards ----
    try {
      double[] pt2 = PrayerTimes.today(this).t;
      long nowMs = System.currentTimeMillis();
      int nowIdx = -1;
      for (int i = 0; i < 6; i++) {
        if (i == 1) continue;
        long m = PrayerTimes.millisFor(this, 0, i);
        if (m > 0 && m <= nowMs) nowIdx = i;
      }
      PrayerCalc.Next pn2 = PrayerTimes.next(this);
      int nx2 = pn2 == null ? -1 : pn2.index;
      LinearLayout row = new LinearLayout(this);
      row.setOrientation(LinearLayout.HORIZONTAL);
      LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(-1, -2);
      rlp.setMargins(Store.dp(this, 6), Store.dp(this, 10), Store.dp(this, 6), 0);
      root.addView(row, rlp);
      LinearLayout c1 = Ui.card(this, row, null);
      ((LinearLayout.LayoutParams) c1.getLayoutParams()).weight = 1;
      c1.addView(Ui.tv(this, "الآن", 12, Store.theme(this)[2], true));
      c1.addView(Ui.tv(this, nowIdx < 0 ? "—" : PrayerTimes.NAMES[nowIdx], 26, Store.tx(this), true));
      c1.addView(Ui.tv(this, nowIdx < 0 ? "" : Num.latin(PrayerTimes.fmt(pt2[nowIdx])), 18, Color.GRAY, false));
      LinearLayout c2 = Ui.card(this, row, null);
      ((LinearLayout.LayoutParams) c2.getLayoutParams()).weight = 1;
      c2.addView(Ui.tv(this, "القادمة", 12, Store.theme(this)[2], true));
      c2.addView(Ui.tv(this, nx2 < 0 ? "—" : PrayerTimes.NAMES[nx2], 26, Store.tx(this), true));
      c2.addView(Ui.tv(this, nx2 < 0 ? "" : Num.latin(PrayerTimes.fmt(pt2[nx2])), 18, Color.GRAY, false));
      cd2 = Ui.tv(this, "--:--:--", 18, Store.theme(this)[2], true);
      c2.addView(cd2);
    } catch (Exception ignored) { }

    // ---- prayer tracker ----
    try {
      LinearLayout tr = Ui.card(this, root, "متتبع الصلاة");
      LinearLayout dots = new LinearLayout(this);
      for (int i = 0; i < 6; i++) {
        if (i == 1) continue;
        final int idx = i;
        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setGravity(Gravity.CENTER);
        boolean done = sp.getBoolean("prayed_" + Store.today() + "_" + idx, false);
        TextView dot = Ui.tv(this, done ? "●" : "○", 24, done ? Store.theme(this)[2] : Store.tx2(this), true);
        dot.setGravity(Gravity.CENTER);
        dot.setOnClickListener(v -> {
          boolean cur = Store.p(this).getBoolean("prayed_" + Store.today() + "_" + idx, false);
          Store.p(this).edit().putBoolean("prayed_" + Store.today() + "_" + idx, !cur).apply();
          build();
        });
        col.addView(dot);
        col.addView(Ui.tv(this, PrayerTimes.NAMES[i], 12, Store.tx2(this), false));
        dots.addView(col, new LinearLayout.LayoutParams(0, -2, 1f));
      }
      tr.addView(dots);
      tr.addView(Ui.tv(this, "اضغط النقطة عشان تسجل الصلاة في وقتها", 12, Color.GRAY, false));
    } catch (Exception ignored) { }

    // ---- khatma session ----
    try {
      Khatma k = Khatma.active(this);
      LinearLayout kc = Ui.card(this, root, "جلسة الختمة");
      if (k == null) {
        kc.addView(Ui.tv(this, "لسه مفيش ختمة شغالة. ابدأ واحدة وحدد الورد اليومي.", 13, Color.GRAY, false));
      } else {
        QuranIndex qi = Wird.q(this);
        int pct = qi == null ? 0 : k.percent(qi, this);
        kc.addView(Ui.tv(this, (k.name == null || k.name.trim().isEmpty() ? "ختمتي" : k.name), 18, Store.tx(this), true));
        kc.addView(Ui.tv(this, Num.latin("خلصت " + pct + "% من الختمة"), 13, Color.GRAY, false));
        ProgressBar kb = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
        kb.setMax(100); kb.setProgress(pct);
        kc.addView(kb);
      }
      kc.setOnClickListener(v -> startActivity(new Intent(this, KhatmaActivity.class)));
    } catch (Throwable ignored) { }

    // ---- continue reading ----
    try {
      int page = sp.getInt("quran_reader_page", 1);
      LinearLayout rc = Ui.card(this, root, "متابعة القراءة");
      rc.addView(Ui.tv(this, Num.latin("آخر صفحة وقفت عندها: " + page + " من 604"), 14, Store.tx(this), false));
      rc.setOnClickListener(v -> startActivity(new Intent(this, QuranReaderActivity.class)));
    } catch (Throwable ignored) { }

    View wird = wirdCard();
    if (wird != null) root.addView(wird);
    // hero: next prayer with live countdown
    try {
      double[] pt = PrayerTimes.today(this).t;
      PrayerCalc.Next pnx = PrayerTimes.next(this);
      int nx = pnx == null ? -1 : pnx.index; // never the sunrise; after Isha this is tomorrow's Fajr
      LinearLayout hero = new LinearLayout(this);
      hero.setOrientation(LinearLayout.VERTICAL);
      hero.setBackground(Store.grad(T[0], T[1], 26, this, T[2], 1));
      hero.setPadding(Store.dp(this, 20), Store.dp(this, 18), Store.dp(this, 20), Store.dp(this, 14));
      hero.addView(Ui.tv(this, "الصلاة القادمة", 14, 0xCCFFFFFF, false));
      hero.addView(Ui.tv(this, nx < 0 ? "غير متاح" : PrayerTimes.NAMES[nx] + (pnx.tomorrow ? " (غدًا)" : ""), 34, Color.WHITE, true));
      cd = Ui.tv(this, "--:--:--", 30, T[2], true);
      hero.addView(cd);
      hero.addView(Ui.tv(this, "متبقي على موعد الصلاة", 13, 0xCCFFFFFF, false));
      cdTarget = pnx == null ? 0 : pnx.millis;
      LinearLayout ps = new LinearLayout(this);
      ps.setBackground(Store.box(0x33FFFFFF, 16, this, 0, 0));
      ps.setPadding(Store.dp(this, 4), Store.dp(this, 8), Store.dp(this, 4), Store.dp(this, 8));
      for (int i = 0; i < 6; i++) {
        if (i == 1) continue;
        LinearLayout col = new LinearLayout(this); col.setOrientation(LinearLayout.VERTICAL); col.setGravity(Gravity.CENTER);
        boolean curP = i == nx;
        col.addView(Ui.tv(this, PrayerTimes.NAMES[i], 13, curP ? T[2] : 0xCCFFFFFF, true));
        col.addView(Ui.tv(this, PrayerTimes.fmt(pt[i]), 12, curP ? Color.WHITE : 0xCCFFFFFF, curP));
        ps.addView(col, new LinearLayout.LayoutParams(0, -2, 1f));
      }
      LinearLayout.LayoutParams psl = new LinearLayout.LayoutParams(-1, -2); psl.topMargin = Store.dp(this, 12);
      hero.addView(ps, psl);
      LinearLayout.LayoutParams hl = new LinearLayout.LayoutParams(-1, -2); hl.setMargins(Store.dp(this, 14), Store.dp(this, 8), Store.dp(this, 14), 0);
      hero.setOnClickListener(v -> startActivity(new Intent(this, PrayerActivity.class)));
      root.addView(hero, hl);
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
      JSONArray H = new JSONArray(Store.asset(this, "hadith_v2.json"));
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
  private void toggle() {
    SharedPreferences sp = Store.p(this);
    if (!sp.getBoolean("on", true)) {
      if (!Settings.canDrawOverlays(this)) { Toast.makeText(this, "اسمح بالظهور فوق التطبيقات من الإعدادات", Toast.LENGTH_LONG).show(); Ui.go(this, 3); return; }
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

