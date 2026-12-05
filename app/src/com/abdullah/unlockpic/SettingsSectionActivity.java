package com.abdullah.unlockpic;

import android.app.Activity;
import android.content.*;
import android.graphics.*;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.text.InputType;
import android.view.*;
import android.widget.*;
import java.io.*;

/**
 * One section of the settings, on its own page (WP5).
 *
 * SettingsActivity is now only a hub of section rows; tapping a row opens this activity with
 * extra "sec" (power / popup / lock / appearance / backup / update / permissions) and it
 * shows only that section's settings. The back button at the top — and the system back
 * button — return to the hub. Prayer/adhan settings are the exception: they live in
 * RemindersActivity, with the prayer toggles, and the hub opens that screen directly.
 *
 * Every card below is moved verbatim from the old single-page SettingsActivity: same
 * preference keys, same Arabic texts, same behaviour. The one structural fix: the font-size
 * picker now sits inside the "المظهر" card where it belongs (it used to be added to that
 * card only after the update card had been created). WP4 defaults apply: the "on" switch
 * reads true by default, so a fresh install shows the service as ON.
 */
public class SettingsSectionActivity extends Activity {

  private LinearLayout root;
  private SharedPreferences sp;
  private int[] T;

  protected void onCreate(Bundle b) { super.onCreate(b); build(); }

  protected void onResume() { super.onResume(); build(); }

  private String sec() {
    String s = getIntent() == null ? null : getIntent().getStringExtra("sec");
    return s == null ? "power" : s;
  }

  private String titleFor(String sec) {
    if ("popup".equals(sec)) return "الأذكار الصغيرة والنافذة";
    if ("lock".equals(sec)) return "عند فتح الهاتف";
    if ("appearance".equals(sec)) return "المظهر والقراءة";
    if ("backup".equals(sec)) return "النسخ الاحتياطي والاستعادة";
    if ("update".equals(sec)) return "التحديث";
    if ("permissions".equals(sec)) return "الصلاحيات";
    return "التشغيل";
  }

  private void build() {
    sp = Store.p(this);
    T = Store.theme(this);
    String sec = sec();
    root = Ui.page(this, null, -1);
    SettingsActivity.banner(this, root, titleFor(sec), "إعدادات القسم بتتحفظ فورًا", true);
    if ("popup".equals(sec)) buildPopup();
    else if ("lock".equals(sec)) buildLock();
    else if ("appearance".equals(sec)) buildAppearance();
    else if ("backup".equals(sec)) buildBackup();
    else if ("update".equals(sec)) buildUpdate();
    else if ("permissions".equals(sec)) buildPermissions();
    else buildPower();
    Ui.tint(root, this);
  }

  // ---- التشغيل ----

  private void buildPower() {
    LinearLayout pw = Ui.card(this, root, "التشغيل");
    final boolean on = sp.getBoolean("on", true);
    pw.addView(Ui.tv(this, (on ? "شغّال ✓" : "متوقف") + "  |  الإذن: " + (Settings.canDrawOverlays(this) ? "تمام" : "ناقص"), 15, Color.DKGRAY, false));
    Button tg = Ui.btn(this, on ? "إيقاف" : "تشغيل", T[2], T[0]); pw.addView(tg);
    tg.setOnClickListener(v -> {
      if (!sp.getBoolean("on", true)) {
        if (!Settings.canDrawOverlays(this)) { askOverlay(); return; }
        sp.edit().putBoolean("on", true).apply(); startForegroundService(new Intent(this, WatchService.class));
      } else { sp.edit().putBoolean("on", false).apply(); stopService(new Intent(this, WatchService.class)); }
      build(); });
  }

  // ---- الأذكار الصغيرة والنافذة ----

  private void buildPopup() {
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
    Button az = Ui.btn(this, "إدارة الأذكار والأدعية", T[1], Color.WHITE); p.addView(az);
    az.setOnClickListener(v -> Ui.go(this, 1));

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
    rs.setOnClickListener(v -> {
      sp.edit().remove("popup_w").remove("popup_h").remove("popup_y").remove("popup_x").remove("popup_ts").remove("popup_op").remove("popup_secs").remove("popup_pos").apply();
      build(); });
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
  }

  // ---- عند فتح الهاتف ----

