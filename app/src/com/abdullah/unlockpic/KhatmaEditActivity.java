package com.abdullah.unlockpic;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.TimePickerDialog;
import android.content.Intent;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.TextView;
import android.widget.Toast;

import java.util.Calendar;

/**
 * Create or edit one khatma plan, laid out like the reference app: the bookmark colour, the name,
 * the range (by juz, page or surah), the length in days, the reading days, the portion size, and the
 * reminder with its own switch. Editing an existing plan also offers making it the active plan,
 * resetting its progress and deleting it.
 */
public class KhatmaEditActivity extends Activity {
  static final int[] MARKS = {0xFF2C6FA8, 0xFFD98324, 0xFF7A5230, 0xFFB03A2E, 0xFF1F8A70};
  private Khatma k;
  private QuranIndex qi;
  private int mode = 0; // 0 juz, 1 page, 2 surah
  private LinearLayout root;
  private EditText name;
  private int fromVal = 1, toVal = 30;
  private SeekBar fromBar, toBar;
  private TextView fromValTv, toValTv, portionTv;
  private int mark = 0;
  private int days = 30;
  private boolean everyDay = true;
  private boolean loud = true, flip = true, remindOn = true;
  private int remindMin = 1314; // 9:54 م (design §7 sample default)
  private boolean[] weekdays = {true, true, true, true, true, true, true};
  private String content = "verses";
  private int postpone = 30, repeats = 2;

  protected void onCreate(Bundle b) {
    super.onCreate(b);
    MushafSkin.apply(this);
    try { qi = QuranIndex.parse(Store.asset(this, "quran_uthmani.txt")); } catch (Exception e) { qi = null; }
    long id = getIntent() == null ? -1 : getIntent().getLongExtra("khatma", -1);
    k = id > 0 ? Khatma.byId(this, id) : null;
    if (k != null) {
      days = k.days;
      loud = k.loud;
      flip = k.flipStop;
      postpone = k.postponeMin;
      repeats = k.repeats;
      content = k.content;
      remindMin = k.remindMin;
      for (int i = 0; i < MARKS.length; i++) if (MARKS[i] == k.markColor) mark = i;
      everyDay = "0,1,2,3,4,5,6".equals(k.remindDays);
      if (!everyDay) {
        String[] parts = k.remindDays.split(",");
        for (int i = 0; i < 7; i++) weekdays[i] = false;
        for (String p : parts) {
          try { weekdays[Integer.parseInt(p.trim())] = true; } catch (Exception ignored) { }
        }
      }
    }
    build();
  }

  private int[] hijriToday() {
    Calendar c = Calendar.getInstance();
    return HijriDate.toHijri(c.get(Calendar.YEAR), c.get(Calendar.MONTH) + 1, c.get(Calendar.DAY_OF_MONTH));
  }

