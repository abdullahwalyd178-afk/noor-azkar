package com.abdullah.unlockpic;

import android.app.Activity;

import android.content.*;

import android.graphics.*;

import android.os.Bundle;

import android.text.*;

import android.text.TextUtils;

import android.view.*;

import android.widget.*;

import org.json.*;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * One library screen for every hadith collection the app ships.
 *
 * <ul>
 *   <li>الأربعون النووية + الأحاديث القدسية: {@code hadith_v2.json} (82 records),
 *       shown exactly as before, with the same topic chips and the same
 *       search fields (text, takhrij, narrator, note, topics, grades, parts).</li>
 *   <li>رياض الصالحين: {@code riyad_v1.json} (1,896 hadiths in 20 books),
 *       shown exactly as it came from the open-licensed source, with the book
 *       title on every row. The per-book browser stays in {@link RiyadActivity}.</li>
 * </ul>
 *
 * Both JSON schemas are left intact. Search is one shared rule for both
 * sources: normalised Arabic phrase matching ({@link ArabicSearch}), the same
 * rule the old Nawawi screen used. Tapping a row opens the existing detail
 * view for that collection ({@link HadithDetailActivity} for Nawawi/Qudsi,
 * {@link RiyadReadActivity} for Riyadh). The look reuses only the app's own
 * theme helpers ({@link Ui}, {@link Store}): no new colours, no new design.
 */
public class HadithLibraryActivity extends Activity {

  private static final int LIMIT_STEP = 60;

  private JSONArray v2 = new JSONArray();

  private JSONObject riyad = new JSONObject();

  private JSONArray riyadBooks = new JSONArray();

  // The sharh asset is read by the worker that counts the commentaries; no field is kept here.

  private LinearLayout list;

  private LinearLayout filterRow;

  private LinearLayout topicRow;

  private EditText searchInput;

  private String filter = "all";

  private String topic = "";

  private int shownLimit = LIMIT_STEP;

  /** One row of the unified list, from either source. */
  private static final class Row {
    boolean isRiyad;
    String id;
    String kind;
    int num;
    String text;
    String narrator;
    int bookNo;
    String bookTitle;
  }

  protected void onResume() {
    super.onResume();

    if (searchInput != null) render(searchInput.getText().toString());
  }

