package com.abdullah.unlockpic;

import android.app.Activity;
import android.content.*;
import android.graphics.Color;
import android.graphics.PorterDuff;
import android.os.Bundle;
import android.provider.Settings;
import android.view.Gravity;
import android.view.View;
import android.widget.*;
import org.json.JSONArray;
import org.json.JSONObject;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Locale;

public class MainActivity extends Activity {
  static final int[] LEVELS = {20, 45, 90, 240};
  static final String[] LEVEL_NAMES = {"عالي", "متوسط", "منخفض", "نادر"};

  protected void onCreate(Bundle b) {
    super.onCreate(b);
    if (android.os.Build.VERSION.SDK_INT >= 33)
      requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"}, 1);
  }

  protected void onResume() {
    super.onResume();
    build();
  }

  private void build() {
    final SharedPreferences sp = Store.p(this);
    final int[] theme = Store.theme(this);
    final int ink = Store.tx(this);
    final int muted = Store.tx2(this);
    final int accent = Store.dark(this) ? theme[2] : theme[0];

    LinearLayout root = Ui.page(this, null, 0);
    root.setPadding(0, 0, 0, Store.dp(this, 12));
    root.setBackgroundColor(Store.bg(this));
    root.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);

    // Brand header: restrained, high-contrast and consistent with the app palette.
    LinearLayout hero = new LinearLayout(this);
    hero.setOrientation(LinearLayout.VERTICAL);
    hero.setPadding(Store.dp(this, 22), Store.dp(this, 24), Store.dp(this, 22), Store.dp(this, 22));
    hero.setBackground(Store.grad(theme[0], theme[1], 0, this, 0, 0));
    TextView brand = Ui.tv(this, "نور الأذكار", 29, Color.WHITE, true);
    hero.addView(brand);
    TextView date = Ui.tv(this,
        new SimpleDateFormat("EEEE، d MMMM", new Locale("ar", "EG")).format(Calendar.getInstance().getTime()),
        13, 0xFFE9E5D7, false);
    LinearLayout.LayoutParams dateLp = new LinearLayout.LayoutParams(-1, -2);
    dateLp.topMargin = Store.dp(this, 4);
    hero.addView(date, dateLp);

    boolean serviceOn = sp.getBoolean("on", false);
    LinearLayout serviceRow = new LinearLayout(this);
    serviceRow.setGravity(Gravity.CENTER_VERTICAL);
    serviceRow.setPadding(Store.dp(this, 12), Store.dp(this, 9), Store.dp(this, 12), Store.dp(this, 9));
    serviceRow.setBackground(Store.box(0x22FFFFFF, 14, this, 0x33FFFFFF, 1));
    LinearLayout serviceInfo = new LinearLayout(this);
    serviceInfo.setOrientation(LinearLayout.VERTICAL);
    TextView serviceTitle = Ui.tv(this, "الأذكار المنبثقة", 15, Color.WHITE, true);
    TextView serviceSub = Ui.tv(this, serviceOn ? "التذكير يعمل حاليًا" : "فعّل التذكير ليصلك الذكر أثناء استخدامك", 11, 0xFFE9E5D7, false);
    serviceInfo.addView(serviceTitle);
    serviceInfo.addView(serviceSub);
    serviceRow.addView(serviceInfo, new LinearLayout.LayoutParams(0, -2, 1f));
    TextView serviceButton = Ui.tv(this, serviceOn ? "إيقاف" : "تشغيل", 13, theme[0], true);
    serviceButton.setGravity(Gravity.CENTER);
    serviceButton.setPadding(Store.dp(this, 16), Store.dp(this, 9), Store.dp(this, 16), Store.dp(this, 9));
    serviceButton.setBackground(Store.box(0xFFF2E8C9, 22, this, 0, 0));
    serviceButton.setOnClickListener(v -> toggle());
    serviceRow.addView(serviceButton);
    LinearLayout.LayoutParams srLp = new LinearLayout.LayoutParams(-1, -2);
    srLp.topMargin = Store.dp(this, 18);
    hero.addView(serviceRow, srLp);