  private void build() {
    root = new LinearLayout(this);
    root.setOrientation(LinearLayout.VERTICAL);
    root.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
    root.setBackgroundColor(MushafSkin.PAPER);

    LinearLayout bar = new LinearLayout(this);
    bar.setGravity(Gravity.CENTER_VERTICAL);
    bar.setBackground(Store.box(MushafSkin.BAND, 18, this, 0, 0));
    bar.setPadding(Store.dp(this, 12), Store.dp(this, 10), Store.dp(this, 12), Store.dp(this, 10));
    TextView close = MushafSkin.tv(this, "\u2715", 20, MushafSkin.GOLD2, false);
    close.setGravity(Gravity.CENTER);
    close.setMinWidth(Store.dp(this, 40));
    close.setOnClickListener(v -> finish());
    TextView title = MushafSkin.tv(this, k == null ? "إنشاء ختمة" : "تعديل الختمة", 18, MushafSkin.GOLD2, true);
    title.setGravity(Gravity.CENTER);
    bar.addView(close, MushafSkin.lp(-2, -2, 0f));
    bar.addView(title, MushafSkin.lp(0, -2, 1f));
    bar.addView(new View(this), MushafSkin.lp(Store.dp(this, 40), -2, 0f));
    LinearLayout.LayoutParams bl = MushafSkin.lp(-1, -2, 0f);
    bl.setMargins(Store.dp(this, 10), Store.dp(this, 10), Store.dp(this, 10), 0);
    root.addView(bar, bl);

    LinearLayout col = new LinearLayout(this);
    col.setOrientation(LinearLayout.VERTICAL);
    col.setPadding(Store.dp(this, 14), Store.dp(this, 12), Store.dp(this, 14), Store.dp(this, 24));

    // Bookmark colour.
    LinearLayout card = new LinearLayout(this);
    card.setOrientation(LinearLayout.VERTICAL);
    card.setBackground(Store.box(MushafSkin.CARD, 18, this, MushafSkin.HAIR, 1));
    card.setPadding(Store.dp(this, 12), Store.dp(this, 12), Store.dp(this, 12), Store.dp(this, 12));
    final LinearLayout marks = new LinearLayout(this);
    marks.setGravity(Gravity.CENTER);
    final TextView[] dots = new TextView[MARKS.length];
    for (int i = 0; i < MARKS.length; i++) {
      final int idx = i;
      TextView d = MushafSkin.tv(this, "", 1, MARKS[i], false);
      GradientDrawable g = new GradientDrawable();
      g.setShape(GradientDrawable.OVAL);
      g.setColor(MARKS[i]);
      g.setStroke(Store.dp(this, 3), idx == mark ? MushafSkin.GREEN : 0x00000000);
      d.setBackground(g);
      LinearLayout.LayoutParams dl = MushafSkin.lp(Store.dp(this, 40), Store.dp(this, 40), 0f);
      dl.setMargins(Store.dp(this, 6), 0, Store.dp(this, 6), 0);
      d.setOnClickListener(v -> { mark = idx; paintMarks(dots, marks); });
      marks.addView(d, dl);
      dots[i] = d;
    }
    card.addView(marks);
    TextView cap = MushafSkin.tv(this, "سيتم إنشاء علامة مرجعية مرتبطة بالختمة، يمكنك استخدامها لتتبع التقدم في الختمة.",
        12, MushafSkin.MUTED, false);
    cap.setGravity(Gravity.CENTER);
    cap.setPadding(0, Store.dp(this, 10), 0, 0);
    card.addView(cap);
    col.addView(card);

    // Name.
    int[] h = hijriToday();
    String def = k != null ? k.name : "ختمتي - " + h[2] + " " + HijriDate.MONTHS[Math.max(0, Math.min(11, h[1] - 1))];
    name = field(col, "اسم الختمة", def, false);

    // Range: by juz, page or surah.
    TextView rangeLabel = MushafSkin.tv(this, "نطاق الختمة", 14, MushafSkin.INK, true);
    rangeLabel.setPadding(0, Store.dp(this, 14), 0, Store.dp(this, 6));
    col.addView(rangeLabel);
    LinearLayout seg = new LinearLayout(this);
    seg.setBackground(Store.box(MushafSkin.MINT, 16, this, 0, 0));
    seg.setPadding(Store.dp(this, 4), Store.dp(this, 4), Store.dp(this, 4), Store.dp(this, 4));
    final String[] modes = {"بالأجزاء", "بالصفحات", "بالسور"};
    final TextView[] segs = new TextView[3];
    for (int i = 0; i < 3; i++) {
      final int idx = i;
      TextView s = MushafSkin.tv(this, modes[i], 14, MushafSkin.MUTED, true);
      s.setGravity(Gravity.CENTER);
      s.setPadding(0, Store.dp(this, 9), 0, Store.dp(this, 9));
      s.setOnClickListener(v -> { mode = idx; paintSegs(segs); syncRangeFields(); });
      seg.addView(s, MushafSkin.lp(0, -2, 1f));
      segs[i] = s;
    }
    col.addView(seg, MushafSkin.lp(-1, -2, 0f));
    paintSegs(segs);

    // Range slider (from/to) — replaces the two numeric EditTexts (design §7).
    LinearLayout rangeCol = new LinearLayout(this);
    rangeCol.setOrientation(LinearLayout.VERTICAL);
    LinearLayout.LayoutParams rl = MushafSkin.lp(-1, -2, 0f);
    rl.topMargin = Store.dp(this, 10);
    col.addView(rangeCol, rl);
    fromBar = sliderRow(rangeCol, "من", 1, 30, true, v -> {
      fromVal = v;
      if (fromVal > toVal) { toVal = fromVal; toBar.setProgress(toVal - 1); toValTv.setText(String.valueOf(toVal)); }
      fromValTv.setText(String.valueOf(fromVal));
      refreshPortion();
    });
    toBar = sliderRow(rangeCol, "إلى", 30, 30, false, v -> {
      toVal = v;
      if (toVal < fromVal) { fromVal = toVal; fromBar.setProgress(fromVal - 1); fromValTv.setText(String.valueOf(fromVal)); }
      toValTv.setText(String.valueOf(toVal));
      refreshPortion();
    });
    syncRangeFields();

    // Days stepper.
    LinearLayout daysRow = new LinearLayout(this);
    daysRow.setGravity(Gravity.CENTER_VERTICAL);
    daysRow.setPadding(0, Store.dp(this, 14), 0, 0);
    TextView dLabel = MushafSkin.tv(this, "المدة (الأيام)", 14, MushafSkin.INK, true);
    daysRow.addView(dLabel, MushafSkin.lp(0, -2, 1f));
    final TextView daysVal = MushafSkin.pill(this, String.valueOf(days), MushafSkin.CARD, MushafSkin.INK, 15);
    TextView minus = MushafSkin.pill(this, "−", MushafSkin.CARD, MushafSkin.GREEN, 18);
    TextView plus = MushafSkin.pill(this, "+", MushafSkin.CARD, MushafSkin.GREEN, 18);
    daysRow.addView(minus, MushafSkin.lp(-2, -2, 0f));
    daysRow.addView(daysVal, MushafSkin.lp(-2, -2, 0f));
    daysRow.addView(plus, MushafSkin.lp(-2, -2, 0f));
    minus.setOnClickListener(v -> { days = Math.max(1, days - 1); daysVal.setText(String.valueOf(days)); refreshPortion(); });
    plus.setOnClickListener(v -> { days = Math.min(3650, days + 1); daysVal.setText(String.valueOf(days)); refreshPortion(); });
    col.addView(daysRow);

    // Reading days.
    LinearLayout readRow = new LinearLayout(this);
    readRow.setGravity(Gravity.CENTER_VERTICAL);
    readRow.setPadding(0, Store.dp(this, 14), 0, 0);
    readRow.addView(MushafSkin.tv(this, "أيام القراءة", 14, MushafSkin.INK, true), MushafSkin.lp(0, -2, 1f));
    final TextView every = MushafSkin.pill(this, everyDay ? "كل يوم" : "أيام محددة",
        everyDay ? MushafSkin.GREEN : MushafSkin.CARD, everyDay ? MushafSkin.CARD : MushafSkin.GREEN, 13);
    readRow.addView(every, MushafSkin.lp(-2, -2, 0f));
    col.addView(readRow);
    final LinearLayout week = new LinearLayout(this);
    week.setGravity(Gravity.CENTER);
    week.setPadding(0, Store.dp(this, 8), 0, 0);
    final String[] dayNames = {"أحد", "اثنين", "ثلاثاء", "أربعاء", "خميس", "جمعة", "سبت"};
    final TextView[] chips = new TextView[7];
    for (int i = 0; i < 7; i++) {
      final int idx = i;
      TextView ch = MushafSkin.pill(this, dayNames[i], weekdays[i] ? MushafSkin.GREEN : MushafSkin.CARD,
          weekdays[i] ? MushafSkin.CARD : MushafSkin.MUTED, 11);
      ch.setOnClickListener(v -> {
        weekdays[idx] = !weekdays[idx];
        everyDay = allDays();
        ch.setBackground(Store.box(weekdays[idx] ? MushafSkin.GREEN : MushafSkin.CARD, 13, this, 0, 0));
        ch.setTextColor(weekdays[idx] ? MushafSkin.CARD : MushafSkin.MUTED);
        every.setText(everyDay ? "كل يوم" : "أيام محددة");
        refreshPortion();
      });
      LinearLayout.LayoutParams cl = MushafSkin.lp(0, -2, 1f);
      cl.setMargins(Store.dp(this, 2), 0, Store.dp(this, 2), 0);
      week.addView(ch, cl);
      chips[i] = ch;
    }
    col.addView(week);

    // Portion size (derived, live) and reminder.
    portionTv = MushafSkin.tv(this, "كمية الورد في الجلسة: " + portionText(), 13, MushafSkin.MUTED, false);
    portionTv.setPadding(0, Store.dp(this, 14), 0, 0);
    col.addView(portionTv);

    LinearLayout remindRow = new LinearLayout(this);
    remindRow.setGravity(Gravity.CENTER_VERTICAL);
    remindRow.setPadding(0, Store.dp(this, 14), 0, 0);
    remindRow.addView(MushafSkin.tv(this, "وقت التذكير", 14, MushafSkin.INK, true), MushafSkin.lp(0, -2, 1f));
    final TextView timeBtn = MushafSkin.pill(this, clock(remindMin), MushafSkin.CARD, MushafSkin.GREEN, 14);
    final TextView onOff = MushafSkin.pill(this, remindOn ? "مفعّل" : "متوقف",
        remindOn ? MushafSkin.GREEN : MushafSkin.CARD, remindOn ? MushafSkin.CARD : MushafSkin.MUTED, 12);
    timeBtn.setOnClickListener(v -> new TimePickerDialog(this, (tp, hh, mm) -> {
      remindMin = hh * 60 + mm;
      timeBtn.setText(clock(remindMin));
    }, remindMin / 60, remindMin % 60, false).show());
    onOff.setOnClickListener(v -> {
      remindOn = !remindOn;
      onOff.setText(remindOn ? "مفعّل" : "متوقف");
      onOff.setBackground(Store.box(remindOn ? MushafSkin.GREEN : MushafSkin.CARD, 13, this, 0, 0));
      onOff.setTextColor(remindOn ? MushafSkin.CARD : MushafSkin.MUTED);
    });
    remindRow.addView(timeBtn, MushafSkin.lp(-2, -2, 0f));
    remindRow.addView(onOff, MushafSkin.lp(-2, -2, 0f));
    col.addView(remindRow);

    // Reminder behaviour.
    col.addView(toggle("صوت عالي (حتى على الصامت)", loud, on -> loud = on));
    col.addView(toggle("قلب الموبايل يوقف التذكير", flip, on -> flip = on));
    col.addView(toggle("آية الورد نفسها بدل آيات الفضل", "portion".equals(content),
        on -> content = on ? "portion" : "verses"));
    col.addView(stepperRow("مدة التأجيل (دقائق)", postpone, 5, 240, v -> postpone = v));
    col.addView(stepperRow("عدد مرات التذكير", repeats, 1, 6, v -> repeats = v));

    TextView save = MushafSkin.tv(this, k == null ? "إنشاء" : "حفظ", 17, MushafSkin.CARD, true);
    save.setGravity(Gravity.CENTER);
    save.setBackground(Store.box(MushafSkin.GREEN, 22, this, 0, 0));
    save.setPadding(0, Store.dp(this, 14), 0, Store.dp(this, 14));
    save.setOnClickListener(v -> save());
    LinearLayout.LayoutParams sl = MushafSkin.lp(-1, -2, 0f);
    sl.topMargin = Store.dp(this, 18);
    col.addView(save, sl);

    if (k != null) {
      LinearLayout extra = new LinearLayout(this);
      extra.setGravity(Gravity.CENTER);
      TextView active = MushafSkin.pill(this, k.active ? "الختمة النشطة" : "اجعلها النشطة",
          MushafSkin.CARD, MushafSkin.GREEN, 13);
      TextView reset = MushafSkin.pill(this, "تصفير التقدم", MushafSkin.CARD, MushafSkin.GREEN, 13);
      TextView del = MushafSkin.pill(this, "حذف الختمة", MushafSkin.CARD, 0xFFB03A2E, 13);
      active.setOnClickListener(v -> {
        Khatma.makeActive(this, k.id);
        Toast.makeText(this, "بقت الختمة النشطة.", Toast.LENGTH_SHORT).show();
        build();
      });
      reset.setOnClickListener(v -> new AlertDialog.Builder(this).setMessage("تصفير تقدم الختمة؟")
          .setPositiveButton("امسح", (d, w) -> {
            Khatma.resetProgress(this, k.id);
            Toast.makeText(this, "اتصفّر التقدم.", Toast.LENGTH_SHORT).show();
          }).setNegativeButton("إلغاء", null).show());
      del.setOnClickListener(v -> new AlertDialog.Builder(this).setMessage("حذف الختمة وتقدمها؟")
          .setPositiveButton("احذف", (d, w) -> {
            Khatma.delete(this, k.id);
            finish();
          }).setNegativeButton("إلغاء", null).show());
      extra.addView(active, MushafSkin.lp(-2, -2, 0f));
      extra.addView(reset, MushafSkin.lp(-2, -2, 0f));
      extra.addView(del, MushafSkin.lp(-2, -2, 0f));
      LinearLayout.LayoutParams xl = MushafSkin.lp(-1, -2, 0f);
      xl.topMargin = Store.dp(this, 14);
      col.addView(extra, xl);
    }

    ScrollView sv = new ScrollView(this);
    sv.addView(col);
    root.addView(sv, MushafSkin.lp(-1, 0, 1f));
    MushafSkin.applyFont(root);
    setContentView(root);
  }