  private void buildLock() {
    LinearLayout u = Ui.card(this, root, "عند فتح الهاتف");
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
    u.addView(Ui.tv(this, "شكل الصورة على الشاشة", 14, Store.tx(this), true));
    final String[] fitNames = {"ملء الشاشة بالقص (الافتراضي)", "الصورة كاملة بدون قص", "تمديد لتملأ الشاشة"};
    RadioGroup fg = new RadioGroup(this);
    final int[] fitIds = new int[fitNames.length];
    for (int i = 0; i < fitNames.length; i++) {
      RadioButton rb = new RadioButton(this); rb.setText(fitNames[i]); rb.setTextColor(Store.tx(this));
      fitIds[i] = View.generateViewId(); rb.setId(fitIds[i]); fg.addView(rb);
    }
    fg.check(fitIds[Math.max(0, Math.min(fitNames.length - 1, sp.getInt("img_fit", 0)))]);
    fg.setOnCheckedChangeListener((g, id) -> {
      for (int i = 0; i < fitIds.length; i++) if (fitIds[i] == id) { sp.edit().putInt("img_fit", i).apply(); WatchService.refresh(); break; }
    });
    u.addView(fg);
    Button tu = Ui.btn(this, "جرّب الآن", T[1], Color.WHITE); u.addView(tu);
    tu.setOnClickListener(v -> test("TEST_UNLOCK"));
  }

  // ---- المظهر والقراءة ----

  private void buildAppearance() {
    // Theme picker: the same eight palettes the mushaf menu offers, in the reading section.
    LinearLayout th = Ui.card(this, root, "الثيم");
    th.addView(Ui.tv(this, "٨ ثيمات للقراءة، بيتطبق على المصحف والتفاسير والقرآن.", 13, Store.tx2(this), false));
    LinearLayout grid = null;
    for (int i = 0; i < MushafSkin.THEME_NAMES.length; i++) {
      if (i % 4 == 0) {
        grid = new LinearLayout(this);
        grid.setOrientation(LinearLayout.HORIZONTAL);
        th.addView(grid);
      }
      LinearLayout.LayoutParams cl = new LinearLayout.LayoutParams(0, -2, 1f);
      cl.setMargins(Store.dp(this, 3), Store.dp(this, 6), Store.dp(this, 3), 0);
      grid.addView(themeCell(i), cl);
    }

    // Reciter and the tafsir that opens first from the mushaf.
    LinearLayout rc = Ui.card(this, root, "القارئ");
    final TextView rn = Ui.tv(this, MushafStore.RECITER_NAMES[MushafStore.reciter(this)], 15, Store.tx(this), true);
    rc.addView(rn);
    Button cr = Ui.btn(this, "تغيير القارئ", T[2], T[0]);
    cr.setOnClickListener(v -> new android.app.AlertDialog.Builder(this).setTitle("اختار القارئ")
        .setSingleChoiceItems(MushafStore.RECITER_NAMES, MushafStore.reciter(this), (d, w) -> {
          MushafStore.setReciter(this, w);
          AyahAudio.stop();
          rn.setText(MushafStore.RECITER_NAMES[w]);
          d.dismiss();
        }).show());
    rc.addView(cr);

    LinearLayout tf = Ui.card(this, root, "التفسير المفضّل");
    tf.addView(Ui.tv(this, "التفسير اللي يفتح أول لما تضغط تفسير من المصحف.", 13, Store.tx2(this), false));
    RadioGroup tg = new RadioGroup(this);
    final int[] tids = new int[Tafsir.SHORT.length];
    for (int i = 0; i < Tafsir.SHORT.length; i++) {
      RadioButton rb = new RadioButton(this);
      rb.setText(Tafsir.SHORT[i]);
      rb.setTextColor(Store.tx(this));
      tids[i] = View.generateViewId();
      rb.setId(tids[i]);
      tg.addView(rb);
    }
    tg.check(tids[Math.max(0, Math.min(Tafsir.SHORT.length - 1, sp.getInt("tafsir_book", 0)))]);
    tg.setOnCheckedChangeListener((g2, id) -> {
      for (int i = 0; i < tids.length; i++) {
        if (tids[i] == id) { sp.edit().putInt("tafsir_book", i).apply(); break; }
      }
    });
    tf.addView(tg);

    LinearLayout ds = Ui.card(this, root, "المظهر");
    Switch dk = new Switch(this); dk.setText("الوضع الليلي"); dk.setChecked(Store.dark(this));
    dk.setTextColor(Store.tx(this)); ds.addView(dk);
    dk.setOnCheckedChangeListener((v, c) -> { sp.edit().putBoolean("dark", c).apply(); build(); });
    Switch warm = new Switch(this);
    warm.setText("وضع ليلي مريح (ألوان دافئة أقل إزعاجًا)");
    warm.setTextColor(Store.tx(this));
    warm.setChecked(Store.warm(this));
    warm.setOnCheckedChangeListener((v, c) -> { sp.edit().putBoolean("warm", c).putBoolean("dark", c || Store.dark(this)).apply(); build(); });
    ds.addView(warm);
    // Font size lives in this card (it used to be appended to it only after the update card was built).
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
  }

