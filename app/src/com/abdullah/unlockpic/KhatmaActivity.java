package com.abdullah.unlockpic;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.os.Bundle;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.util.List;
import java.util.Locale;

/**
 * The khatma plans screen: a green "الختمات" bar with an add button, then one card per plan. Each
 * card shows the range, the commitment (a small ring and a late/on-time line), today's portion with
 * its ayah, the portion's progress bar between its first and last ayah, and the "أتممت الورد"
 * button. Every number comes from Khatma, so the card, the reminder and the widget agree.
 */
public class KhatmaActivity extends Activity {
  private LinearLayout list;
  private QuranIndex qi;

  protected void onCreate(Bundle b) {
    super.onCreate(b);
    MushafSkin.apply(this);
    try { qi = QuranIndex.parse(Store.asset(this, "quran_uthmani.txt")); } catch (Exception e) { qi = null; }

    // A sheet over the mushaf page, not a separate full screen.
    android.view.Window win = getWindow();
    if (win != null) {
      win.setBackgroundDrawable(new android.graphics.drawable.ColorDrawable(0x00000000));
      win.setGravity(Gravity.BOTTOM);
      win.addFlags(android.view.WindowManager.LayoutParams.FLAG_DIM_BEHIND);
      android.view.WindowManager.LayoutParams wl = win.getAttributes();
      wl.dimAmount = 0.45f;
      win.setAttributes(wl);
      win.setLayout(-1, (int) (getResources().getDisplayMetrics().heightPixels * 0.9f));
    }

    LinearLayout root = new LinearLayout(this);
    root.setOrientation(LinearLayout.VERTICAL);
    root.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
    root.setBackground(Store.box(MushafSkin.PAPER, 26, this, 0, 0));
    root.setPadding(0, Store.dp(this, 8), 0, 0);

    LinearLayout bar = new LinearLayout(this);
    bar.setGravity(Gravity.CENTER_VERTICAL);
    bar.setBackground(Store.box(MushafSkin.BAND, 18, this, 0, 0));
    bar.setPadding(Store.dp(this, 12), Store.dp(this, 10), Store.dp(this, 12), Store.dp(this, 10));
    TextView add = MushafSkin.tv(this, "+", 22, MushafSkin.GREEN, true);
    add.setGravity(Gravity.CENTER);
    add.setBackground(Store.box(MushafSkin.MINT, 16, this, 0, 0));
    add.setMinWidth(Store.dp(this, 40));
    add.setMinHeight(Store.dp(this, 38));
    add.setOnClickListener(v -> edit(null));
    TextView title = MushafSkin.tv(this, "الختمات", 19, MushafSkin.GOLD2, true);
    title.setGravity(Gravity.CENTER);
    TextView back = MushafSkin.tv(this, "\u203A", 24, MushafSkin.GOLD2, false);
    back.setGravity(Gravity.CENTER);
    back.setMinWidth(Store.dp(this, 40));
    back.setOnClickListener(v -> finish());
    bar.addView(add, MushafSkin.lp(-2, -2, 0f));
    bar.addView(title, MushafSkin.lp(0, -2, 1f));
    bar.addView(back, MushafSkin.lp(-2, -2, 0f));
    LinearLayout.LayoutParams bl = MushafSkin.lp(-1, -2, 0f);
    bl.setMargins(Store.dp(this, 10), Store.dp(this, 10), Store.dp(this, 10), 0);
    root.addView(bar, bl);

    list = new LinearLayout(this);
    list.setOrientation(LinearLayout.VERTICAL);
    list.setPadding(Store.dp(this, 10), Store.dp(this, 10), Store.dp(this, 10), Store.dp(this, 24));
    ScrollView sv = new ScrollView(this);
    sv.addView(list);
    root.addView(sv, MushafSkin.lp(-1, 0, 1f));

    MushafSkin.applyFont(root);
    setContentView(root);
    build();
  }

  protected void onResume() { super.onResume(); if (list != null) build(); }

  private void build() {
    list.removeAllViews();
    List<Khatma> all = Khatma.all(this);
    if (all.isEmpty()) {
      TextView empty = MushafSkin.tv(this, "مفيش ختمة بعد. اضغط + وابدأ ختمة جديدة.", 14, MushafSkin.MUTED, false);
      empty.setGravity(Gravity.CENTER);
      empty.setPadding(0, Store.dp(this, 40), 0, 0);
      list.addView(empty);
      return;
    }
    for (Khatma k : all) list.addView(card(k));
    MushafSkin.applyFont(list);
  }