  protected void onCreate(Bundle b) {
    super.onCreate(b);

    String startTopic = getIntent().getStringExtra("topic");
    if (startTopic != null) topic = startTopic;
    String start = getIntent().getStringExtra("collection");
    if ("nawawi".equals(start) || "qudsi".equals(start) || "riyad".equals(start) || "fav".equals(start)) filter = start;

    try { v2 = Json.array(this, "hadith_v2.json"); } catch (Exception e) { v2 = new JSONArray(); }

    try {
      riyad = Json.object(this, "riyad_v1.json");
      JSONArray books = riyad.optJSONArray("books");
      riyadBooks = books == null ? new JSONArray() : books;
    } catch (Exception e) {
      riyad = new JSONObject();
      riyadBooks = new JSONArray();
    }

    LinearLayout root = Ui.page(this, HadithCollectionPresentation.libraryTitle(), -1);
    try { HadithBar.attach(this, (LinearLayout) ((View) root.getParent()).getParent()); } catch (Exception ignored) { }

    final EditText s = new EditText(this); searchInput = s; s.setHint("ابحث بالنص أو الراوي أو المصدر أو الكتاب");
    s.setSingleLine(true);
    s.setTextSize(15 * Store.fs(this));
    s.setPadding(Store.dp(this, 15), Store.dp(this, 12), Store.dp(this, 15), Store.dp(this, 12));
    s.setBackground(Store.box(Store.cardBg(this), 15, this, Store.dark(this) ? 0xFF394354 : 0xFFE8E5DC, 1));
    LinearLayout.LayoutParams sl = new LinearLayout.LayoutParams(-1, -2); sl.setMargins(Store.dp(this, 14), Store.dp(this, 10), Store.dp(this, 14), 0);
    root.addView(s, sl);
    String startQ = getIntent().getStringExtra("q");
    if (startQ != null) s.setText(startQ);

    filterRow = new LinearLayout(this);
    filterRow.setOrientation(LinearLayout.HORIZONTAL);
    root.addView(filterRow);

    topicRow = new LinearLayout(this);
    topicRow.setOrientation(LinearLayout.VERTICAL);
    root.addView(topicRow);

    addResumeButtons(root);

    TextView counts = Ui.tv(this, countsLine(), 12, Color.GRAY, false);
    counts.setPadding(Store.dp(this, 18), Store.dp(this, 10), Store.dp(this, 18), 0);
    root.addView(counts);

    TextView hint = Ui.tv(this, "النصوص من المصادر المفتوحة كما هي. الأحكام المعروضة على النووي والقدسي مرشحات آلية وليست اعتمادًا علميًا، ورياض الصالحين بلا درجات صحة من المصدر. اضغط الحديث لعرض التفاصيل والمعنى إن وُجد.", 12, Color.GRAY, false);
    hint.setPadding(Store.dp(this, 18), Store.dp(this, 6), Store.dp(this, 18), 0);
    root.addView(hint);

    // The note only says how many hadiths have a commentary attached. Counting that means scanning
    // the whole 7.8 MB sharh file, so the note is reserved here and filled once the count is known.
    final TextView sharhNote = Ui.tv(this, "", 12, Color.GRAY, false);
    sharhNote.setPadding(Store.dp(this, 18), Store.dp(this, 6), Store.dp(this, 18), 0);
    sharhNote.setVisibility(android.view.View.GONE);
    root.addView(sharhNote);
    new Thread(new Runnable() {
      public void run() {
        final int n = HadithSharah.count(Assets.text(HadithLibraryActivity.this, HadithSharah.ASSET));
        if (n <= 0) return;
        runOnUiThread(new Runnable() {
          public void run() {
            sharhNote.setText("المعاني المرفقة حتى الآن: " + n
                + " — من «شرح الأربعين النووية» المنسوب لابن دقيق العيد. باقي الأحاديث بلا شرح مرفق بعد.");
            sharhNote.setVisibility(android.view.View.VISIBLE);
          }
        });
      }
    }, "sharh-count").start();

    Button booksBtn = Ui.btn(this, "📚 تصفح رياض الصالحين حسب الكتاب", Store.theme(this)[1], Color.WHITE);
    LinearLayout.LayoutParams bl = (LinearLayout.LayoutParams) booksBtn.getLayoutParams();
    bl.setMargins(Store.dp(this, 14), Store.dp(this, 8), Store.dp(this, 14), 0);
    booksBtn.setOnClickListener(v -> startActivity(new Intent(this, RiyadActivity.class)));
    root.addView(booksBtn);

    list = new LinearLayout(this); list.setOrientation(LinearLayout.VERTICAL);
    root.addView(list);

    s.addTextChangedListener(new TextWatcher() {
      public void beforeTextChanged(CharSequence x, int y, int z, int w) {}
      public void onTextChanged(CharSequence x, int y, int z, int w) {}
      public void afterTextChanged(Editable e) { shownLimit = LIMIT_STEP; render(e.toString()); }
    });

    buildFilters();
    buildTopics();

    Ui.tint(root, this);

    render("");
  }

  /** "متابعة من آخر قراءة" for each collection that has one, as in the old screens. */
  private void addResumeButtons(LinearLayout root) {
    String lastN = Store.p(this).getString("hlastn", "");
    String lastQ = Store.p(this).getString("hlastq", "");
    String lastV2 = lastN.length() > 0 ? lastN : lastQ;
    if (lastV2.length() > 0) {
      final String id = lastV2;
      Button lb = Ui.btn(this, "↩ متابعة من آخر قراءة (النووي / القدسي)", Store.theme(this)[2], Store.theme(this)[0]);
      LinearLayout.LayoutParams ll = (LinearLayout.LayoutParams) lb.getLayoutParams();
      ll.setMargins(Store.dp(this, 14), Store.dp(this, 8), Store.dp(this, 14), 0);
      lb.setOnClickListener(v -> { Intent i = new Intent(this, HadithDetailActivity.class); i.putExtra("id", id); startActivity(i); });
      root.addView(lb);
    }

    String lastRy = Store.p(this).getString("ry_last", "");
    if (lastRy.indexOf(':') > 0) {
      String[] lp = lastRy.split(":");
      try {
        final int lb = Integer.parseInt(lp[0]);
        final int lh = Integer.parseInt(lp[1]);
        Button rb = Ui.btn(this, "↩ متابعة رياض الصالحين: حديث " + lh, Store.theme(this)[2], Store.theme(this)[0]);
        LinearLayout.LayoutParams rl = (LinearLayout.LayoutParams) rb.getLayoutParams();
        rl.setMargins(Store.dp(this, 14), Store.dp(this, 8), Store.dp(this, 14), 0);
        rb.setOnClickListener(v -> startActivity(new Intent(this, RiyadReadActivity.class).putExtra("b", lb).putExtra("h", lh)));
        root.addView(rb);
      } catch (Exception ignored) {
      }
    }
  }