  private boolean allDays() {
    for (boolean d : weekdays) if (!d) return false;
    return true;
  }

  private String portionText() {
    if (qi == null) return "—";
    int[] range = rangeOrds();
    // Juz spanned by the range (design §7: portion is juz per session, not ayahs/day).
    int firstJuz = qi.juz[range[0]];
    int lastJuz = qi.juz[range[1]];
    int totalJuz = Math.max(1, lastJuz - firstJuz + 1);
    double per = totalJuz / (double) Math.max(1, sessionsCount());
    return formatJuz(per) + " جزء في الجلسة";
  }

  /** Reading sessions in the plan: one per reading day (every day, or the chosen weekdays). */
  private int sessionsCount() {
    if (everyDay) return Math.max(1, days);
    int sel = 0;
    for (boolean d : weekdays) if (d) sel++;
    if (sel == 0) sel = 7; // no day chosen: treat as every day
    return Math.max(1, (int) Math.round(days * sel / 7.0));
  }

  private String formatJuz(double v) {
    if (Math.abs(v - Math.round(v)) < 0.001) return String.valueOf((int) Math.round(v));
    return String.valueOf(Math.round(v * 10) / 10.0);
  }

  private void refreshPortion() {
    if (portionTv != null) portionTv.setText("كمية الورد في الجلسة: " + portionText());
  }

