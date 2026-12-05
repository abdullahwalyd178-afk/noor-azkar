package com.abdullah.unlockpic;


import android.app.Activity;
import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Reader for رياض الصالحين: the book list, the hadiths of each book, a search over the whole book,
 * and bookmarks. The text is shown exactly as it came from the open-licensed source (docs/RIYAD.md);
 * nothing here rewrites, shortens or grades a hadith.
 *
 * The unified entry point is {@link HadithLibraryActivity}; this screen stays
 * as the per-book browser (and the "تصفح حسب الكتاب" target of the library).
 */
public class RiyadActivity extends Activity {

  private JSONObject doc = new JSONObject();

  private JSONArray books = new JSONArray();

  protected void onCreate(Bundle b) {
    super.onCreate(b);

    try {
      doc = new JSONObject(Store.asset(this, "riyad_v1.json"));
    } catch (Exception e) {
      doc = new JSONObject();
    }

    JSONArray arr = doc.optJSONArray("books");

    books = arr == null ? new JSONArray() : arr;

    if (getIntent().getBooleanExtra("fav", false)) showBookmarks();

    else if (getIntent().getIntExtra("b", 0) > 0) showBook(getIntent().getIntExtra("b", 0));

    else showIndex();
  }

  private JSONObject book(int n) {
    for (int i = 0; i < books.length(); i++) {
      JSONObject o = books.optJSONObject(i);

      if (o != null && o.optInt("n") == n) return o;
    }

    return null;
  }

  private Set<String> favs() {
    return new HashSet<String>(Store.p(this).getStringSet("ry_fav", new HashSet<String>()));
  }

  private void toggleFav(int b, int h, TextView star) {
    Set<String> f = favs();

    String key = b + ":" + h;

    if (!f.remove(key)) f.add(key);

    Store.p(this).edit().putStringSet("ry_fav", f).apply();

    star.setText(f.contains(key) ? "★" : "☆");
  }