  private String countsLine() {
    int nawawi = 0, qudsi = 0, nabawi = 0;
    for (int i = 0; i < v2.length(); i++) {
      JSONObject o = v2.optJSONObject(i);
      if (o == null) continue;
      if ("nawawi".equals(o.optString("kind"))) nawawi++;
      else if ("qudsi".equals(o.optString("kind"))) qudsi++;
      else if ("nabawi".equals(o.optString("kind"))) nabawi++;
    }
    int riyadCount = 0;
    for (int i = 0; i < riyadBooks.length(); i++) {
      JSONObject bk = riyadBooks.optJSONObject(i);
      if (bk != null) riyadCount += bk.optJSONArray("items") == null ? 0 : bk.optJSONArray("items").length();
    }
    return "المكتبة تضم " + nawawi + " حديثًا نوويًا و" + qudsi + " حديثًا قدسيًا و" + nabawi
        + " سجلًا نبويًا ملحقًا، و" + riyadCount + " حديثًا من رياض الصالحين في " + riyadBooks.length() + " كتابًا.";
  }

  private void buildFilters() {
    filterRow.removeAllViews();
    HorizontalScrollView hs = new HorizontalScrollView(this);
    LinearLayout row = new LinearLayout(this);
    String[] filters = {"all", "nawawi", "qudsi", "riyad", "fav"};
    for (final String f : filters) {
      final boolean on = f.equals(filter);
      TextView ch = Ui.tv(this, HadithCollectionPresentation.filterLabel(f), 13, on ? Store.theme(this)[0] : Store.tx(this), true);
      ch.setBackground(Store.box(on ? Store.theme(this)[2] : (Store.dark(this) ? 0xFF343B4D : 0xFFE6DCC3), 16, this, 0, 0));
      ch.setPadding(Store.dp(this, 12), Store.dp(this, 6), Store.dp(this, 12), Store.dp(this, 6));
      LinearLayout.LayoutParams cp = new LinearLayout.LayoutParams(-2, -2);
      cp.setMargins(Store.dp(this, 4), Store.dp(this, 8), Store.dp(this, 4), 0);
      ch.setOnClickListener(v -> { filter = f; topic = ""; shownLimit = LIMIT_STEP; buildFilters(); buildTopics(); render(searchInput.getText().toString()); });
      row.addView(ch, cp);
    }
    hs.addView(row);
    filterRow.addView(hs);
  }

  /** Topic chips, as on the old Nawawi screen. Topics exist only for Nawawi/Qudsi. */
  private void buildTopics() {
    topicRow.removeAllViews();
    if ("riyad".equals(filter) || "fav".equals(filter)) return;
    try {
      JSONArray tp = Json.array(this, "topics.json");
      HorizontalScrollView hs = new HorizontalScrollView(this);
      LinearLayout row = new LinearLayout(this);
      String[] all = new String[tp.length() + 1];
      all[0] = "الكل";
      for (int i = 0; i < tp.length(); i++) all[i + 1] = tp.getString(i);
      for (final String tn : all) {
        final boolean on = tn.equals("الكل") ? topic.length() == 0 : tn.equals(topic);
        TextView ch = Ui.tv(this, tn, 13, on ? Store.theme(this)[0] : Store.tx(this), true);
        ch.setBackground(Store.box(on ? Store.theme(this)[2] : (Store.dark(this) ? 0xFF343B4D : 0xFFE6DCC3), 16, this, 0, 0));
        ch.setPadding(Store.dp(this, 12), Store.dp(this, 6), Store.dp(this, 12), Store.dp(this, 6));
        LinearLayout.LayoutParams cp = new LinearLayout.LayoutParams(-2, -2);
        cp.setMargins(Store.dp(this, 4), Store.dp(this, 8), Store.dp(this, 4), 0);
        ch.setOnClickListener(v -> { topic = tn.equals("الكل") ? "" : tn; shownLimit = LIMIT_STEP; buildTopics(); render(searchInput.getText().toString()); });
        row.addView(ch, cp);
      }
      hs.addView(row);
      topicRow.addView(hs);
      if (topic.length() > 0) {
        topicRow.addView(Ui.tv(this, "التصنيف حسب الموضوع يخص النووي والقدسي فقط؛ أحاديث رياض الصالحين مخفية أثناء تصفية الموضوع.", 11, Color.GRAY, false));
      } else {
        topicRow.addView(Ui.tv(this, "التصنيف حسب الموضوع آلي تقريبي بالكلمات المفتاحية وليس من عالم، وقد يخطئ.", 11, Color.GRAY, false));
      }
    } catch (Exception e) {}
  }

