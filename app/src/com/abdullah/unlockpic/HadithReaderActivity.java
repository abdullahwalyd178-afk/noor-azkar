package com.abdullah.unlockpic;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.database.Cursor;
import android.os.Bundle;
import android.text.InputType;
import android.view.GestureDetector;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

/**
 * One-hadith-at-a-time reader for الأربعون النووية and الأحاديث القدسية, laid out like the
 * Riyad reader: a header with back, star, note and share; a text card; previous / font / next /
 * number controls; and bottom tabs (النص، الشرح، الأحكام، الراوي). Swipe moves between hadiths.
 * Every tab shows only data that ships in the app, with its source; nothing is written here.
 */
public class HadithReaderActivity extends Activity {
  private final List<JSONObject> items = new ArrayList<JSONObject>();
  private String kind = "nawawi";
  private int idx;
  private int fs = 21;
  private String tab = "text";
  private String sharhJson = "";

  private TextView head;
  private TextView content;
  private ScrollView scroll;
  private LinearLayout tabsRow;
  private Button starBtn;

  protected void onCreate(Bundle b) {
    super.onCreate(b);
    String id = getIntent().getStringExtra("id");
    if (id == null) id = "n1";
    try {
      JSONArray a = new JSONArray(Store.asset(this, "hadith_v2.json"));
      for (int i = 0; i < a.length(); i++) {
        if (id.equals(a.getJSONObject(i).optString("id"))) kind = a.getJSONObject(i).optString("kind", "nawawi");
      }
      for (int i = 0; i < a.length(); i++) {
        JSONObject o = a.getJSONObject(i);
        if (kind.equals(o.optString("kind"))) items.add(o);
      }
      java.util.Collections.sort(items, (x, y) -> Integer.compare(x.optInt("num"), y.optInt("num")));
      for (int i = 0; i < items.size(); i++) if (id.equals(items.get(i).optString("id"))) idx = i;
    } catch (Exception ignored) {
    }
    sharhJson = Store.asset(this, HadithSharah.ASSET);
    fs = Math.max(15, Math.min(34, Store0.fs(this)));
    build();
    show();
  }

  private JSONObject cur() { return items.isEmpty() ? new JSONObject() : items.get(Math.max(0, Math.min(items.size() - 1, idx))); }

  private String hid() { return cur().optString("id"); }

  private Button flat(String label, int fg) {
    Button b = new Button(this);
    b.setText(label);
    b.setAllCaps(false);
    b.setTextSize(13);
    b.setTextColor(fg);
    b.setBackgroundColor(0x00000000);
    b.setMinWidth(Ui0.dp(this, 52));
    b.setMinHeight(Ui0.dp(this, 42));
    return b;
  }

