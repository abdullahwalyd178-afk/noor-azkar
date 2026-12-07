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
  private int wantNo = -1;
  private Button starBtn;
  private String tab = "matn";

  private TextView head;
  private TextView content;
  private ScrollView scroll;
  private LinearLayout tabsRow;

  protected void onCreate(Bundle b) {
    super.onCreate(b);
    book = getIntent().getIntExtra("book", 1);
    wantNo = getIntent().getIntExtra("h", -1);
    fs = Math.max(15, Math.min(34, RiyadDb.parseInt(String.valueOf(Store0.fs(this)))));
    // A big book of Riyadh as-Salihin is 678 hadiths and about 3.6 MB of text. Reading the rows and
    // building the per-hadith strings used to happen inside onCreate, so the screen froze on its
    // first frame. It runs on a worker thread behind a loading line now, and the screen is built
    // on the UI thread once the rows are in.
    final TextView loading = Ui0.tv(this, "جاري التحميل…", 15, Ui0.tx2Color(this), false);
    loading.setGravity(Gravity.CENTER);
    loading.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
    loading.setBackgroundColor(Ui0.bgColor(this));
    setContentView(loading);
    new Thread(new Runnable() {
      public void run() {
        load();
        runOnUiThread(new Runnable() {
          public void run() {
            if (isFinishing() || isDestroyed()) return;
            build();
            show();
          }
        });
      }
    }, "riad-book-load").start();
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
    if (wantNo > 0) {
      for (int k = 0; k < nums.length; k++) if (nums[k] == wantNo) idx = k;
    }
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
    starBtn = flat("\u2606", 0xFFFFFFFF);
    starBtn.setTextSize(20);
    starBtn.setOnClickListener(v -> {
      if (nums.length == 0) return;
      java.util.Set<String> f = new java.util.HashSet<String>(Store.p(this).getStringSet("ry_fav", new java.util.HashSet<String>()));
      String key = book + ":" + nums[Math.max(0, Math.min(nums.length - 1, idx))];
      if (!f.remove(key)) f.add(key);
      Store.p(this).edit().putStringSet("ry_fav", f).apply();
      starState();
    });
    Button noteBtn = flat("\u270E", 0xFFFFFFFF);
    noteBtn.setTextSize(20);
    noteBtn.setOnClickListener(v -> {
      if (nums.length > 0) HadithBar.editNote(this, hid(), () -> toast("اتحفظت الملاحظة"));
    });
    top.addView(starBtn);
    top.addView(noteBtn);
    band.addView(top);
    all.addView(band);

    tabsRow = new LinearLayout(this);
    tabsRow.setGravity(Gravity.CENTER);
    tabsRow.setBackgroundColor(Ui0.cardColor(this));
    tabsRow.setPadding(Ui0.dp(this, 4), Ui0.dp(this, 6), Ui0.dp(this, 4), Ui0.dp(this, 6));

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
    fsLabel = Ui0.tv(this, "", 1, Ui0.tx2Color(this), false);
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
    String[][] defs = {{"matn", "المتن", "\uD83D\uDCD6"}, {"sharh", "الشرح", "\uD83D\uDCA1"}, {"takh", "التخريج", "\uD83D\uDCCC"}, {"rawi", "الراوي", "\uD83D\uDC64"}, {"aya", "الآية", "\u2736"}};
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

  private String hid() { return "r" + book + ":" + nums[Math.max(0, Math.min(nums.length - 1, idx))]; }

  private void starState() {
    if (starBtn != null && nums.length > 0) starBtn.setText(Store.p(this).getStringSet("ry_fav", new java.util.HashSet<String>()).contains(book + ":" + nums[Math.max(0, Math.min(nums.length - 1, idx))]) ? "\u2605" : "\u2606");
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
    starState();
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
      body = "المحتوى مش متاح للحديث ده.";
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
