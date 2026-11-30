package com.abdullah.unlockpic;

import android.app.Activity;
import android.app.AlertDialog;
import android.graphics.Color;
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

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.HashSet;
import java.util.Set;

/**
 * One hadith at a time, the way the printed book reads: swipe or use the buttons to move between
 * hadiths of the same book, change the font size, jump to a hadith number, and bookmark.
 *
 * The text comes from the open-licensed asset (docs/RIYAD.md) and is shown exactly as it is.
 */
public class RiyadReadActivity extends Activity {
  private static final String P_LAST = "ry_last";
  private static final String P_FS = "ry_fs";

  private JSONObject book;
  private int bookNo;
  private int[] nums = new int[0];
  private String[] texts = new String[0];
  private int idx;
  private int fs = 20;

  private ScrollView scroll;
  private TextView body;
  private TextView head;
  private TextView star;
  private GestureDetector swipe;

  @Override
  protected void onCreate(Bundle b) {
    super.onCreate(b);
    load();
    buildUi();
    show();
  }

  private void load() {
    JSONObject doc;
    try {
      doc = new JSONObject(Store.asset(this, "riyad_v1.json"));
    } catch (Exception e) {
      doc = new JSONObject();
    }
    JSONArray books = doc.optJSONArray("books");
    bookNo = getIntent().getIntExtra("b", 1);
    int want = getIntent().getIntExtra("h", 0);
    for (int i = 0; books != null && i < books.length(); i++) {
      JSONObject o = books.optJSONObject(i);
      if (o != null && o.optInt("n") == bookNo) {
        book = o;
        break;
      }
    }
    JSONArray items = book == null ? null : book.optJSONArray("items");
    int n = items == null ? 0 : items.length();
    nums = new int[n];
    texts = new String[n];
    for (int k = 0; k < n; k++) {
      JSONArray it = items.optJSONArray(k);
      nums[k] = it == null ? 0 : it.optInt(0);
      texts[k] = it == null ? "" : it.optString(1);
    }
    idx = 0;
    for (int k = 0; k < n; k++) {
      if (nums[k] == want) {
        idx = k;
        break;
      }
    }
  }

