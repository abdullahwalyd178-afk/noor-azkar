package com.abdullah.zadriad;

import android.app.Activity;
import android.content.Intent;
import android.database.Cursor;
import android.os.Bundle;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

/** The twenty books of رياض الصالحين, from the database that ships with this private build. */
public class Main extends Activity {
  protected void onCreate(Bundle b) {
    super.onCreate(b);
    LinearLayout all = new LinearLayout(this);
    all.setOrientation(LinearLayout.VERTICAL);
    all.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
    all.setBackgroundColor(Ui0.BG);
    all.addView(Ui0.band(this, "رياض الصالحين"));

    ScrollView sv = new ScrollView(this);
    LinearLayout col = new LinearLayout(this);
    col.setOrientation(LinearLayout.VERTICAL);
    col.setPadding(Ui0.dp(this, 14), Ui0.dp(this, 12), Ui0.dp(this, 14), Ui0.dp(this, 24));
    try {
      Cursor c = Db.get(this).rawQuery(
          "select bookno, bookname, count(*) n from content group by bookno order by cast(bookno as int)", null);
      while (c.moveToNext()) {
        final int no = Db.parseInt(Db.str(c, "bookno"));
        LinearLayout card = Ui0.card(this);
        card.addView(Ui0.tv(this, Db.str(c, "bookname"), 17, Ui0.TX, true));
        TextView s = Ui0.tv(this, Db.str(c, "n") + " حديث", 12, Ui0.TX2, false);
        s.setPadding(0, Ui0.dp(this, 3), 0, 0);
        card.addView(s);
        card.setOnClickListener(v -> startActivity(new Intent(this, Read.class).putExtra("book", no)));
        col.addView(card);
      }
      c.close();
    } catch (Exception e) {
      col.addView(Ui0.tv(this, "تعذّر فتح البيانات: " + e.getMessage(), 14, 0xFFB00020, false));
    }
    LinearLayout tj = Ui0.card(this);
    tj.addView(Ui0.tv(this, "التجويد", 17, Ui0.TX, true));
    TextView tjs = Ui0.tv(this, "الحفظ بالصوت والمقاطع — نسخة محلية", 12, Ui0.TX2, false);
    tjs.setPadding(0, Ui0.dp(this, 3), 0, 0);
    tj.addView(tjs);
    tj.setOnClickListener(v -> startActivity(new Intent(this, Tajweed.class)));
    col.addView(tj, 0);
    sv.addView(col);
    all.addView(sv, new LinearLayout.LayoutParams(-1, 0, 1f));
    setContentView(all);
  }
}