  private String clock(int minutes) {
    int h = (minutes / 60) % 24, m = minutes % 60;
    String am = h < 12 ? "ص" : "م";
    int h12 = h % 12 == 0 ? 12 : h % 12;
    return h12 + ":" + (m < 10 ? "0" + m : String.valueOf(m)) + " " + am;
  }

  private void paintMarks(TextView[] dots, LinearLayout marks) {
    for (int i = 0; i < dots.length; i++) {
      GradientDrawable g = new GradientDrawable();
      g.setShape(GradientDrawable.OVAL);
      g.setColor(MARKS[i]);
      g.setStroke(Store.dp(this, 3), i == mark ? MushafSkin.GREEN : 0x00000000);
      dots[i].setBackground(g);
    }
  }

  private void paintSegs(TextView[] segs) {
    for (int i = 0; i < segs.length; i++) {
      boolean on = mode == i;
      segs[i].setTextColor(on ? MushafSkin.INK : MushafSkin.MUTED);
      segs[i].setBackground(Store.box(on ? MushafSkin.GOLD : 0x00000000, 14, this, 0, 0));
    }
  }

  private void syncRangeFields() {
    if (fromBar == null || toBar == null) return;
    int max = mode == 0 ? 30 : mode == 1 ? 604 : 114;
    fromVal = 1;
    toVal = max;
    fromBar.setMax(max - 1);
    toBar.setMax(max - 1);
    fromBar.setProgress(0);
    toBar.setProgress(max - 1);
    fromValTv.setText("1");
    toValTv.setText(String.valueOf(max));
    refreshPortion();
  }

