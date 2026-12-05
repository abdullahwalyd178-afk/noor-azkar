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
    root = Ui.page(this, "المزيد والإعدادات", 4);
    final LinearLayout hub = Ui.card(this, root, "الأقسام");
    final java.util.LinkedHashMap<String, View> sec = new java.util.LinkedHashMap<String, View>();
    LinearLayout pw = Ui.card(this, root, "التشغيل");
    sec.put("pw", pw);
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
    sec.put("ds", ds);
    Switch dk = new Switch(this); dk.setText("الوضع الليلي"); dk.setChecked(Store.dark(this));
    dk.setTextColor(Store.tx(this)); ds.addView(dk);
    dk.setOnCheckedChangeListener((v, c) -> { sp.edit().putBoolean("dark", c).apply(); build(); });
    Switch warm = new Switch(this);
    warm.setText("وضع ليلي مريح (ألوان دافئة أقل إزعاجًا)");
    warm.setTextColor(Store.tx(this));
    warm.setChecked(Store.warm(this));
    warm.setOnCheckedChangeListener((v, c) -> { sp.edit().putBoolean("warm", c).putBoolean("dark", c || Store.dark(this)).apply(); build(); });
    ds.addView(warm);
    LinearLayout up = Ui.card(this, root, "التحديث");
    sec.put("up", up);
    final TextView upT = Ui.tv(this, "التطبيق بيقارن نفسه بآخر إصدار منشور على GitHub، وبيقدر ينزّل التحديث ويثبّته من جواه.", 13, Store.tx2(this), false);
    up.addView(upT);
    final Button chk = Ui.btn(this, "تحقق من وجود تحديث", T[1], Color.WHITE);
    chk.setOnClickListener(v -> {
      upT.setText("بتحقق...");
      chk.setEnabled(false);
      Update.check(this, (newer, remote, apkUrl, err) -> {
        chk.setEnabled(true);
        if (err != null) { upT.setText(err); return; }
        if (!newer) {
          int local = Update.localVersionCode(this);
          upT.setText(remote > 0 && remote < local
              ? "آخر إصدار منشور على GitHub v" + remote + "، وإنت على نسخة أحدث منها (" + local + ")."
              : "إنت على آخر إصدار (" + local + ").");
          return;
        }
        upT.setText("في نسخة أحدث (v" + remote + ").");
        chk.setText("نزّل وثبّت v" + remote);
        chk.setOnClickListener(v2 -> startUpdate(remote, apkUrl, upT, chk));
      });
    });
    up.addView(chk);
    Button repo = Ui.btn(this, "افتح صفحة الإصدارات", 0xFFE6DCC3, T[0]);
    repo.setOnClickListener(v -> Update.openReleases(this));
    up.addView(repo);
    final int pendV = Update.pendingVersion(this);
    final String pendU = Update.pendingUrl(this);
    if (pendV > 0 && pendU.length() > 0 && Update.canInstall(this)) {
      Update.clearPending(this);
      upT.setText("الإذن اتدّى. بنكمّل تنزيل v" + pendV + "...");
      startUpdate(pendV, pendU, upT, chk);
    }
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
    sec.put("bk", backup);
    backup.addView(Ui.tv(this, "احفظ إعداداتك وأذكارك المخصصة والمفضلة والتقدم اليومي في ملف JSON محلي، أو استعدها على هذا الجهاز. لا يتضمن النسخ صورة الخلفية الشخصية.", 13, Store.tx2(this), false));
    Button backupButton = Ui.btn(this, "فتح النسخ الاحتياطي والاستعادة", T[1], Color.WHITE);
    backup.addView(backupButton);
    backupButton.setOnClickListener(v -> startActivity(new Intent(this, BackupRestoreActivity.class)));
    // unlock
    LinearLayout u = Ui.card(this, root, "عند فتح الهاتف");
    sec.put("u", u);
    Switch us = new Switch(this); us.setText("إظهار شاشة كاملة عند فتح القفل"); us.setChecked(sp.getBoolean("unlock_on", true));
    u.addView(us);
    us.setOnCheckedChangeListener((v, c) -> { sp.edit().putBoolean("unlock_on", c).apply(); WatchService.refresh(); });
    RadioGroup rg = new RadioGroup(this);
    String[] names = {"بطاقة ذكر (تتغير كل مرة)", "صورة: اللهم صل وسلم على نبينا محمد", "صورة: صل على النبي (سوداء)", "صورتي أنا", "صوري (بتتغير كل مرة)"};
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
    final TextView picsCount = Ui.tv(this, "عدد صورك: " + Pics.count(this) + " — بتتعرض واحدة كل مرة عند فتح القفل", 13, Store.tx2(this), false);
    u.addView(picsCount);
    Button pickMany = Ui.btn(this, "أضف صور (تقدر تختار أكتر من صورة مرة واحدة)", 0xFFE6DCC3, T[0]); u.addView(pickMany);
    pickMany.setOnClickListener(v -> { Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT); i.addCategory(Intent.CATEGORY_OPENABLE);
      i.setType("image/*"); i.putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true); startActivityForResult(i, 8); });
    Button clearPics = Ui.btn(this, "امسح كل صوري", 0xFFE6DCC3, T[0]); u.addView(clearPics);
    clearPics.setOnClickListener(v -> {
      int n = Pics.clear(this);
      WatchService.refresh();
      picsCount.setText("عدد صورك: " + Pics.count(this) + " — بتتعرض واحدة كل مرة عند فتح القفل");
      Toast.makeText(this, "اتمسح " + n + " صورة", Toast.LENGTH_SHORT).show();
    });
    Button tu = Ui.btn(this, "جرّب الآن", T[1], Color.WHITE); u.addView(tu);
    tu.setOnClickListener(v -> test("TEST_UNLOCK"));
    // popup
    LinearLayout p = Ui.card(this, root, "الأذكار الصغيرة");
    sec.put("p", p);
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
    LinearLayout pc = Ui.card(this, root, "شكل وحجم ومكان النافذة الصغيرة");
    pc.addView(Ui.tv(this, "كل تعديل يتحفظ فورًا ويظهر في النافذة الجاية. اضغط جرّب الآن لتشوفه.", 13, Store.tx2(this), false));
    Ui.seek(this, pc, "العرض", "%", "popup_w", 30, 100, 94);
    Ui.seek(this, pc, "الارتفاع", "%", "popup_h", 10, 70, 25);
    Ui.seek(this, pc, "المكان رأسيًا (0 = أعلى، 100 = أسفل)", "", "popup_y", 0, 100, "bottom".equals(sp.getString("popup_pos", "top")) ? 92 : 4);
    Ui.seek(this, pc, "المكان أفقيًا (سالب = يمين، موجب = يسار)", "", "popup_x", -50, 50, 0);
    Ui.seek(this, pc, "حجم الخط", "", "popup_ts", 12, 48, 21);
    Ui.seek(this, pc, "الشفافية (100 = معتم)", "%", "popup_op", 30, 100, 100);
    Ui.seek(this, pc, "مدة الظهور", " ثانية", "popup_secs", 3, 120, 25);
    Button rs = Ui.btn(this, "رجوع للإعدادات الافتراضية", 0xFFE6DCC3, T[0]); pc.addView(rs);
    rs.setOnClickListener(v -> { sp.edit().remove("popup_w").remove("popup_h").remove("popup_y").remove("popup_x").remove("popup_ts").remove("popup_op").remove("popup_secs").remove("popup_pos").apply(); build(); });
    Button tp2 = Ui.btn(this, "جرّب الآن", T[1], Color.WHITE); pc.addView(tp2);
    tp2.setOnClickListener(v -> test("TEST_POPUP"));
    LinearLayout kc = Ui.card(this, root, "إيه اللي يظهر في النافذة الصغيرة؟");
    kc.addView(Ui.tv(this, "قفل أي نوع عشان ما يظهرش. التصنيف للعرض فقط ولا يغير نص أي ذكر. لو قفلت الكل مش هتظهر نوافذ.", 13, Store.tx2(this), false));
    String[][] kinds = {{"pc_dhikr", "الأذكار (تسبيح وتهليل وتحميد واستغفار وغيرها)"}, {"pc_dua", "الأدعية (اللهم... ربنا... رب...)"}, {"pc_custom", "الأذكار والأدعية اللي أضفتها أنا"}};
    for (final String[] k : kinds) {
      Switch ksw = new Switch(this); ksw.setText(k[1]); ksw.setTextColor(Store.tx(this)); ksw.setChecked(sp.getBoolean(k[0], true));
      ksw.setOnCheckedChangeListener((v, c) -> { sp.edit().putBoolean(k[0], c).apply(); ZekrWidget.refresh(this); });
      kc.addView(ksw);
    }
    Button az = Ui.btn(this, "إدارة الأذكار والأدعية", T[1], Color.WHITE); p.addView(az);
    az.setOnClickListener(v -> Ui.go(this, 1));
    // permissions
    LinearLayout g = Ui.card(this, root, "الصلاحيات (مهم)");
    sec.put("g", g);
    g.addView(Ui.tv(this, "1) اسمح بالظهور فوق التطبيقات.\n2) إعدادات التطبيق > استخدام البطارية > اسمح بالنشاط في الخلفية.\n3) فعّل التشغيل التلقائي (Auto-launch).\n4) في الريسنت اضغط على القفل 🔒 فوق التطبيق.", 14, Color.DKGRAY, false));
    Button o = Ui.btn(this, "السماح بالظهور فوق التطبيقات", 0xFFE6DCC3, T[0]); g.addView(o);
    o.setOnClickListener(v -> askOverlay());
    Button ap = Ui.btn(this, "إعدادات التطبيق (بطارية / تشغيل تلقائي)", 0xFFE6DCC3, T[0]); g.addView(ap);
    ap.setOnClickListener(v -> startActivity(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:" + getPackageName()))));
    String[][] rows = {
      {"\u26A1", "التشغيل", "تشغيل أو إيقاف خدمة الأذكار", "pw"},
      {"\uD83C\uDFA8", "المظهر والقراءة", "الوضع الليلي والدافئ وحجم الخط", "ds"},
      {"\uD83D\uDD14", "شاشة القفل", "الذكر لما تفتح الهاتف واختيار الصورة", "u"},
      {"\uD83D\uDCAC", "الأذكار الصغيرة", "نذكرة كل فترة وحجمها ومكانها", "p"},
      {"\uD83D\uDCBE", "النسخ الاحتياطي", "احفظ إعداداتك أو استعدها على نفس الجهاز", "bk"},
      {"\u2B06", "التحديث", "التحقق من إصدار جديد وتنزيله", "up"},
      {"\uD83D\uDD10", "الصلاحيات", "الظهور فوق التطبيقات والبطارية", "g"},
    };
    for (int i = 0; i < rows.length; i++) {
      final View target = sec.get(rows[i][3]);
      if (target == null) continue;
      hub.addView(sectionRow(rows[i][0], rows[i][1], rows[i][2], () -> jumpTo(target)));
      if (i < rows.length - 1) {
        View line = new View(this);
        line.setBackgroundColor(Store.dark(this) ? 0xFF394354 : 0xFFE8E5DC);
        LinearLayout.LayoutParams ll = new LinearLayout.LayoutParams(-1, Math.max(1, Store.dp(this, 0.7f)));
        ll.setMargins(Store.dp(this, 4), 0, Store.dp(this, 4), 0);
        hub.addView(line, ll);
      }
    }

    root.addView(new View(this), new LinearLayout.LayoutParams(-1, Store.dp(this, 20)));
    Ui.tint(root, this);
  }
  /** One settings section: round icon on the right (RTL), title, one-line description, chevron on the left. */
  private LinearLayout sectionRow(String icon, String title, String desc, Runnable onClick) {
    final int[] T = Store.theme(this);
    LinearLayout row = new LinearLayout(this);
    row.setOrientation(LinearLayout.HORIZONTAL);
    row.setGravity(Gravity.CENTER_VERTICAL);
    row.setMinimumHeight(Store.dp(this, 62));
    row.setPadding(0, Store.dp(this, 8), 0, Store.dp(this, 8));

    TextView ic = Ui.tv(this, icon, 17, Color.WHITE, false);
    ic.setGravity(Gravity.CENTER);
    ic.setBackground(Store.box(T[1], 22, this, 0, 0));
    LinearLayout.LayoutParams il = new LinearLayout.LayoutParams(Store.dp(this, 44), Store.dp(this, 44));
    il.setMargins(Store.dp(this, 2), 0, Store.dp(this, 14), 0);
    row.addView(ic, il);

    LinearLayout texts = new LinearLayout(this);
    texts.setOrientation(LinearLayout.VERTICAL);
    TextView t1 = Ui.tv(this, title, 15, Store.tx(this), true);
    TextView t2 = Ui.tv(this, desc, 11, Store.tx2(this), false);
    t2.setPadding(0, Store.dp(this, 2), 0, 0);
    texts.addView(t1);
    texts.addView(t2);
    row.addView(texts, new LinearLayout.LayoutParams(0, -2, 1f));

    TextView chev = Ui.tv(this, "\u2039", 24, Store.tx2(this), false);
    chev.setPadding(Store.dp(this, 8), 0, Store.dp(this, 4), 0);
    row.addView(chev);

    row.setOnClickListener(v -> onClick.run());
    return row;
  }

  /** Scrolls the page to the card this section stands for. */
  private void jumpTo(View target) {
    if (root == null || target == null) return;
    android.view.ViewParent par = root.getParent();
    if (par instanceof android.widget.ScrollView) {
      ((android.widget.ScrollView) par).smoothScrollTo(0, Math.max(0, target.getTop() - Store.dp(this, 10)));
    } else {
      target.requestFocus();
    }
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
    if (rq == 8 && rs == RESULT_OK && d != null) {
      java.util.ArrayList<Uri> picked = new java.util.ArrayList<Uri>();
      if (d.getClipData() != null) {
        ClipData cd = d.getClipData();
        for (int i = 0; i < cd.getItemCount(); i++) if (cd.getItemAt(i).getUri() != null) picked.add(cd.getItemAt(i).getUri());
      } else if (d.getData() != null) picked.add(d.getData());
      int saved = 0, failed = 0;
      long stamp = System.currentTimeMillis();
      for (Uri uri : picked) {
        File dst = new File(Pics.dir(this), String.format(java.util.Locale.US, "%013d.jpg", stamp++));
        if (savePic(uri, dst)) saved++; else failed++;
      }
      if (saved > 0) Store.p(this).edit().putInt("mode", 4).apply();
      WatchService.refresh();
      Toast.makeText(this, "اتحفظت " + saved + " صورة" + (failed > 0 ? " وفشل " + failed : ""), Toast.LENGTH_LONG).show();
      build();
    }
  }

  /** Copies one picked picture into the app's private folder. It is never uploaded anywhere. */
  private boolean savePic(Uri uri, File dst) {
    InputStream in = null; OutputStream out = null; File tmp = new File(dst.getPath() + ".tmp");
    try {
      in = getContentResolver().openInputStream(uri);
      if (in == null) return false;
      out = new FileOutputStream(tmp);
      byte[] buf = new byte[8192]; int n; long total = 0;
      while ((n = in.read(buf)) > 0) { out.write(buf, 0, n); total += n; if (total > 40L * 1024 * 1024) throw new IOException("file too large"); }
      out.flush(); out.close(); out = null;
      BitmapFactory.Options o = new BitmapFactory.Options(); o.inJustDecodeBounds = true;
      BitmapFactory.decodeFile(tmp.getPath(), o);
      if (o.outWidth <= 0 || o.outHeight <= 0) throw new IOException("not a valid image");
      if (!tmp.renameTo(dst)) throw new IOException("cannot save image");
      return true;
    } catch (Exception e) {
      return false;
    } finally {
      try { if (in != null) in.close(); } catch (IOException e) {}
      try { if (out != null) out.close(); } catch (IOException e) {}
      if (tmp.exists()) tmp.delete();
    }
  }

  /** Downloads the release APK and hands it to the Android installer. */
  private void startUpdate(final int version, final String apkUrl, final TextView status, final Button act) {
    if (!Update.canInstall(this)) {
      Update.rememberPending(this, version, apkUrl);
      status.setText("أول مرة أندرويد بيطلب منك تسمح للتطبيق بتثبيت تطبيقات. الزرّار ده بيفتح الإعدادات، سمح وارجع والتنزيل هيكمّل لوحده.");
      act.setText("اسمح للتطبيق بتثبيت التطبيقات");
      act.setEnabled(true);
      act.setOnClickListener(v -> Update.askInstallPermission(this));
      Update.askInstallPermission(this);
      return;
    }
    act.setEnabled(false);
    status.setText("بنزّل التحديث... 0%");
    Update.download(this, apkUrl, version, new Update.Progress() {
      public void onProgress(int percent, long bytes) {
        status.setText(percent < 0 ? "بنزّل التحديث... " + (bytes / (1024 * 1024)) + " ميجا" : "بنزّل التحديث... " + percent + "%");
      }
      public void onDone(java.io.File apk, String error) {
        act.setEnabled(true);
        if (error != null) { status.setText(error); act.setText("جرّب تاني"); return; }
        status.setText("خلص التنزيل. هتفتح شاشة التثبيت، دوس \"تثبيت\".");
        Update.install(SettingsActivity.this, apk);
      }
    });
  }
}

