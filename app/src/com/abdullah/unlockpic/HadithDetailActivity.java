package com.abdullah.unlockpic;

import android.app.Activity;
import android.content.*;
import android.graphics.*;
import android.os.Bundle;
import android.view.*;
import android.widget.*;

import org.json.*;

public class HadithDetailActivity extends Activity {

  protected void onCreate(Bundle b) {
    super.onCreate(b);

    String id = getIntent().getStringExtra("id");

    JSONObject o = null;

    try { JSONArray a = new JSONArray(Store.asset(this, "hadith_v2.json")); for (int i = 0; i < a.length(); i++) if
(id.equals(a.getJSONObject(i).optString("id"))) o = a.getJSONObject(i); } catch (Exception e) {}

    final int[] T = Store.theme(this);

    boolean dk = Store.dark(this);

    if (o == null) { Ui.page(this, "حديث", -1).addView(Ui.tv(this, "تعذر التحميل", 16, Color.RED, false)); return; }

    final String kind = o.optString("kind");
    if ("nawawi".equals(kind) || "qudsi".equals(kind)) {
      startActivity(new Intent(this, HadithReaderActivity.class).putExtra("id", o.optString("id")));
      finish();
      return;
    }

    final String srcName = HadithCollectionPresentation.detailSourceName(kind);

    final String hid = o.optString("id");

    LinearLayout root = Ui.page(this, "الحديث " + o.optInt("num") + " - " + srcName, -1);

    LinearLayout c = Ui.card(this, root, null);

    if (o.optString("narrator").length() > 0) c.addView(Ui.tv(this, "الراوي: " + o.optString("narrator"), 14, Color.GRAY, true));

    TextView t = Ui.tv(this, o.optString("text"), 22, Store.tx(this), false); t.setLineSpacing(0, 1.5f);

    t.setPadding(0, Store.dp(this, 8), 0, Store.dp(this, 8));

    t.setTextIsSelectable(true);

    c.addView(t);

    if (o.optString("takhrij").length() > 0) c.addView(Ui.tv(this, "التخريج (كما في المصدر المنشور): " + o.optString("takhrij"), 14, Color.DKGRAY, false));

    // المعنى: from the bundled sharh asset when the entry exists, verbatim and
    // attributed; otherwise an honest "not attached yet" line. Nothing here is
    // written by the app itself. Each Nawawi entry carries two sharhs, shown
    // as two labelled sections (Ibn Uthaymeen first, then the sharh attributed
    // to Ibn Daqiq al-Eid); a collection with no entry shows the missing note.
    String sharhCollection = HadithSharah.collectionForKind(kind);
    String sharhJson = Store.asset(this, HadithSharah.ASSET);
    LinearLayout m = Ui.card(this, root, "المعنى");
    boolean anySharah = false;
    if (sharhCollection.length() > 0) {
      String t1 = HadithSharah.lookupSharah(sharhJson, sharhCollection, o.optInt("num"), HadithSharah.SHARH_UTHAYMEEN);
      if (t1.length() > 0) {
        anySharah = true;
        m.addView(Ui.tv(this, "شرح ابن عثيمين (ت 1421هـ)", 15, Store.tx(this), true));
        TextView mt1 = Ui.tv(this, t1, 16, Store.tx(this), false);
        mt1.setLineSpacing(0, 1.4f);
        mt1.setTextIsSelectable(true);
        m.addView(mt1);
        String src1 = HadithSharah.sourceOfSharah(sharhJson, sharhCollection, o.optInt("num"), HadithSharah.SHARH_UTHAYMEEN);
        if (src1.length() > 0) m.addView(Ui.tv(this, "المصدر: " + src1, 12, Color.GRAY, false));
        if (HadithSharah.isExcerptSharah(sharhJson, sharhCollection, o.optInt("num"), HadithSharah.SHARH_UTHAYMEEN)) {
          m.addView(Ui.tv(this, "مقتطف من الشرح — النص الكامل في المصدر.", 12, Color.GRAY, false));
        }
      }
      String t2 = HadithSharah.lookupSharah(sharhJson, sharhCollection, o.optInt("num"), HadithSharah.SHARH_IBN_DAQIQ);
      if (t2.length() > 0) {
        anySharah = true;
        m.addView(Ui.tv(this, "شرح المنسوب إلى ابن دقيق العيد (ت 702هـ)", 15, Store.tx(this), true));
        TextView mt2 = Ui.tv(this, t2, 16, Store.tx(this), false);
        mt2.setLineSpacing(0, 1.4f);
        mt2.setTextIsSelectable(true);
        m.addView(mt2);
        String src2 = HadithSharah.sourceOfSharah(sharhJson, sharhCollection, o.optInt("num"), HadithSharah.SHARH_IBN_DAQIQ);
        if (src2.length() > 0) m.addView(Ui.tv(this, "المصدر: " + src2, 12, Color.GRAY, false));
        if (HadithSharah.isExcerptSharah(sharhJson, sharhCollection, o.optInt("num"), HadithSharah.SHARH_IBN_DAQIQ)) {
          m.addView(Ui.tv(this, "مقتطف من الشرح — النص الكامل في المصدر.", 12, Color.GRAY, false));
        }
      }
    }
    if (!anySharah) {
      m.addView(Ui.tv(this, HadithSharah.missingNote(sharhCollection), 14, Color.GRAY, false));
    }

    String stt = o.optString("status");

    String sl = stt.equals("verified") ? "موثّق" : stt.equals("disputed") ? "فيه خلاف أو تضعيف: يحتاج مراجعة" : stt.equals("unverified") ? "غير موثّق: لا تعتمد عليه" : "مطابقة آلية للأحكام، لم يراجعه عالم بعد";

    c.addView(Ui.tv(this, "حالة التوثيق: " + sl, 12, stt.equals("verified") ? Color.GRAY : 0xFFC0392B, true));

    JSONArray parts = o.optJSONArray("parts");

    if (parts != null && parts.length() > 1) {
      LinearLayout pc = Ui.card(this, root, "هذا السجل يجمع روايات");
      for (int k = 0; k < parts.length(); k++) { JSONObject pp = parts.optJSONObject(k); if (pp != null) pc.addView(Ui.tv(this, pp.optString("label") + ") " +
pp.optString("narrator") + " - " + pp.optString("kind") + " - " + pp.optString("source_as_recorded"), 13, Color.DKGRAY, false)); }
    }

    if (o.optString("note").length() > 0) {
      LinearLayout n = Ui.card(this, root, "تنبيه");
      n.setBackground(Store.box(dk ? 0xFF3A3220 : 0xFFFFF4D1, 16, this, T[2], 1));
      n.addView(Ui.tv(this, o.optString("note"), 15, Color.DKGRAY, false));
    }

    if (o.optBoolean("weak")) {
      LinearLayout wn = Ui.card(this, root, null);
      wn.addView(Ui.tv(this, "⚠ بين الأحكام المعروضة تضعيف من بعض المحدثين لطريق أو لفظ؛ اقرأ كل حكم مع مصدره ولا تعتمد حكمًا واحدًا.", 13, 0xFFC0392B, true));
    }

    LinearLayout g = Ui.card(this, root, "أحكام العلماء والمصادر");

    JSONArray gr = o.optJSONArray("grades");

    StringBuilder gs = new StringBuilder();

    if (gr == null || gr.length() == 0) g.addView(Ui.tv(this, "⚠ لم يُتحقق من مصدر وحكم هذا الحديث آليًا. لا تعتمد عليه قبل مراجعته.", 14, 0xFFC0392B, true));

    else {
      for (int k = 0; k < gr.length(); k++) {
        JSONObject e = gr.optJSONObject(k);
        String line = "• " + e.optString("who") + " — " + e.optString("src") + (e.optString("page").length() > 0 ? " (" + e.optString("page") + ")" : "") + ": "
 + e.optString("grade");
        JSONArray gsc = o.optJSONArray("grade_scope");
        if (gsc != null && k < gsc.length() && !gsc.optString(k).equals("غير محدد")) line += "  [" + gsc.optString(k) + "]";
        g.addView(Ui.tv(this, line, 14, Color.DKGRAY, false));
        gs.append(line).append('\n');
      }

      g.addView(Ui.tv(this, "المصدر: الدرر السنية (dorar.net) بمطابقة آلية لبداية اللفظ؛ قد تعود الأحكام إلى ألفاظ أو طرق مختلفة، فراجع المصدر قبل الاعتماد.",
 11, Color.GRAY, false));
    }

    final String share = o.optString("text") + "\n\n" + (o.optString("takhrij").length() > 0 ? o.optString("takhrij") + "\n" : "") + "المصدر: " + srcName + " - الحديث " + o.optInt("num") + "\n" + gs;

    final String imgText = o.optString("text");

    final String imgFoot = srcName + " - الحديث " + o.optInt("num");

    Button si = Ui.btn(this, "مشاركة كصورة", T[1], Color.WHITE);

    si.setOnClickListener(v -> Ui.shareImage(this, imgText, imgFoot));

    LinearLayout.LayoutParams sip = new LinearLayout.LayoutParams(-1, Store.dp(this, 48)); sip.setMargins(Store.dp(this, 14), Store.dp(this, 10), Store.dp(this,
 14), 0);

    root.addView(si, sip);

    LinearLayout bar = new LinearLayout(this);

    Button cp = Ui.btn(this, "نسخ", T[1], Color.WHITE), sh = Ui.btn(this, "مشاركة", T[1], Color.WHITE);

    final Button fv = Ui.btn(this, Store.isFav(this, hid) ? "★ في المفضلة" : "☆ للمفضلة", T[2], T[0]);

    cp.setOnClickListener(v -> { ((ClipboardManager) getSystemService(CLIPBOARD_SERVICE)).setPrimaryClip(ClipData.newPlainText("hadith", share));
Toast.makeText(this, "تم النسخ مع المصدر", Toast.LENGTH_SHORT).show(); });

    sh.setOnClickListener(v -> { Intent i = new Intent(Intent.ACTION_SEND); i.setType("text/plain"); i.putExtra(Intent.EXTRA_TEXT, share);
startActivity(Intent.createChooser(i, "مشاركة")); });

    fv.setOnClickListener(v -> { Store.toggleFav(this, hid); fv.setText(Store.isFav(this, hid) ? "★ في المفضلة" : "☆ للمفضلة"); });

    LinearLayout.LayoutParams bp = new LinearLayout.LayoutParams(0, Store.dp(this, 48), 1f); bp.setMargins(Store.dp(this, 14), Store.dp(this, 10),
Store.dp(this, 14), 0);

    bar.addView(cp, bp); bar.addView(sh, bp);

    root.addView(bar);

    LinearLayout.LayoutParams fp = new LinearLayout.LayoutParams(-1, Store.dp(this, 48)); fp.setMargins(Store.dp(this, 14), Store.dp(this, 10), Store.dp(this,
 14), 0);

    root.addView(fv, fp);

    final Button nb = Ui.btn(this, HadithBar.note(this, hid).length() > 0 ? "✎ ملاحظتي (تعديل)" : "✎ اكتب ملاحظة", T[1], Color.WHITE);
    nb.setOnClickListener(v -> HadithBar.editNote(this, hid, () -> nb.setText(HadithBar.note(this, hid).length() > 0 ? "✎ ملاحظتي (تعديل)" : "✎ اكتب ملاحظة")));
    root.addView(nb, fp);
    String mine = HadithBar.note(this, hid);
    if (mine.length() > 0) {
      LinearLayout nc = Ui.card(this, root, "ملاحظتي");
      nc.addView(Ui.tv(this, mine, 15, Store.tx(this), false));
    }

    LinearLayout step = new LinearLayout(this);
    final int curNum = o.optInt("num");
    final String pre = hid.replaceAll("[0-9]+$", "");
    Button pv = Ui.btn(this, "السابق", T[2], T[0]), nx = Ui.btn(this, "التالي", T[2], T[0]);
    pv.setOnClickListener(v -> startActivity(new Intent(this, HadithDetailActivity.class).putExtra("id", pre + (curNum - 1))));
    nx.setOnClickListener(v -> startActivity(new Intent(this, HadithDetailActivity.class).putExtra("id", pre + (curNum + 1))));
    step.addView(pv, bp);
    step.addView(nx, bp);
    root.addView(step);

    root.addView(new View(this), new LinearLayout.LayoutParams(-1, Store.dp(this, 24)));
    try { HadithBar.attach(this, (LinearLayout) ((View) root.getParent()).getParent()); } catch (Exception ignored) { }

  }

}
