package com.abdullah.unlockpic;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.TimePickerDialog;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.os.Bundle;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.SeekBar;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import org.json.JSONArray;

import java.util.ArrayList;
import java.util.List;

/** The daily Quran wird: today's portion, split into parts, with قرأته / لسه / مشغول, settings and reminders. */
public class WirdActivity extends Activity {
  private SharedPreferences sp;

  protected void onCreate(Bundle b) {
    super.onCreate(b);
    sp = Store.p(this);
  }

  protected void onResume() {
    super.onResume();
    build();
  }

  protected void onPause() {
    QuranAudio.stop();
    super.onPause();
  }

  private void build() {
    final int[] T = Store.theme(this);
    LinearLayout root = Ui.page(this, "ورد القرآن", -1);
    if (Wird.q(this).count < QuranIndex.AYAHS) {
      root.addView(Ui.tv(this, "تعذّر تحميل نص القرآن من ملفات التطبيق، فما ينفعش نعرض الورد. أعد تثبيت النسخة.", 15, 0xFFC0392B, true));
      return;
    }
    final WirdPlan.Day d = Wird.today(this);
    final int[] st = Wird.statuses(this, Store.today(), d.partCount());
    final int cur = WirdProgress.currentPart(st);
    final int view = Math.max(0, Math.min(d.partCount() - 1, sp.getInt("wv", Math.max(0, cur))));
    final int read = WirdProgress.readCount(st);

    // ---- today's plan ----
    LinearLayout pc = Ui.card(this, root, "ورد اليوم");
    pc.addView(Ui.tv(this, "صفحة " + d.startPage + " – " + d.endPage + "  •  " + (d.endPage - d.startPage + 1)
        + " صفحة  •  " + d.partCount() + " أجزاء", 15, Color.DKGRAY, false));
    ProgressBar pb = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
    pb.setMax(d.partCount());
    pb.setProgress(read);
    pb.getProgressDrawable().setColorFilter(T[2], android.graphics.PorterDuff.Mode.SRC_IN);
    pc.addView(pb);
    pc.addView(Ui.tv(this, "قرأت " + read + " من " + d.partCount() + "  (" + WirdProgress.percent(st) + "%)"
        + "   •   ختمات: " + sp.getInt(Wird.K_KHATMA, 0), 14, Store.tx2(this), false));
    if (cur < 0) {
      pc.addView(Ui.tv(this, "خلصت ورد اليوم. بكرة تبدأ من صفحة " + Wird.tomorrowStart(this) + ".", 15, T[0], true));
    }
    int ppd = Wird.pagesPerDay(this);
    int left = Math.max(0, QuranIndex.PAGES - d.endPage);
    long daysLeft = (long) Math.ceil(left / (double) Math.max(1, ppd));
    java.util.Calendar fin = java.util.Calendar.getInstance();
    fin.add(java.util.Calendar.DAY_OF_YEAR, (int) daysLeft);
    pc.addView(Ui.tv(this, "على الخطة دي هتختم يوم " + new java.text.SimpleDateFormat("d MMMM yyyy", new java.util.Locale("ar", "EG")).format(fin.getTime())
        + " (فاضل " + left + " صفحة)", 14, T[0], true));
    pc.addView(Ui.tv(this, "الخطة بالصفحات زي المصحف، والجزء اللي مش بتقرأه مش بيضيع: بيفضل مكانه لحد ما تقرأه.",
        12, Color.GRAY, false));
    // ---- the khatma itself: where it started, when it ends, and one button to start a new one ----
    LinearLayout kc = Ui.card(this, root, "الختمة");
    kc.addView(Ui.tv(this, "ختمات مكتملة: " + sp.getInt(Wird.K_KHATMA, 0), 15, Store.tx(this), true));
    kc.addView(Ui.tv(this, "بدأت من صفحة " + sp.getInt(Wird.K_START, 1) + " • " + ppd
        + " صفحة في اليوم • هتختم يوم "
        + new java.text.SimpleDateFormat("d MMMM yyyy", new java.util.Locale("ar", "EG")).format(fin.getTime()),
        14, Store.tx2(this), false));
    kc.addView(Ui.tv(this, "مفيش زرار تشغيل: الختمة شغالة من أول ما تحدد الأيام وتبدأ تقرأ، وكل جزء بتدوس عليه «قرأته» بيوصل الورد لآخره.",
        12, Color.GRAY, false));
    Button newK = Ui.btn(this, "ابدأ ختمة جديدة من صفحة 1", T[1], Color.WHITE);
    newK.setOnClickListener(v -> new AlertDialog.Builder(this)
        .setTitle("ختمة جديدة")
        .setMessage("الختمة هتبدأ من صفحة 1، وخطة النهارده هتتحسب من جديد. عدد الختمات المكتملة مش هيتغير.")
        .setPositiveButton("ابدأ", (dg, w) -> {
          sp.edit().putInt(Wird.K_START, 1).apply();
          Wird.replan(this);
          build();
          Toast.makeText(this, "الختمة الجديدة بتبدأ من صفحة 1", Toast.LENGTH_SHORT).show();
        })
        .setNegativeButton("إلغاء", null).show());
    kc.addView(newK);

    // ---- bookmark preview ----
    String mark = sp.getString("wmark", "");
    if (mark.length() > 0) {
      int[] idx = markIndex(mark);
      if (idx != null) {
        LinearLayout bc = Ui.card(this, root, "🔖 علامة: " + Wird.q(this).ref(idx[0]));
        TextView bt = Ui.tv(this, Wird.q(this).render(idx[0], idx[0]), 20, Store.tx(this), false);
        bt.setLineSpacing(0, 1.6f);
        bc.addView(bt);
        Button from = Ui.btn(this, "خليها بداية وردي", T[1], Color.WHITE);
        from.setOnClickListener(v -> {
          sp.edit().putInt(Wird.K_START, Wird.q(this).page[idx[0]]).remove("wmark").apply();
          Wird.replan(this);
          Toast.makeText(this, "تمام، الورد هيبدأ من صفحة " + Wird.q(this).page[idx[0]], Toast.LENGTH_SHORT).show();
          build();
        });
        bc.addView(from);
        Button close = Ui.btn(this, "إغلاق", 0xFFE6DCC3, T[0]);
        close.setOnClickListener(v -> { sp.edit().remove("wmark").apply(); build(); });
        bc.addView(close);
      }
    }

    // ---- reading card ----
    LinearLayout rc = Ui.card(this, root, null);
    LinearLayout nav = new LinearLayout(this);
    nav.setGravity(Gravity.CENTER_VERTICAL);
    int[] part = d.part(view);
    String head = "الجزء " + (view + 1) + " من " + d.partCount() + "  •  " + Wird.q(this).ref(part[0]);
    TextView hv = Ui.tv(this, head, 15, T[0], true);
    nav.addView(hv, new LinearLayout.LayoutParams(0, -2, 1f));
    nav.addView(navButton("−", v -> { sp.edit().putInt(Wird.K_FS, Math.max(18, Wird.textSize(this) - 2)).apply(); build(); }));
    nav.addView(navButton("+", v -> { sp.edit().putInt(Wird.K_FS, Math.min(46, Wird.textSize(this) + 2)).apply(); build(); }));
    nav.addView(navButton("‹", v -> { sp.edit().putInt("wv", Math.min(d.partCount() - 1, view + 1)).apply(); build(); }));
    nav.addView(navButton("›", v -> { sp.edit().putInt("wv", Math.max(0, view - 1)).apply(); build(); }));
    rc.addView(nav);

    TextView body = Ui.tv(this, Wird.q(this).render(part[0], part[1]), Wird.textSize(this), Store.tx(this), false);
    body.setTextSize(Wird.textSize(this));
    body.setLineSpacing(0, 1.7f);
    body.setPadding(Store.dp(this, 14), Store.dp(this, 14), Store.dp(this, 14), Store.dp(this, 14));
    body.setBackground(Store.box(Store.dark(this) ? 0xFF1B2028 : 0xFFFDF8EC, 16, this, Store.dark(this) ? 0xFF394354 : 0xFFE8E5DC, 1));
    LinearLayout.LayoutParams bl = new LinearLayout.LayoutParams(-1, -2);
    bl.topMargin = Store.dp(this, 10);
    rc.addView(body, bl);
    rc.addView(Ui.tv(this, "حجم الخط: " + Wird.textSize(this) + "  •  نص عثماني كما هو من مصدره (بدون تعديل)", 11, Color.GRAY, false));
    LinearLayout ar = new LinearLayout(this);
    ar.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
    Button play = Ui.btn(this, "▶ تلاوة الجزء", 0xFF3E8E5A, Color.WHITE);
    Button stopA = Ui.btn(this, "■ إيقاف", 0xFFE6DCC3, T[0]);
    ar.addView(play, new LinearLayout.LayoutParams(0, Store.dp(this, 48), 1f));
    ar.addView(stopA, new LinearLayout.LayoutParams(0, Store.dp(this, 48), 1f));
    rc.addView(ar);
    play.setOnClickListener(v -> playPart(part[0], part[1]));
    stopA.setOnClickListener(v -> QuranAudio.stop());
    rc.addView(Ui.tv(this, "التلاوة بصوت مشاري العفاسي من CDN مجاني (islamic.network) وبتشتغل بالإنترنت.", 11, Color.GRAY, false));

    // ---- status buttons ----
    LinearLayout br = new LinearLayout(this);
    br.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
    Button done = Ui.btn(this, "✓ قرأته", 0xFF2E9E5B, Color.WHITE);
    Button not = Ui.btn(this, "لسه مقرأتش", 0xFFE6DCC3, T[0]);
    Button busy = Ui.btn(this, "مشغول", 0xFFE0A500, 0xFF3A2A00);
    br.addView(done, new LinearLayout.LayoutParams(0, Store.dp(this, 50), 1f));
    br.addView(not, new LinearLayout.LayoutParams(0, Store.dp(this, 50), 1f));
    br.addView(busy, new LinearLayout.LayoutParams(0, Store.dp(this, 50), 1f));
    LinearLayout.LayoutParams brl = new LinearLayout.LayoutParams(-1, -2);
    brl.topMargin = Store.dp(this, 10);
    rc.addView(br, brl);
    done.setOnClickListener(v -> {
      Wird.setStatus(this, view, WirdProgress.READ);
      int[] now = Wird.statuses(this, Store.today(), d.partCount());
      int next = WirdProgress.currentPart(now);
      if (next < 0) {
        Alarms.cancelDefer(this);
        Toast.makeText(this, "تقبّل الله. بكرة تبدأ من صفحة " + Wird.tomorrowStart(this), Toast.LENGTH_LONG).show();
      } else {
        sp.edit().putInt("wv", next).apply();
      }
      build();
    });
    not.setOnClickListener(v -> { Wird.setStatus(this, view, WirdProgress.UNREAD); build(); });
    busy.setOnClickListener(v -> {
      Wird.setStatus(this, view, WirdProgress.BUSY);
      Alarms.deferWird(this, 90);
      Toast.makeText(this, "تمام. هفكّرك تاني بعد ساعة ونص، والجزء مش هيضيع.", Toast.LENGTH_LONG).show();
      build();
    });

    // ---- parts chips ----
    LinearLayout chips = new LinearLayout(this);
    chips.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
    LinearLayout.LayoutParams chl = new LinearLayout.LayoutParams(-1, -2);
    chl.topMargin = Store.dp(this, 10);
    for (int i = 0; i < d.partCount(); i++) {
      final int k = i;
      String label = (i + 1) + (st[i] == WirdProgress.READ ? " ✓" : (st[i] == WirdProgress.BUSY ? " ⏸" : ""));
      TextView chip = Ui.tv(this, label, 14, st[i] == WirdProgress.READ ? Color.WHITE : Store.tx(this), true);
      chip.setGravity(Gravity.CENTER);
      chip.setPadding(0, Store.dp(this, 10), 0, Store.dp(this, 10));
      int bg = st[i] == WirdProgress.READ ? 0xFF2E9E5B : (st[i] == WirdProgress.BUSY ? 0xFFE0A500 : (Store.dark(this) ? 0xFF343B4D : 0xFFEFE8D8));
      chip.setBackground(Store.box(bg, 18, this, Store.dark(this) ? 0xFF4A5364 : 0xFFE0D7C0, 1));
      if (i == view) chip.setBackground(Store.box(bg, 18, this, T[2], 2));
      chip.setOnClickListener(v -> { sp.edit().putInt("wv", k).apply(); build(); });
      LinearLayout.LayoutParams il = new LinearLayout.LayoutParams(0, -2, 1f);
      il.setMargins(Store.dp(this, 3), 0, Store.dp(this, 3), 0);
      chips.addView(chip, il);
    }
    rc.addView(chips, chl);

    // ---- settings ----
    LinearLayout sc = Ui.card(this, root, "إعدادات الورد");
    seekRow(sc, "أختم القرآن في", " يوم", Wird.K_DAYS, 7, 90, Wird.DEF_DAYS, () -> { Wird.replan(this); build(); });
    sc.addView(Ui.tv(this, "يعني " + Wird.pagesPerDay(this) + " صفحة في اليوم", 13, Color.GRAY, false));
    seekRow(sc, "أجزاء اليوم", " جزء", Wird.K_PARTS, 1, 8, Wird.DEF_PARTS, () -> { Wird.replan(this); build(); });
    sc.addView(Ui.tv(this, "بداية الورد: صفحة " + sp.getInt(Wird.K_START, 1) + " (جزء " + Wird.q(this).juz[Wird.q(this).firstOnPage(sp.getInt(Wird.K_START, 1))] + ")", 14, Store.tx2(this), false));
    Button first = Ui.btn(this, "ابدأ من أول المصحف", 0xFFE6DCC3, T[0]);
    first.setOnClickListener(v -> { sp.edit().putInt(Wird.K_START, 1).apply(); Wird.replan(this); build(); });
    sc.addView(first);
    final Spinner spin = new Spinner(this);
    List<String> names = new ArrayList<String>();
    for (int s = 1; s <= QuranIndex.SURAHS; s++) names.add(s + ". " + Wird.q(this).surahLabel(s));
    spin.setAdapter(new ArrayAdapter<String>(this, android.R.layout.simple_spinner_dropdown_item, names));
    sc.addView(spin);
    Button fromSurah = Ui.btn(this, "ابدأ من السورة المختارة", 0xFFE6DCC3, T[0]);
    fromSurah.setOnClickListener(v -> {
      int s = spin.getSelectedItemPosition() + 1;
      sp.edit().putInt(Wird.K_START, Wird.q(this).pageOfSurah(s)).apply();
      Wird.replan(this);
      build();
    });
    sc.addView(fromSurah);
    final EditText pageIn = new EditText(this);
    pageIn.setHint("رقم الصفحة من 1 إلى 604");
    pageIn.setInputType(InputType.TYPE_CLASS_NUMBER);
    sc.addView(pageIn);
    Button fromPage = Ui.btn(this, "ابدأ من الصفحة المكتوبة", 0xFFE6DCC3, T[0]);
    fromPage.setOnClickListener(v -> {
      try {
        int p = Integer.parseInt(pageIn.getText().toString().trim());
        if (p < 1 || p > QuranIndex.PAGES) throw new NumberFormatException();
        sp.edit().putInt(Wird.K_START, p).apply();
        Wird.replan(this);
        build();
      } catch (NumberFormatException e) {
        Toast.makeText(this, "اكتب رقم صفحة من 1 إلى 604", Toast.LENGTH_SHORT).show();
      }
    });
    sc.addView(fromPage);
    sc.addView(Ui.tv(this, "لو غيّرت أي إعداد في وسط اليوم، خطة اليوم بتتحسب من جديد وتبدأ أجزاؤه من الأول.",
        12, Color.GRAY, false));

    // ---- reminders ----
    LinearLayout tc = Ui.card(this, root, "مواعيد التذكير");
    final List<String> times = Alarms.wirdTimes(this);
    for (int i = 0; i < times.size(); i++) {
      final String t = times.get(i);
      LinearLayout row = new LinearLayout(this);
      row.setGravity(Gravity.CENTER_VERTICAL);
      row.addView(Ui.tv(this, "⏰ " + t, 16, Store.tx(this), true), new LinearLayout.LayoutParams(0, -2, 1f));
      row.addView(navButton("✕", v -> {
        List<String> n = new ArrayList<String>(Alarms.wirdTimes(this));
        n.remove(t);
        Alarms.setWirdTimes(this, n);
        build();
      }));
      tc.addView(row);
    }
    Button addTime = Ui.btn(this, "➕ إضافة وقت", T[1], Color.WHITE);
    addTime.setOnClickListener(v -> {
      java.util.Calendar now = java.util.Calendar.getInstance();
      new TimePickerDialog(this, (tp, h, m) -> {
        List<String> n = new ArrayList<String>(Alarms.wirdTimes(this));
        n.add(String.format(java.util.Locale.US, "%02d:%02d", h, m));
        java.util.Collections.sort(n);
        Alarms.setWirdTimes(this, n);
        build();
      }, now.get(java.util.Calendar.HOUR_OF_DAY), now.get(java.util.Calendar.MINUTE), true).show();
    });
    tc.addView(addTime);
    tc.addView(Ui.tv(this, "التنبيه غير دقيق: ممكن يتأخر دقائق بسبب توفير البطارية (Doze). لازم تكون الإشعارات مسموحة للتطبيق. وفي وضع الهدوء مفيش إشعارات.",
        12, Color.GRAY, false));

    // ---- bookmarks ----
    LinearLayout bc2 = Ui.card(this, root, "علاماتي في المصحف");
    Button addMark = Ui.btn(this, "🔖 احفظ علامة على بداية الجزء المعروض", 0xFFE6DCC3, T[0]);
    addMark.setOnClickListener(v -> {
      int[] p = d.part(view);
      saveMark(Wird.q(this).surah[p[0]] + ":" + Wird.q(this).ayah[p[0]]);
      Toast.makeText(this, "اتحفظت العلامة", Toast.LENGTH_SHORT).show();
      build();
    });
    bc2.addView(addMark);
    JSONArray marks = marks();
    if (marks.length() == 0) bc2.addView(Ui.tv(this, "مفيش علامات لسه.", 13, Color.GRAY, false));
    for (int i = 0; i < marks.length(); i++) {
      final String m = marks.optString(i, "");
      int[] idx = markIndex(m);
      if (idx == null) continue;
      LinearLayout row = new LinearLayout(this);
      row.setGravity(Gravity.CENTER_VERTICAL);
      TextView lbl = Ui.tv(this, "🔖 " + Wird.q(this).ref(idx[0]) + " — صفحة " + Wird.q(this).page[idx[0]], 14, Store.tx(this), false);
      row.addView(lbl, new LinearLayout.LayoutParams(0, -2, 1f));
      row.addView(navButton("افتح", v -> { sp.edit().putString("wmark", m).apply(); build(); }));
      row.addView(navButton("✕", v -> { removeMark(m); build(); }));
      bc2.addView(row);
    }

    Ui.tint(root, this);
  }

