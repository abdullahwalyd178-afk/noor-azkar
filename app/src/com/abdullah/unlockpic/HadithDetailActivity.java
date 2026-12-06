package com.abdullah.unlockpic;

import android.app.Activity;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.text.SpannableString;
import android.text.Spanned;
import android.text.style.ForegroundColorSpan;
import android.view.GestureDetector;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

/**
 * One hadith, laid out the way it was approved: a gold-framed header strip with the number and the
 * kind, the isnad collapsed above the matn, the matn itself coloured by part (the Prophet's own
 * words in a second colour), then the published sharh, the takhrij with each scholar's grade and its
 * source, the record's own warnings, and a share-as-image card. Nothing on this screen is written by
 * the app: every line is either the record's text or a note that the data is missing.
 */
public class HadithDetailActivity extends Activity {

  private final List<JSONObject> items = new ArrayList<JSONObject>();
  private JSONObject o;
  private int idx;
  private String hid = "", kind = "nawawi", srcName = "";

  private int BG, CARD, CARD2, INK, INK2, GOLD, GREEN, BLUE, PURPLE, TEAL, RED, HAIR, NAV;

  private ScrollView sv;
  private LinearLayout root, content, bar;
  private Typeface matnR, matnB, uiB, uiR;

  private View vSharh, vTakhrij, vNote;
  private TextView star;

  protected void onCreate(Bundle b) {
    super.onCreate(b);
    hid = getIntent().getStringExtra("id");
    if (hid == null) hid = "n1";

    try {
      JSONArray a = Json.array(this, "hadith_v2.json");
      for (int i = 0; i < a.length(); i++) {
        JSONObject x = a.getJSONObject(i);
        if (hid.equals(x.optString("id"))) { o = x; kind = x.optString("kind", "nawawi"); }
      }
      for (int i = 0; i < a.length(); i++) {
        JSONObject x = a.getJSONObject(i);
        if (kind.equals(x.optString("kind"))) items.add(x);
      }
    } catch (Exception e) { o = null; }

    palette();
    if (o == null) { fail(); return; }
    for (int i = 0; i < items.size(); i++) if (hid.equals(items.get(i).optString("id"))) idx = i;
    srcName = HadithCollectionPresentation.detailSourceName(kind);
    build();
  }

  private void palette() {
    boolean dk = Store.dark(this);
    if (dk) {
      BG = 0xFF0F2C24; CARD = 0xFF1A322A; CARD2 = 0xFF16302A;
      INK = 0xFFF4EEDB; INK2 = 0xFFA8BAAC; GOLD = 0xFFD6B060;
      GREEN = 0xFF84D8A8; BLUE = 0xFF88B8F4; PURPLE = 0xFFC4A0F0; TEAL = 0xFF74D2CA; RED = 0xFFFF9894;
      HAIR = 0xFF3A5548; NAV = 0xFF132E27;
    } else {
      BG = 0xFFFAF6EC; CARD = 0xFFFFFDF8; CARD2 = 0xFFFBF7EC;
      INK = 0xFF1E2D26; INK2 = 0xFF707E72; GOLD = 0xFFAA8438;
      GREEN = 0xFF18704A; BLUE = 0xFF1A569E; PURPLE = 0xFF6E4496; TEAL = 0xFF107270; RED = 0xFFA82828;
      HAIR = 0xFFDBD1BC; NAV = 0xFFFFFDF8;
    }
    matnR = face("fonts/Amiri-Regular.ttf", false);
    matnB = face("fonts/Amiri-Bold.ttf", true);
    uiR = MushafSkin.ui(this, false);
    uiB = MushafSkin.ui(this, true);
  }

  private Typeface face(String path, boolean bold) {
    try { return Typeface.createFromAsset(getAssets(), path); }
    catch (Throwable e) { return bold ? Typeface.DEFAULT_BOLD : Typeface.DEFAULT; }
  }

