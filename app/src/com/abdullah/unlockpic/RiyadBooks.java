package com.abdullah.unlockpic;

import android.app.Activity;
import android.content.Intent;
import android.database.Cursor;
import android.os.Bundle;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import org.json.JSONArray;
import org.json.JSONObject;

/**
 * The twenty books of رياض الصالحين, listed from the bundled database and read through
 * {@link RiyadReader} (المتن، الشرح، التخريج، الراوي، الآية).
 */
public class RiyadBooks extends Activity {
  protected void onCreate(Bundle b) {
    super.onCreate(b);
    LinearLayout all = new LinearLayout(this);
    all.setOrientation(LinearLayout.VERTICAL);
    all.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
    all.setBackgroundColor(Ui0.bgColor(this));
    all.addView(Ui0.band(this, "رياض الصالحين"));

    ScrollView sv = new ScrollView(this);
    LinearLayout col = new LinearLayout(this);
    col.setOrientation(LinearLayout.VERTICAL);
    col.setPadding(Ui0.dp(this, 14), Ui0.dp(this, 12), Ui0.dp(this, 14), Ui0.dp(this, 24));
    JSONObject titles = titles();
    LinearLayout altCard = Ui0.card(this);
    altCard.addView(Ui0.tv(this, "نسخة المتن فقط (بدون شرح)", 16, Ui0.txColor(this), true));
    TextView altSub = Ui0.tv(this, "رياض الصالحين بالصيغة النصية الأصلية، قراءة وبحث وعلامات", 12, Ui0.tx2Color(this), false);
    altSub.setPadding(0, Ui0.dp(this, 3), 0, 0);
    altCard.addView(altSub);
    altCard.setOnClickListener(v -> startActivity(new Intent(this, RiyadActivity.class)));
    col.addView(altCard);
    try {
      Cursor c = RiyadDb.get(this).rawQuery(
          "select bookno, max(bookname) bname, count(*) n from content group by bookno "
              + "order by cast(bookno as int)", null);
      while (c.moveToNext()) {
        final int no = RiyadDb.parseInt(RiyadDb.str(c, "bookno"));
        String name = titles.optString(String.valueOf(no), RiyadDb.str(c, "bname"));
        LinearLayout card = Ui0.card(this);
        card.addView(Ui0.tv(this, name, 17, Ui0.txColor(this), true));
        TextView s = Ui0.tv(this, RiyadDb.str(c, "n") + " حديث", 12, Ui0.tx2Color(this), false);
        s.setPadding(0, Ui0.dp(this, 3), 0, 0);
        card.addView(s);
        card.setOnClickListener(v -> startActivity(new Intent(this, RiyadReader.class).putExtra("book", no)));
        col.addView(card);
      }
      c.close();
    } catch (Exception e) {
      col.addView(Ui0.tv(this, "تعذّر فتح البيانات: " + e.getMessage(), 14, 0xFFB00020, false));
    }
    sv.addView(col);
    all.addView(sv, new LinearLayout.LayoutParams(-1, 0, 1f));
    setContentView(all);
  }

  /** Book titles as they are written in the bundled text, keyed by book number. */
  private JSONObject titles() {
    JSONObject out = new JSONObject();
    try {
      JSONObject doc = new JSONObject(Assets.text(this, "riyad_v1.json"));
      JSONArray books = doc.optJSONArray("books");
      if (books == null) return out;
      for (int i = 0; i < books.length(); i++) {
        JSONObject bk = books.optJSONObject(i);
        if (bk == null) continue;
        String t = bk.optString("title", "");
        int n = bk.optInt("n", 0);
        if (n > 0 && t.length() > 0) out.put(String.valueOf(n), t);
      }
    } catch (Exception ignored) {
    }
    return out;
  }
}