  /** One theme's miniature preview: a band, two text lines and a chip, in that theme's own colours. */
  private View themeCell(final int idx) {
    int[] c = MushafSkin.preview(idx);
    boolean on = MushafSkin.theme(this) == idx;
    LinearLayout cell = new LinearLayout(this);
    cell.setOrientation(LinearLayout.VERTICAL);
    cell.setGravity(Gravity.CENTER_HORIZONTAL);
    LinearLayout mini = new LinearLayout(this);
    mini.setOrientation(LinearLayout.VERTICAL);
    mini.setBackground(Store.box(c[0], 10, this, on ? c[2] : c[8], on ? 2 : 1));
    mini.setPadding(Store.dp(this, 4), Store.dp(this, 4), Store.dp(this, 4), Store.dp(this, 5));
    TextView band = Ui.tv(this, "سورة", 8, c[4], true);
    band.setGravity(Gravity.CENTER);
    band.setBackground(Store.box(c[7], 5, this, 0, 0));
    mini.addView(band, new LinearLayout.LayoutParams(-1, Store.dp(this, 13)));
    View l1 = new View(this);
    l1.setBackgroundColor(c[5]);
    LinearLayout.LayoutParams ll1 = new LinearLayout.LayoutParams(-1, Store.dp(this, 2));
    ll1.topMargin = Store.dp(this, 7);
    ll1.leftMargin = Store.dp(this, 4);
    mini.addView(l1, ll1);
    View l2 = new View(this);
    l2.setBackgroundColor(c[6]);
    LinearLayout.LayoutParams ll2 = new LinearLayout.LayoutParams(-1, Store.dp(this, 2));
    ll2.topMargin = Store.dp(this, 5);
    ll2.rightMargin = Store.dp(this, 12);
    mini.addView(l2, ll2);
    TextView chip = Ui.tv(this, "ذكر", 8, c[2], true);
    chip.setGravity(Gravity.CENTER);
    chip.setBackground(Store.box(c[3], 5, this, 0, 0));
    LinearLayout.LayoutParams cl2 = new LinearLayout.LayoutParams(Store.dp(this, 28), Store.dp(this, 13));
    cl2.topMargin = Store.dp(this, 7);
    mini.addView(chip, cl2);
    cell.addView(mini, new LinearLayout.LayoutParams(-1, Store.dp(this, 76)));
    TextView name = Ui.tv(this, (on ? "\u2713 " : "") + MushafSkin.THEME_NAMES[idx], 11,
        on ? c[2] : Store.tx2(this), on);
    name.setGravity(Gravity.CENTER);
    cell.addView(name);
    cell.setOnClickListener(v -> {
      MushafSkin.setTheme(this, idx);
      Store.p(this).edit().putBoolean("dark",
          idx == MushafSkin.THEME_DARK || idx == MushafSkin.THEME_AMOLED).apply();
      build();
    });
    return cell;
  }

  // ---- النسخ الاحتياطي والاستعادة ----

  private void buildBackup() {
    LinearLayout backup = Ui.card(this, root, "النسخ الاحتياطي والاستعادة");
    backup.addView(Ui.tv(this, "احفظ إعداداتك وأذكارك المخصصة والمفضلة والتقدم اليومي في ملف JSON محلي، أو استعدها على هذا الجهاز. لا يتضمن النسخ صورة الخلفية الشخصية.", 13, Store.tx2(this), false));
    Button backupButton = Ui.btn(this, "فتح النسخ الاحتياطي والاستعادة", T[1], Color.WHITE);
    backup.addView(backupButton);
    backupButton.setOnClickListener(v -> startActivity(new Intent(this, BackupRestoreActivity.class)));
  }

  // ---- التحديث ----

