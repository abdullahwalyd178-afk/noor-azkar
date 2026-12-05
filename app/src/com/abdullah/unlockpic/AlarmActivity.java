package com.abdullah.unlockpic;

import android.app.Activity;
import android.app.KeyguardManager;
import android.content.Context;
import android.content.Intent;
import android.graphics.Color;
import android.os.Build;
import android.os.Bundle;
import android.view.Gravity;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

/**
 * Full-screen alarm screen: dismiss stops the ring, snooze rings again after the snooze time.
 *
 * When opened for the adhan (extra "adhan" == true) it does NOT start the beeper — the adhan is
 * already playing through AdhanService — and both buttons stop the adhan (snooze replays the
 * adhan after 10 minutes instead of the beep).
 *
 * Taken from the 30 Nov 2026 data/salatuk-import version unchanged (main's AlarmActivity is
 * identical to the one that version was based on).
 */
public class AlarmActivity extends Activity {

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
    final int[] T = Store.theme(this);
    LinearLayout root = new LinearLayout(this);
    root.setOrientation(LinearLayout.VERTICAL);
    root.setGravity(Gravity.CENTER);
    root.setBackgroundColor(Store.dark(this) ? 0xFF101318 : 0xFFF4EFE4);
    root.setLayoutDirection(android.view.View.LAYOUT_DIRECTION_RTL);
    TextView t = Ui.tv(this, what == null ? "تنبيه" : what, 30, Store.dark(this) ? T[2] : T[0], true);
    t.setGravity(Gravity.CENTER);
    root.addView(t);
    if (detail != null && detail.length() > 0) {
      TextView d = Ui.tv(this, detail, 16, Store.tx(this), false);
      d.setGravity(Gravity.CENTER);
      d.setPadding(Store.dp(this, 24), Store.dp(this, 16), Store.dp(this, 24), 0);
      root.addView(d);
    }
    Button stop = Ui.btn(this, "إيقاف", 0xFF2E9E5B, Color.WHITE);
    stop.setOnClickListener(v -> { RingService.stop(this); AdhanService.stop(this); finish(); });
    root.addView(stop);
    Button snooze = Ui.btn(this, "تأجيل 10 دقائق", 0xFFE0A500, 0xFF3A2A00);
    snooze.setOnClickListener(v -> {
      if (adhan) Alarms.snoozeAdhan(this, 10, adhanIdx);
      else Alarms.snooze(this, 10, what, detail);
      RingService.stop(this);
      AdhanService.stop(this);
      finish();
    });
    root.addView(snooze);
    setContentView(root);
    // The beeper starts only for a normal ring: for the adhan, AdhanService is already playing.
    if (!adhan) RingService.start(this);
  }

}