  private static String norm(String s) { return Store.normArabic(s); }

  private String gradeSearchText(JSONObject item) {
    StringBuilder out = new StringBuilder();
    JSONArray grades = item.optJSONArray("grades");
    if (grades == null) return "";
    for (int i = 0; i < grades.length(); i++) {
      JSONObject grade = grades.optJSONObject(i);
      if (grade == null) continue;
      out.append(' ').append(grade.optString("who")).append(' ').append(grade.optString("src"))
          .append(' ').append(grade.optString("page")).append(' ').append(grade.optString("grade"))
          .append(' ').append(grade.optString("rawi"));
    }
    return out.toString();
  }

  private String arrayText(JSONArray values) {
    if (values == null) return "";
    StringBuilder out = new StringBuilder();
    for (int i = 0; i < values.length(); i++) out.append(' ').append(values.optString(i));
    return out.toString();
  }

  private String partsSearchText(JSONObject item) {
    JSONArray parts = item.optJSONArray("parts");
    if (parts == null) return "";
    StringBuilder out = new StringBuilder();
    for (int i = 0; i < parts.length(); i++) {
      JSONObject part = parts.optJSONObject(i);
      if (part == null) continue;
      out.append(' ').append(part.optString("label")).append(' ').append(part.optString("narrator"))
          .append(' ').append(part.optString("source_as_recorded")).append(' ').append(part.optString("kind"));
    }
    return out.toString();
  }

  private static String firstLine(String text) {
    if (text == null) return "";
    String t = text.trim();
    int nl = t.indexOf('\n');
    if (nl >= 0) t = t.substring(0, nl).trim();
    if (t.length() > 140) t = t.substring(0, 140).trim() + " …";
    return t;
  }

  private Set<String> riyadFavs() {
    return new HashSet<String>(Store.p(this).getStringSet("ry_fav", new HashSet<String>()));
  }