  /** One slider row (label + SeekBar + value). Progress is set before the listener is attached. */
  private SeekBar sliderRow(LinearLayout parent, String label, int init, int max, boolean isFrom, OnInt onChange) {
    LinearLayout row = new LinearLayout(this);
    row.setGravity(Gravity.CENTER_VERTICAL);
    row.addView(MushafSkin.pill(this, label, MushafSkin.CARD, MushafSkin.GREEN, 13), MushafSkin.lp(-2, -2, 0f));
    SeekBar bar = new SeekBar(this);
    bar.setMax(Math.max(0, max - 1));
    TextView val = MushafSkin.pill(this, String.valueOf(init), MushafSkin.CARD, MushafSkin.INK, 14);
    row.addView(bar, MushafSkin.lp(0, -2, 1f));
    row.addView(val, MushafSkin.lp(-2, -2, 0f));
    parent.addView(row);
    if (isFrom) fromValTv = val; else toValTv = val;
    bar.setProgress(Math.max(0, Math.min(max - 1, init - 1)));
    bar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
      public void onProgressChanged(SeekBar s, int p, boolean fromUser) { onChange.set(p + 1); }
      public void onStartTrackingTouch(SeekBar s) {}
      public void onStopTrackingTouch(SeekBar s) {}
    });
    return bar;
  }

  private EditText numField(LinearLayout row, String label, int value) {
    TextView l = MushafSkin.pill(this, label, MushafSkin.CARD, MushafSkin.GREEN, 13);
    row.addView(l, MushafSkin.lp(-2, -2, 0f));
    EditText e = new EditText(this);
    e.setInputType(InputType.TYPE_CLASS_NUMBER);
    e.setText(String.valueOf(value));
    e.setGravity(Gravity.CENTER);
    e.setTextColor(MushafSkin.INK);
    e.setTextSize(15);
    e.setBackground(Store.box(MushafSkin.CARD, 14, this, MushafSkin.HAIR, 1));
    e.setPadding(Store.dp(this, 10), Store.dp(this, 8), Store.dp(this, 10), Store.dp(this, 8));
    LinearLayout.LayoutParams el = MushafSkin.lp(0, -2, 1f);
    el.setMargins(Store.dp(this, 8), 0, 0, 0);
    row.addView(e, el);
    return e;
  }

  private EditText field(LinearLayout col, String label, String value, boolean numeric) {
    TextView l = MushafSkin.tv(this, label, 14, MushafSkin.INK, true);
    l.setPadding(0, Store.dp(this, 14), 0, Store.dp(this, 6));
    col.addView(l);
    EditText e = new EditText(this);
    e.setInputType(numeric ? InputType.TYPE_CLASS_NUMBER : InputType.TYPE_CLASS_TEXT);
    e.setText(value);
    e.setTextColor(MushafSkin.INK);
    e.setTextSize(16);
    e.setGravity(Gravity.CENTER);
    e.setBackground(Store.box(MushafSkin.CARD, 16, this, MushafSkin.HAIR, 1));
    e.setPadding(Store.dp(this, 12), Store.dp(this, 12), Store.dp(this, 12), Store.dp(this, 12));
    col.addView(e);
    return e;
  }

  private interface OnOff { void set(boolean on); }
  private interface OnInt { void set(int v); }

  private View toggle(String label, boolean value, OnOff cb) {
    final boolean[] state = {value};
    LinearLayout row = new LinearLayout(this);
    row.setGravity(Gravity.CENTER_VERTICAL);
    row.setPadding(0, Store.dp(this, 12), 0, 0);
    row.addView(MushafSkin.tv(this, label, 14, MushafSkin.INK, false), MushafSkin.lp(0, -2, 1f));
    final TextView sw = MushafSkin.pill(this, value ? "مفعّل" : "متوقف",
        value ? MushafSkin.GREEN : MushafSkin.CARD, value ? MushafSkin.CARD : MushafSkin.MUTED, 12);
    sw.setOnClickListener(v -> {
      state[0] = !state[0];
      sw.setText(state[0] ? "مفعّل" : "متوقف");
      sw.setBackground(Store.box(state[0] ? MushafSkin.GREEN : MushafSkin.CARD, 13, this, 0, 0));
      sw.setTextColor(state[0] ? MushafSkin.CARD : MushafSkin.MUTED);
      cb.set(state[0]);
    });
    row.addView(sw, MushafSkin.lp(-2, -2, 0f));
    return row;
  }

  private View stepperRow(String label, int value, int lo, int hi, OnInt cb) {
    final int[] v = {value};
    LinearLayout row = new LinearLayout(this);
    row.setGravity(Gravity.CENTER_VERTICAL);
    row.setPadding(0, Store.dp(this, 12), 0, 0);
    row.addView(MushafSkin.tv(this, label, 14, MushafSkin.INK, false), MushafSkin.lp(0, -2, 1f));
    final TextView val = MushafSkin.pill(this, String.valueOf(v[0]), MushafSkin.CARD, MushafSkin.INK, 14);
    TextView minus = MushafSkin.pill(this, "−", MushafSkin.CARD, MushafSkin.GREEN, 16);
    TextView plus = MushafSkin.pill(this, "+", MushafSkin.CARD, MushafSkin.GREEN, 16);
    minus.setOnClickListener(x -> {
      v[0] = Math.max(lo, v[0] - 5);
      val.setText(String.valueOf(v[0]));
      cb.set(v[0]);
    });
    plus.setOnClickListener(x -> {
      v[0] = Math.min(hi, v[0] + 5);
      val.setText(String.valueOf(v[0]));
      cb.set(v[0]);
    });
    row.addView(minus, MushafSkin.lp(-2, -2, 0f));
    row.addView(val, MushafSkin.lp(-2, -2, 0f));
    row.addView(plus, MushafSkin.lp(-2, -2, 0f));
    return row;
  }

  /** Turn the slider range into first and last ayah index, whatever unit the reader chose. */
  private int[] rangeOrds() {
    if (qi == null) return new int[]{0, 0};
    int a = fromVal, b = toVal;
    if (mode == 0) { // juz
      a = Math.max(1, Math.min(30, a));
      b = Math.max(a, Math.min(30, b));
      return new int[]{juzStart(a), juzEnd(b)};
    }
    if (mode == 1) { // page
      a = Math.max(1, Math.min(604, a));
      b = Math.max(a, Math.min(604, b));
      return new int[]{qi.firstOnPage(a), qi.lastOnPage(b)};
    }
    a = Math.max(1, Math.min(114, a));
    b = Math.max(a, Math.min(114, b));
    int first = qi.firstOfSurah(a);
    int last = qi.firstOfSurah(b) + qi.ayahCount[b] - 1;
    return new int[]{Math.max(0, first), Math.min(qi.count - 1, last)};
  }

  private int juzStart(int juz) {
    for (int i = 0; i < qi.count; i++) if (qi.juz[i] == juz) return i;
    return 0;
  }

  private int juzEnd(int juz) {
    int last = qi.count - 1;
    for (int i = 0; i < qi.count; i++) if (qi.juz[i] == juz) last = i;
    return last;
  }

  private int value(EditText e, int fallback) {
    try { return Integer.parseInt(e.getText().toString().trim()); } catch (Exception ex) { return fallback; }
  }

  private void save() {
    if (qi == null) { finish(); return; }
    int[] range = rangeOrds();
    Khatma plan = k == null ? new Khatma() : k;
    plan.name = name.getText().toString().trim();
    if (plan.name.length() == 0) plan.name = "ختمتي";
    plan.startSura = qi.surah[range[0]];
    plan.startAyah = qi.ayah[range[0]];
    plan.endSura = qi.surah[range[1]];
    plan.endAyah = qi.ayah[range[1]];
    plan.days = Math.max(1, days);
    plan.markColor = MARKS[mark];
    plan.remindMin = remindMin;
    StringBuilder sb = new StringBuilder();
    for (int i = 0; i < 7; i++) if (weekdays[i]) {
      if (sb.length() > 0) sb.append(',');
      sb.append(i);
    }
    plan.remindDays = sb.length() == 0 ? "0,1,2,3,4,5,6" : sb.toString();
    plan.loud = loud;
    plan.flipStop = flip;
    plan.postponeMin = postpone;
    plan.repeats = repeats;
    plan.content = content;
    if (k == null) {
      plan.startDate = Khatma.today();
      plan.active = Khatma.all(this).isEmpty();
    }
    plan.save(this);
    WirdReminder.schedule(this);
    Toast.makeText(this, k == null ? "اتعملت الختمة." : "اتحفظت.", Toast.LENGTH_SHORT).show();
    finish();
  }
}
