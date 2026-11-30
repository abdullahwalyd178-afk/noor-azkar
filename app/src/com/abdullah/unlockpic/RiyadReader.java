package com.abdullah.unlockpic;

import android.app.Activity;
import android.app.AlertDialog;
import android.database.Cursor;
import android.os.Bundle;
import android.text.Html;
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

import java.util.ArrayList;
import java.util.List;

/**
 * One hadith at a time with five tabs: المتن، الشرح، التخريج، الراوي، الآية.
 * All of it comes from the database bundled with this private build.
 */
public class RiyadReader extends Activity {
  private static final String P_FS = "zfs";
  private static final String P_POS = "zpos|";

  private int book;
  private int[] nums = new int[0];
  private String[] matn = new String[0];
  private String[] sharh = new String[0];
  private String[] takh = new String[0];
  private String[] rawi = new String[0];
  private String[] aya = new String[0];
  private int idx;
  private int fs = 21;
  private TextView fsLabel;
  private String tab = "matn";

  private TextView head;
  private TextView content;
  private ScrollView scroll;
  private LinearLayout tabsRow;

  protected void onCreate(Bundle b) {
    super.onCreate(b);
    book = getIntent().getIntExtra("book", 1);
    fs = Math.max(15, Math.min(34, RiyadDb.parseInt(String.valueOf(Store0.fs(this)))));
    load();
    build();
    show();
  }

  private void load() {
    List<Integer> n = new ArrayList<Integer>();
    List<String> m = new ArrayList<String>();
    List<String> s = new ArrayList<String>();
    List<String> t = new ArrayList<String>();
    List<String> r = new ArrayList<String>();
    List<String> a = new ArrayList<String>();
    try {
      Cursor c = RiyadDb.get(this).rawQuery(
          "select hadethno, hadethtext, hadethsharh, hadethtakhreg, rawy_name, sura, ayano, aya, tafser "
              + "from content where cast(bookno as int) = ? order by cast(hadethno as int)", new String[] {String.valueOf(book)});
      while (c.moveToNext()) {
        n.add(RiyadDb.parseInt(RiyadDb.str(c, "hadethno")));
        m.add(RiyadDb.str(c, "hadethtext"));
        s.add(RiyadDb.str(c, "hadethsharh"));
        t.add(RiyadDb.str(c, "hadethtakhreg"));
        r.add(RiyadDb.str(c, "rawy_name"));
        String sura = RiyadDb.str(c, "sura");
        String ayaText = RiyadDb.str(c, "aya");
        String tafser = RiyadDb.str(c, "tafser");
        a.add(sura.length() == 0 ? "" : "<b>سورة " + sura + " — الآية " + RiyadDb.str(c, "ayano") + "</b><br/>" + ayaText + tafser);
      }
      c.close();
    } catch (Exception e) {
      // empty arrays leave the screen with a clear message
    }
    nums = toInts(n);
    matn = m.toArray(new String[0]);
    sharh = s.toArray(new String[0]);
    takh = t.toArray(new String[0]);
    rawi = r.toArray(new String[0]);
    aya = a.toArray(new String[0]);
    idx = Math.max(0, Math.min(Math.max(0, nums.length - 1), Store0.pos(this, book)));
  }