    int interval = sp.getInt("interval", 45);
    TextView intervalLabel = Ui.tv(this, "تكرار ظهور الذكر", 12, 0xFFE9E5D7, true);
    LinearLayout.LayoutParams ilp = new LinearLayout.LayoutParams(-1, -2);
    ilp.topMargin = Store.dp(this, 12);
    hero.addView(intervalLabel, ilp);
    LinearLayout choices = new LinearLayout(this);
    choices.setGravity(Gravity.CENTER_VERTICAL);
    choices.setBackground(Store.box(0x22FFFFFF, 18, this, 0, 0));
    choices.setPadding(Store.dp(this, 4), Store.dp(this, 4), Store.dp(this, 4), Store.dp(this, 4));
    for (int i = 0; i < LEVELS.length; i++) {
      final int value = LEVELS[i];
      boolean selected = interval == value;
      TextView choice = Ui.tv(this, LEVEL_NAMES[i], 12, selected ? theme[0] : Color.WHITE, selected);
      choice.setGravity(Gravity.CENTER);
      choice.setPadding(0, Store.dp(this, 9), 0, Store.dp(this, 9));
      if (selected) choice.setBackground(Store.box(0xFFF2E8C9, 16, this, 0, 0));
      choice.setOnClickListener(v -> {
        sp.edit().putInt("interval", value).apply();
        reload();
        build();
      });
      choices.addView(choice, new LinearLayout.LayoutParams(0, -2, 1f));
    }
    LinearLayout.LayoutParams choicesLp = new LinearLayout.LayoutParams(-1, -2);
    choicesLp.topMargin = Store.dp(this, 6);
    hero.addView(choices, choicesLp);
    root.addView(hero);