  private String ref(int ord) {
    if (ord < 0 || ord >= qi.count) return "";
    return qi.surahName[qi.surah[ord]] + " : " + qi.ayah[ord];
  }

  private View card(final Khatma k) {
    String today = Khatma.today();
    int[] portion = k.portion(qi, today);
    boolean done = Khatma.doneOn(this, k.id, today);
    int late = k.lateSessions(this);
    double pctD = 100.0 * k.doneAyahs(qi, this) / k.total(qi);
    // Current reading position (last-read ayah); the portion bar marker follows it.
    int currentOrd = portion[0];
    int[] last = MushafStore.lastRead(this);
    if (last != null && qi != null) {
      int ord = qi.indexOf(last[0], last[1]);
      if (ord >= 0) currentOrd = ord;
    }

    LinearLayout card = new LinearLayout(this);
    card.setOrientation(LinearLayout.VERTICAL);
    card.setBackground(Store.box(MushafSkin.CARD, 22, this, MushafSkin.HAIR, 1));
    card.setPadding(Store.dp(this, 12), Store.dp(this, 12), Store.dp(this, 12), Store.dp(this, 12));

    LinearLayout inner = new LinearLayout(this);
    inner.setOrientation(LinearLayout.VERTICAL);
    inner.setBackground(Store.box(MushafSkin.MINT, 18, this, 0, 0));
    inner.setPadding(Store.dp(this, 10), Store.dp(this, 10), Store.dp(this, 10), Store.dp(this, 10));

    LinearLayout nameRow = new LinearLayout(this);
    nameRow.setGravity(Gravity.CENTER_VERTICAL);
    TextView name = MushafSkin.tv(this, k.name, 22, MushafSkin.GREEN, true);
    nameRow.addView(name, MushafSkin.lp(0, -2, 1f));
    TextView pen = MushafSkin.tv(this, "\u270E", 17, MushafSkin.GREEN, false);
    pen.setGravity(Gravity.CENTER);
    pen.setBackground(Store.box(MushafSkin.CARD, 14, this, MushafSkin.GREEN, 1));
    pen.setMinWidth(Store.dp(this, 36));
    pen.setMinHeight(Store.dp(this, 34));
    pen.setOnClickListener(v -> edit(k));
    nameRow.addView(pen, MushafSkin.lp(-2, -2, 0f));
    inner.addView(nameRow);

    inner.addView(labelRow("نطاق الختمة", "(" + ref(k.startOrd(qi)) + ") إلى (" + ref(k.endOrd(qi)) + ")",
        () -> edit(k)));
    inner.addView(labelRow("الالتزام", null, null), 0);

    LinearLayout commit = new LinearLayout(this);
    commit.setGravity(Gravity.CENTER_VERTICAL);
    commit.setPadding(0, Store.dp(this, 4), 0, 0);
    commit.addView(new Ring(this, pctD), MushafSkin.lp(Store.dp(this, 56), Store.dp(this, 56), 0f));
    String status = late > 0 ? "متأخر (" + late + " جلسة)" : "ملتزم";
    TextView st = MushafSkin.tv(this, status, 17, late > 0 ? 0xFFC0392B : MushafSkin.GREEN, true);
    st.setGravity(Gravity.CENTER);
    st.setPadding(Store.dp(this, 8), 0, Store.dp(this, 8), 0);
    commit.addView(st, MushafSkin.lp(0, -2, 1f));
    inner.addView(commit);
    card.addView(inner, MushafSkin.lp(-1, -2, 0f));

    TextView cur = MushafSkin.tv(this, "الورد الحالي " + k.portionNumber(today) + ":", 18,
        MushafSkin.INK, true);
    LinearLayout.LayoutParams cl = MushafSkin.lp(-1, -2, 0f);
    cl.topMargin = Store.dp(this, 12);
    card.addView(cur, cl);

    // Portion bar: the current ayah on a green pill above it, then the track with its marker.
    LinearLayout above = new LinearLayout(this);
    above.setGravity(Gravity.CENTER);
    TextView here = MushafSkin.pill(this, ref(currentOrd), MushafSkin.GREEN, MushafSkin.CARD, 14);
    above.addView(here, MushafSkin.lp(-2, -2, 0f));
    LinearLayout.LayoutParams ab = MushafSkin.lp(-1, -2, 0f);
    ab.topMargin = Store.dp(this, 12);
    card.addView(above, ab);
    PortionBar bar = new PortionBar(this, portion[0], portion[1], currentOrd);
    LinearLayout.LayoutParams barl = MushafSkin.lp(-1, Store.dp(this, 26), 0f);
    barl.topMargin = Store.dp(this, 10);
    card.addView(bar, barl);

    LinearLayout ends = new LinearLayout(this);
    ends.setGravity(Gravity.CENTER_VERTICAL);
    TextView from = MushafSkin.pill(this, ref(portion[0]), MushafSkin.CARD, MushafSkin.GREEN2, 15);
    TextView to = MushafSkin.pill(this, ref(portion[1]), MushafSkin.CARD, MushafSkin.GREEN2, 15);
    ends.addView(from, MushafSkin.lp(-2, -2, 0f));
    ends.addView(new View(this), MushafSkin.lp(0, -2, 1f));
    ends.addView(to, MushafSkin.lp(-2, -2, 0f));
    LinearLayout.LayoutParams el = MushafSkin.lp(-1, -2, 0f);
    el.topMargin = Store.dp(this, 6);
    card.addView(ends, el);

    TextView doneBtn = MushafSkin.tv(this, done ? "\u2713 تم الورد" : "أتممت الورد \u2713", 20,
        MushafSkin.CARD, true);
    doneBtn.setGravity(Gravity.CENTER);
    doneBtn.setBackground(Store.box(done ? MushafSkin.GREEN2 : MushafSkin.GREEN, 20, this, 0, 0));
    doneBtn.setPadding(0, Store.dp(this, 12), 0, Store.dp(this, 12));
    doneBtn.setOnClickListener(v -> {
      boolean now = !Khatma.doneOn(this, k.id, today);
      Khatma.setDone(this, k.id, today, now);
      Toast.makeText(this, now ? "تم الورد، ربنا يتقبل." : "اتشال تسجيل ورد النهاردة.", Toast.LENGTH_SHORT).show();
      build();
    });
    LinearLayout.LayoutParams dl = MushafSkin.lp(-1, -2, 0f);
    dl.topMargin = Store.dp(this, 10);
    card.addView(doneBtn, dl);

    LinearLayout.LayoutParams outer = MushafSkin.lp(-1, -2, 0f);
    outer.bottomMargin = Store.dp(this, 12);
    card.setLayoutParams(outer);
    card.setOnClickListener(v -> open(k, portion[0]));
    return card;
  }

