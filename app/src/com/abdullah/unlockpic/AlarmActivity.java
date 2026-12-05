package com.abdullah.unlockpic;

import android.app.Activity;
import android.app.KeyguardManager;
import android.graphics.Color;
import android.os.Build;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.WindowManager;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.Calendar;

/**
 * Full-screen alarm screen: dismiss stops the ring, snooze rings again after the snooze time.
 *
 * When opened for the adhan (extra "adhan" == true) it does NOT start the beeper — the adhan is
 * already playing through AdhanService — and both buttons stop the adhan (snooze replays the
 * adhan after 10 minutes instead of the beep).
 *
 * The adhan screen follows the approved shape: a cream page, the crescent and the hijri date at the
 * top, one gold-framed card holding the prayer, its time and the two lines of the adhan, then the
 * stop button. Nothing here is typed as religious text: the prayer name and time come from
 * PrayerTimes, the two lines are the opening of the adhan itself.
 */
public class AlarmActivity extends Activity {

  private boolean dk;
  private int INK, MUTED, GREEN, GOLD, CARD, PAPER;

  protected void onCreate(Bundle b) {
    super.onCreate(b);
    if (Build.VERSION.SDK_INT >= 27) {
      setShowWhenLocked(true);
      setTurnScreenOn(true);
      KeyguardManager k = getSystemService(KeyguardManager.class);
      if (k != null) k.requestDismissKeyguard(this, null);
    }
    getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON | WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED
        | WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON | WindowManager.LayoutParams.FLAG_DISMISS_KEYGUARD);

    final boolean adhan = getIntent() != null && getIntent().getBooleanExtra("adhan", false);
    final int adhanIdx = getIntent() == null ? 0 : getIntent().getIntExtra("i", 0);
    String what = getIntent() == null ? "تنبيه" : getIntent().getStringExtra("what");
    String detail = getIntent() == null ? "" : getIntent().getStringExtra("detail");

    dk = Store.dark(this);
    if (dk) {
      PAPER = 0xFF0F2C24; CARD = 0xFF16302A; INK = 0xFFF4EEDB; MUTED = 0xFFA8BAAC;
      GREEN = 0xFF84D8A8; GOLD = 0xFFD6B060;
    } else {
      PAPER = 0xFFF6F2E7; CARD = 0xFFFFFDF8; INK = 0xFF20302A; MUTED = 0xFF7A8579;
      GREEN = 0xFF17604E; GOLD = 0xFFC39B4E;
    }

    LinearLayout root = new LinearLayout(this);
    root.setOrientation(LinearLayout.VERTICAL);
    root.setGravity(Gravity.CENTER_HORIZONTAL);
    root.setBackgroundColor(PAPER);
    root.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
    int pad = Store.dp(this, 22);
    root.setPadding(pad, Store.dp(this, 26), pad, Store.dp(this, 26));

    // ---- top: crescent, "الأذان", hijri date
    TextView moon = tv("☾", 26, GREEN, true);
    moon.setGravity(Gravity.CENTER);
    root.addView(moon);
    TextView head = tv(adhan ? "الأذان" : "تنبيه", 12, GREEN, false);
    head.setGravity(Gravity.CENTER);
    head.setPadding(0, Store.dp(this, 2), 0, 0);
    root.addView(head);
    TextView hij = tv(hijri(), 10, MUTED, false);
    hij.setGravity(Gravity.CENTER);
    hij.setPadding(0, Store.dp(this, 2), 0, Store.dp(this, 14));
    root.addView(hij);

    // ---- the framed card
    FrameLayout frame = new FrameLayout(this);
    LinearLayout.LayoutParams flp = new LinearLayout.LayoutParams(-1, -2);
    frame.setLayoutParams(flp);

    LinearLayout card = new LinearLayout(this);
    card.setOrientation(LinearLayout.VERTICAL);
    card.setGravity(Gravity.CENTER);
    card.setBackground(Store.box(CARD, 20, this, GOLD, 1));
    int cp = Store.dp(this, 26);
    card.setPadding(cp, Store.dp(this, 46), cp, Store.dp(this, 46));
    FrameLayout.LayoutParams clp = new FrameLayout.LayoutParams(-1, -2);
    clp.setMargins(Store.dp(this, 6), Store.dp(this, 6), Store.dp(this, 6), Store.dp(this, 6));
    card.setLayoutParams(clp);

    if (adhan) {
      PrayerCalc.Next nx = PrayerTimes.next(this);
      String name = nx == null ? (what == null ? "" : what) : PrayerTimes.NAMES[nx.index];
      String clock = nx == null ? "" : PrayerTimes.fmt(nx.tomorrow ? tomorrowTime(nx.index) : PrayerTimes.today(this).t[nx.index]);
      TextView pn = tv(name, 40, GREEN, true);
      pn.setGravity(Gravity.CENTER);
      card.addView(pn);
      TextView pt = tv(clock, 21, INK, true);
      pt.setGravity(Gravity.CENTER);
      pt.setPadding(0, Store.dp(this, 10), 0, 0);
      card.addView(pt);
    } else {
      TextView pn = tv(what == null ? "تنبيه" : what, 30, GREEN, true);
      pn.setGravity(Gravity.CENTER);
      card.addView(pn);
      if (detail != null && detail.length() > 0) {
        TextView d = tv(detail, 15, MUTED, false);
        d.setGravity(Gravity.CENTER);
        d.setPadding(0, Store.dp(this, 10), 0, 0);
        card.addView(d);
      }
    }