  private Button navBtn(String label, Runnable r) {
    Button b = flat(label, Ui0.txColor(this));
    b.setBackground(Ui0.round(Ui0.bgColor(this), 12, Ui0.lineColor(this), this));
    LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, Ui0.dp(this, 44), 1f);
    lp.setMargins(Ui0.dp(this, 3), 0, Ui0.dp(this, 3), 0);
    b.setLayoutParams(lp);
    b.setOnClickListener(v -> r.run());
    return b;
  }

  private View hair() {
    View v = new View(this);
    v.setBackgroundColor(Ui0.lineColor(this));
    v.setLayoutParams(new LinearLayout.LayoutParams(-1, Math.max(1, Ui0.dp(this, 0.6f))));
    return v;
  }

  private void build() {
    LinearLayout all = new LinearLayout(this);
    all.setOrientation(LinearLayout.VERTICAL);
    all.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
    all.setBackgroundColor(Ui0.bgColor(this));

    LinearLayout band = new LinearLayout(this);
    band.setOrientation(LinearLayout.VERTICAL);
    band.setBackground(Ui0.band(this, "").getBackground());
    band.setPadding(Ui0.dp(this, 8), Ui0.dp(this, 8), Ui0.dp(this, 8), Ui0.dp(this, 8));
    LinearLayout top = new LinearLayout(this);
    top.setGravity(Gravity.CENTER_VERTICAL);
    Button back = flat("رجوع", 0xFFFFFFFF);
    back.setOnClickListener(v -> finish());
    top.addView(back);
    head = Ui0.tv(this, "", 15, 0xFFFFFFFF, true);
    head.setGravity(Gravity.CENTER);
    top.addView(head, new LinearLayout.LayoutParams(0, -2, 1f));
    starBtn = flat("\u2606", 0xFFFFFFFF);
    starBtn.setTextSize(20);
    starBtn.setOnClickListener(v -> {
      if (items.isEmpty()) return;
      Store.toggleFav(this, hid());
      starState();
    });
    Button noteBtn = flat("\u270E", 0xFFFFFFFF);
    noteBtn.setTextSize(20);
    noteBtn.setOnClickListener(v -> {
      if (!items.isEmpty()) HadithBar.editNote(this, hid(), () -> toast("اتحفظت الملاحظة"));
    });
    Button shareBtn = flat("\u2934", 0xFFFFFFFF);
    shareBtn.setTextSize(20);
    shareBtn.setOnClickListener(v -> share());
    top.addView(starBtn);
    top.addView(noteBtn);
    top.addView(shareBtn);
    band.addView(top);
    all.addView(band);

    scroll = new ScrollView(this);
    scroll.setFillViewport(true);
    LinearLayout holder = new LinearLayout(this);
    holder.setOrientation(LinearLayout.VERTICAL);
    int hp = Ui0.dp(this, 12);
    holder.setPadding(hp, Ui0.dp(this, 12), hp, Ui0.dp(this, 12));
    LinearLayout cardBox = new LinearLayout(this);
    cardBox.setOrientation(LinearLayout.VERTICAL);
    cardBox.setBackground(Ui0.round(Ui0.cardColor(this), 18, Ui0.lineColor(this), this));
    content = Ui0.tv(this, "", fs, Ui0.txColor(this), false);
    content.setLineSpacing(Ui0.dp(this, 5), 1.65f);
    content.setTextIsSelectable(true);
    int p = Ui0.dp(this, 18);
    content.setPadding(p, Ui0.dp(this, 16), p, Ui0.dp(this, 20));
    cardBox.addView(content, new LinearLayout.LayoutParams(-1, -2));
    holder.addView(cardBox, new LinearLayout.LayoutParams(-1, -2));
    scroll.addView(holder);
    all.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1f));

    all.addView(hair());
    LinearLayout nav = new LinearLayout(this);
    nav.setGravity(Gravity.CENTER_VERTICAL);
    nav.setBackgroundColor(Ui0.cardColor(this));
    nav.setPadding(Ui0.dp(this, 8), Ui0.dp(this, 8), Ui0.dp(this, 8), Ui0.dp(this, 4));
    nav.addView(navBtn("السابق", () -> step(-1)));
    nav.addView(navBtn("أ−", () -> setFs(fs - 2)));
    nav.addView(navBtn("أ+", () -> setFs(fs + 2)));
    nav.addView(navBtn("التالي", () -> step(1)));
    Button num = navBtn("رقم", () -> askNumber());
    num.setTextColor(0xFFFFFFFF);
    num.setBackground(Ui0.round(Ui0.accColor(this), 12, 0, this));
    nav.addView(num);
    all.addView(nav);

    tabsRow = new LinearLayout(this);
    tabsRow.setGravity(Gravity.CENTER);
    tabsRow.setBackgroundColor(Ui0.cardColor(this));
    tabsRow.setPadding(Ui0.dp(this, 4), Ui0.dp(this, 6), Ui0.dp(this, 4), Ui0.dp(this, 6));
    all.addView(hair());
    all.addView(tabsRow);

    final GestureDetector gd = new GestureDetector(this, new GestureDetector.SimpleOnGestureListener() {
      @Override
      public boolean onFling(MotionEvent e1, MotionEvent e2, float vx, float vy) {
        if (e1 == null || e2 == null) return false;
        float dx = e2.getX() - e1.getX();
        float dy = e2.getY() - e1.getY();
        if (Math.abs(dx) < 90 || Math.abs(dx) < Math.abs(dy)) return false;
        step(dx < 0 ? 1 : -1);
        return true;
      }
    });
    scroll.setOnTouchListener((v, e) -> {
      gd.onTouchEvent(e);
      return false;
    });
    setContentView(all);
    buildTabs();
  }

  private void buildTabs() {
    tabsRow.removeAllViews();
    String[][] defs = {{"text", "النص", "\uD83D\uDCD6"}, {"sharh", "الشرح", "\uD83D\uDCA1"}, {"grade", "الأحكام", "\uD83D\uDCCC"}, {"rawi", "الراوي", "\uD83D\uDC64"}};
    for (final String[] d : defs) {
      final boolean on = d[0].equals(tab);
      LinearLayout item = new LinearLayout(this);
      item.setOrientation(LinearLayout.VERTICAL);
      item.setGravity(Gravity.CENTER);
      item.setPadding(0, Ui0.dp(this, 4), 0, Ui0.dp(this, 4));
      if (on) item.setBackground(Ui0.round(Ui0.accColor(this), 14, 0, this));
      TextView ic = Ui0.tv(this, d[2], 18, on ? 0xFFFFFFFF : Ui0.tx2Color(this), false);
      ic.setGravity(Gravity.CENTER);
      TextView lb = Ui0.tv(this, d[1], 11, on ? 0xFFFFFFFF : Ui0.tx2Color(this), on);
      lb.setGravity(Gravity.CENTER);
      item.addView(ic);
      item.addView(lb);
      item.setOnClickListener(v -> {
        tab = d[0];
        buildTabs();
        render();
      });
      LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, -2, 1f);
      lp.setMargins(Ui0.dp(this, 3), 0, Ui0.dp(this, 3), 0);
      tabsRow.addView(item, lp);
    }
  }

  private void show() {
    if (items.isEmpty()) {
      head.setText("الأحاديث");
      content.setText("مفيش بيانات للمجموعة دي.");
      return;
    }
    idx = Math.max(0, Math.min(items.size() - 1, idx));
    head.setText(HadithCollectionPresentation.detailSourceName(kind) + " · حديث " + cur().optInt("num") + " · " + (idx + 1) + "/" + items.size());
    starState();
    scroll.scrollTo(0, 0);
    render();
  }

  private void starState() {
    if (starBtn != null && !items.isEmpty()) starBtn.setText(Store.isFav(this, hid()) ? "\u2605" : "\u2606");
  }

  private static String esc(String s) { return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\n", "<br/>"); }

  private void render() {
    if (items.isEmpty()) return;
    JSONObject o = cur();
    StringBuilder h = new StringBuilder();
    int num = o.optInt("num");
    String coll = HadithSharah.collectionForKind(kind);
    if ("sharh".equals(tab)) {
      boolean any = false;
      String[][] sh = {{HadithSharah.SHARH_UTHAYMEEN, "شرح ابن عثيمين (ت 1421هـ)"}, {HadithSharah.SHARH_IBN_DAQIQ, "الشرح المنسوب إلى ابن دقيق العيد (ت 702هـ)"}};
      for (String[] s : sh) {
        if (coll.length() == 0) break;
        String t = HadithSharah.lookupSharah(sharhJson, coll, num, s[0]);
        if (t.length() == 0) continue;
        any = true;
        h.append("<b>").append(s[1]).append("</b><br/>").append(esc(t)).append("<br/>");
        String src = HadithSharah.sourceOfSharah(sharhJson, coll, num, s[0]);
        if (src.length() > 0) h.append("<small>المصدر: ").append(esc(src)).append("</small><br/>");
        if (HadithSharah.isExcerptSharah(sharhJson, coll, num, s[0])) h.append("<small>مقتطف من الشرح، والنص الكامل في المصدر.</small><br/>");
        h.append("<br/>");
      }
      if (!any) h.append(esc(HadithSharah.missingNote(coll)));
    } else if ("grade".equals(tab)) {
      String stt = o.optString("status");
      String sl = stt.equals("verified") ? "موثّق" : stt.equals("disputed") ? "فيه خلاف أو تضعيف: يحتاج مراجعة" : stt.equals("unverified") ? "غير موثّق: لا تعتمد عليه" : "مطابقة آلية للأحكام، لم يراجعه عالم بعد";
      h.append("<b>حالة التوثيق:</b> ").append(sl).append("<br/><br/>");
      if (o.optString("takhrij").length() > 0) h.append("<b>التخريج (كما في المصدر):</b><br/>").append(esc(o.optString("takhrij"))).append("<br/><br/>");
      JSONArray gr = o.optJSONArray("grades");
      if (gr == null || gr.length() == 0) {
        h.append("لم يُتحقق من حكم هذا الحديث آليًا. لا تعتمد عليه قبل مراجعته.<br/>");
      } else {
        h.append("<b>أحكام العلماء والمصادر:</b><br/>");
        for (int k = 0; k < gr.length(); k++) {
          JSONObject e = gr.optJSONObject(k);
          if (e == null) continue;
          h.append("• ").append(esc(e.optString("who"))).append(" — ").append(esc(e.optString("src")))
              .append(e.optString("page").length() > 0 ? " (" + esc(e.optString("page")) + ")" : "").append(": ").append(esc(e.optString("grade"))).append("<br/>");
        }
        h.append("<small>المصدر: الدرر السنية (dorar.net) بمطابقة آلية؛ قد تعود الأحكام لألفاظ أو طرق مختلفة.</small><br/>");
      }
      if (o.optBoolean("weak")) h.append("<br/>⚠ بين الأحكام تضعيف من بعض المحدثين لطريق أو لفظ؛ اقرأ كل حكم مع مصدره.<br/>");
      if (o.optString("note").length() > 0) h.append("<br/><b>تنبيه:</b> ").append(esc(o.optString("note"))).append("<br/>");
      JSONArray parts = o.optJSONArray("parts");
      if (parts != null && parts.length() > 1) {
        h.append("<br/><b>هذا السجل يجمع روايات:</b><br/>");
        for (int k = 0; k < parts.length(); k++) {
          JSONObject pp = parts.optJSONObject(k);
          if (pp != null) h.append(esc(pp.optString("label") + ") " + pp.optString("narrator") + " - " + pp.optString("kind") + " - " + pp.optString("source_as_recorded"))).append("<br/>");
        }
      }
    } else if ("rawi".equals(tab)) {
      String name = o.optString("narrator");
      if (name.length() == 0) h.append("الراوي مش مذكور كحقل لهذا الحديث.");
      else {
        h.append("<b>").append(esc(name)).append("</b><br/><br/>");
        String bio = bio(name);
        h.append(bio.length() > 0 ? bio : "مفيش ترجمة للراوي ده في قاعدة رياض الصالحين المضمّنة.");
      }
      JSONArray tp = o.optJSONArray("topics");
      if (tp != null && tp.length() > 0) {
        h.append("<br/><br/><b>المواضيع:</b> ");
        for (int k = 0; k < tp.length(); k++) h.append(k > 0 ? "، " : "").append(esc(tp.optString(k)));
      }
    } else {
      h.append(esc(o.optString("text")));
      String mine = HadithBar.note(this, hid());
      if (mine.length() > 0) h.append("<br/><br/><b>ملاحظتي:</b> ").append(esc(mine));
    }
    content.setTextSize("text".equals(tab) ? fs : Math.max(15, fs - 1));
    content.setText(android.text.Html.fromHtml(h.toString(), android.text.Html.FROM_HTML_MODE_COMPACT));
  }

  private String bio(String name) {
    try {
      String plain = ArabicSearch.normalize(name);
      Cursor c = RiyadDb.get(this).rawQuery("select name, trgma from rwah", null);
      String out = "";
      while (c.moveToNext()) {
        String n = ArabicSearch.normalize(RiyadDb.str(c, "name"));
        if (n.length() > 0 && (n.equals(plain) || plain.contains(n) || n.contains(plain))) {
          out = RiyadDb.str(c, "trgma");
          break;
        }
      }
      c.close();
      return out;
    } catch (Exception e) {
      return "";
    }
  }

  private void share() {
    if (items.isEmpty()) return;
    JSONObject o = cur();
    String s = o.optString("text") + "\n\n" + (o.optString("takhrij").length() > 0 ? o.optString("takhrij") + "\n" : "") + "المصدر: "
        + HadithCollectionPresentation.detailSourceName(kind) + " - الحديث " + o.optInt("num");
    Intent i = new Intent(Intent.ACTION_SEND);
    i.setType("text/plain");
    i.putExtra(Intent.EXTRA_TEXT, s);
    startActivity(Intent.createChooser(i, "مشاركة"));
  }

  private void step(int d) {
    if (items.isEmpty()) return;
    int n = idx + d;
    if (n < 0 || n >= items.size()) {
      toast(d > 0 ? "دي آخر صفحة" : "دي أول صفحة");
      return;
    }
    idx = n;
    show();
  }

  private void setFs(int v) {
    fs = Math.max(15, Math.min(34, v));
    Store0.saveFs(this, fs);
    content.setTextSize("text".equals(tab) ? fs : Math.max(15, fs - 1));
  }

  private void askNumber() {
    if (items.isEmpty()) return;
    final EditText e = new EditText(this);
    e.setInputType(InputType.TYPE_CLASS_NUMBER);
    e.setHint("رقم الحديث");
    new AlertDialog.Builder(this).setTitle("روح لحديث رقم").setView(e)
        .setPositiveButton("روح", (d, w) -> {
          int want;
          try {
            want = Integer.parseInt(e.getText().toString().trim());
          } catch (Exception ex) {
            toast("اكتب رقم صحيح");
            return;
          }
          for (int k = 0; k < items.size(); k++) {
            if (items.get(k).optInt("num") == want) {
              idx = k;
              show();
              return;
            }
          }
          toast("مفيش حديث بالرقم ده في المجموعة دي");
        })
        .setNegativeButton("إلغاء", null).show();
  }

  private void toast(String m) { Toast.makeText(this, m, Toast.LENGTH_SHORT).show(); }
}