  private void fail() {
    LinearLayout l = new LinearLayout(this);
    l.setBackgroundColor(BG);
    l.setGravity(Gravity.CENTER);
    TextView t = new TextView(this);
    t.setText("تعذر تحميل الحديث");
    t.setTextColor(RED);
    t.setTextSize(16);
    l.addView(t);
    setContentView(l);
  }

  // ---------------------------------------------------------------- building blocks

  private TextView tv(String s, float sp, int color, boolean bold) {
    TextView t = new TextView(this);
    t.setText(Num.latin(s));
    t.setTextSize(sp);
    t.setTextColor(color);
    t.setTypeface(bold ? uiB : uiR);
    t.setTextDirection(View.TEXT_DIRECTION_FIRST_STRONG);
    t.setIncludeFontPadding(true);
    return t;
  }

  private TextView matn(String s, float sp, int color, boolean bold) {
    TextView t = new TextView(this);
    t.setText(Num.latin(s));
    t.setTextSize(sp);
    t.setTextColor(color);
    t.setTypeface(bold ? matnB : matnR);
    t.setLineSpacing(Store.dp(this, 6), 1.5f);
    t.setTextDirection(View.TEXT_DIRECTION_FIRST_STRONG);
    t.setTextIsSelectable(true);
    return t;
  }

  private LinearLayout card(int bg, int stroke) {
    LinearLayout l = new LinearLayout(this);
    l.setOrientation(LinearLayout.VERTICAL);
    l.setBackground(Store.box(bg, 22, this, stroke, 1));
    int p = Store.dp(this, 18);
    l.setPadding(p, p, p, p);
    LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
    lp.setMargins(Store.dp(this, 14), Store.dp(this, 10), Store.dp(this, 14), 0);
    l.setLayoutParams(lp);
    content.addView(l);
    return l;
  }

  private TextView pill(String s, int bg, int fg) {
    TextView t = tv(s, 12, fg, true);
    t.setBackground(Store.box(bg, 18, this, 0, 0));
    t.setPadding(Store.dp(this, 14), Store.dp(this, 6), Store.dp(this, 14), Store.dp(this, 6));
    return t;
  }