  private void render(String qs) {
    list.removeAllViews();

    String key = norm(qs.trim());
    final int[] T = Store.theme(this);
    Set<String> ryFav = riyadFavs();

    List<Row> matches = new ArrayList<Row>();

    boolean wantV2 = !"riyad".equals(filter);
    boolean wantRiyad = !"nawawi".equals(filter) && !"qudsi".equals(filter) && topic.length() == 0;

    if (wantV2) {
      for (int i = 0; i < v2.length(); i++) {
        JSONObject o = v2.optJSONObject(i);
        if (o == null) continue;
        String kind = o.optString("kind");
        if ("nawawi".equals(filter) && !"nawawi".equals(kind)) continue;
        if ("qudsi".equals(filter) && !"qudsi".equals(kind) && !"nabawi".equals(kind)) continue;
        if ("fav".equals(filter) && !Store.isFav(this, o.optString("id"))) continue;
        if (topic.length() > 0) {
          JSONArray tps = o.optJSONArray("topics");
          boolean ok = false;
          if (tps != null) for (int k = 0; k < tps.length(); k++) if (topic.equals(tps.optString(k))) ok = true;
          if (!ok) continue;
        }
        if (key.length() > 0) {
          String searchable = o.optString("text") + " " + o.optString("takhrij") + " " + o.optString("narrator")
              + " " + o.optString("note") + " " + arrayText(o.optJSONArray("topics"))
              + " " + gradeSearchText(o) + " " + partsSearchText(o)
              + " " + arrayText(o.optJSONArray("grade_scope"));
          if (!norm(searchable).contains(key)) continue;
        }
        Row r = new Row();
        r.isRiyad = false;
        r.id = o.optString("id");
        r.kind = kind;
        r.num = o.optInt("num");
        r.text = o.optString("text");
        r.narrator = o.optString("narrator");
        matches.add(r);
      }
    }

    if (wantRiyad) {
      for (int i = 0; i < riyadBooks.length(); i++) {
        JSONObject bk = riyadBooks.optJSONObject(i);
        if (bk == null) continue;
        JSONArray items = bk.optJSONArray("items");
        if (items == null) continue;
        final int bookNo = bk.optInt("n");
        final String bookTitle = bk.optString("title");
        for (int k = 0; k < items.length(); k++) {
          JSONArray it = items.optJSONArray(k);
          if (it == null) continue;
          final int num = it.optInt(0);
          final String text = it.optString(1);
          if ("fav".equals(filter) && !ryFav.contains(bookNo + ":" + num)) continue;
          if (key.length() > 0 && !norm(text + " " + bookTitle).contains(key)) continue;
          Row r = new Row();
          r.isRiyad = true;
          r.num = num;
          r.text = text;
          r.bookNo = bookNo;
          r.bookTitle = bookTitle;
          matches.add(r);
        }
      }
    }

    int shown = 0;
    for (final Row r : matches) {
      if (shown >= shownLimit) break;
      shown++;

      LinearLayout c = new LinearLayout(this);
      c.setOrientation(LinearLayout.VERTICAL);
      c.setBackground(Store.box(Store.cardBg(this), 20, this, Store.dark(this) ? 0xFF394354 : 0xFFE8E5DC, 1));
      c.setElevation(Store.dp(this, 1));
      int p = Store.dp(this, 16);
      c.setPadding(p, p, p, p);
      LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
      lp.setMargins(Store.dp(this, 16), Store.dp(this, 9), Store.dp(this, 16), 0);

      String badge = r.isRiyad ? HadithCollectionPresentation.riyadBadge()
          : HadithCollectionPresentation.recordLabel(r.kind);
      boolean fav = r.isRiyad ? ryFav.contains(r.bookNo + ":" + r.num) : Store.isFav(this, r.id);
      String sub = r.isRiyad ? r.bookTitle
          : (r.narrator.length() > 0 ? "الراوي: " + r.narrator : "");

      LinearLayout headRow = new LinearLayout(this);
      headRow.setOrientation(LinearLayout.HORIZONTAL);
      headRow.setGravity(Gravity.CENTER_VERTICAL);
      TextView badgeTv = Ui.tv(this, String.valueOf(r.num), 14, Store.dark(this) ? T[2] : T[1], true);
      badgeTv.setGravity(Gravity.CENTER);
      badgeTv.setBackground(Store.box(Store.dark(this) ? 0x22394A6B : 0x12000000, 24, this, 0, 0));
      int bsz = Store.dp(this, 34);
      headRow.addView(badgeTv, new LinearLayout.LayoutParams(bsz, bsz));
      LinearLayout titles = new LinearLayout(this);
      titles.setOrientation(LinearLayout.VERTICAL);
      titles.addView(Ui.tv(this, badge + (fav ? "  ★" : ""), 13, Store.dark(this) ? T[2] : T[1], true));
      if (sub.length() > 0) titles.addView(Ui.tv(this, sub, 12, Color.GRAY, false));
      LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(0, -2, 1f);
      tlp.leftMargin = Store.dp(this, 10);
      headRow.addView(titles, tlp);
      c.addView(headRow);

      TextView t = Ui.tv(this, firstLine(r.text), 17, Store.tx(this), false);
      t.setLineSpacing(0, 1.3f);
      t.setMaxLines(3);
      t.setEllipsize(TextUtils.TruncateAt.END);
      c.addView(t);

      if (r.isRiyad) {
        final int fb = r.bookNo;
        final int fh = r.num;
        c.setOnClickListener(v -> {
          Store.p(this).edit().putString("ry_last", fb + ":" + fh).apply();
          Intent it = new Intent(this, RiyadReadActivity.class);
          it.putExtra("b", fb);
          it.putExtra("h", fh);
          startActivity(it);
        });
      } else {
        final String id = r.id;
        final String kind = r.kind;
        c.setOnClickListener(v -> {
          Store.p(this).edit().putString("hlast" + ("qudsi".equals(kind) || "nabawi".equals(kind) ? "q" : "n"), id).apply();
          Intent it = new Intent(this, HadithDetailActivity.class);
          it.putExtra("id", id);
          startActivity(it);
        });
      }
      t.setOnClickListener(v -> c.performClick());

      list.addView(c, lp);
    }

    if (matches.isEmpty()) {
      list.addView(Ui.tv(this, "لا نتائج", 15, Color.GRAY, false));
    } else if (matches.size() > shown) {
      final int rest = matches.size() - shown;
      Button more = Ui.btn(this, "عرض المزيد (" + rest + " متبقية)", Store.theme(this)[1], Color.WHITE);
      LinearLayout.LayoutParams mp = (LinearLayout.LayoutParams) more.getLayoutParams();
      mp.setMargins(Store.dp(this, 14), Store.dp(this, 10), Store.dp(this, 14), 0);
      final String q = qs;
      more.setOnClickListener(v -> { shownLimit += LIMIT_STEP; render(q); });
      list.addView(more, mp);
    }

    list.addView(new View(this), new LinearLayout.LayoutParams(-1, Store.dp(this, 24)));
  }
}
