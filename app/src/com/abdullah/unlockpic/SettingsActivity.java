package com.abdullah.unlockpic;
import android.app.Activity;
import android.content.*;
import android.graphics.*;
import android.net.Uri;
import android.os.Bundle;
import android.provider.Settings;
import android.text.InputType;
import android.view.*;
import android.widget.*;
import java.io.*;
public class SettingsActivity extends Activity {
  private LinearLayout root;
  protected void onResume() { super.onResume(); build(); }
  private void build() {
    final SharedPreferences sp = Store.p(this);
    final int[] T = Store.theme(this);
    root = Ui.page(this, "⚙ المزيد والإعدادات", 4);
    LinearLayout pw = Ui.card(this, root, "التشغيل");
    final boolean on = sp.getBoolean("on", false);
    pw.addView(Ui.tv(this, (on ? "شغّال ✓" : "متوقف") + "  |  الإذن: " + (Settings.canDrawOverlays(this) ? "تمام" : "ناقص"), 15, Color.DKGRAY, false));
    Button tg = Ui.btn(this, on ? "إيقاف" : "تشغيل", T[2], T[0]); pw.addView(tg);
    tg.setOnClickListener(v -> {
      if (!sp.getBoolean("on", false)) {
        if (!Settings.canDrawOverlays(this)) { askOverlay(); return; }
        sp.edit().putBoolean("on", true).apply(); startForegroundService(new Intent(this, WatchService.class));
      } else { sp.edit().putBoolean("on", false).apply(); stopService(new Intent(this, WatchService.class)); }
      build(); });
    LinearLayout ds = Ui.card(this, root, "المظهر");
    Switch dk = new Switch(this); dk.setText("الوضع الليلي"); dk.setChecked(Store.dark(this));
    dk.setTextColor(Store.tx(this)); ds.addView(dk);
    dk.setOnCheckedChangeListener((v, c) -> { sp.edit().putBoolean("dark", c).apply(); build(); });
    ds.addView(Ui.tv(this, "حجم الخط", 15, Color.DKGRAY, true));
    RadioGroup fg = new RadioGroup(this); fg.setOrientation(RadioGroup.HORIZONTAL);
    String[] fn = {"صغير", "عادي", "كبير", "كبير جدًا"};
    final int[] fontIds = new int[fn.length];
    for (int i = 0; i < fn.length; i++) {
      RadioButton rb = new RadioButton(this); rb.setText(fn[i]); rb.setTextColor(Store.tx(this));
      fontIds[i] = View.generateViewId(); rb.setId(fontIds[i]); fg.addView(rb);
    }
    int fontChoice = Math.max(0, Math.min(fn.length - 1, sp.getInt("fs", 1)));
    fg.check(fontIds[fontChoice]);
    fg.setOnCheckedChangeListener((g2, id) -> {
      for (int i = 0; i < fontIds.length; i++) {
        if (fontIds[i] == id) { sp.edit().putInt("fs", i).apply(); build(); break; }
      }
    });
    ds.addView(fg);
    LinearLayout backup = Ui.card(this, root, "النسخ الاحتياطي والاستعادة");
    backup.addView(Ui.tv(this, "احفظ إعداداتك وأذكارك المخصصة والمفضلة والتقدم اليومي في ملف JSON محلي، أو استعدها على هذا الجهاز. لا يتضمن النسخ صورة الخلفية الشخصية.", 13, Store.tx2(this), false));
    Button backupButton = Ui.btn(this, "فتح النسخ الاحتياطي والاستعادة", T[1], Color.WHITE);
    backup.addView(backupButton);
    backupButton.setOnClickListener(v -> startActivity(new Intent(this, BackupRestoreActivity.class)));
    // unlock
    LinearLayout u = Ui.card(this, root, "عند فتح الهاتف");
    Switch us = new Switch(this); us.setText("إظهار شاشة كاملة عند فتح القفل"); us.setChecked(sp.getBoolean("unlock_on", true));
    u.addView(us);
    us.setOnCheckedChangeListener((v, c) -> { sp.edit().putBoolean("unlock_on", c).apply(); WatchService.refresh(); });
    RadioGroup rg = new RadioGroup(this);
    String[] names = {"بطاقة ذكر (تتغير كل مرة)", "صورة: اللهم صل وسلم على نبينا محمد", "صورة: صل على النبي (سوداء)", "صورتي أنا"};
    final int[] modeIds = new int[names.length];
    for (int i = 0; i < names.length; i++) {
      RadioButton rb = new RadioButton(this); rb.setText(names[i]);
      modeIds[i] = View.generateViewId(); rb.setId(modeIds[i]); rg.addView(rb);
    }
    int modeChoice = Math.max(0, Math.min(names.length - 1, sp.getInt("mode", 0)));
    rg.check(modeIds[modeChoice]);
    rg.setOnCheckedChangeListener((g, id) -> {
      for (int i = 0; i < modeIds.length; i++) {
        if (modeIds[i] == id) { sp.edit().putInt("mode", i).apply(); WatchService.refresh(); break; }
      }
    });
    u.addView(rg);
    Button pick = Ui.btn(this, "اختار صورتي من المعرض", 0xFFE6DCC3, T[0]); u.addView(pick);
    pick.setOnClickListener(v -> { Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT); i.addCategory(Intent.CATEGORY_OPENABLE);
      i.setType("image/*"); startActivityForResult(i, 7); });
    Button tu = Ui.btn(this, "جرّب الآن", T[1], Color.WHITE); u.addView(tu);
    tu.setOnClickListener(v -> test("TEST_UNLOCK"));
    // popup
    LinearLayout p = Ui.card(this, root, "الأذكار الصغيرة");
    Switch ps = new Switch(this); ps.setText("نافذة ذكر صغيرة كل فترة (ربع الشاشة)"); ps.setChecked(sp.getBoolean("popup_on", true));
    p.addView(ps);
    ps.setOnCheckedChangeListener((v, c) -> { sp.edit().putBoolean("popup_on", c).apply(); reload(); });
    p.addView(Ui.tv(this, "كل كام دقيقة؟ (أو اختار المعدل من الرئيسية)", 15, Color.DKGRAY, false));
    final EditText iv = new EditText(this); iv.setInputType(InputType.TYPE_CLASS_NUMBER); iv.setText(String.valueOf(sp.getInt("interval", 45)));
    p.addView(iv);
    Button sv = Ui.btn(this, "حفظ المدة", 0xFFE6DCC3, T[0]); p.addView(sv);
    sv.setOnClickListener(v -> { int m = 45; try { m = Integer.parseInt(iv.getText().toString().trim()); } catch (Exception e) {}
      m = Math.max(1, Math.min(1440, m)); sp.edit().putInt("interval", m).apply(); iv.setText(String.valueOf(m)); reload();
      Toast.makeText(this, "تم: كل " + m + " دقيقة", Toast.LENGTH_SHORT).show(); });
    p.addView(Ui.tv(this, "مكان النافذة الصغيرة على الشاشة", 15, Color.DKGRAY, true));
    RadioGroup pg = new RadioGroup(this); pg.setOrientation(RadioGroup.HORIZONTAL);
    RadioButton r1 = new RadioButton(this); r1.setText("أعلى الشاشة"); r1.setTextColor(Store.tx(this)); r1.setId(View.generateViewId());
    RadioButton r2 = new RadioButton(this); r2.setText("أسفل الشاشة"); r2.setTextColor(Store.tx(this)); r2.setId(View.generateViewId());
    pg.addView(r1); pg.addView(r2);
    pg.check("bottom".equals(sp.getString("popup_pos", "top")) ? r2.getId() : r1.getId());
    pg.setOnCheckedChangeListener((g2, id) -> sp.edit().putString("popup_pos", id == r2.getId() ? "bottom" : "top").apply());
    p.addView(pg);
    Button az = Ui.btn(this, "إدارة الأذكار والأدعية", T[1], Color.WHITE); p.addView(az);
    az.setOnClickListener(v -> Ui.go(this, 1));
    Button tp = Ui.btn(this, "جرّب الآن", T[1], Color.WHITE); p.addView(tp);
    tp.setOnClickListener(v -> test("TEST_POPUP"));
    // permissions
    LinearLayout g = Ui.card(this, root, "الصلاحيات (مهم)");
    g.addView(Ui.tv(this, "1) اسمح بالظهور فوق التطبيقات.\n2) إعدادات التطبيق > استخدام البطارية > اسمح بالنشاط في الخلفية.\n3) فعّل التشغيل التلقائي (Auto-launch).\n4) في الريسنت اضغط على القفل 🔒 فوق التطبيق.", 14, Color.DKGRAY, false));
    Button o = Ui.btn(this, "السماح بالظهور فوق التطبيقات", 0xFFE6DCC3, T[0]); g.addView(o);
    o.setOnClickListener(v -> askOverlay());
    Button ap = Ui.btn(this, "إعدادات التطبيق (بطارية / تشغيل تلقائي)", 0xFFE6DCC3, T[0]); g.addView(ap);
    ap.setOnClickListener(v -> startActivity(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:" + getPackageName()))));
    root.addView(new View(this), new LinearLayout.LayoutParams(-1, Store.dp(this, 20)));
    Ui.tint(root, this);
  }
  private void askOverlay() { startActivity(new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:" + getPackageName()))); }
  private void test(String action) {
    if (!Settings.canDrawOverlays(this)) { askOverlay(); return; }
    Intent i = new Intent(this, WatchService.class); i.setAction(action); startForegroundService(i);
  }
  private void reload() { if (Store.p(this).getBoolean("on", false)) startForegroundService(new Intent(this, WatchService.class)); }
  protected void onActivityResult(int rq, int rs, Intent d) {
    if (rq == 7 && rs == RESULT_OK && d != null && d.getData() != null) {
      File tmp = new File(getFilesDir(), "pic.tmp");
      boolean ok = false;
      InputStream in = null; OutputStream out = null;
      try {
        in = getContentResolver().openInputStream(d.getData());
        if (in == null) throw new IOException("no input stream");
        out = new FileOutputStream(tmp);
        byte[] buf = new byte[8192]; int n; long total = 0;
        while ((n = in.read(buf)) > 0) { out.write(buf, 0, n); total += n; if (total > 40L * 1024 * 1024) throw new IOException("file too large"); }
        out.flush(); out.close(); out = null;
        BitmapFactory.Options o = new BitmapFactory.Options(); o.inJustDecodeBounds = true;
        BitmapFactory.decodeFile(tmp.getPath(), o);
        if (o.outWidth <= 0 || o.outHeight <= 0) throw new IOException("not a valid image");
        File dst = new File(getFilesDir(), "pic");
        if (dst.exists() && !dst.delete()) throw new IOException("cannot replace old image");
        if (!tmp.renameTo(dst)) throw new IOException("cannot save image");
        ok = true;
      } catch (Exception e) {
        Toast.makeText(this, "فشل حفظ الصورة: " + e.getMessage(), Toast.LENGTH_LONG).show();
      } finally {
        try { if (in != null) in.close(); } catch (IOException e) {}
        try { if (out != null) out.close(); } catch (IOException e) {}
        if (!ok && tmp.exists()) tmp.delete();
      }
      if (ok) {
        Store.p(this).edit().putInt("mode", 3).apply();
        WatchService.refresh();
        Toast.makeText(this, "تم حفظ الصورة", Toast.LENGTH_SHORT).show();
        build();
      }
    }
  }
}