  private View rule() {
    View v = new View(this);
    v.setBackgroundColor(HAIR);
    LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, Math.max(1, Store.dp(this, 1)));
    lp.topMargin = Store.dp(this, 12);
    lp.bottomMargin = Store.dp(this, 12);
    v.setLayoutParams(lp);
    return v;
  }

  private LinearLayout row() {
    LinearLayout r = new LinearLayout(this);
    r.setOrientation(LinearLayout.HORIZONTAL);
    r.setGravity(Gravity.CENTER_VERTICAL);
    return r;
  }

  private LinearLayout col(int weight) {
    LinearLayout c = new LinearLayout(this);
    c.setOrientation(LinearLayout.VERTICAL);
    c.setLayoutParams(new LinearLayout.LayoutParams(0, -2, weight));
    return c;
  }

  // ---------------------------------------------------------------- screen

  private void build() {
    root = new LinearLayout(this);
    root.setOrientation(LinearLayout.VERTICAL);
    root.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
    root.setBackgroundColor(BG);

    root.addView(header());

    sv = new ScrollView(this);
    sv.setFillViewport(true);
    sv.setClipToPadding(false);
    content = new LinearLayout(this);
    content.setOrientation(LinearLayout.VERTICAL);
    content.setPadding(0, Store.dp(this, 4), 0, Store.dp(this, 20));
    sv.addView(content);
    root.addView(sv, new LinearLayout.LayoutParams(-1, 0, 1f));

    infoCard();
    hadithCard();
    sharhCard();
    takhrijCard();
    noteCard();
    partsCard();
    myNoteCard();
    shareCard();

    root.addView(bottomBar());
    setContentView(root);
    swipe();
  }

  private View header() {
    LinearLayout h = new LinearLayout(this);
    h.setOrientation(LinearLayout.HORIZONTAL);
    h.setGravity(Gravity.CENTER_VERTICAL);
    h.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
    h.setPadding(Store.dp(this, 16), Store.dp(this, 14), Store.dp(this, 16), Store.dp(this, 14));
    boolean dk = Store.dark(this);
    h.setBackground(Store.grad(dk ? 0xFF184A3C : 0xFFFFFDF8, dk ? 0xFF0E2E26 : 0xFFFAF4E7, 0, this, 0, 0));

    TextView back = tv("→", 22, dk ? 0xFFF7F2E2 : INK, true);
    back.setGravity(Gravity.CENTER);
    back.setPadding(Store.dp(this, 8), Store.dp(this, 4), Store.dp(this, 8), Store.dp(this, 4));
    back.setOnClickListener(v -> finish());
    h.addView(back);

    LinearLayout mid = col(1);
    mid.setPadding(Store.dp(this, 10), 0, 0, 0);
    TextView title = tv(srcName, 20, dk ? 0xFFF7F2E2 : INK, true);
    String sub = "الحديث " + o.optInt("num");
    String topic = firstTopic();
    if (topic.length() > 0) sub += " · " + topic;
    TextView subT = tv(sub, 11, dk ? 0xFFBACED2 : INK2, false);
    subT.setPadding(0, Store.dp(this, 3), 0, 0);
    mid.addView(title);
    mid.addView(subT);
    h.addView(mid);

    star = tv(Store.isFav(this, hid) ? "★" : "☆", 21, dk ? GOLD : GOLD, true);
    star.setPadding(Store.dp(this, 10), Store.dp(this, 4), Store.dp(this, 10), Store.dp(this, 4));
    star.setOnClickListener(v -> {
      Store.toggleFav(this, hid);
      star.setText(Store.isFav(this, hid) ? "★" : "☆");
    });
    h.addView(star);

    TextView note = tv("✎", 19, dk ? 0xFFF7F2E2 : INK, true);
    note.setPadding(Store.dp(this, 10), Store.dp(this, 4), Store.dp(this, 10), Store.dp(this, 4));
    note.setOnClickListener(v -> editNote());
    h.addView(note);

    View line = new View(this);
    line.setBackgroundColor(GOLD);
    LinearLayout wrap = new LinearLayout(this);
    wrap.setOrientation(LinearLayout.VERTICAL);
    wrap.addView(h);
    wrap.addView(line, new LinearLayout.LayoutParams(-1, Math.max(1, Store.dp(this, 1))));
    return wrap;
  }

  private String firstTopic() {
    JSONArray t = o.optJSONArray("topics");
    return (t != null && t.length() > 0) ? t.optString(0) : "";
  }

  private String badge() {
    JSONArray g = o.optJSONArray("grades");
    boolean bukhari = false, muslim = false;
    String takhrij = o.optString("takhrij");
    if (g != null) {
      for (int i = 0; i < g.length(); i++) {
        JSONObject e = g.optJSONObject(i);
        if (e == null) continue;
        String who = e.optString("who") + " " + e.optString("src");
        if (who.contains("البخاري")) bukhari = true;
        if (who.contains("مسلم")) muslim = true;
      }
    }
    if (takhrij.contains("البخاري")) bukhari = true;
    if (takhrij.contains("مسلم")) muslim = true;
    if (bukhari && muslim) return "متفق عليه";
    if (g != null && g.length() > 0) {
      JSONObject e = g.optJSONObject(0);
      if (e != null && e.optString("grade").length() > 0) return e.optString("grade");
    }
    return "";
  }

  private void infoCard() {
    LinearLayout c = card(CARD, GOLD);
    LinearLayout r1 = row();
    String bd = badge();
    if (bd.length() > 0) r1.addView(pill(bd, Store.dark(this) ? 0xFF22764C : 0xFF2E9E5B, Color.WHITE));

    LinearLayout grow = new LinearLayout(this);
    grow.setLayoutParams(new LinearLayout.LayoutParams(0, -2, 1f));
    r1.addView(grow);

    LinearLayout k = col(0);
    k.setLayoutParams(new LinearLayout.LayoutParams(-2, -2));
    k.setGravity(Gravity.CENTER);
    k.addView(tv("نوع الحديث", 10, INK2, false));
    k.addView(tv("qudsi".equals(kind) ? "قدسي" : "مرفوع", 13, INK, true));
    r1.addView(k);

    LinearLayout n = col(0);
    n.setLayoutParams(new LinearLayout.LayoutParams(-2, -2));
    n.setGravity(Gravity.CENTER);
    n.setPadding(Store.dp(this, 18), 0, 0, 0);
    n.addView(tv("رقم الحديث", 10, INK2, false));
    TextView num = tv("" + o.optInt("num"), 16, GOLD, true);
    n.addView(num);
    r1.addView(n);
    c.addView(r1);

    c.addView(rule());

    LinearLayout r2 = row();
    r2.addView(tv("المصدر: " + srcName, 12, INK, true));
    LinearLayout grow2 = new LinearLayout(this);
    grow2.setLayoutParams(new LinearLayout.LayoutParams(0, -2, 1f));
    r2.addView(grow2);
    String topic = firstTopic();
    r2.addView(tv(topic.length() > 0 ? "الموضوع: " + topic : "", 11, INK2, false));
    c.addView(r2);
  }

  private String[] split() {
    String t = o.optString("text");
    int cut = -1;
    String[] marks = {"رَسُولُ اللَّهِ", "رَسُولَ اللَّهِ", "النَّبِيِّ", "النَّبِيُّ", "النَّبِيّ"};
    for (int i = 0; i < marks.length && cut < 0; i++) {
      int p = t.indexOf(marks[i]);
      if (p > 0) {
        int c = t.indexOf(':', p);
        if (c > 0) cut = c + 1;
      }
    }
    if (cut <= 0) return new String[]{"", t};
    return new String[]{t.substring(0, cut).trim(), t.substring(cut).trim()};
  }

  private void hadithCard() {
    LinearLayout c = card(CARD, GOLD);
    String[] parts = split();
    String isnad = parts[0], body = parts[1];

    if (isnad.length() > 0) {
      c.addView(tv("السند", 11, INK2, false));
      TextView is = matn(isnad, 15, Store.dark(this) ? 0xFFE2967E : 0xFF96483A, false);
      is.setMaxLines(2);
      is.setEllipsize(android.text.TextUtils.TruncateAt.END);
      is.setPadding(0, Store.dp(this, 4), 0, 0);
      c.addView(is);
      final TextView full = matn(isnad, 15, Store.dark(this) ? 0xFFE2967E : 0xFF96483A, false);
      full.setVisibility(View.GONE);
      full.setPadding(0, Store.dp(this, 4), 0, 0);
      c.addView(full);
      TextView tog = tv("عرض السند", 11, GOLD, true);
      tog.setPadding(0, Store.dp(this, 6), 0, 0);
      tog.setOnClickListener(v -> {
        boolean show = full.getVisibility() != View.VISIBLE;
        full.setVisibility(show ? View.VISIBLE : View.GONE);
        is.setVisibility(show ? View.GONE : View.VISIBLE);
        tog.setText(show ? "طيّ السند" : "عرض السند");
      });
      c.addView(tog);
      c.addView(rule());
    }

    c.addView(tv("المتن", 11, GOLD, false));
    TextView m = matn("", 21, GREEN, false);
    m.setText(colour(body));
    m.setPadding(0, Store.dp(this, 6), 0, 0);
    c.addView(m);

    c.addView(rule());
    LinearLayout foot = row();
    String nar = o.optString("narrator");
    foot.addView(tv(nar.length() > 0 ? "الراوي: " + nar : "", 11, INK2, false));
    LinearLayout g = new LinearLayout(this);
    g.setLayoutParams(new LinearLayout.LayoutParams(0, -2, 1f));
    foot.addView(g);
    TextView copy = tv("نسخ المتن", 11, PURPLE, true);
    copy.setPadding(Store.dp(this, 8), Store.dp(this, 2), Store.dp(this, 8), Store.dp(this, 2));
    copy.setOnClickListener(v -> {
      ((ClipboardManager) getSystemService(CLIPBOARD_SERVICE))
          .setPrimaryClip(ClipData.newPlainText("hadith", Num.latin(o.optString("text")) + "\n\n" + Num.latin(o.optString("takhrij")) + "\nالمصدر: " + srcName + " · الحديث " + o.optInt("num")));
      Toast.makeText(this, "تم نسخ الحديث مع التخريج", Toast.LENGTH_SHORT).show();
    });
    foot.addView(copy);
    c.addView(foot);
  }

  /** The matn in two colours: the Prophet's own words (between the quotes) stand out from the rest. */
  private Spanned colour(String body) {
    String t = Num.latin(body);
    SpannableString s = new SpannableString(t);
    s.setSpan(new ForegroundColorSpan(GREEN), 0, t.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
    int open = t.indexOf('"');
    while (open >= 0) {
      int close = t.indexOf('"', open + 1);
      if (close < 0) break;
      s.setSpan(new ForegroundColorSpan(BLUE), open, close + 1, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
      open = t.indexOf('"', close + 1);
    }
    return s;
  }

  private void sharhCard() {
    // The card keeps its place in the page, but the 7.8 MB sharh file and the six lookups in it run
    // on a worker thread; the text appears when it is ready instead of stalling the screen.
    final LinearLayout c = card(CARD2, HAIR);
    vSharh = c;
    c.addView(tv("الشرح", 15, TEAL, true));
    final TextView wait = tv("بيفتح الشرح…", 12, INK2, false);
    wait.setPadding(0, Store.dp(this, 8), 0, 0);
    c.addView(wait);
    final String coll = HadithSharah.collectionForKind(kind);
    final int num = o.optInt("num");
    new Thread(new Runnable() {
      public void run() {
        String json = Assets.text(HadithDetailActivity.this, HadithSharah.ASSET);
        final String t1 = coll.length() > 0 ? HadithSharah.lookupSharah(json, coll, num, HadithSharah.SHARH_UTHAYMEEN) : "";
        final String t2 = coll.length() > 0 ? HadithSharah.lookupSharah(json, coll, num, HadithSharah.SHARH_IBN_DAQIQ) : "";
        final String src1 = t1.length() > 0 ? HadithSharah.sourceOfSharah(json, coll, num, HadithSharah.SHARH_UTHAYMEEN) : "";
        final String src2 = t2.length() > 0 ? HadithSharah.sourceOfSharah(json, coll, num, HadithSharah.SHARH_IBN_DAQIQ) : "";
        final boolean ex1 = t1.length() > 0 && HadithSharah.isExcerptSharah(json, coll, num, HadithSharah.SHARH_UTHAYMEEN);
        final boolean ex2 = t2.length() > 0 && HadithSharah.isExcerptSharah(json, coll, num, HadithSharah.SHARH_IBN_DAQIQ);
        runOnUiThread(new Runnable() {
          public void run() {
            c.removeView(wait);
            fillSharh(c, coll, t1, src1, ex1, t2, src2, ex2);
          }
        });
      }
    }, "sharh-load").start();
  }

  private void fillSharh(LinearLayout c, String coll, String t1, String src1, boolean ex1,
                         String t2, String src2, boolean ex2) {
    boolean any = false;
    if (t1.length() > 0) {
      any = true;
      TextView h = tv("شرح ابن عثيمين (ت 1421هـ)", 12, INK, true);
      h.setPadding(0, Store.dp(this, 8), 0, 0);
      c.addView(h);
      TextView b1 = tv(t1, 13, INK, false);
      b1.setLineSpacing(Store.dp(this, 4), 1.4f);
      b1.setTextIsSelectable(true);
      c.addView(b1);
      if (src1.length() > 0) c.addView(tv("المصدر: " + src1, 10, INK2, false));
      if (ex1) c.addView(tv("مقتطف من الشرح — النص الكامل في المصدر.", 10, INK2, false));
    }
    if (t2.length() > 0) {
      any = true;
      TextView h = tv("شرح المنسوب إلى ابن دقيق العيد (ت 702هـ)", 12, INK, true);
      h.setPadding(0, Store.dp(this, 10), 0, 0);
      c.addView(h);
      TextView b2 = tv(t2, 13, INK, false);
      b2.setLineSpacing(Store.dp(this, 4), 1.4f);
      b2.setTextIsSelectable(true);
      c.addView(b2);
      if (src2.length() > 0) c.addView(tv("المصدر: " + src2, 10, INK2, false));
      if (ex2) c.addView(tv("مقتطف من الشرح — النص الكامل في المصدر.", 10, INK2, false));
    }
    if (!any) {
      c.addView(tv(HadithSharah.missingNote(coll), 12, INK2, false));
    }
  }

  private void takhrijCard() {
    LinearLayout c = card(CARD2, HAIR);
    vTakhrij = c;
    c.addView(tv("التخريج", 15, PURPLE, true));
    String tk = o.optString("takhrij");
    if (tk.length() > 0) {
      TextView t = tv(tk, 13, INK, false);
      t.setLineSpacing(Store.dp(this, 4), 1.4f);
      t.setTextIsSelectable(true);
      c.addView(t);
    }
    JSONArray g = o.optJSONArray("grades");
    if (g != null && g.length() > 0) {
      LinearLayout chips = new LinearLayout(this);
      chips.setOrientation(LinearLayout.VERTICAL);
      chips.setPadding(0, Store.dp(this, 8), 0, 0);
      for (int i = 0; i < g.length(); i++) {
        JSONObject e = g.optJSONObject(i);
        if (e == null) continue;
        String line = "• " + e.optString("who") + " — " + e.optString("src")
            + (e.optString("page").length() > 0 ? " (" + e.optString("page") + ")" : "") + ": " + e.optString("grade");
        TextView t = tv(line, 12, INK, false);
        t.setPadding(0, Store.dp(this, 2), 0, Store.dp(this, 2));
        chips.addView(t);
      }
      c.addView(chips);
      c.addView(tv("المصدر: الدرر السنية (dorar.net) بمطابقة آلية لبداية اللفظ؛ قد تعود الأحكام إلى ألفاظ أو طرق مختلفة، فراجع المصدر قبل الاعتماد.", 10, INK2, false));
    } else {
      c.addView(tv("⚠ لم يُتحقق من مصدر وحكم هذا الحديث آليًا. لا تعتمد عليه قبل مراجعته.", 12, RED, true));
    }
  }

  private void noteCard() {
    String stt = o.optString("status");
    String note = o.optString("note");
    boolean weak = o.optBoolean("weak");
    boolean disputed = "disputed".equals(stt) || weak || "unverified".equals(stt);
    if (note.length() == 0 && !disputed) return;

    LinearLayout c = card(Store.dark(this) ? 0xFF3A3220 : 0xFFFFF4D1, GOLD);
    vNote = c;
    c.addView(tv("تنبيه", 15, RED, true));
    if (note.length() > 0) {
      TextView t = tv(note, 12, INK, false);
      t.setLineSpacing(Store.dp(this, 3), 1.4f);
      c.addView(t);
    }
    String sl = "verified".equals(stt) ? "موثّق"
        : "disputed".equals(stt) ? "فيه خلاف أو تضعيف: يحتاج مراجعة"
        : "unverified".equals(stt) ? "غير موثّق: لا تعتمد عليه"
        : "مطابقة آلية للأحكام، لم يراجعه عالم بعد";
    c.addView(tv("حالة التوثيق: " + sl, 10, INK2, false));
    if (weak) c.addView(tv("⚠ بين الأحكام المعروضة تضعيف من بعض المحدثين لطريق أو لفظ؛ اقرأ كل حكم مع مصدره.", 11, RED, true));
  }

  private void partsCard() {
    JSONArray parts = o.optJSONArray("parts");
    if (parts == null || parts.length() < 2) return;
    LinearLayout c = card(CARD2, HAIR);
    c.addView(tv("هذا السجل يجمع روايات", 15, GOLD, true));
    for (int i = 0; i < parts.length(); i++) {
      JSONObject p = parts.optJSONObject(i);
      if (p == null) continue;
      c.addView(tv(p.optString("label") + ") " + p.optString("narrator") + " - " + p.optString("kind") + " - " + p.optString("source_as_recorded"), 11, INK2, false));
    }
  }

  private void myNoteCard() {
    String mine = HadithBar.note(this, hid);
    if (mine.length() == 0) return;
    LinearLayout c = card(CARD2, HAIR);
    c.addView(tv("ملاحظتي", 15, GOLD, true));
    c.addView(tv(mine, 13, INK, false));
  }

  private void shareCard() {
    LinearLayout c = card(CARD2, HAIR);
    LinearLayout r = row();

    LinearLayout thumb = new LinearLayout(this);
    thumb.setOrientation(LinearLayout.VERTICAL);
    thumb.setGravity(Gravity.CENTER);
    thumb.setBackground(Store.box(Store.dark(this) ? 0xFF184A3C : 0xFFF0E9D6, 16, this, GOLD, 1));
    thumb.setPadding(Store.dp(this, 8), Store.dp(this, 10), Store.dp(this, 8), Store.dp(this, 10));
    LinearLayout.LayoutParams tp = new LinearLayout.LayoutParams(Store.dp(this, 86), -2);
    thumb.setLayoutParams(tp);
    TextView q = tv("«" + shortQuote() + "»", 10, Store.dark(this) ? 0xFFF0E2BA : 0xFF3E4834, false);
    q.setGravity(Gravity.CENTER);
    thumb.addView(q);
    thumb.addView(tv("نور الأذكار", 8, GOLD, false));
    r.addView(thumb);

    LinearLayout mid = new LinearLayout(this);
    mid.setOrientation(LinearLayout.VERTICAL);
    mid.setLayoutParams(new LinearLayout.LayoutParams(0, -2, 1f));
    mid.setPadding(Store.dp(this, 12), 0, 0, 0);
    mid.addView(tv("بطاقة الحديث", 15, INK, true));
    mid.addView(tv("مشاركة أنيقة على السوشيال", 11, INK2, false));
    r.addView(mid);

    TextView btn = tv("إنشاء البطاقة", 13, Store.dark(this) ? 0xFF1C2A22 : 0xFF1C2A22, true);
    btn.setBackground(Store.box(GOLD, 20, this, 0, 0));
    btn.setPadding(Store.dp(this, 16), Store.dp(this, 10), Store.dp(this, 16), Store.dp(this, 10));
    btn.setOnClickListener(v -> Ui.shareImage(this, o.optString("text"),
        srcName + " · الحديث " + o.optInt("num")));
    r.addView(btn);

    c.addView(r);
  }

  private String shortQuote() {
    String body = split()[1];
    String t = Num.latin(body);
    int a = t.indexOf('"');
    if (a >= 0) {
      int b = t.indexOf('"', a + 1);
      if (b > a) t = t.substring(a + 1, b);
    }
    if (t.length() > 60) t = t.substring(0, 60) + "…";
    return t.trim();
  }

  private View bottomBar() {
    bar = new LinearLayout(this);
    bar.setOrientation(LinearLayout.HORIZONTAL);
    bar.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
    bar.setGravity(Gravity.CENTER);
    bar.setBackgroundColor(NAV);
    bar.setPadding(Store.dp(this, 6), Store.dp(this, 6), Store.dp(this, 6), Store.dp(this, 10));

    String[] ic = {"▤", "▣", "❝", "✎", "↗"};
    String[] nm = {"الشرح", "التخريج", "لغة الحديث", "ملاحظة", "مشاركة"};
    for (int i = 0; i < nm.length; i++) {
      final int k = i;
      LinearLayout item = new LinearLayout(this);
      item.setOrientation(LinearLayout.VERTICAL);
      item.setGravity(Gravity.CENTER);
      item.setPadding(Store.dp(this, 2), Store.dp(this, 6), Store.dp(this, 2), Store.dp(this, 6));
      TextView s = tv(ic[i], 17, i == 2 ? GOLD : INK2, true);
      s.setGravity(Gravity.CENTER);
      TextView l = tv(nm[i], 9, i == 2 ? GOLD : INK2, i == 2);
      l.setGravity(Gravity.CENTER);
      item.addView(s);
      item.addView(l);
      item.setOnClickListener(v -> onTab(k));
      LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, -2, 1f);
      lp.setMargins(Store.dp(this, 2), 0, Store.dp(this, 2), 0);
      bar.addView(item, lp);
    }

    View line = new View(this);
    line.setBackgroundColor(HAIR);
    LinearLayout wrap = new LinearLayout(this);
    wrap.setOrientation(LinearLayout.VERTICAL);
    wrap.addView(line, new LinearLayout.LayoutParams(-1, Math.max(1, Store.dp(this, 1))));
    wrap.addView(bar);
    return wrap;
  }

  private void onTab(int k) {
    switch (k) {
      case 0: scrollTo(vSharh); break;
      case 1: scrollTo(vTakhrij); break;
      case 2: Toast.makeText(this, "قسم لغة الحديث لسه من غير بيانات لهذا الحديث", Toast.LENGTH_SHORT).show(); break;
      case 3: editNote(); break;
      case 4: Ui.shareImage(this, o.optString("text"), srcName + " · الحديث " + o.optInt("num")); break;
    }
  }

  private void scrollTo(View v) {
    if (v == null) { Toast.makeText(this, "مفيش قسم للحديث ده", Toast.LENGTH_SHORT).show(); return; }
    final int y = Math.max(0, v.getTop() - Store.dp(this, 8));
    sv.post(new Runnable() { public void run() { sv.smoothScrollTo(0, y); } });
  }

  private void editNote() {
    HadithBar.editNote(this, hid, () -> {
      Toast.makeText(this, "تم حفظ الملاحظة", Toast.LENGTH_SHORT).show();
      recreate();
    });
  }

  private void swipe() {
    final GestureDetector gd = new GestureDetector(this, new GestureDetector.SimpleOnGestureListener() {
      public boolean onFling(MotionEvent e1, MotionEvent e2, float vx, float vy) {
        if (e1 == null || e2 == null) return false;
        float dx = e2.getX() - e1.getX(), dy = e2.getY() - e1.getY();
        if (Math.abs(dx) < Store.dp(HadithDetailActivity.this, 70) || Math.abs(dx) < Math.abs(dy) * 1.6f) return false;
        if (dx < 0) step(1); else step(-1);
        return true;
      }
    });
    sv.setOnTouchListener((v, e) -> { gd.onTouchEvent(e); return false; });
  }

  private void step(int d) {
    int n = idx + d;
    if (n < 0 || n >= items.size()) {
      Toast.makeText(this, d > 0 ? "آخر حديث في المجموعة" : "أول حديث في المجموعة", Toast.LENGTH_SHORT).show();
      return;
    }
    startActivity(new Intent(this, HadithDetailActivity.class).putExtra("id", items.get(n).optString("id")));
    finish();
  }
}