    int hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY);
    final boolean morning = hour >= 4 && hour < 15;
    LinearLayout greeting = Ui.card(this, root, morning ? "صباحك ذكر وطمأنينة" : "مساؤك ذكر وطمأنينة");
    TextView greetingText = Ui.tv(this,
        morning ? "ابدأ يومك بأذكار الصباح، واجعل لك وردًا ثابتًا." : "اختم يومك بأذكار المساء، وخذ وقتًا للسكينة.",
        15, ink, false);
    greetingText.setLineSpacing(0, 1.25f);
    greeting.addView(greetingText);
    Button greetingAction = Ui.btn(this, morning ? "افتح أذكار الصباح" : "افتح أذكار المساء", theme[2], theme[0]);
    greeting.addView(greetingAction);
    greeting.setOnClickListener(v -> Ui.openCat(this, "me", !morning));
    greetingAction.setOnClickListener(v -> Ui.openCat(this, "me", !morning));

    // Prayer overview with a clear next-prayer emphasis.
    try {
      double[] times = PrayerTimes.today(this).t;
      PrayerCalc.Next next = PrayerTimes.next(this);
      LinearLayout prayer = Ui.card(this, root, "مواقيت الصلاة");
      if (next != null) {
        TextView nextName = Ui.tv(this,
            "الصلاة القادمة: " + PrayerTimes.NAMES[next.index] + (next.tomorrow ? " — غدًا" : ""),
            18, accent, true);
        prayer.addView(nextName);
        TextView nextTime = Ui.tv(this, new java.text.SimpleDateFormat("h:mm a", Locale.getDefault()).format(new java.util.Date(next.millis)), 25, ink, true);
        LinearLayout.LayoutParams ntp = new LinearLayout.LayoutParams(-1, -2);
        ntp.topMargin = Store.dp(this, 3);
        prayer.addView(nextTime, ntp);
      }
      LinearLayout schedule = new LinearLayout(this);
      schedule.setGravity(Gravity.CENTER_VERTICAL);
      schedule.setPadding(0, Store.dp(this, 12), 0, 0);
      for (int i = 0; i < 6; i++) {
        if (i == 1) continue;
        LinearLayout item = new LinearLayout(this);
        item.setOrientation(LinearLayout.VERTICAL);
        item.setGravity(Gravity.CENTER);
        boolean isNext = next != null && i == next.index;
        item.addView(Ui.tv(this, PrayerTimes.NAMES[i], 11, isNext ? accent : muted, isNext));
        item.addView(Ui.tv(this, PrayerTimes.fmt(times[i]), 12, ink, isNext));
        schedule.addView(item, new LinearLayout.LayoutParams(0, -2, 1f));
      }
      prayer.addView(schedule);
      prayer.setOnClickListener(v -> startActivity(new Intent(this, PrayerActivity.class)));
    } catch (Exception ignored) { }

    // Daily wird completion.
    try {
      JSONArray items = new JSONObject(Store.asset(this, "azkar_v2.json")).getJSONArray("items");
      int total = 0, completed = 0;
      String suffix = morning ? "m" : "e";
      for (int i = 0; i < items.length(); i++) {
        JSONObject item = items.getJSONObject(i);
        if (!"me".equals(item.optString("cat"))) continue;
        total++;
        if (Store.zget(this, item.optString("id") + suffix) == 0) completed++;
      }
      LinearLayout wird = Ui.card(this, root, morning ? "ورد الصباح اليوم" : "ورد المساء اليوم");
      TextView progressText = Ui.tv(this, completed + " من " + total + " ذكرًا", 14, ink, true);
      wird.addView(progressText);
      ProgressBar progress = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
      progress.setMax(Math.max(1, total));
      progress.setProgress(completed);
      progress.getProgressDrawable().setColorFilter(theme[2], PorterDuff.Mode.SRC_IN);
      LinearLayout.LayoutParams progressLp = new LinearLayout.LayoutParams(-1, Store.dp(this, 7));
      progressLp.topMargin = Store.dp(this, 10);
      wird.addView(progress, progressLp);
      wird.setOnClickListener(v -> Ui.openCat(this, "me", !morning));
    } catch (Exception ignored) { }

    addSectionTitle(root, "الوصول السريع");
    LinearLayout row1 = new LinearLayout(this);
    LinearLayout row2 = new LinearLayout(this);
    addQuickAction(row1, "الأذكار", "وردك وأدعية اليوم", "◉", () -> Ui.go(this, 1));
    addQuickAction(row1, "السبحة", "عداد التسبيح", "۞", () -> startActivity(new Intent(this, TasbeehActivity.class)));
    addQuickAction(row2, "المحفوظات", "ما حفظته من النصوص", "☆", () -> startActivity(new Intent(this, SearchActivity.class).putExtra("fav", true)));
    addQuickAction(row2, "البحث", "ابحث في الأذكار والأحاديث", "⌕", () -> startActivity(new Intent(this, SearchActivity.class)));
    addRow(root, row1);
    addRow(root, row2);

    // A compact horizontal category rail instead of a large grid of competing colors.
    addSectionTitle(root, "أقسام الأذكار");
    HorizontalScrollView categoriesScroll = new HorizontalScrollView(this);
    categoriesScroll.setHorizontalScrollBarEnabled(false);
    categoriesScroll.setFillViewport(false);
    LinearLayout categories = new LinearLayout(this);
    categories.setPadding(Store.dp(this, 10), Store.dp(this, 2), Store.dp(this, 10), Store.dp(this, 2));
    String[][] categoryData = {
      {"sleep", "النوم"}, {"after_prayer", "بعد الصلاة"}, {"food", "الطعام"},
      {"travel", "السفر"}, {"mosque", "المسجد"}, {"home", "المنزل"},
      {"distress", "الكرب"}, {"dua", "الأدعية"}, {"quran", "آيات"}
    };
    for (String[] data : categoryData) {
      TextView chip = Ui.tv(this, data[1], 13, accent, true);
      chip.setGravity(Gravity.CENTER);
      chip.setPadding(Store.dp(this, 16), Store.dp(this, 10), Store.dp(this, 16), Store.dp(this, 10));
      chip.setBackground(Store.box(Store.cardBg(this), 22, this,
          Store.dark(this) ? 0xFF465064 : 0xFFE3D9B8, 1));
      LinearLayout.LayoutParams chipLp = new LinearLayout.LayoutParams(-2, -2);
      chipLp.setMargins(Store.dp(this, 4), Store.dp(this, 4), Store.dp(this, 4), Store.dp(this, 4));
      categories.addView(chip, chipLp);
      chip.setOnClickListener(v -> Ui.openCat(this, data[0], false));
    }
    categoriesScroll.addView(categories);
    root.addView(categoriesScroll);

    // Personal deeds remain available, but no longer dominate the home screen.
    JSONArray deeds = Store.deeds(this);
    int done = 0;
    for (int i = 0; i < deeds.length(); i++) {
      JSONObject deed = deeds.optJSONObject(i);
      if (deed != null && deed.optBoolean("d")) done++;
    }
    LinearLayout deedsCard = Ui.card(this, root, "أعمالي اليوم");
    deedsCard.addView(Ui.tv(this, "أنجزت " + done + " من " + deeds.length() + " أعمال", 14, ink, false));
    ProgressBar deedsProgress = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
    deedsProgress.setMax(Math.max(1, deeds.length()));
    deedsProgress.setProgress(done);
    deedsProgress.getProgressDrawable().setColorFilter(theme[2], PorterDuff.Mode.SRC_IN);
    LinearLayout.LayoutParams dpl = new LinearLayout.LayoutParams(-1, Store.dp(this, 7));
    dpl.topMargin = Store.dp(this, 9);
    deedsCard.addView(deedsProgress, dpl);
    deedsCard.setOnClickListener(v -> startActivity(new Intent(this, DeedsActivity.class)));

    // Hadith of the day.
    try {
      JSONArray hadiths = new JSONArray(Store.asset(this, "hadith_v2.json"));
      Calendar cal = Calendar.getInstance();
      int index = (cal.get(Calendar.YEAR) * 366 + cal.get(Calendar.DAY_OF_YEAR)) % 42;
      final JSONObject hadith = hadiths.getJSONObject(index);
      LinearLayout hadithCard = Ui.card(this, root, "حديث اليوم");
      hadithCard.addView(Ui.tv(this, "الأربعون النووية • الحديث " + hadith.optInt("num"), 12, accent, true));
      TextView hadithText = Ui.tv(this, hadith.optString("text"), 16, ink, false);
      hadithText.setMaxLines(5);
      hadithText.setEllipsize(android.text.TextUtils.TruncateAt.END);
      hadithText.setLineSpacing(0, 1.35f);
      LinearLayout.LayoutParams htlp = new LinearLayout.LayoutParams(-1, -2);
      htlp.topMargin = Store.dp(this, 8);
      hadithCard.addView(hadithText, htlp);
      hadithCard.setOnClickListener(v ->
          startActivity(new Intent(this, HadithDetailActivity.class).putExtra("id", hadith.optString("id"))));
    } catch (Exception ignored) { }

    View bottomSpace = new View(this);
    root.addView(bottomSpace, new LinearLayout.LayoutParams(-1, Store.dp(this, 10)));
    Ui.tint(root, this);
  }

  private void addSectionTitle(LinearLayout root, String title) {
    TextView label = Ui.tv(this, title, 18, Store.tx(this), true);
    label.setPadding(Store.dp(this, 18), Store.dp(this, 18), Store.dp(this, 18), Store.dp(this, 4));
    root.addView(label);
  }

  private void addRow(LinearLayout root, LinearLayout row) {
    LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
    lp.setMargins(Store.dp(this, 10), Store.dp(this, 2), Store.dp(this, 10), 0);
    root.addView(row, lp);
  }

  private void addQuickAction(LinearLayout row, String title, String subtitle, String symbol, final Runnable action) {
    LinearLayout card = new LinearLayout(this);
    card.setOrientation(LinearLayout.VERTICAL);
    card.setGravity(Gravity.CENTER_VERTICAL);
    int pad = Store.dp(this, 14);
    card.setPadding(pad, pad, pad, pad);
    card.setBackground(Store.box(Store.cardBg(this), 18, this,
        Store.dark(this) ? 0xFF3B4659 : 0xFFE7E0D1, 1));
    TextView icon = Ui.tv(this, symbol, 24, Store.theme(this)[1], true);
    card.addView(icon);
    TextView name = Ui.tv(this, title, 15, Store.tx(this), true);
    LinearLayout.LayoutParams nameLp = new LinearLayout.LayoutParams(-1, -2);
    nameLp.topMargin = Store.dp(this, 7);
    card.addView(name, nameLp);
    TextView detail = Ui.tv(this, subtitle, 11, Store.tx2(this), false);
    LinearLayout.LayoutParams detailLp = new LinearLayout.LayoutParams(-1, -2);
    detailLp.topMargin = Store.dp(this, 2);
    card.addView(detail, detailLp);
    card.setContentDescription(title + "، " + subtitle);
    card.setOnClickListener(v -> action.run());
    LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, Store.dp(this, 112), 1f);
    lp.setMargins(Store.dp(this, 4), Store.dp(this, 5), Store.dp(this, 4), Store.dp(this, 5));
    row.addView(card, lp);
  }

  private void toggle() {
    SharedPreferences sp = Store.p(this);
    if (!sp.getBoolean("on", false)) {
      if (!Settings.canDrawOverlays(this)) {
        Toast.makeText(this, "اسمح بالظهور فوق التطبيقات من الإعدادات", Toast.LENGTH_LONG).show();
        Ui.go(this, 4);
        return;
      }
      sp.edit().putBoolean("on", true).apply();
      startForegroundService(new Intent(this, WatchService.class));
    } else {
      sp.edit().putBoolean("on", false).apply();
      stopService(new Intent(this, WatchService.class));
    }
    build();
  }

  private void reload() {
    if (Store.p(this).getBoolean("on", false))
      startForegroundService(new Intent(this, WatchService.class));
  }
}