  private void buildUpdate() {
    LinearLayout up = Ui.card(this, root, "التحديث");
    final TextView upT = Ui.tv(this, "التطبيق بيقارن نفسه بآخر إصدار منشور على GitHub، وبيقدر ينزّل التحديث ويثبّته من جواه.", 13, Store.tx2(this), false);
    up.addView(upT);
    final Button chk = Ui.btn(this, "تحقق من وجود تحديث", T[1], Color.WHITE);
    chk.setOnClickListener(v -> {
      upT.setText("بتحقق...");
      chk.setEnabled(false);
      Update.check(this, (newer, remote, apkUrl, err) -> {
        chk.setEnabled(true);
        if (err != null) { upT.setText(err); return; }
        if (!newer) { upT.setText("إنت على آخر إصدار (" + Update.localVersionCode(this) + ")."); return; }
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
  }

  // ---- الصلاحيات ----

  private void buildPermissions() {

    // Wird reminder permissions: notifications, exact alarms, full-screen intent and DND access.
    LinearLayout wr = Ui.card(this, root, "تذكير الورد");
    wr.addView(Ui.tv(this, "التذكير محتاج إذن الإشعارات، وإذن المنبهات الدقيقة، ولو عايز الشاشة الكاملة تفتح من نفسه محتاج إذن الشاشة الكاملة.", 13, Store.tx2(this), false));
    Button notif = Ui.btn(this, "إذن الإشعارات", T[2], T[0]);
    notif.setOnClickListener(v -> {
      if (Build.VERSION.SDK_INT >= 33) {
        requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"}, 91);
      } else {
        Intent i2 = new Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS);
        i2.putExtra(Settings.EXTRA_APP_PACKAGE, getPackageName());
        startActivity(i2);
      }
    });
    wr.addView(notif);
    Button exact = Ui.btn(this, "إذن المنبهات الدقيقة", T[2], T[0]);
    exact.setOnClickListener(v -> {
      if (Build.VERSION.SDK_INT >= 31) {
        try {
          startActivity(new Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM,
              android.net.Uri.parse("package:" + getPackageName())));
        } catch (Exception e) {
          startActivity(new Intent(Settings.ACTION_SETTINGS));
        }
      } else {
        Toast.makeText(this, "مش محتاج إذن على النسخة دي.", Toast.LENGTH_SHORT).show();
      }
    });
    wr.addView(exact);
    Button full = Ui.btn(this, "إذن الشاشة الكاملة", T[2], T[0]);
    full.setOnClickListener(v -> {
      if (Build.VERSION.SDK_INT >= 34) {
        try {
          startActivity(new Intent("android.settings.MANAGE_APP_USE_FULL_SCREEN_INTENT",
              android.net.Uri.parse("package:" + getPackageName())));
        } catch (Exception e) {
          startActivity(new Intent(Settings.ACTION_SETTINGS));
        }
      } else {
        Toast.makeText(this, "الشاشة الكاملة مسموحة على النسخة دي.", Toast.LENGTH_SHORT).show();
      }
    });
    wr.addView(full);
    Button dnd = Ui.btn(this, "إذن الوصول لعدم الإزعاج", T[2], T[0]);
    dnd.setOnClickListener(v -> {
      try {
        startActivity(new Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS));
      } catch (Exception e) {
        startActivity(new Intent(Settings.ACTION_SETTINGS));
      }
    });
    wr.addView(dnd);
    LinearLayout g = Ui.card(this, root, "الصلاحيات (مهم)");
    g.addView(Ui.tv(this, "1) اسمح بالظهور فوق التطبيقات.\n2) إعدادات التطبيق > استخدام البطارية > اسمح بالنشاط في الخلفية.\n3) فعّل التشغيل التلقائي (Auto-launch).\n4) في الريسنت اضغط على القفل 🔒 فوق التطبيق.", 14, Color.DKGRAY, false));
    Button o = Ui.btn(this, "السماح بالظهور فوق التطبيقات", 0xFFE6DCC3, T[0]); g.addView(o);
    o.setOnClickListener(v -> askOverlay());
    Button ap = Ui.btn(this, "إعدادات التطبيق (بطارية / تشغيل تلقائي)", 0xFFE6DCC3, T[0]); g.addView(ap);
    ap.setOnClickListener(v -> startActivity(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:" + getPackageName()))));
  }

  // ---- helpers (moved verbatim from the old SettingsActivity) ----

  private void askOverlay() { startActivity(new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:" + getPackageName()))); }

  private void test(String action) {
    if (!Settings.canDrawOverlays(this)) { askOverlay(); return; }
    Intent i = new Intent(this, WatchService.class); i.setAction(action); startForegroundService(i);
  }

  private void reload() { if (Store.p(this).getBoolean("on", true)) startForegroundService(new Intent(this, WatchService.class)); }

  protected void onActivityResult(int rq, int rs, Intent d) {
    if (rq == 7 && rs == RESULT_OK && d != null && d.getData() != null) {
      File dst = new File(getFilesDir(), "pic");
      if (ImageNorm.saveNormalised(this, d.getData(), dst)) {
        Store.p(this).edit().putInt("mode", 3).apply();
        WatchService.refresh();
        Toast.makeText(this, "تم حفظ الصورة", Toast.LENGTH_SHORT).show();
        build();
      } else {
        Toast.makeText(this, "الصورة دي مش اتقرت (صيغة مش مدعومة على التليفون ده). جرّب صورة تانية.", Toast.LENGTH_LONG).show();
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
    }
  }

  /** Copies one picked picture into the app's private folder. It is never uploaded anywhere. */
  private boolean savePic(Uri uri, File dst) {
    return ImageNorm.saveNormalised(this, uri, dst);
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
        Update.install(SettingsSectionActivity.this, apk);
      }
    });
  }

}