  private static int[] toInts(List<Integer> l) {
    int[] out = new int[l.size()];
    for (int i = 0; i < out.length; i++) out[i] = l.get(i);
    return out;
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
    band.addView(top);
    all.addView(band);

    tabsRow = new LinearLayout(this);
    tabsRow.setGravity(Gravity.CENTER);
    tabsRow.setBackgroundColor(Ui0.cardColor(this));
    tabsRow.setPadding(Ui0.dp(this, 4), Ui0.dp(this, 8), Ui0.dp(this, 4), Ui0.dp(this, 8));
    all.addView(tabsRow);
    all.addView(hair());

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
    nav.setPadding(Ui0.dp(this, 8), Ui0.dp(this, 8), Ui0.dp(this, 8), Ui0.dp(this, 3));
    nav.addView(navBtn("السابق", () -> step(-1)));
    Button num = navBtn("حديث رقم", () -> askNumber());
    num.setTextColor(0xFFFFFFFF);
    num.setBackground(Ui0.round(Ui0.accColor(this), 12, 0, this));
    nav.addView(num);
    nav.addView(navBtn("التالي", () -> step(1)));
    all.addView(nav);

    LinearLayout nav2 = new LinearLayout(this);
    nav2.setGravity(Gravity.CENTER_VERTICAL);
    nav2.setBackgroundColor(Ui0.cardColor(this));
    nav2.setPadding(Ui0.dp(this, 8), 0, Ui0.dp(this, 8), Ui0.dp(this, 8));
    nav2.addView(navBtn("أ−", () -> setFs(fs - 2)));
    nav2.addView(navBtn("أ+", () -> setFs(fs + 2)));
    fsLabel = Ui0.tv(this, "حجم الخط " + fs, 12, Ui0.tx2Color(this), false);
    fsLabel.setGravity(Gravity.CENTER);
    nav2.addView(fsLabel, new LinearLayout.LayoutParams(0, -2, 1f));
    all.addView(nav2);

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
    String[][] defs = {{"matn", "المتن"}, {"sharh", "الشرح"}, {"takh", "التخريج"}, {"rawi", "الراوي"}, {"aya", "الآية"}};
    for (final String[] d : defs) {
      final boolean on = d[0].equals(tab);
      Button b = flat(d[1], on ? 0xFFFFFFFF : Ui0.tx2Color(this));
      b.setTextSize(12);
      b.setBackground(Ui0.round(on ? Ui0.accColor(this) : Ui0.cardColor(this), 12, on ? 0 : Ui0.lineColor(this), this));
      b.setOnClickListener(v -> {
        tab = d[0];
        buildTabs();
        render();
      });
      LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, Ui0.dp(this, 40), 1f);
      lp.setMargins(Ui0.dp(this, 3), 0, Ui0.dp(this, 3), 0);
      tabsRow.addView(b, lp);
    }
  }

  private Button flat(String label, int fg) {
    Button b = new Button(this);
    b.setText(label);
    b.setAllCaps(false);
    b.setTextSize(13);
    b.setTextColor(fg);
    b.setBackgroundColor(0x00000000);
    b.setMinWidth(Ui0.dp(this, 56));
    b.setMinHeight(Ui0.dp(this, 42));
    return b;
  }

  private View hair() {
    View v = new View(this);
    v.setBackgroundColor(Ui0.lineColor(this));
    v.setLayoutParams(new LinearLayout.LayoutParams(-1, Math.max(1, Ui0.dp(this, 0.6f))));
    return v;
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

  private void show() {
    if (nums.length == 0) {
      head.setText("رياض الصالحين");
      content.setText("مفيش بيانات لهذا الكتاب.");
      return;
    }
    idx = Math.max(0, Math.min(nums.length - 1, idx));
    head.setText("حديث " + nums[idx] + " · " + (idx + 1) + "/" + nums.length);
    Store0.savePos(this, book, idx);
    scroll.scrollTo(0, 0);
    render();
  }

  private void render() {
    String body;
    if ("sharh".equals(tab)) body = sharh.length > idx ? sharh[idx] : "";
    else if ("takh".equals(tab)) body = takh.length > idx ? takh[idx] : "";
    else if ("rawi".equals(tab)) {
      String name = rawi.length > idx ? rawi[idx] : "";
      body = (name.length() == 0 ? "الراوي مش مذكور كحقل في هذه النسخة." : "<b>" + name + "</b><br/><br/>" + bio(name));
    } else if ("aya".equals(tab)) body = aya.length > idx ? aya[idx] : "";
    else body = matn.length > idx ? matn[idx] : "";
    if (body == null || body.trim().length() == 0) {
      body = "المحتوى ده مش موجود في البيانات لهذا الحديث.";
    }
    content.setText(Html.fromHtml(body, Html.FROM_HTML_MODE_LEGACY));
    content.setTextSize("matn".equals(tab) ? fs : Math.max(15, fs - 1));
    if (fsLabel != null) fsLabel.setText("حجم الخط " + fs);
  }

  private String bio(String name) {
    try {
      Cursor c = RiyadDb.get(this).rawQuery("select trgma from rwah where name = ? limit 1", new String[] {name});
      String out = "";
      if (c.moveToFirst()) out = RiyadDb.str(c, "trgma");
      c.close();
      return out;
    } catch (Exception e) {
      return "";
    }
  }

  private void step(int d) {
    if (nums.length == 0) return;
    int n = idx + d;
    if (n < 0 || n >= nums.length) {
      toast(d > 0 ? "دي آخر صفحة" : "دي أول صفحة");
      return;
    }
    idx = n;
    show();
  }

  private void setFs(int v) {
    fs = Math.max(15, Math.min(34, v));
    Store0.saveFs(this, fs);
    content.setTextSize("matn".equals(tab) ? fs : Math.max(15, fs - 1));
    if (fsLabel != null) fsLabel.setText("حجم الخط " + fs);
  }

  private void askNumber() {
    if (nums.length == 0) return;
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
          for (int k = 0; k < nums.length; k++) {
            if (nums[k] == want) {
              idx = k;
              show();
              return;
            }
          }
          toast("مفيش حديث بالرقم ده في الكتاب ده");
        })
        .setNegativeButton("إلغاء", null).show();
  }

  private void toast(String m) {
    android.widget.Toast.makeText(this, m, android.widget.Toast.LENGTH_SHORT).show();
  }
}