  /** Plays the part ayah by ayah (streaming), stopping at the end of the part. */
  private void playPart(final int from, final int to) {
    final int[] cur = {from};
    QuranAudio.play(this, cur[0], new Runnable() {
      public void run() {
        cur[0]++;
        if (cur[0] <= to) QuranAudio.play(WirdActivity.this, cur[0], this);
      }
    });
  }

  private Button navButton(String label, View.OnClickListener l) {
    Button b = new Button(this);
    b.setText(label);
    b.setAllCaps(false);
    b.setTextSize(14);
    b.setTextColor(Store.tx(this));
    b.setMinWidth(Store.dp(this, 40));
    b.setMinHeight(Store.dp(this, 40));
    b.setBackground(Store.box(Store.dark(this) ? 0xFF343B4D : 0xFFEFE8D8, 14, this, 0, 0));
    b.setOnClickListener(l);
    return b;
  }

  private void seekRow(LinearLayout parent, String label, String unit, final String key, final int min, final int max, int def, final Runnable after) {
    final int cur = Math.max(min, Math.min(max, sp.getInt(key, def)));
    final TextView t = Ui.tv(this, label + ": " + cur + unit, 15, Store.tx(this), true);
    parent.addView(t);
    SeekBar sb = new SeekBar(this);
    sb.setMax(max - min);
    sb.setProgress(cur - min);
    sb.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);
    sb.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
      public void onProgressChanged(SeekBar s, int p, boolean user) {
        t.setText(label + ": " + (p + min) + unit);
      }
      public void onStartTrackingTouch(SeekBar s) { }
      public void onStopTrackingTouch(SeekBar s) {
        sp.edit().putInt(key, s.getProgress() + min).apply();
        if (after != null) after.run();
      }
    });
    parent.addView(sb);
  }

  private JSONArray marks() {
    try { return new JSONArray(sp.getString("wbm", "[]")); } catch (Exception e) { return new JSONArray(); }
  }

  private void saveMark(String key) {
    JSONArray a = marks();
    for (int i = 0; i < a.length(); i++) if (key.equals(a.optString(i, ""))) return;
    a.put(key);
    sp.edit().putString("wbm", a.toString()).apply();
  }

  private void removeMark(String key) {
    JSONArray a = marks(), out = new JSONArray();
    for (int i = 0; i < a.length(); i++) if (!key.equals(a.optString(i, ""))) out.put(a.optString(i, ""));
    sp.edit().putString("wbm", out.toString()).apply();
  }

  /** "s:a" -> ayah index, or null when the stored mark is malformed. */
  private int[] markIndex(String mark) {
    try {
      String[] p = mark.split(":");
      int s = Integer.parseInt(p[0]), a = Integer.parseInt(p[1]);
      int i = Wird.q(this).indexOf(s, a);
      if (i < 0) return null;
      return new int[]{i};
    } catch (Exception e) {
      return null;
    }
  }
}

