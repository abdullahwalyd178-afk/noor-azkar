package com.abdullah.unlockpic;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Color;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import org.json.JSONArray;
import org.json.JSONObject;

/** Introductory Tajweed lessons. The app does not grade or automatically assess a learner's recitation. */
public class TajweedActivity extends Activity {
  private JSONObject document;
  private JSONArray lessons;

  protected void onCreate(Bundle state) {
    super.onCreate(state);
    try {
      document = new JSONObject(Store.asset(this, "tajweed_lessons_v1.json"));
      lessons = document.getJSONArray("lessons");
    } catch (Exception error) {
      LinearLayout failed = Ui.page(this, "تعلم التجويد", -1);
      failed.addView(Ui.tv(this, "تعذّر تحميل دروس التجويد. أعد تثبيت التطبيق أو استخدم نسخة سليمة.", 15, 0xFFC0392B, true));
      Ui.tint(failed, this);
      return;
    }

    String lessonId = getIntent().getStringExtra("lesson");
    if (lessonId == null || lessonId.trim().isEmpty()) showIndex();
    else showLesson(lessonId);
  }

  private String levelName(String level) {
    if ("beginner".equals(level)) return "مبتدئ";
    if ("intermediate".equals(level)) return "متوسط";
    if ("advanced".equals(level)) return "متقدم";
    return "غير محدد";
  }

  private boolean isDone(String id) {
    return Store.p(this).getBoolean("tajweed_done_" + id, false);
  }

  private void showIndex() {
    LinearLayout root = Ui.page(this, "تعلم التجويد", -1);
    JSONObject meta = document.optJSONObject("meta");
    root.addView(Ui.tv(this, "دروس تمهيدية وفق رواية " + meta.optString("riwaya") + "، مع أمثلة مرتبطة بمواضعها في المصحف.", 14, Store.tx(this), false));
    root.addView(Ui.tv(this, meta.optString("notice"), 12, 0xFFB26A00, true));
    int done = 0;
    for (int i = 0; i < lessons.length(); i++) {
      JSONObject lesson = lessons.optJSONObject(i);
      if (lesson != null && isDone(lesson.optString("id"))) done++;
    }
    root.addView(Ui.tv(this, "راجعت " + done + " من " + lessons.length() + " دروس", 13, Store.tx2(this), true));
    for (int i = 0; i < lessons.length(); i++) {
      JSONObject lesson = lessons.optJSONObject(i);
      if (lesson == null) continue;
      final String id = lesson.optString("id");
      LinearLayout card = Ui.card(this, root, null);
      card.addView(Ui.tv(this, lesson.optString("title"), 18, Store.tx(this), true));
      card.addView(Ui.tv(this, levelName(lesson.optString("level")) + (isDone(id) ? "  ✓ تمت المراجعة" : ""), 12, Store.theme(this)[1], true));
      card.addView(Ui.tv(this, lesson.optString("summary"), 14, Store.tx2(this), false));
      card.setOnClickListener(v -> startActivity(new Intent(this, TajweedActivity.class).putExtra("lesson", id)));
    }
    root.addView(Ui.tv(this, "المصادر التعليمية", 15, Store.tx(this), true));
    JSONArray sources = document.optJSONArray("sources");
    if (sources != null) {
      for (int i = 0; i < sources.length(); i++) {
        JSONObject source = sources.optJSONObject(i);
        if (source == null) continue;
        Button open = Ui.btn(this, "فتح: " + source.optString("label"), 0xFFE6DCC3, Store.theme(this)[0]);
        final String url = source.optString("url");
        open.setOnClickListener(v -> openSource(url));
        root.addView(open);
      }
    }
    Ui.tint(root, this);
  }

  private void showLesson(String id) {
    JSONObject selected = null;
    for (int i = 0; i < lessons.length(); i++) {
      JSONObject candidate = lessons.optJSONObject(i);
      if (candidate != null && id.equals(candidate.optString("id"))) {
        selected = candidate;
        break;
      }
    }
    LinearLayout root = Ui.page(this, "درس التجويد", -1);
    if (selected == null) {
      root.addView(Ui.tv(this, "الدرس غير موجود.", 15, 0xFFC0392B, true));
      Ui.tint(root, this);
      return;
    }

    final String lessonId = selected.optString("id");
    root.addView(Ui.tv(this, selected.optString("title"), 22, Store.tx(this), true));
    root.addView(Ui.tv(this, "المستوى: " + levelName(selected.optString("level")), 12, Store.theme(this)[1], true));
    root.addView(Ui.tv(this, selected.optString("intro"), 15, Store.tx(this), false));

    JSONArray rules = selected.optJSONArray("rules");
    for (int i = 0; rules != null && i < rules.length(); i++) {
      JSONObject rule = rules.optJSONObject(i);
      if (rule == null) continue;
      LinearLayout card = Ui.card(this, root, rule.optString("name"));
      card.addView(Ui.tv(this, "الحروف: " + rule.optString("letters"), 15, Store.theme(this)[0], true));
      card.addView(Ui.tv(this, rule.optString("description"), 14, Store.tx(this), false));
      card.addView(Ui.tv(this, "الغنة: " + rule.optString("ghunnah"), 12, Store.tx2(this), false));
      JSONArray examples = rule.optJSONArray("examples");
      for (int k = 0; examples != null && k < examples.length(); k++) {
        JSONObject example = examples.optJSONObject(k);
        if (example == null) continue;
        LinearLayout ex = new LinearLayout(this);
        ex.setOrientation(LinearLayout.VERTICAL);
        ex.setPadding(Store.dp(this, 10), Store.dp(this, 8), Store.dp(this, 10), Store.dp(this, 8));
        TextView text = Ui.tv(this, example.optString("excerpt"), 20, Store.tx(this), false);
        text.setTextIsSelectable(true);
        ex.addView(text);
        ex.addView(Ui.tv(this, example.optString("note"), 12, Store.tx2(this), false));
        final int surah = example.optInt("surah");
        final int ayah = example.optInt("ayah");
        Button locate = Ui.btn(this, "افتح موضع الآية " + surah + ":" + ayah, Store.theme(this)[1], Color.WHITE);
        locate.setOnClickListener(v -> startActivity(new Intent(this, QuranReaderActivity.class)
            .putExtra("surah", surah).putExtra("ayah", ayah)));
        ex.addView(locate);
        card.addView(ex);
      }
    }

    final Button reviewed = Ui.btn(this, isDone(lessonId) ? "✓ تمت مراجعة الدرس" : "وضع علامة: راجعت الدرس",
        Store.theme(this)[2], Store.theme(this)[0]);
    reviewed.setOnClickListener(v -> {
      boolean next = !isDone(lessonId);
      Store.p(this).edit().putBoolean("tajweed_done_" + lessonId, next).apply();
      reviewed.setText(next ? "✓ تمت مراجعة الدرس" : "وضع علامة: راجعت الدرس");
      Toast.makeText(this, next ? "تم حفظ تقدم المراجعة" : "أُزيلت علامة المراجعة", Toast.LENGTH_SHORT).show();
    });
    root.addView(reviewed);
    root.addView(Ui.tv(this, document.optJSONObject("meta").optString("notice"), 12, 0xFFB26A00, true));
    Ui.tint(root, this);
  }

  private void openSource(String url) {
    try {
      startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url)));
    } catch (Exception error) {
      Toast.makeText(this, "تعذّر فتح المصدر", Toast.LENGTH_SHORT).show();
    }
  }
}
