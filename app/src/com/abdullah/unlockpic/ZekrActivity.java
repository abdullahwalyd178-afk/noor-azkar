package com.abdullah.unlockpic;
import android.app.Activity;
import android.content.*;
import android.graphics.*;
import android.os.Bundle;
import android.view.*;
import android.widget.*;
import org.json.*;
import java.util.*;
public class ZekrActivity extends Activity {
  private int total, left;
  private TextView prog;
  private LinearLayout root;
  private final List<View> cards = new ArrayList<View>();
  private View target;
  protected void onCreate(Bundle b) {
    super.onCreate(b);
    final String requestedCat = getIntent().getStringExtra("cat");
    if (requestedCat == null || requestedCat.trim().isEmpty()) {
      Toast.makeText(this, "تعذر تحديد قسم الأذكار", Toast.LENGTH_LONG).show();
      finish();
      return;
    }
    final String cat = requestedCat;
    final boolean ev = getIntent().getBooleanExtra("ev", false) && "me".equals(cat);
    final String zid = getIntent().getStringExtra("zid");
    String title = "";
    JSONArray items = new JSONArray();
    boolean loadFailed = false;
    try {
      JSONObject db = new JSONObject(Store.asset(this, "azkar_v2.json"));
      JSONObject categories = db.getJSONObject("cats");
      if (!categories.has(cat)) {
        Toast.makeText(this, "قسم الأذكار غير موجود", Toast.LENGTH_LONG).show();
        finish();
        return;
      }
      title = categories.optString(cat, "الأذكار");
      JSONArray all = db.getJSONArray("items");
      for (int i = 0; i < all.length(); i++) {
        JSONObject item = all.getJSONObject(i);
        if (!cat.equals(item.optString("cat"))) continue;
        if (item.optString("duplicate_of").length() > 0) continue;
        String eveningPolicy = item.optString("evening_policy");
        if (!AzkarDisplayPolicy.shouldDisplay(cat, eveningPolicy, ev)) continue;
        items.put(item);
      }
    } catch (Exception e) {
      loadFailed = true;
    }
    if (loadFailed) {
      root = Ui.page(this, "تعذر تحميل الأذكار", -1);
      root.addView(Ui.tv(this, "تعذر قراءة بيانات الأذكار. أعد فتح الصفحة أو حدّث التطبيق.", 15, Store.tx(this), false));
      Ui.tint(root, this);
      return;
    }
    if (cat.equals("me")) title = ev ? "🌙 أذكار المساء" : "☀ أذكار الصباح";
    final int[] T = Store.theme(this);
    root = Ui.page(this, title, -1);
    LinearLayout progressCard = Ui.card(this, root, "تقدم الورد");
    prog = Ui.tv(this, "", 15, Store.tx(this), true);
    progressCard.addView(prog);
    total = items.length(); left = total;
    boolean dk = Store.dark(this);
    for (int i = 0; i < items.length(); i++) {
      final JSONObject o = items.optJSONObject(i);
      final String key = o.optString("id") + (ev ? "e" : "m");
      String txt = AzkarDisplayPolicy.displayText(
          o.optString("text"), o.isNull("ev") ? null : o.optString("ev"), ev);
      final int cnt = Math.max(1, o.optInt("count", 1));
      final LinearLayout c = new LinearLayout(this);
      c.setOrientation(LinearLayout.VERTICAL);
      c.setBackground(Store.box(Store.cardBg(this), 20, this,
          dk ? 0xFF394354 : 0xFFE8E5DC, 1));
      c.setElevation(Store.dp(this, 2));
      int p = Store.dp(this, 18); c.setPadding(p, p, p, p);
      LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
      lp.setMargins(Store.dp(this, 14), Store.dp(this, 10), Store.dp(this, 14), 0);
      TextView t = Ui.tv(this, txt, 21, Store.tx(this), false);
      t.setLineSpacing(Store.dp(this, 3), 1.4f);
      t.setTextIsSelectable(true);
      c.addView(t);
      final String favId = "zekr:" + o.optString("id");
      final Button fav = Ui.btn(this, Store.isFav(this, favId) ? "★ محفوظ" : "☆ حفظ الذكر", Store.theme(this)[2], Store.theme(this)[0]);
      fav.setOnClickListener(v -> {
        Store.toggleFav(this, favId);
        fav.setText(Store.isFav(this, favId) ? "★ محفوظ" : "☆ حفظ الذكر");
      });
      c.addView(fav);
      TextView meta = Ui.tv(this, "العدد: " + cnt + (cnt == 1 ? " مرة (أو كما في النص)" : " مرات") + (o.optBoolean("quran") ? "  •  من القرآن الكريم" : ""), 12, Store.tx2(this), false);
      meta.setPadding(0, Store.dp(this, 6), 0, 0);
      c.addView(meta);
      String auditStatus = o.optString("status", "needs_review");
      String auditLabel;
      int auditColor;
      if ("verified".equals(auditStatus)) {
        auditLabel = o.optBoolean("quran") || o.optString("quran_ref").length() > 0
            ? "مطابقة نصية مع المصحف؛ لا تعني توثيق فضل أو عدد التكرار."
            : "مطابقة آلية أولية؛ لا تعني مراجعة علمية.";
        auditColor = 0xFF2E7D32;
      } else if ("disputed".equals(auditStatus)) {
        auditLabel = "فيه خلاف أو تضعيف مسجل في بعض الطرق أو الألفاظ؛ راجع الأحكام.";
        auditColor = 0xFFC0392B;
      } else if ("unverified".equals(auditStatus)) {
        auditLabel = "غير موثّق؛ لا يُعرض على أنه حديث ثابت.";
        auditColor = 0xFFC0392B;
      } else {
        auditLabel = "يحتاج مراجعة بشرية للمصدر واللفظ والسياق.";
        auditColor = 0xFFB26A00;
      }
      TextView auditBadge = Ui.tv(this, "حالة المراجعة: " + auditLabel, 12, auditColor, true);
      auditBadge.setPadding(0, Store.dp(this, 6), 0, 0);
      c.addView(auditBadge);
      String eveningPolicy = o.optString("evening_policy");
      if (ev && cat.equals("me") && AzkarDisplayPolicy.needsEveningCaution(eveningPolicy)) {
        if ("pending".equals(eveningPolicy)) {
          c.addView(Ui.tv(this, "تنبيه: صلاحية عرض نفس صيغة الصباح مساءً لم تُحسم بعد؛ النص معروض مؤقتًا للمراجعة.", 11, 0xFFB26A00, true));
        } else {
          c.addView(Ui.tv(this, "تنبيه: صيغة المساء مسجلة لكنها تحتاج مراجعة خاصة للمصدر واللفظ.", 11, 0xFFB26A00, true));
        }
      } else if ("daily_general".equals(eveningPolicy)) {
        c.addView(Ui.tv(this, "ذكر عام خلال اليوم، وليس مخصوصًا بوقت الصباح أو المساء.", 11, Color.GRAY, false));
      } else if ("morning_only".equals(eveningPolicy)) {
        c.addView(Ui.tv(this, "ورد في سياق الصباح؛ لا يُدرج ضمن ورد المساء.", 11, Color.GRAY, false));
      }
      TextView cn = Ui.tv(this, "عدد التكرار المعروض غير معتمد آليًا من المصدر في هذه النسخة.", 11, Color.GRAY, false); c.addView(cn);
      if (o.optString("status").equals("unverified") && !o.optBoolean("quran") && o.optString("quran_ref").length() == 0) c.addView(Ui.tv(this, "حالة التوثيق: غير موثّق", 11, 0xFFC0392B, true));
      if (o.optBoolean("weak")) {
        TextView w = Ui.tv(this, "⚠ بعض المحدثين ضعّفوا هذا الذكر أو بعض ألفاظه/طرقه (راجع الأحكام أدناه) - ذُكر هنا للتوثيق ولا نجزم بثبوته بهذا اللفظ.", 12, 0xFFC0392B, true);
        w.setPadding(0, Store.dp(this, 6), 0, 0); c.addView(w);
      }
      // sources (collapsed)
      final JSONArray gr = o.optJSONArray("grades");
      if (gr != null && gr.length() > 0) {
        final TextView st = Ui.tv(this, "المصدر والحكم ▾", 13, dk ? T[2] : T[1], true);
        st.setPadding(0, Store.dp(this, 6), 0, 0);
        final LinearLayout box = new LinearLayout(this); box.setOrientation(LinearLayout.VERTICAL); box.setVisibility(View.GONE);
        for (int k = 0; k < gr.length(); k++) {
          JSONObject g = gr.optJSONObject(k);
          box.addView(Ui.tv(this, "• " + g.optString("who") + " — " + g.optString("src") + (g.optString("page").length() > 0 ? " (" + g.optString("page") + ")" : "") + ": " + g.optString("grade"), 12, Color.DKGRAY, false));
        }
        box.addView(Ui.tv(this, "الأحكام من الدرر السنية بمطابقة بداية اللفظ؛ قد تختلف الألفاظ والطرق فيختلف الحكم. العدد مأخوذ من نص الحديث ولم يُتحقق منه آليًا.", 11, Color.GRAY, false));
        st.setOnClickListener(v -> { boolean sh = box.getVisibility() == View.VISIBLE; box.setVisibility(sh ? View.GONE : View.VISIBLE); st.setText(sh ? "المصدر والحكم ▾" : "المصدر والحكم ▴"); });
        c.addView(st); c.addView(box);
      } else if (!o.optBoolean("quran")) {
        c.addView(Ui.tv(this, "⚠ لم يُطابق مصدر آليًا - غير موثّق", 12, 0xFFC0392B, true));
      } else c.addView(Ui.tv(this, "المصدر: القرآن الكريم", 12, Color.GRAY, false));
      if (o.optString("quran_ref").length() > 0) c.addView(Ui.tv(this, "الآية: " + o.optString("quran_ref") + " (سورة:آية)  •  " + o.optString("quran_check"), 11, Color.GRAY, false));
      final Button bn = new Button(this); bn.setAllCaps(false); bn.setTextColor(Color.WHITE);
      LinearLayout.LayoutParams bl = new LinearLayout.LayoutParams(-1, Store.dp(this, 46)); bl.topMargin = Store.dp(this, 10);
      c.addView(bn, bl);
      final int saved = Store.zget(this, key);
      final int[] r = {saved < 0 ? cnt : Math.min(saved, cnt)};
      paint(bn, r[0], cnt, c);
      if (r[0] == 0) left--;
      final int idx = i;
      bn.setOnClickListener(v -> {
        if (r[0] <= 0) return;
        r[0]--; Store.zput(this, key, r[0]);
        paint(bn, r[0], cnt, c);
        if (r[0] == 0) { left--; String zk = "zd|" + Store.today(); Store.p(this).edit().putInt(zk, Store.p(this).getInt(zk, 0) + 1).apply(); upd(); next(idx); }
      });
      cards.add(c);
      if (zid != null && zid.equals(o.optString("id"))) target = c;
      root.addView(c, lp);
    }
    root.addView(new View(this), new LinearLayout.LayoutParams(-1, Store.dp(this, 24)));
    Ui.tint(root, this);
    upd();
    if (target != null) {
      final View tg = target;
      tg.setBackground(Store.box(Store.cardBg(this), 18, this, Store.theme(this)[2], 4));
      tg.post(new Runnable() { public void run() { if (root.getParent() instanceof ScrollView) ((ScrollView) root.getParent()).scrollTo(0, Math.max(0, tg.getTop() - Store.dp(ZekrActivity.this, 8))); } });
    }
  }
  private void paint(Button bn, int r, int cnt, View c) {
    if (r == 0) { bn.setText("✓ تم"); bn.setBackground(Store.box(0xFF2E9E5B, 22, this, 0, 0)); c.setAlpha(0.6f); }
    else { bn.setText(r == cnt ? "اضغط للعد  ×" + cnt : "باقي  ×" + r); bn.setBackground(Store.box(Store.theme(this)[1], 22, this, 0, 0)); c.setAlpha(1f); }
  }
  private void next(int idx) {
    if (idx + 1 >= cards.size()) return;
    final View n = cards.get(idx + 1);
    final ScrollView sv = (ScrollView) root.getParent();
    sv.post(() -> sv.smoothScrollTo(0, n.getTop() - Store.dp(this, 40)));
  }
  private void upd() { prog.setText("تم " + (total - left) + " من " + total + (left == 0 ? "  🎉 تقبل الله" : "") + "  (يُحفظ التقدم لليوم)"); }
}

