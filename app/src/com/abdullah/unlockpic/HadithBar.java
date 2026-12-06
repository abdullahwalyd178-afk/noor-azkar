package com.abdullah.unlockpic;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.content.Intent;
import android.database.Cursor;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * The bottom bar shared by the hadith screens: advanced search, the indexes,
 * go to a hadith number, favourites and notes. Notes live on the device only
 * (SharedPreferences key "hnote|id"). Ids: n12 / q3 (Nawawi, Qudsi) and
 * r{book}:{number} for Riyad as-Salihin.
 */
final class HadithBar {
  private HadithBar() {}

  static void attach(final Activity a, LinearLayout all) {
    View line = new View(a);
    line.setBackgroundColor(Ui0.lineColor(a));
    all.addView(line, new LinearLayout.LayoutParams(-1, Math.max(1, Ui0.dp(a, 0.6f))));
    LinearLayout bar = new LinearLayout(a);
    bar.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
    bar.setGravity(Gravity.CENTER);
    bar.setBackgroundColor(Ui0.cardColor(a));
    bar.setPadding(Ui0.dp(a, 4), Ui0.dp(a, 6), Ui0.dp(a, 4), Ui0.dp(a, 6));
    item(a, bar, "\uD83D\uDD0D", "بحث متقدم", () -> a.startActivity(new Intent(a, HadithLibraryActivity.class)));
    item(a, bar, "\u2630", "الفهارس", () -> {
      if (!(a instanceof HadithHubActivity)) a.startActivity(new Intent(a, HadithHubActivity.class));
    });
    item(a, bar, "\u21C4", "اذهب لحديث", () -> goTo(a));
    item(a, bar, "\u2605", "المفضلة", () -> a.startActivity(new Intent(a, HadithLibraryActivity.class).putExtra("collection", "fav")));
    item(a, bar, "\u270E", "الملاحظات", () -> a.startActivity(new Intent(a, HadithNotesActivity.class)));
    all.addView(bar, new LinearLayout.LayoutParams(-1, -2));
  }

  private static void item(Activity a, LinearLayout bar, String icon, String label, Runnable r) {
    LinearLayout it = new LinearLayout(a);
    it.setOrientation(LinearLayout.VERTICAL);
    it.setGravity(Gravity.CENTER);
    it.setPadding(0, Ui0.dp(a, 3), 0, Ui0.dp(a, 3));
    TextView ic = Ui0.tv(a, icon, 20, Ui0.accColor(a), false);
    ic.setGravity(Gravity.CENTER);
    TextView lb = Ui0.tv(a, label, 11, Ui0.tx2Color(a), false);
    lb.setGravity(Gravity.CENTER);
    it.addView(ic);
    it.addView(lb);
    it.setOnClickListener(v -> r.run());
    bar.addView(it, new LinearLayout.LayoutParams(0, -2, 1f));
  }

  /** Dialog: pick a collection, type a number, open that hadith. */
  static void goTo(final Activity a) {
    final String[] names = {"الأربعون النووية", "الأحاديث القدسية", "رياض الصالحين"};
    final int[] pick = {2};
    LinearLayout box = new LinearLayout(a);
    box.setOrientation(LinearLayout.VERTICAL);
    box.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
    box.setPadding(Ui0.dp(a, 18), Ui0.dp(a, 8), Ui0.dp(a, 18), 0);
    final EditText e = new EditText(a);
    e.setInputType(InputType.TYPE_CLASS_NUMBER);
    e.setHint("رقم الحديث");
    new AlertDialog.Builder(a).setTitle("اذهب لحديث")
        .setSingleChoiceItems(names, pick[0], (d, w) -> pick[0] = w)
        .setView(e)
        .setPositiveButton("روح", (d, w) -> {
          int want;
          try {
            want = Integer.parseInt(e.getText().toString().trim());
          } catch (Exception ex) {
            Toast.makeText(a, "اكتب رقم صحيح", Toast.LENGTH_SHORT).show();
            return;
          }
          open(a, pick[0], want);
        })
        .setNegativeButton("إلغاء", null).show();
  }

  private static void open(Activity a, int coll, int num) {
    if (coll == 0 || coll == 1) {
      String id = (coll == 0 ? "n" : "q") + num;
      try {
        // Parsed once per process by Json.array; this used to re-parse the file on every tap.
        org.json.JSONArray arr = Json.array(a, "hadith_v2.json");
        for (int i = 0; i < arr.length(); i++) {
          if (id.equals(arr.getJSONObject(i).optString("id"))) {
            a.startActivity(new Intent(a, HadithDetailActivity.class).putExtra("id", id));
            return;
          }
        }
      } catch (Exception ignored) {
      }
      Toast.makeText(a, "مفيش حديث بالرقم ده في المجموعة دي", Toast.LENGTH_SHORT).show();
      return;
    }
    try {
      Cursor c = RiyadDb.get(a).rawQuery("select bookno from content where cast(hadethno as int) = ? limit 1", new String[] {String.valueOf(num)});
      int book = -1;
      if (c.moveToFirst()) book = RiyadDb.parseInt(RiyadDb.str(c, "bookno"));
      c.close();
      if (book > 0) {
        a.startActivity(new Intent(a, RiyadReader.class).putExtra("book", book).putExtra("h", num));
        return;
      }
    } catch (Exception ignored) {
    }
    Toast.makeText(a, "مفيش حديث بالرقم ده في رياض الصالحين", Toast.LENGTH_SHORT).show();
  }

  static String note(Context c, String id) { return Store.p(c).getString("hnote|" + id, ""); }

  static void setNote(Context c, String id, String text) {
    android.content.SharedPreferences.Editor ed = Store.p(c).edit();
    if (text == null || text.trim().length() == 0) ed.remove("hnote|" + id); else ed.putString("hnote|" + id, text.trim());
    ed.apply();
  }

  /** All saved notes, id to text, in id order. */
  static Map<String, String> notes(Context c) {
    Map<String, String> out = new TreeMap<String, String>();
    for (Map.Entry<String, ?> en : Store.p(c).getAll().entrySet()) {
      if (en.getKey().startsWith("hnote|") && en.getValue() instanceof String) out.put(en.getKey().substring(6), (String) en.getValue());
    }
    return out;
  }

  static void editNote(final Activity a, final String id, final Runnable after) {
    final EditText e = new EditText(a);
    e.setText(note(a, id));
    e.setHint("اكتب ملاحظتك على الحديث");
    e.setMinLines(3);
    e.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
    new AlertDialog.Builder(a).setTitle("ملاحظة").setView(e)
        .setPositiveButton("حفظ", (d, w) -> {
          setNote(a, id, e.getText().toString());
          if (after != null) after.run();
        })
        .setNegativeButton("إلغاء", null).show();
  }

  static List<String> unused() { return new ArrayList<String>(); }
}