  /** A label on the right and its value on the left, the value tappable. */
  private View labelRow(String label, String value, Runnable tap) {
    LinearLayout row = new LinearLayout(this);
    row.setGravity(Gravity.CENTER_VERTICAL);
    row.setPadding(0, Store.dp(this, 8), 0, 0);
    TextView l = MushafSkin.pill(this, label, MushafSkin.CARD, MushafSkin.GREEN, 15);
    row.addView(l, MushafSkin.lp(-2, -2, 0f));
    if (value != null) {
      TextView v = MushafSkin.tv(this, value, 16, MushafSkin.INK, false);
      v.setGravity(Gravity.CENTER);
      v.setBackground(Store.box(MushafSkin.CARD, 12, this, 0, 0));
      v.setPadding(Store.dp(this, 10), Store.dp(this, 6), Store.dp(this, 10), Store.dp(this, 6));
      if (tap != null) v.setOnClickListener(x -> tap.run());
      LinearLayout.LayoutParams vl = MushafSkin.lp(0, -2, 1f);
      vl.setMargins(Store.dp(this, 8), 0, 0, 0);
      row.addView(v, vl);
    }
    return row;
  }

  private void open(Khatma k, int ord) {
    Intent it = new Intent(this, MushafActivity.class);
    it.putExtra("surah", qi.surah[ord]);
    it.putExtra("ayah", qi.ayah[ord]);
    startActivity(it);
  }

  /** Create or edit one plan on its own screen. */
  private void edit(Khatma existing) {
    Intent it = new Intent(this, KhatmaEditActivity.class);
    if (existing != null) it.putExtra("khatma", existing.id);
    startActivity(it);
  }

