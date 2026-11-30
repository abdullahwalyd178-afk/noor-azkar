package com.abdullah.unlockpic;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

/**
 * "اسأل الإسلام": the user writes a question and the screen shows the closest azkar and hadith
 * passages the app already ships, with their source. No network, no model, no generated fatwa:
 * when nothing matches it says so instead of inventing an answer.
 */
public class AskActivity extends Activity {
  private static final int MAX_RESULTS = 25;
  private LinearLayout results;
  private EditText question;
  private boolean built;
  private String[] norm, label, body, source, id, cat;
  private int[] kind; // 0 = hadith, 1 = zekr

  protected void onCreate(Bundle b) {
    super.onCreate(b);
    LinearLayout root = Ui.page(this, "اسأل الإسلام", 3);
    LinearLayout about = Ui.card(this, root, "بحث جوه التطبيق");
    about.addView(Ui.tv(this, "بيدور على أقرب أذكار وأحاديث موجودة جوه التطبيق وبيعرضها بنصها ومصدرها. مفيش فتاوى ولا إجابات مولّدة، ولو ملقاش حاجة هيقولك.", 14, Store.tx2(this), false));
    final EditText q = new EditText(this);
    question = q;
    q.setHint("اكتب سؤالك… مثال: النية في العمل");
    q.setTextSize(15 * Store.fs(this));
    q.setMinLines(2);
    q.setGravity(Gravity.TOP | Gravity.RIGHT);
    q.setPadding(Store.dp(this, 15), Store.dp(this, 12), Store.dp(this, 15), Store.dp(this, 12));
    q.setBackground(Store.box(Store.cardBg(this), 15, this, Store.dark(this) ? 0xFF394354 : 0xFFE8E5DC, 1));
    LinearLayout.LayoutParams ql = new LinearLayout.LayoutParams(-1, -2);
    ql.setMargins(Store.dp(this, 14), Store.dp(this, 10), Store.dp(this, 14), 0);
    root.addView(q, ql);
    Button go = Ui.btn(this, "ابحث", Store.theme(this)[1], Color.WHITE);
    LinearLayout.LayoutParams gl = new LinearLayout.LayoutParams(-1, Store.dp(this, 46));
    gl.setMargins(Store.dp(this, 14), Store.dp(this, 8), Store.dp(this, 14), 0);
    root.addView(go, gl);
    results = new LinearLayout(this);
    results.setOrientation(LinearLayout.VERTICAL);
    fatwaCard(root);
    root.addView(results);
    go.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { run(q.getText().toString()); } });
    q.setOnEditorActionListener(new TextView.OnEditorActionListener() {
      public boolean onEditorAction(TextView v, int actionId, android.view.KeyEvent e) {
        if (actionId == EditorInfo.IME_ACTION_SEARCH) { run(q.getText().toString()); return true; }
        return false;
      }
    });
    Ui.tint(root, this);
    results.addView(Ui.tv(this, "اكتب كلمتين عن اللي بتدور عليه.", 14, Color.GRAY, false));
  }

  /** Official fatwa search in the browser: the answer comes from the site, never from this app. */
  private void fatwaCard(LinearLayout root) {
    LinearLayout card = Ui.card(this, root, "فتوى من موقع رسمي");
    card.addView(Ui.tv(this, "التطبيق مابيفتيش ومابيلخصش ومابيعدّلش كلامهم: بيفتح لك البحث في الموقع الرسمي بسؤالك، والإجابة من الموقع نفسه.", 14, Store.tx2(this), false));
    Button dar = Ui.btn(this, "دار الإفتاء المصرية", Store.theme(this)[1], Color.WHITE);
    dar.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { openFatwa(FatwaLinks.darAlifta(question.getText().toString())); } });
    LinearLayout.LayoutParams dl = new LinearLayout.LayoutParams(-1, Store.dp(this, 46));
    dl.topMargin = Store.dp(this, 8);
    card.addView(dar, dl);
    Button iw = Ui.btn(this, "إسلام ويب", Store.theme(this)[0], Color.WHITE);
    iw.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { openFatwa(FatwaLinks.islamweb(question.getText().toString())); } });
    LinearLayout.LayoutParams il = new LinearLayout.LayoutParams(-1, Store.dp(this, 46));
    il.topMargin = Store.dp(this, 6);
    card.addView(iw, il);
    card.addView(Ui.tv(this, "في دار الإفتاء سؤالك بيتكتب لوحده في خانة البحث، ولو النتايج مظهرتش اضغط بحث في الصفحة.", 12, Store.tx2(this), false));
  }

  private void openFatwa(String url) {
    try {
      startActivity(new Intent(Intent.ACTION_VIEW, android.net.Uri.parse(url)));
    } catch (Exception e) {
      Toast.makeText(this, "مفيش متصفح متاح على الجهاز", Toast.LENGTH_LONG).show();
    }
  }

  private void run(String question) {
    build();
    String[] toks = AskSearch.tokens(question);
    results.removeAllViews();
    if (toks.length == 0) {
      results.addView(Ui.tv(this, "اكتب على الأقل كلمة من ٣ حروف عن اللي بتدور عليه.", 14, Color.GRAY, false));
      return;
    }
    int[] ord = AskSearch.order(norm, toks);
    if (ord.length == 0) {
      results.addView(Ui.tv(this, "مفيش نص جوه التطبيق فيه الكلمات دي. جرّب كلمة أقصر أو أشهر (مثال: الصلاة، النية، الغيبة، الوالدين).", 14, Color.GRAY, false));
      return;
    }
    results.addView(Ui.tv(this, "لقيت " + ord.length + " نص" + (ord.length > MAX_RESULTS ? " — بأول " + MAX_RESULTS : ""), 13, Store.tx2(this), true));
    for (int r = 0; r < ord.length && r < MAX_RESULTS; r++) add(ord[r]);
  }

  private void add(final int i) {
    LinearLayout c = new LinearLayout(this);
    c.setOrientation(LinearLayout.VERTICAL);
    c.setBackground(Store.box(Store.cardBg(this), 20, this, Store.dark(this) ? 0xFF394354 : 0xFFE8E5DC, 1));
    c.setElevation(Store.dp(this, 1));
    int p = Store.dp(this, 16);
    c.setPadding(p, p, p, p);
    LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
    lp.setMargins(Store.dp(this, 16), Store.dp(this, 8), Store.dp(this, 16), 0);
    c.addView(Ui.tv(this, label[i], 14, Store.dark(this) ? Store.theme(this)[2] : Store.theme(this)[1], true));
    TextView t = Ui.tv(this, body[i], 16, Store.tx(this), false);
    t.setMaxLines(5);
    t.setEllipsize(TextUtils.TruncateAt.END);
    t.setLineSpacing(0, 1.3f);
    c.addView(t);
    if (source[i] != null && source[i].length() > 0) c.addView(Ui.tv(this, "المصدر: " + source[i], 12, Store.tx2(this), false));
    View.OnClickListener open = new View.OnClickListener() {
      public void onClick(View v) {
        if (kind[i] == 0) {
          startActivity(new Intent(AskActivity.this, HadithDetailActivity.class).putExtra("id", id[i]));
        } else {
          Intent it = new Intent(AskActivity.this, ZekrActivity.class);
          it.putExtra("cat", cat[i]);
          it.putExtra("ev", false);
          it.putExtra("zid", id[i]);
          startActivity(it);
        }
      }
    };
    c.setOnClickListener(open);
    t.setOnClickListener(open);
    results.addView(c, lp);
  }

  /** Loads the bundled text once and keeps the normalized copy used for matching. */
  private void build() {
    if (built) return;
    built = true;
    List<String> n = new ArrayList<String>(), lb = new ArrayList<String>(), bd = new ArrayList<String>(),
        sc = new ArrayList<String>(), idl = new ArrayList<String>(), cl = new ArrayList<String>();
    List<Integer> kd = new ArrayList<Integer>();
    try {
      JSONArray H = new JSONArray(Store.asset(this, "hadith_v2.json"));
      for (int i = 0; i < H.length(); i++) {
        JSONObject o = H.optJSONObject(i);
        if (o == null) continue;
        String k = o.optString("kind");
        String name = k.equals("nawawi") ? "حديث نووي " : (k.equals("qudsi") ? "حديث قدسي " : "حديث نبوي ");
        JSONArray tp = o.optJSONArray("topics");
        StringBuilder topics = new StringBuilder();
        if (tp != null) for (int j = 0; j < tp.length(); j++) topics.append(tp.optString(j)).append(' ');
        n.add(AskSearch.norm(o.optString("text") + " " + o.optString("narrator") + " " + topics + " " + o.optString("takhrij")));
        lb.add(name + o.optInt("num"));
        bd.add(o.optString("text"));
        sc.add(o.optString("takhrij"));
        idl.add(o.optString("id"));
        cl.add("");
        kd.add(Integer.valueOf(0));
      }
    } catch (Exception e) { }
    try {
      JSONObject A = new JSONObject(Store.asset(this, "azkar_v2.json"));
      JSONArray Z = A.getJSONArray("items");
      JSONObject cats = A.optJSONObject("cats");
      for (int i = 0; i < Z.length(); i++) {
        JSONObject o = Z.optJSONObject(i);
        if (o == null) continue;
        String c0 = o.optString("cat");
        String cname = cats == null ? c0 : cats.optString(c0, c0);
        String ev = o.optString("ev");
        n.add(AskSearch.norm(o.optString("text") + " " + ev + " " + cname));
        lb.add("ذكر — " + cname);
        bd.add(o.optString("text"));
        sc.add("");
        idl.add(o.optString("id"));
        cl.add(c0);
        kd.add(Integer.valueOf(1));
      }
    } catch (Exception e) { }
    int size = n.size();
    norm = n.toArray(new String[size]);
    label = lb.toArray(new String[size]);
    body = bd.toArray(new String[size]);
    source = sc.toArray(new String[size]);
    id = idl.toArray(new String[size]);
    cat = cl.toArray(new String[size]);
    kind = new int[size];
    for (int i = 0; i < size; i++) kind[i] = kd.get(i).intValue();
  }
}

