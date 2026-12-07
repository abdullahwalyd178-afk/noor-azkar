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
 * The "المعنى" card below the text shows a verbatim, attributed sharh entry from
 * {@code hadith_sharh.json} when one exists for this hadith, and an honest
 * "not attached yet" line otherwise; the app never writes its own explanation.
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

  private TextView chapter;

  private TextView grade;

  private LinearLayout meaningCard;

  private TextView meaningText;

  /** Guards the sharh card against a late worker result for a hadith the reader already left. */
  private int meaningToken;

  private TextView star;

  private EditText query;

  private LinearLayout results;

  private GestureDetector swipe;

  @Override
  protected void onCreate(Bundle b) {
    super.onCreate(b);
    MushafSkin.apply(this);

    load();

    buildUi();

    show();
  }

  private void load() {
    JSONObject doc;

    try {
      doc = Json.object(this, "riyad_v1.json");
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

    all.setBackgroundColor(MushafSkin.PAPER);

    LinearLayout band = new LinearLayout(this);

    band.setOrientation(LinearLayout.VERTICAL);

    band.setBackground(Store.box(MushafSkin.BAND, 0, this, 0, 0));

    band.setPadding(Store.dp(this, 10), Store.dp(this, 10), Store.dp(this, 10), Store.dp(this, 10));

    LinearLayout top = new LinearLayout(this);

    top.setGravity(Gravity.CENTER_VERTICAL);

    top.addView(iconBtn("\u2139", MushafSkin.GOLD2, () -> showInfo()));

    top.addView(iconBtn("\u2315", MushafSkin.GOLD2, () -> {
      if (query != null) query.requestFocus();
    }));

    head = Ui.tv(this, "رياض الصالحين", 18, MushafSkin.GOLD2, true);

    head.setGravity(Gravity.CENTER);

    top.addView(head, new LinearLayout.LayoutParams(0, -2, 1f));

    star = Ui.tv(this, "\u2606", 24, MushafSkin.GOLD2, false);

    star.setPadding(Store.dp(this, 10), 0, Store.dp(this, 10), 0);

    star.setContentDescription("حفظ الحديث");

    star.setOnClickListener(v -> toggleFav());

    top.addView(star);

    band.addView(top);

    all.addView(band);

    query = new EditText(this);

    query.setHint("ادخل كلمة للبحث");

    query.setSingleLine(true);

    query.setTextSize(15 * Store.fs(this));

    query.setTextColor(MushafSkin.INK);

    query.setHintTextColor(MushafSkin.MUTED);

    query.setBackground(Store.box(MushafSkin.CARD, 16, this, MushafSkin.HAIR, 1));

    LinearLayout.LayoutParams ql = new LinearLayout.LayoutParams(-1, -2);

    ql.setMargins(Store.dp(this, 14), Store.dp(this, 10), Store.dp(this, 14), 0);

    all.addView(query, ql);

    scroll = new ScrollView(this);

    scroll.setFillViewport(true);

    final LinearLayout col = new LinearLayout(this);

    col.setOrientation(LinearLayout.VERTICAL);

    col.setPadding(Store.dp(this, 18), Store.dp(this, 12), Store.dp(this, 18), Store.dp(this, 24));

    results = new LinearLayout(this);

    results.setOrientation(LinearLayout.VERTICAL);

    results.setVisibility(View.GONE);

    col.addView(results);

    chapter = Ui.tv(this, "", 16, MushafSkin.GREEN, true);

    chapter.setGravity(Gravity.CENTER);

    chapter.setPadding(0, 0, 0, Store.dp(this, 12));

    col.addView(chapter);

    body = Ui.tv(this, "", fs, hadithColor(), false);

    body.setLineSpacing(0, 1.8f);

    body.setTextIsSelectable(true);

    col.addView(body);

    grade = Ui.tv(this, "", 11, MushafSkin.MUTED, false);

    grade.setPadding(0, Store.dp(this, 14), 0, 0);

    col.addView(grade);

    meaningCard = MushafSkin.card(this, 16);

    meaningCard.setPadding(Store.dp(this, 12), Store.dp(this, 10), Store.dp(this, 12), Store.dp(this, 10));

    TextView meaningTitle = Ui.tv(this, "المعنى", 13, MushafSkin.GREEN, true);

    meaningCard.addView(meaningTitle);

    LinearLayout.LayoutParams mcl = new LinearLayout.LayoutParams(-1, -2);

    mcl.topMargin = Store.dp(this, 14);

    col.addView(meaningCard, mcl);

    meaningText = Ui.tv(this, "", 15, MushafSkin.INK, false);

    meaningText.setLineSpacing(0, 1.5f);

    meaningText.setTextIsSelectable(true);

    meaningCard.addView(meaningText);

    scroll.addView(col);

    all.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1f));

    LinearLayout nav = new LinearLayout(this);

    nav.setGravity(Gravity.CENTER);

    nav.setBackgroundColor(MushafSkin.CARD);

    nav.setPadding(Store.dp(this, 4), Store.dp(this, 6), Store.dp(this, 4), Store.dp(this, 2));

    nav.addView(navBtn("السابق", () -> step(-1)));

    nav.addView(navBtn("التالي", () -> step(1)));

    nav.addView(navBtn("أ\u2212", () -> setFs(fs - 2)));

    nav.addView(navBtn("أ+", () -> setFs(fs + 2)));

    nav.addView(navBtn("رقم", () -> askNumber()));

    all.addView(nav);

    LinearLayout tabs = new LinearLayout(this);

    tabs.setGravity(Gravity.CENTER);

    tabs.setBackgroundColor(MushafSkin.CARD);

    tabs.setPadding(Store.dp(this, 4), Store.dp(this, 4), Store.dp(this, 4), Store.dp(this, 8));

    tabs.addView(tabBtn("\uD83D\uDCD6", "الشرح", () -> showSharah()));

    tabs.addView(tabBtn("\uD83D\uDD24", "المفردات", () -> say("معاني كلمات الحديث (غريب الحديث) مش مضافة للحديث ده.")));

    tabs.addView(tabBtn("\uD83D\uDCA1", "الفوائد", () -> say("مفيش فوائد مستقلة للحديث ده.")));

    tabs.addView(tabBtn("\u2702", "نص", () -> copyText()));

    all.addView(tabs);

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

    query.addTextChangedListener(new android.text.TextWatcher() {
      public void beforeTextChanged(CharSequence c, int a, int b, int d) {}
      public void onTextChanged(CharSequence c, int a, int b, int d) {}
      public void afterTextChanged(android.text.Editable e) {
        search(e.toString());
      }
    });

    setContentView(all);
  }

  /** Our own warm palette for the hadith text (not the other app's colours). */
  private int hadithColor() {
    return 0xFF3A2B12;
  }

  private Button iconBtn(String glyph, int fg, Runnable run) {
    Button b = flatBtn(glyph, fg);

    b.setTextSize(17 * Store.fs(this));

    b.setMinWidth(Store.dp(this, 40));

    b.setOnClickListener(v -> run.run());

    return b;
  }

  private LinearLayout tabBtn(String glyph, String label, Runnable run) {
    LinearLayout t = new LinearLayout(this);

    t.setOrientation(LinearLayout.VERTICAL);

    t.setGravity(Gravity.CENTER);

    TextView g = Ui.tv(this, glyph, 17, MushafSkin.GREEN, false);

    g.setGravity(Gravity.CENTER);

    TextView l = Ui.tv(this, label, 10, MushafSkin.MUTED, false);

    l.setGravity(Gravity.CENTER);

    t.addView(g);

    t.addView(l);

    t.setPadding(0, Store.dp(this, 6), 0, Store.dp(this, 4));

    t.setOnClickListener(v -> run.run());

    t.setLayoutParams(new LinearLayout.LayoutParams(0, -2, 1f));

    return t;
  }

  private void say(String message) {
    new AlertDialog.Builder(this).setMessage(message).setPositiveButton("تمام", null).show();
  }

  /**
   * The attached sharhs for one Riyadh hadith as two labelled sections
   * (Ibn Uthaymeen first, then Dalil al-Falihin), following the same
   * two-section pattern as the Nawawi reader; "" when neither exists.
   */
  private String sharhText(String json, int num) {
    String[][] sh = {{HadithSharah.SHARH_UTHAYMEEN, "شرح ابن عثيمين (ت 1421هـ)"}, {HadithSharah.SHARH_DALIL, "شرح دليل الفالحين لابن علان (ت 1057هـ)"}};
    StringBuilder sb = new StringBuilder();
    for (String[] s : sh) {
      String t = HadithSharah.lookupSharah(json, HadithSharah.COLLECTION_RIYAD, num, s[0]);
      if (t.length() == 0) continue;
      if (sb.length() > 0) sb.append("\n\n");
      sb.append(s[1]).append("\n").append(t);
      String src = HadithSharah.sourceOfSharah(json, HadithSharah.COLLECTION_RIYAD, num, s[0]);
      if (src.length() > 0) sb.append("\n\nالمصدر: ").append(src);
      if (HadithSharah.isExcerptSharah(json, HadithSharah.COLLECTION_RIYAD, num, s[0])) sb.append("\nمقتطف من الشرح — النص الكامل في المصدر.");
    }
    return sb.toString();
  }

  /**
   * The "الشرح" tab: the attached sharh entry with its source, or the honest gap note. Looking it up
   * means scanning the 7.8 MB sharh file, so it runs on a worker thread and the dialog opens with
   * the answer instead of freezing the tap.
   */
  private void showSharah() {
    if (nums.length == 0) return;
    final int want = nums[idx];
    new Thread(new Runnable() {
      public void run() {
        String json = Assets.text(RiyadReadActivity.this, HadithSharah.ASSET);
        String text = sharhText(json, want);
        final String shown = text.length() > 0 ? text : HadithSharah.missingNote(HadithSharah.COLLECTION_RIYAD);
        runOnUiThread(new Runnable() {
          public void run() {
            if (isFinishing() || isDestroyed()) return;
            say(shown);
          }
        });
      }
    }, "riad-sharh-dialog").start();
  }

  private void showInfo() {
    String src = "";

    try {
      JSONObject meta = Json.object(this, "riyad_v1.json").optJSONObject("meta");

      if (meta != null) src = meta.optString("source_repo") + " · ترخيص " + meta.optString("license");
    } catch (Exception ignored) {
      src = "";
    }

    say("النص من مصدر مفتوح: " + src + "\n\nالنص زي ما هو من غير أي تعديل، ومفيش درجات صحة ولا مراجعة شرعية مننا.");
  }

  private void copyText() {
    if (nums.length == 0) return;

    android.content.ClipboardManager cm = (android.content.ClipboardManager) getSystemService(CLIPBOARD_SERVICE);

    if (cm != null) cm.setPrimaryClip(android.content.ClipData.newPlainText("حديث", texts[idx]));

    toast("اتنسخ النص");
  }

  /** Searches the hadiths of this book; the stored text itself is never changed. */
  private void search(String q) {
    if (results == null) return;

    results.removeAllViews();

    if (RiyadSearch.words(q).isEmpty()) {
      results.setVisibility(View.GONE);

      chapter.setVisibility(View.VISIBLE);

      body.setVisibility(View.VISIBLE);

      grade.setVisibility(View.VISIBLE);

      if (meaningCard != null) meaningCard.setVisibility(View.VISIBLE);

      return;
    }

    final java.util.List<Integer> hits = new java.util.ArrayList<Integer>();

    final java.util.List<Integer> scores = new java.util.ArrayList<Integer>();

    for (int k = 0; k < texts.length; k++) {
      int sc = RiyadSearch.score(texts[k], q);

      if (sc > 0) {
        hits.add(k);

        scores.add(sc);
      }
    }

    for (int i = 0; i < hits.size(); i++) {
      for (int j = i + 1; j < hits.size(); j++) {
        if (scores.get(j) > scores.get(i)) {
          int a = hits.get(i);

          hits.set(i, hits.get(j));

          hits.set(j, a);

          int s2 = scores.get(i);

          scores.set(i, scores.get(j));

          scores.set(j, s2);
        }
      }
    }

    results.setVisibility(View.VISIBLE);

    chapter.setVisibility(View.GONE);

    body.setVisibility(View.GONE);

    grade.setVisibility(View.GONE);

    if (meaningCard != null) meaningCard.setVisibility(View.GONE);

    results.addView(Ui.tv(this, hits.isEmpty() ? "مفيش نتيجة في الكتاب ده." : "النتايج: " + hits.size(), 12, Store.tx2(this), false));

    int shown = 0;

    for (final Integer k : hits) {
      if (shown++ == 40) {
        results.addView(Ui.tv(this, "فيه نتايج أكتر. ضيّق البحث.", 11, Store.tx2(this), false));

        break;
      }

      LinearLayout card = Ui.card(this, results, null);

      card.addView(Ui.tv(this, "حديث " + nums[k], 12, Store.tx2(this), true));

      TextView t = Ui.tv(this, texts[k], 14, Store.tx(this), false);

      t.setMaxLines(3);

      t.setLineSpacing(0, 1.4f);

      card.addView(t);

      card.setOnClickListener(v -> {
        idx = k;

        query.setText("");

        show();
      });
    }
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
    Button b = flatBtn(label, MushafSkin.GREEN);

    b.setBackground(Store.box(MushafSkin.MINT, 12, this, 0, 0));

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

    chapter.setText((book == null ? "رياض الصالحين" : book.optString("title")) + " · حديث " + nums[idx]);

    body.setText(texts[idx]);

    grade.setText("\uD83C\uDFF7 المصدر المفتوح مش بيوفّر درجة صحة لهذا الحديث، ومفيش مراجعة شرعية مننا.");

    star.setText(favs().contains(bookNo + ":" + nums[idx]) ? "★" : "☆");

    scroll.scrollTo(0, 0);

    Store.p(this).edit().putString(P_LAST, bookNo + ":" + nums[idx]).apply();

    updateMeaning();
  }

  /**
   * Fills the "المعنى" card: attached sharh with its source, or the gap note. Every step in the book
   * calls this, and each lookup scans the 7.8 MB sharh file, so the scan runs on a worker thread and
   * a later answer for a hadith the reader already left is dropped.
   */
  private void updateMeaning() {
    if (meaningText == null || nums.length == 0) return;
    final int want = nums[idx];
    final int token = ++meaningToken;
    meaningText.setText("جاري التحميل…");
    new Thread(new Runnable() {
      public void run() {
        String json = Assets.text(RiyadReadActivity.this, HadithSharah.ASSET);
        String text = sharhText(json, want);
        final String shown = text.length() > 0 ? text : HadithSharah.missingNote(HadithSharah.COLLECTION_RIYAD);
        runOnUiThread(new Runnable() {
          public void run() {
            if (token != meaningToken || isFinishing() || isDestroyed()) return;
            if (meaningText != null) meaningText.setText(shown);
          }
        });
      }
    }, "riad-sharh-load").start();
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