  private int clamp(EditText e, int lo, int hi, int fallback) {
    try {
      int v = Integer.parseInt(e.getText().toString().trim());
      return Math.max(lo, Math.min(hi, v));
    } catch (Exception ex) {
      return fallback;
    }
  }

  private EditText field(LinearLayout col, String hint, String value) {
    TextView label = MushafSkin.tv(this, hint, 12, MushafSkin.MUTED, false);
    label.setPadding(0, Store.dp(this, 8), 0, Store.dp(this, 2));
    col.addView(label);
    EditText e = new EditText(this);
    e.setInputType(InputType.TYPE_CLASS_NUMBER);
    if (hint.startsWith("اسم")) e.setInputType(InputType.TYPE_CLASS_TEXT);
    e.setText(value);
    e.setTextColor(MushafSkin.INK);
    e.setTextSize(15);
    e.setBackground(Store.box(MushafSkin.MINT, 12, this, 0, 0));
    e.setPadding(Store.dp(this, 10), Store.dp(this, 8), Store.dp(this, 10), Store.dp(this, 8));
    col.addView(e);
    return e;
  }

  /** The commitment ring: a grey track, a green arc and the percentage inside (one decimal). */
  private static final class Ring extends View {
    private final double pct;
    private final Paint track = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint arc = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint text = new Paint(Paint.ANTI_ALIAS_FLAG);

    Ring(Activity a, double pct) {
      super(a);
      this.pct = Math.max(0, Math.min(100, pct));
      track.setStyle(Paint.Style.STROKE);
      track.setStrokeWidth(Store.dp(a, 4));
      track.setColor(MushafSkin.HAIR);
      arc.setStyle(Paint.Style.STROKE);
      arc.setStrokeWidth(Store.dp(a, 4));
      arc.setColor(MushafSkin.GREEN);
      text.setColor(MushafSkin.GREEN);
      text.setTextAlign(Paint.Align.CENTER);
      text.setTextSize(Store.dp(a, 11));
      android.graphics.Typeface f = MushafSkin.naskh();
      if (f != null) text.setTypeface(f);
    }

    @Override protected void onDraw(Canvas cv) {
      float r = Math.min(getWidth(), getHeight()) / 2f - track.getStrokeWidth();
      float cx = getWidth() / 2f, cy = getHeight() / 2f;
      cv.drawCircle(cx, cy, r, track);
      RectF box = new RectF(cx - r, cy - r, cx + r, cy + r);
      cv.drawArc(box, -90, (float) (360.0 * pct / 100.0), false, arc);
      Paint.FontMetrics fm = text.getFontMetrics();
      cv.drawText(String.format(Locale.US, "%.1f%%", pct), cx, cy - (fm.ascent + fm.descent) / 2f, text);
    }
  }

  /** Today's portion bar: the start on the right, the end on the left, a marker at the current ayah. */
  private static final class PortionBar extends View {
    private final int from, to, current;
    private final Paint track = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint knob = new Paint(Paint.ANTI_ALIAS_FLAG);

    PortionBar(Activity a, int from, int to, int current) {
      super(a);
      this.from = from;
      this.to = to;
      this.current = current;
      track.setColor(MushafSkin.MINT);
      fill.setColor(MushafSkin.GREEN);
      knob.setColor(MushafSkin.GREEN);
    }

    @Override protected void onDraw(Canvas cv) {
      float h = Math.max(Store.dp(getContext(), 8), getHeight() * 0.42f);
      float cy = getHeight() / 2f;
      RectF bar = new RectF(0, cy - h / 2f, getWidth(), cy + h / 2f);
      cv.drawRoundRect(bar, h / 2f, h / 2f, track);
      // Data-driven position of the current ayah inside today's portion (RTL: start on the right).
      float frac = 0f;
      if (to > from) {
        frac = (float) (current - from) / (float) (to - from);
        if (frac < 0f) frac = 0f;
        if (frac > 1f) frac = 1f;
      }
      float x = getWidth() * (1f - frac);
      cv.drawRoundRect(new RectF(x, cy - h / 2f, getWidth(), cy + h / 2f), h / 2f, h / 2f, fill);
      cv.drawCircle(x, cy, h * 0.95f, knob);
    }
  }
}
