package com.abdullah.unlockpic;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.util.Map;

/** Notes the user wrote on hadiths. Stored on the device only. */
public class HadithNotesActivity extends Activity {
  private LinearLayout col;

  protected void onCreate(Bundle b) {
    super.onCreate(b);
    LinearLayout all = new LinearLayout(this);
    all.setOrientation(LinearLayout.VERTICAL);
    all.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
    all.setBackgroundColor(Ui0.bgColor(this));
    all.addView(Ui0.band(this, "ملاحظاتي على الأحاديث"));
    ScrollView sv = new ScrollView(this);
    col = new LinearLayout(this);
    col.setOrientation(LinearLayout.VERTICAL);
    col.setPadding(Ui0.dp(this, 14), Ui0.dp(this, 12), Ui0.dp(this, 14), Ui0.dp(this, 24));
    sv.addView(col);
    all.addView(sv, new LinearLayout.LayoutParams(-1, 0, 1f));
    HadithBar.attach(this, all);
    setContentView(all);
  }

  protected void onResume() {
    super.onResume();
    fill();
  }

  static String title(String id) {
    if (id.startsWith("r")) {
      String[] p = id.substring(1).split(":");
      return p.length == 2 ? "رياض الصالحين · كتاب " + p[0] + " · حديث " + p[1] : "رياض الصالحين";
    }
    return (id.startsWith("q") ? "الأحاديث القدسية · حديث " : "الأربعون النووية · حديث ") + id.substring(1);
  }

  private void fill() {
    col.removeAllViews();
    Map<String, String> all = HadithBar.notes(this);
    if (all.isEmpty()) {
      TextView t = Ui0.tv(this, "لسه ما كتبتش ملاحظات. افتح أي حديث واضغط ✎ عشان تكتب ملاحظة.", 14, Ui0.tx2Color(this), false);
      t.setGravity(Gravity.CENTER);
      t.setPadding(0, Ui0.dp(this, 30), 0, 0);
      col.addView(t);
      return;
    }
    for (final Map.Entry<String, String> en : all.entrySet()) {
      LinearLayout card = Ui0.card(this);
      card.addView(Ui0.tv(this, title(en.getKey()), 13, Ui0.accColor(this), true));
      TextView t = Ui0.tv(this, en.getValue(), 15, Ui0.txColor(this), false);
      t.setPadding(0, Ui0.dp(this, 4), 0, 0);
      card.addView(t);
      card.setOnClickListener(v -> {
        String id = en.getKey();
        if (id.startsWith("r")) {
          String[] p = id.substring(1).split(":");
          startActivity(new Intent(this, RiyadReader.class).putExtra("book", RiyadDb.parseInt(p[0])).putExtra("h", RiyadDb.parseInt(p[1])));
        } else {
          startActivity(new Intent(this, HadithDetailActivity.class).putExtra("id", id));
        }
      });
      card.setOnLongClickListener(v -> {
        HadithBar.editNote(this, en.getKey(), this::fill);
        return true;
      });
      col.addView(card);
    }
    TextView hint = Ui0.tv(this, "اضغط ملاحظة لفتح الحديث. اضغط مطوّلًا للتعديل أو الحذف (امسح النص واحفظ).", 12, Ui0.tx2Color(this), false);
    hint.setPadding(0, Ui0.dp(this, 10), 0, 0);
    col.addView(hint);
  }
}