    TextView dia = tv("◆", 11, GOLD, false);
    dia.setGravity(Gravity.CENTER);
    dia.setPadding(0, Store.dp(this, 18), 0, Store.dp(this, 14));
    card.addView(dia);

    TextView l1 = tv("الله أكبر", 15, MUTED, false);
    l1.setGravity(Gravity.CENTER);
    card.addView(l1);
    TextView l2 = tv("حي على الصلاة", 15, MUTED, false);
    l2.setGravity(Gravity.CENTER);
    l2.setPadding(0, Store.dp(this, 10), 0, 0);
    card.addView(l2);

    final TextView iqama = tv("", 12, MUTED, true);
    iqama.setGravity(Gravity.CENTER);
    if (adhan) {
      iqama.setPadding(0, Store.dp(this, 18), 0, 0);
      card.addView(iqama);
      final int minutes = Math.max(1, Store.p(this).getInt("iqama_min", 10));
      final long until = System.currentTimeMillis() + minutes * 60000L;
      final android.os.Handler hh = new android.os.Handler(android.os.Looper.getMainLooper());
      hh.post(new Runnable() {
        public void run() {
          long left = until - System.currentTimeMillis();
          if (left <= 0) { iqama.setText("أقيمت الصلاة"); return; }
          long sec = left / 1000L;
          iqama.setText(Num.latin("الإقامة بعد " + String.format(java.util.Locale.US, "%02d:%02d", sec / 60L, sec % 60L)));
          hh.postDelayed(this, 1000L);
        }
      });
    }

    frame.addView(card);
    String[] corners = {"top|start", "top|end", "bottom|start", "bottom|end"};
    for (String cn : corners) {
      TextView dot = tv("◆", 9, GOLD, false);
      FrameLayout.LayoutParams dlp = new FrameLayout.LayoutParams(-2, -2);
      int g = 0;
      if (cn.contains("top")) g |= Gravity.TOP; else g |= Gravity.BOTTOM;
      if (cn.contains("start")) g |= Gravity.START; else g |= Gravity.END;
      dlp.gravity = g;
      dot.setLayoutParams(dlp);
      frame.addView(dot);
    }
    root.addView(frame);

    // ---- spacer, stop button, snooze, footer
    View space = new View(this);
    root.addView(space, new LinearLayout.LayoutParams(-1, 0, 1f));

    TextView stop = tv("إيقاف", 17, Color.WHITE, true);
    stop.setGravity(Gravity.CENTER);
    stop.setBackground(Store.box(GREEN, 26, this, 0, 0));
    stop.setPadding(0, Store.dp(this, 16), 0, Store.dp(this, 16));
    LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(-1, -2);
    slp.topMargin = Store.dp(this, 16);
    stop.setLayoutParams(slp);
    stop.setOnClickListener(v -> { RingService.stop(this); AdhanService.stop(this); finish(); });
    root.addView(stop);

    TextView snooze = tv("تأجيل 10 دقائق", 12, MUTED, false);
    snooze.setGravity(Gravity.CENTER);
    snooze.setPadding(0, Store.dp(this, 14), 0, Store.dp(this, 4));
    snooze.setOnClickListener(v -> {
      if (adhan) Alarms.snoozeAdhan(this, 10, adhanIdx);
      else Alarms.snooze(this, 10, what, detail);
      RingService.stop(this);
      AdhanService.stop(this);
      finish();
    });
    root.addView(snooze);

    TextView foot = tv("الصوت شغّال على قناة المنبه", 10, MUTED, false);
    foot.setGravity(Gravity.CENTER);
    foot.setPadding(0, Store.dp(this, 10), 0, 0);
    root.addView(foot);

    setContentView(root);
    // The beeper starts only for a normal ring: for the adhan, AdhanService is already playing.
    if (!adhan) RingService.start(this);
  }

  private TextView tv(String s, float sp, int color, boolean bold) {
    TextView t = new TextView(this);
    t.setText(Num.latin(s));
    t.setTextSize(sp);
    t.setTextColor(color);
    t.setTypeface(MushafSkin.ui(this, bold));
    t.setTextDirection(View.TEXT_DIRECTION_FIRST_STRONG);
    t.setIncludeFontPadding(true);
    return t;
  }

  private String hijri() {
    try {
      Calendar k = Calendar.getInstance();
      int[] h = HijriDate.toHijri(k.get(Calendar.YEAR), k.get(Calendar.MONTH) + 1, k.get(Calendar.DAY_OF_MONTH));
      if (h == null || h.length < 3) return "";
      return Num.latin(h[2] + " " + HijriDate.MONTHS[h[1] - 1] + " " + h[0]);
    } catch (Throwable e) {
      return "";
    }
  }

  private double tomorrowTime(int idx) {
    try {
      Calendar k = Calendar.getInstance();
      k.add(Calendar.DAY_OF_YEAR, 1);
      double[] ll = PrayerTimes.latlng(this);
      PrayerCalc.Result r = PrayerCalc.computeIn(PrayerTimes.zone(this), k.get(Calendar.YEAR), k.get(Calendar.MONTH) + 1,
          k.get(Calendar.DAY_OF_MONTH), ll[0], ll[1], PrayerTimes.method(this), PrayerCalc.HL_ANGLE_BASED);
      return r.t[idx];
    } catch (Throwable e) {
      return Double.NaN;
    }
  }
}