  private void buildUi() {
    int[] T = Store.theme(this);
    fs = Math.max(14, Math.min(34, Store.p(this).getInt(P_FS, 20)));

    LinearLayout all = new LinearLayout(this);
    all.setOrientation(LinearLayout.VERTICAL);
    all.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
    all.setBackgroundColor(Store.bg(this));

    LinearLayout bar = new LinearLayout(this);
    bar.setGravity(Gravity.CENTER_VERTICAL);
    bar.setBackground(Store.grad(T[0], T[1], 0, this, 0, 0));
    bar.setPadding(Store.dp(this, 8), Store.dp(this, 8), Store.dp(this, 8), Store.dp(this, 8));

    Button back = flatBtn("رجوع", T[2]);
    back.setOnClickListener(v -> finish());
    bar.addView(back);

    head = Ui.tv(this, "", 13, T[2], true);
    head.setPadding(Store.dp(this, 8), 0, Store.dp(this, 8), 0);
    bar.addView(head, new LinearLayout.LayoutParams(0, -2, 1f));

    star = Ui.tv(this, "☆", 24, T[2], false);
    star.setPadding(Store.dp(this, 10), 0, Store.dp(this, 10), 0);
    star.setContentDescription("حفظ الحديث");
    star.setOnClickListener(v -> toggleFav());
    bar.addView(star);
    all.addView(bar);

    scroll = new ScrollView(this);
    scroll.setFillViewport(true);
    LinearLayout col = new LinearLayout(this);
    col.setOrientation(LinearLayout.VERTICAL);
    col.setPadding(Store.dp(this, 18), Store.dp(this, 14), Store.dp(this, 18), Store.dp(this, 24));
    body = Ui.tv(this, "", fs, Store.tx(this), false);
    body.setLineSpacing(0, 1.7f);
    body.setTextIsSelectable(true);
    col.addView(body);
    scroll.addView(col);
    all.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1f));

    LinearLayout nav = new LinearLayout(this);
    nav.setGravity(Gravity.CENTER);
    nav.setBackgroundColor(Store.cardBg(this));
    nav.setPadding(Store.dp(this, 4), Store.dp(this, 6), Store.dp(this, 4), Store.dp(this, 6));
    nav.addView(navBtn("السابق", () -> step(-1)));
    nav.addView(navBtn("التالي", () -> step(1)));
    nav.addView(navBtn("أ−", () -> setFs(fs - 2)));
    nav.addView(navBtn("أ+", () -> setFs(fs + 2)));
    nav.addView(navBtn("رقم", () -> askNumber()));
    all.addView(nav);

    swipe = new GestureDetector(this, new GestureDetector.SimpleOnGestureListener() {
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
      swipe.onTouchEvent(e);
      return false;
    });

    setContentView(all);
  }

  private Button flatBtn(String label, int fg) {
    Button b = new Button(this);
    b.setText(label);
    b.setAllCaps(false);
    b.setTextSize(13 * Store.fs(this));
    b.setTextColor(fg);
    b.setBackgroundColor(Color.TRANSPARENT);
    b.setMinWidth(Store.dp(this, 64));
    b.setMinHeight(Store.dp(this, 44));
    return b;
  }

  private Button navBtn(String label, Runnable run) {
    Button b = flatBtn(label, Store.tx(this));
    b.setBackground(Store.box(Store.bg(this), 12, this, Store.dark(this) ? 0xFF394354 : 0xFFE8E5DC, 1));
    LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, Store.dp(this, 46), 1f);
    lp.setMargins(Store.dp(this, 3), 0, Store.dp(this, 3), 0);
    b.setLayoutParams(lp);
    b.setOnClickListener(v -> run.run());
    return b;
  }

  private Set<String> favs() {
    return new HashSet<String>(Store.p(this).getStringSet("ry_fav", new HashSet<String>()));
  }

  private void show() {
    if (nums.length == 0) {
      body.setText("تعذّر تحميل الكتاب.");
      head.setText("رياض الصالحين");
      return;
    }
    idx = Math.max(0, Math.min(nums.length - 1, idx));
    head.setText(book == null ? "رياض الصالحين" : book.optString("title"));
    body.setText("حديث " + nums[idx] + "\n\n" + texts[idx]);
    star.setText(favs().contains(bookNo + ":" + nums[idx]) ? "★" : "☆");
    scroll.scrollTo(0, 0);
    Store.p(this).edit().putString(P_LAST, bookNo + ":" + nums[idx]).apply();
  }

  private void step(int d) {
    int n = idx + d;
    if (nums.length == 0) return;
    if (n < 0) {
      toast("دي أول حديث في الكتاب");
      return;
    }
    if (n >= nums.length) {
      toast("دي آخر حديث في الكتاب");
      return;
    }
    idx = n;
    show();
  }

  private void setFs(int v) {
    fs = Math.max(14, Math.min(34, v));
    Store.p(this).edit().putInt(P_FS, fs).apply();
    body.setTextSize(fs);
  }

  private void toggleFav() {
    if (nums.length == 0) return;
    Set<String> f = favs();
    String key = bookNo + ":" + nums[idx];
    if (!f.remove(key)) f.add(key);
    Store.p(this).edit().putStringSet("ry_fav", f).apply();
    star.setText(f.contains(key) ? "★" : "☆");
    toast(f.contains(key) ? "اتحفظ في المحفوظات" : "اتشال من المحفوظات");
  }

  private void askNumber() {
    if (nums.length == 0) return;
    final EditText e = new EditText(this);
    e.setInputType(InputType.TYPE_CLASS_NUMBER);
    e.setHint("رقم الحديث");
    new AlertDialog.Builder(this)
        .setTitle("روح لحديث رقم")
        .setView(e)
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
        .setNegativeButton("إلغاء", null)
        .show();
  }

  private void toast(String m) {
    android.widget.Toast.makeText(this, m, android.widget.Toast.LENGTH_SHORT).show();
  }
}