  private void showIndex() {
    final int[] T = Store.theme(this);

    LinearLayout root = Ui.page(this, "رياض الصالحين", -1);

    JSONObject meta = doc.optJSONObject("meta");

    LinearLayout head = Ui.card(this, root, null);

    head.addView(Ui.tv(this, "رياض الصالحين", 22, Store.tx(this), true));

    head.addView(Ui.tv(this, meta.optString("author"), 13, Store.tx2(this), false));

    head.addView(Ui.tv(this, meta.optInt("hadiths") + " حديث في " + meta.optInt("books") + " كتاب. النص من مصدر مفتوح (MIT) زي ما هو، من غير أي تعديل، ومفيش
 مراجعة شرعية مننا.", 12, Color.GRAY, false));

    Button lib = Ui.btn(this, "📖 مكتبة الأحاديث", T[1], Color.WHITE);
    LinearLayout.LayoutParams libLp = (LinearLayout.LayoutParams) lib.getLayoutParams();
    libLp.setMargins(Store.dp(this, 14), Store.dp(this, 8), Store.dp(this, 14), 0);
    lib.setOnClickListener(v -> startActivity(new Intent(this, HadithLibraryActivity.class)));
    root.addView(lib, libLp);

    String last = Store.p(this).getString("ry_last", "");

    if (last.indexOf(':') > 0) {
      String[] lp = last.split(":");

      int lb = 0;

      int lh = 0;

      try {
        lb = Integer.parseInt(lp[0]);

        lh = Integer.parseInt(lp[1]);
      } catch (Exception e) {
        lb = 0;
      }

      final JSONObject lbk = lb > 0 ? book(lb) : null;

      if (lbk != null) {
        LinearLayout cont = Ui.card(this, root, "متابعة القراءة");

        cont.addView(Ui.tv(this, lbk.optString("title") + " · حديث " + lh, 15, Store.tx(this), true));

        Button go = Ui.btn(this, "افتح من آخر موضع", Store.theme(this)[1], Color.WHITE);

        final int fb = lb;

        final int fh = lh;

        go.setOnClickListener(v -> startActivity(new Intent(this, RiyadReadActivity.class).putExtra("b", fb).putExtra("h", fh)));

        cont.addView(go);
      }
    }

    final EditText s = new EditText(this);

    s.setHint("ابحث في الكتاب كله");

    s.setSingleLine(true);

    s.setTextSize(15 * Store.fs(this));

    s.setPadding(Store.dp(this, 15), Store.dp(this, 12), Store.dp(this, 15), Store.dp(this, 12));

    s.setBackground(Store.box(Store.cardBg(this), 15, this, Store.dark(this) ? 0xFF394354 : 0xFFE8E5DC, 1));

    LinearLayout.LayoutParams sl = new LinearLayout.LayoutParams(-1, -2);

    sl.setMargins(Store.dp(this, 14), Store.dp(this, 10), Store.dp(this, 14), 0);

    root.addView(s, sl);

    final LinearLayout res = new LinearLayout(this);

    res.setOrientation(LinearLayout.VERTICAL);

    root.addView(res);

    s.addTextChangedListener(new TextWatcher() {
      public void beforeTextChanged(CharSequence c, int a, int b2, int d) {}
      public void onTextChanged(CharSequence c, int a, int b2, int d) {}
      public void afterTextChanged(Editable e) { search(e.toString(), res); }
    });

    final int favCount = favs().size();

    if (favCount > 0) {
      Button fb = Ui.btn(this, "★ المحفوظات (" + favCount + ")", T[1], Color.WHITE);

      LinearLayout.LayoutParams fl = new LinearLayout.LayoutParams(-1, -2);

      fl.setMargins(Store.dp(this, 14), Store.dp(this, 8), Store.dp(this, 14), 0);

      fb.setOnClickListener(v -> startActivity(new Intent(this, RiyadActivity.class).putExtra("fav", true)));

      root.addView(fb, fl);
    }

    for (int i = 0; i < books.length(); i++) {
      JSONObject bk = books.optJSONObject(i);

      if (bk == null) continue;

      final int n = bk.optInt("n");

      LinearLayout card = Ui.card(this, root, null);

      card.addView(Ui.tv(this, bk.optString("title"), 17, Store.tx(this), true));

      card.addView(Ui.tv(this, bk.optInt("count") + " حديث · أرقام " + bk.optInt("first") + "–" + bk.optInt("last"), 12, Store.tx2(this), false));

      card.setOnClickListener(v -> startActivity(new Intent(this, RiyadActivity.class).putExtra("b", n)));

    }

    LinearLayout src = Ui.card(this, root, "المصدر والترخيص");

    src.addView(Ui.tv(this, meta.optString("source_repo") + " · ترخيص " + meta.optString("license"), 12, Store.tx2(this), false));

    src.addView(Ui.tv(this, meta.optString("license_note"), 12, Store.tx2(this), false));

    src.addView(Ui.tv(this, meta.optString("grades"), 12, Store.tx2(this), false));

    src.addView(Ui.tv(this, meta.optString("review"), 12, Store.tx2(this), false));

    Button open = Ui.btn(this, "افتح صفحة المصدر", 0xFFE6DCC3, T[0]);

    open.setOnClickListener(v -> {
      try {
        startActivity(new Intent(Intent.ACTION_VIEW, android.net.Uri.parse(meta.optString("source_url"))));
      } catch (Exception e) {
        ToastShort("تعذّر فتح المتصفح");
      }
    });

    src.addView(open);

    root.addView(new View(this), new LinearLayout.LayoutParams(-1, Store.dp(this, 20)));

  }

  private void ToastShort(String m) {
    android.widget.Toast.makeText(this, m, android.widget.Toast.LENGTH_SHORT).show();
  }

  /** Search the whole book and show the best matches; the hadith text itself is shown untouched. */
  private void search(String q, LinearLayout out) {
    out.removeAllViews();

    if (RiyadSearch.words(q).isEmpty()) return;

    final List<Object[]> hits = new ArrayList<Object[]>();

    for (int i = 0; i < books.length(); i++) {
      JSONObject bk = books.optJSONObject(i);

      if (bk == null) continue;

      JSONArray items = bk.optJSONArray("items");

      if (items == null) continue;

      for (int k = 0; k < items.length(); k++) {
        JSONArray it = items.optJSONArray(k);

        if (it == null) continue;

        String text = it.optString(1);

        int score = RiyadSearch.score(text, q);

        if (score > 0) hits.add(new Object[] {score, bk.optString("title"), it.optInt(0), text, bk.optInt("n")});
      }
    }

    Collections.sort(hits, new Comparator<Object[]>() {
      public int compare(Object[] a, Object[] b) { return ((Integer) b[0]) - ((Integer) a[0]); }
    });

    out.addView(Ui.tv(this, hits.isEmpty() ? "مفيش نتيجة في الكتاب." : "النتايج: " + hits.size(), 13, Color.GRAY, false));

    int shown = 0;

    for (Object[] h : hits) {
      if (shown++ == 60) {
        out.addView(Ui.tv(this, "فيه نتايج أكتر. ضيّق البحث.", 12, Color.GRAY, false));

        break;
      }

      LinearLayout card = Ui.card(this, out, null);

      card.addView(Ui.tv(this, h[1] + " · حديث " + h[2], 12, Store.tx2(this), true));

      TextView t = Ui.tv(this, (String) h[3], 16, Store.tx(this), false);

      t.setLineSpacing(0, 1.4f);

      card.addView(t);

      final int fb = (Integer) h[4];

      final int fh = (Integer) h[2];

      card.setOnClickListener(v -> startActivity(new Intent(this, RiyadReadActivity.class).putExtra("b", fb).putExtra("h", fh)));
    }
  }

  private void showBook(int n) {
    JSONObject bk = book(n);

    LinearLayout root = Ui.page(this, bk == null ? "رياض الصالحين" : bk.optString("title"), -1);

    if (bk == null) {
      root.addView(Ui.tv(this, "تعذّر تحميل الكتاب", 16, Color.RED, false));

      return;
    }

    root.addView(Ui.tv(this, bk.optInt("count") + " حديث · أرقام " + bk.optInt("first") + "–" + bk.optInt("last") + " · النص زي ما هو من المصدر", 12,
Color.GRAY, false));

    JSONArray items = bk.optJSONArray("items");

    final int bn = bk.optInt("n");

    JSONArray firstItem = items == null ? null : items.optJSONArray(0);

    final int firstH = firstItem == null ? 0 : firstItem.optInt(0);

    Button one = Ui.btn(this, "اقرأ حديث واحد في الشاشة", Store.theme(this)[1], Color.WHITE);

    one.setOnClickListener(v -> startActivity(new Intent(this, RiyadReadActivity.class).putExtra("b", bn).putExtra("h", firstH)));

    root.addView(one);

    root.addView(Ui.tv(this, "اضغط أي حديث عشان تقرأه لوحده وتتنقّل بين الأحاديث بالسحب.", 12, Color.GRAY, false));

    final Set<String> f = favs();

    for (int k = 0; items != null && k < items.length(); k++) {
      JSONArray it = items.optJSONArray(k);

      if (it == null) continue;

      final int num = it.optInt(0);

      LinearLayout card = Ui.card(this, root, null);

      LinearLayout row = new LinearLayout(this);

      row.setGravity(Gravity.CENTER_VERTICAL);

      row.addView(Ui.tv(this, "حديث " + num, 13, Store.tx2(this), true), new LinearLayout.LayoutParams(0, -2, 1f));

      final TextView star = Ui.tv(this, f.contains(bn + ":" + num) ? "★" : "☆", 22, Store.theme(this)[1], false);

      star.setPadding(Store.dp(this, 10), Store.dp(this, 2), Store.dp(this, 10), Store.dp(this, 2));

      star.setContentDescription("حفظ الحديث");

      final int hn = num;

      star.setOnClickListener(v -> toggleFav(bn, hn, star));

      row.addView(star);

      card.addView(row);

      card.setOnClickListener(v -> startActivity(new Intent(this, RiyadReadActivity.class).putExtra("b", bn).putExtra("h", hn)));

      TextView t = Ui.tv(this, it.optString(1), 18, Store.tx(this), false);

      t.setLineSpacing(0, 1.5f);

      t.setTextIsSelectable(true);

      card.addView(t);

    }

    root.addView(new View(this), new LinearLayout.LayoutParams(-1, Store.dp(this, 20)));

  }

  private void showBookmarks() {
    LinearLayout root = Ui.page(this, "محفوظات رياض الصالحين", -1);

    Set<String> f = favs();

    if (f.isEmpty()) {
      root.addView(Ui.tv(this, "مفيش أحاديث محفوظة. اضغط النجمة ★ جنب أي حديث.", 14, Store.tx2(this), false));

      return;
    }

    List<String> keys = new ArrayList<String>(f);

    Collections.sort(keys);

    for (String key : keys) {
      String[] p = key.split(":");

      if (p.length != 2) continue;

      int bn;

      int hn;

      try {
        bn = Integer.parseInt(p[0]);

        hn = Integer.parseInt(p[1]);
      } catch (NumberFormatException e) {
        continue;
      }

      JSONObject bk = book(bn);

      if (bk == null) continue;

      JSONArray items = bk.optJSONArray("items");

      for (int k = 0; items != null && k < items.length(); k++) {
        JSONArray it = items.optJSONArray(k);

        if (it == null || it.optInt(0) != hn) continue;

        LinearLayout card = Ui.card(this, root, null);

        card.addView(Ui.tv(this, bk.optString("title") + " · حديث " + hn, 12, Store.tx2(this), true));

        TextView t = Ui.tv(this, it.optString(1), 18, Store.tx(this), false);

        t.setLineSpacing(0, 1.5f);

        t.setTextIsSelectable(true);

        card.addView(t);

        final int b2 = bn;

        final int h2 = hn;

        final TextView star = Ui.tv(this, "★", 22, Store.theme(this)[1], false);

        star.setPadding(Store.dp(this, 10), Store.dp(this, 2), Store.dp(this, 10), Store.dp(this, 2));

        star.setContentDescription("إزالة من المحفوظات");

        star.setOnClickListener(v -> {
          Set<String> cur = favs();

          cur.remove(b2 + ":" + h2);

          Store.p(this).edit().putStringSet("ry_fav", cur).apply();

          showBookmarks();
        });

        card.addView(star);

        break;
      }
    }
  }

}
