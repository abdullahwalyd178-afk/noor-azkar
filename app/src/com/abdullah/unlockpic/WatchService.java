package com.abdullah.unlockpic;
import android.app.*;
import android.content.*;
import android.graphics.*;
import android.os.*;
import android.provider.Settings;
import android.util.DisplayMetrics;
import android.view.*;
import android.widget.*;
import java.io.File;
public class WatchService extends Service {
  private View unlockView, popupView;
  private final Handler h = new Handler(Looper.getMainLooper());
  private final Runnable tick = new Runnable() { public void run() { onTick(); } };
  private final Runnable autoHide = new Runnable() { public void run() { hidePopup(); } };
  private final BroadcastReceiver r = new BroadcastReceiver() {
    public void onReceive(Context c, Intent i) {
      String act = i.getAction();
      if (Intent.ACTION_USER_PRESENT.equals(act)) { if (Store.p(c).getBoolean("unlock_on", true)) showUnlock(); }
      else if (Store.p(c).getBoolean("unlock_on", true)) { if (Intent.ACTION_SCREEN_OFF.equals(act)) preView = null; prebuild(); }
    }
  };
  public void onCreate() {
    super.onCreate();
    fg();
    IntentFilter fl = new IntentFilter(Intent.ACTION_USER_PRESENT);
    fl.addAction(Intent.ACTION_SCREEN_OFF); fl.addAction(Intent.ACTION_SCREEN_ON);
    registerReceiver(r, fl);
    h.post(new Runnable() { public void run() { if (Store.p(WatchService.this).getBoolean("unlock_on", true)) prebuild(); } });
  }
  private void fg() {
    NotificationChannel ch = new NotificationChannel("w", "نور الأذكار", NotificationManager.IMPORTANCE_MIN);
    getSystemService(NotificationManager.class).createNotificationChannel(ch);
    Notification n = new Notification.Builder(this, "w").setContentTitle("نور الأذكار شغّال")
        .setSmallIcon(android.R.drawable.ic_menu_gallery).build();
    startForeground(1, n);
  }
  public int onStartCommand(Intent i, int f, int s) {
    fg();
    String a = i == null ? null : i.getAction();
    if ("TEST_POPUP".equals(a)) { showPopup(Store.randomZekr(this)); }
    else if ("TEST_UNLOCK".equals(a)) { showUnlock(); }
    h.removeCallbacks(tick);
    schedule();
    return START_STICKY;
  }
  private long intervalMs() {
    int m = Store.p(this).getInt("interval", 45);
    return Math.max(1, m) * 60000L;
  }
  private void schedule() {
    if (Store.p(this).getBoolean("popup_on", true)) h.postDelayed(tick, intervalMs());
  }
  private void onTick() {
    if (!Store.p(this).getBoolean("popup_on", true)) return;
    PowerManager pm = getSystemService(PowerManager.class);
    KeyguardManager km = getSystemService(KeyguardManager.class);
    boolean ok = pm.isInteractive() && !km.isKeyguardLocked() && unlockView == null && popupView == null;
    if (ok) {
      String z = Store.nextPopupZekr(this);
      if (z != null) showPopup(z);
      schedule();
    } else {
      h.postDelayed(tick, 60000L);
    }
  }
  private View preView; private WindowManager.LayoutParams preP;
  private void prebuild() {
    if (preView != null || unlockView != null || !Settings.canDrawOverlays(this)) return;
    try {
      int mode = Store.p(this).getInt("mode", 0);
      View v = null;
      if (mode == 1) v = imageView(BitmapFactory.decodeResource(getResources(), R.drawable.img_beige));
      else if (mode == 2) v = imageView(BitmapFactory.decodeResource(getResources(), R.drawable.img_black));
      else if (mode == 3) {
        File f = new File(getFilesDir(), "pic");
        Bitmap b = f.exists() ? BitmapFactory.decodeFile(f.getPath()) : null;
        if (b != null) v = imageView(b);
      }
      if (v == null) v = cardView();
      v.setOnClickListener(new View.OnClickListener() { public void onClick(View x) { hideUnlock(); } });
      DisplayMetrics rm = new DisplayMetrics();
      getSystemService(WindowManager.class).getDefaultDisplay().getRealMetrics(rm);
      WindowManager.LayoutParams p = new WindowManager.LayoutParams(rm.widthPixels, rm.heightPixels,
          WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
          WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN | WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS
          | WindowManager.LayoutParams.FLAG_FULLSCREEN | WindowManager.LayoutParams.FLAG_LAYOUT_INSET_DECOR,
          PixelFormat.OPAQUE);
      p.gravity = Gravity.TOP | Gravity.LEFT;
      p.x = 0; p.y = 0;
      p.windowAnimations = 0;
      p.layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS;
      try { p.setFitInsetsTypes(0); } catch (Throwable t) {}
      v.setSystemUiVisibility(View.SYSTEM_UI_FLAG_HIDE_NAVIGATION | View.SYSTEM_UI_FLAG_FULLSCREEN
          | View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY | View.SYSTEM_UI_FLAG_LAYOUT_STABLE
          | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN);
      preView = v; preP = p;
    } catch (Throwable t) { preView = null; }
  }
  private void showUnlock() {
    if (unlockView != null || !Settings.canDrawOverlays(this)) return;
    if (preView == null) prebuild();
    if (preView == null) return;
    View v = preView; WindowManager.LayoutParams p = preP;
    preView = null; preP = null;
    unlockView = v;
    getSystemService(WindowManager.class).addView(v, p);
  }
  private View imageView(Bitmap b) {
    ImageView iv = new ImageView(this);
    iv.setBackgroundColor(b.getPixel(2, 2));
    iv.setScaleType(ImageView.ScaleType.CENTER_CROP);
    iv.setImageBitmap(b);
    return iv;
  }
  private View cardView() {
    LinearLayout l = new LinearLayout(this);
    l.setOrientation(LinearLayout.VERTICAL);
    l.setGravity(Gravity.CENTER);
    l.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
    l.setBackground(Store.grad(Store.theme(this)[0], Store.theme(this)[1], 0, this, 0, 0));
    int pad = Store.dp(this, 28);
    l.setPadding(pad, pad, pad, pad);
    TextView t1 = new TextView(this);
    t1.setText("✦ ذِكْر ✦"); t1.setTextColor(Store.theme(this)[2]); t1.setTextSize(22);
    t1.setGravity(Gravity.CENTER);
    LinearLayout card = new LinearLayout(this);
    card.setGravity(Gravity.CENTER);
    card.setBackground(Store.grad(Color.parseColor("#E9DFCF"), Color.parseColor("#CDBFA6"), 28, this, Store.theme(this)[2], 3));
    int cp = Store.dp(this, 24);
    card.setPadding(cp, cp * 2, cp, cp * 2);
    TextView t = new TextView(this);
    t.setText(Store.randomZekr(this)); t.setTextColor(Color.parseColor("#3A2A10")); t.setTextSize(28);
    t.setGravity(Gravity.CENTER); t.setLineSpacing(0, 1.3f);
    card.addView(t, new LinearLayout.LayoutParams(-1, -2));
    LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
    lp.topMargin = Store.dp(this, 24); lp.bottomMargin = Store.dp(this, 24);
    TextView t3 = new TextView(this);
    t3.setText("اضغط في أي مكان للإغلاق"); t3.setTextColor(Color.parseColor("#BBD3F5")); t3.setTextSize(15);
    t3.setGravity(Gravity.CENTER);
    l.addView(t1); l.addView(card, lp); l.addView(t3);
    return l;
  }
  private void showPopup(String z) {
    if (popupView != null || !Settings.canDrawOverlays(this)) return;
    DisplayMetrics dm = getResources().getDisplayMetrics();
    FrameLayout f = new FrameLayout(this);
    f.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
    f.setBackground(Store.grad(Store.theme(this)[0], Store.theme(this)[1], 22, this, Store.theme(this)[2], 2));
    TextView t = new TextView(this);
    t.setText(z); t.setTextColor(Color.WHITE); t.setTextSize(21); t.setGravity(Gravity.CENTER);
    t.setLineSpacing(0, 1.25f); t.setTypeface(Typeface.DEFAULT_BOLD);
    int pd = Store.dp(this, 16);
    t.setPadding(pd, pd, pd, pd);
    f.addView(t, new FrameLayout.LayoutParams(-1, -1));
    f.setOnClickListener(new View.OnClickListener() { public void onClick(View x) { hidePopup(); } });
    WindowManager.LayoutParams p = new WindowManager.LayoutParams(dm.widthPixels - Store.dp(this, 24), dm.heightPixels / 4,
        WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
        WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE | WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL,
        PixelFormat.TRANSLUCENT);
    boolean bottom = "bottom".equals(Store.p(this).getString("popup_pos", "top"));
    p.gravity = (bottom ? Gravity.BOTTOM : Gravity.TOP) | Gravity.CENTER_HORIZONTAL;
    p.y = Store.dp(this, bottom ? 48 : 40);
    popupView = f;
    getSystemService(WindowManager.class).addView(f, p);
    h.removeCallbacks(autoHide);
    h.postDelayed(autoHide, 25000L);
  }
  private void hideUnlock() {
    if (unlockView != null) { try { getSystemService(WindowManager.class).removeView(unlockView); } catch (Exception e) {} unlockView = null; }
    h.postDelayed(new Runnable() { public void run() { if (Store.p(WatchService.this).getBoolean("unlock_on", true)) prebuild(); } }, 1500);
  }
  private void hidePopup() {
    if (popupView != null) { try { getSystemService(WindowManager.class).removeView(popupView); } catch (Exception e) {} popupView = null; }
  }
  public void onDestroy() { h.removeCallbacksAndMessages(null); hideUnlock(); hidePopup(); unregisterReceiver(r); super.onDestroy(); }
  public IBinder onBind(Intent i) { return null; }
}
