package com.abdullah.unlockpic;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.text.InputType;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import java.util.ArrayList;
import java.util.List;

/** Local memorization/revision tracker. Status is self-reported; the app does not assess recitation. */
public class HifzActivity extends Activity {
  private QuranIndex q;
  private Spinner surahSpinner;
  private EditText fromInput, toInput;
  private TextView progress;
  private LinearLayout list;
  private int surah = 1, fromAyah = 1, toAyah = 7;

  protected void onCreate(Bundle state) {
    super.onCreate(state);
    try {
      q = Wird.q(this);
    } catch (Exception error) {
      LinearLayout failed = Ui.page(this, "الحفظ والمراجعة", -1);
      failed.addView(Ui.tv(this, "تعذّر تحميل نص المصحف؛ لم يتم فتح خطة الحفظ.", 15, 0xFFC0392B, true));
      Ui.tint(failed, this);
      return;
    }
    if (q.count != QuranIndex.AYAHS) {
      LinearLayout failed = Ui.page(this, "الحفظ والمراجعة", -1);
      failed.addView(Ui.tv(this, "ملف المصحف غير مكتمل؛ لا يمكن إنشاء خطة حفظ موثوقة.", 15, 0xFFC0392B, true));
      Ui.tint(failed, this);
      return;
    }
    surah = Math.max(1, Math.min(QuranIndex.SURAHS, Store.p(this).getInt("hifz_surah", 1)));
    int verseCount = countAyat(surah);
    fromAyah = Math.max(1, Math.min(Math.max(1, verseCount), Store.p(this).getInt("hifz_from", 1)));
    toAyah = Math.max(fromAyah, Math.min(Math.max(fromAyah, verseCount), Store.p(this).getInt("hifz_to", Math.min(7, verseCount))));
    build();
  }

  private int countAyat(int s) {
    int count = 0;
    for (int i = 0; i < q.count; i++) if (q.surah[i] == s) count++;
    return count;
  }

  private void build() {
    LinearLayout root = Ui.page(this, "الحفظ والمراجعة", -1);
    root.addView(Ui.tv(this, "اختر نطاقًا من آيات سورة واحدة. سجّل حالتك بنفسك؛ التطبيق لا يختبر الحفظ ولا يحكم على جودة التلاوة.", 13, 0xFFB26A00, true));
    LinearLayout settings = Ui.card(this, root, "نطاق الحفظ");
    List<String> names = new ArrayList<String>();
    for (int s = 1; s <= QuranIndex.SURAHS; s++) names.add(s + ". " + q.surahLabel(s));
    surahSpinner = new Spinner(this);
    surahSpinner.setAdapter(new ArrayAdapter<String>(this, android.R.layout.simple_spinner_dropdown_item, names));
    surahSpinner.setSelection(Math.max(0, Math.min(QuranIndex.SURAHS - 1, surah - 1)));
    settings.addView(surahSpinner);

    fromInput = new EditText(this);
    fromInput.setSingleLine(true);
    fromInput.setInputType(InputType.TYPE_CLASS_NUMBER);
    fromInput.setHint("من الآية");
    fromInput.setText(String.valueOf(fromAyah));
    settings.addView(fromInput);

    toInput = new EditText(this);
    toInput.setSingleLine(true);
    toInput.setInputType(InputType.TYPE_CLASS_NUMBER);
    toInput.setHint("إلى الآية");
    toInput.setText(String.valueOf(toAyah));
    settings.addView(toInput);

    Button load = Ui.btn(this, "عرض نطاق الحفظ", Store.theme(this)[1], Color.WHITE);
    load.setOnClickListener(v -> loadRange());
    settings.addView(load);

    progress = Ui.tv(this, "", 14, Store.tx(this), true);
    root.addView(progress);
    list = new LinearLayout(this);
    list.setOrientation(LinearLayout.VERTICAL);
    root.addView(list);

    Button reader = Ui.btn(this, "افتح المصحف", 0xFFE6DCC3, Store.theme(this)[0]);
    reader.setOnClickListener(v -> startActivity(new Intent(this, QuranReaderActivity.class)
        .putExtra("surah", surah).putExtra("ayah", fromAyah)));
    root.addView(reader);

    Ui.tint(root, this);
    renderRange();
  }

  private void loadRange() {
    try {
      int selectedSurah = surahSpinner.getSelectedItemPosition() + 1;
      int start = Integer.parseInt(fromInput.getText().toString().trim());
      int end = Integer.parseInt(toInput.getText().toString().trim());
      int count = countAyat(selectedSurah);
      if (start < 1 || end < start || end > count) throw new NumberFormatException();
      if (end - start + 1 > 50) {
        Toast.makeText(this, "اختر 50 آية أو أقل في كل نطاق حتى تظل المراجعة واضحة.", Toast.LENGTH_LONG).show();
        return;
      }
      surah = selectedSurah;
      fromAyah = start;
      toAyah = end;
      Store.p(this).edit().putInt("hifz_surah", surah).putInt("hifz_from", fromAyah).putInt("hifz_to", toAyah).apply();
      renderRange();
    } catch (NumberFormatException error) {
      Toast.makeText(this, "تحقق من أرقام السورة والآيات وحدودها.", Toast.LENGTH_SHORT).show();
    }
  }

  private int status(int ayah) {
    return Store.p(this).getInt("hifz|" + surah + "|" + ayah, 0);
  }

  private String statusLabel(int value) {
    if (value == 2) return "محفوظة";
    if (value == 3) return "تحتاج مراجعة";
    if (value == 1) return "قيد الحفظ";
    return "لم تبدأ";
  }

  private void setStatus(int ayah, int value) {
    Store.p(this).edit().putInt("hifz|" + surah + "|" + ayah, value).apply();
    renderRange();
  }

  private void renderRange() {
    if (list == null || progress == null) return;
    list.removeAllViews();
    int memorized = 0, review = 0, learning = 0;
    for (int a = fromAyah; a <= toAyah; a++) {
      int value = status(a);
      if (value == 2) memorized++;
      else if (value == 3) review++;
      else if (value == 1) learning++;
    }
    progress.setText(q.surahLabel(surah) + " • الآيات " + fromAyah + "–" + toAyah
        + " • محفوظة: " + memorized + " • قيد الحفظ: " + learning + " • للمراجعة: " + review);

    for (int a = fromAyah; a <= toAyah; a++) {
      final int ayah = a;
      int idx = q.indexOf(surah, ayah);
      if (idx < 0) continue;
      LinearLayout card = Ui.card(this, list, "آية " + ayah + " • " + statusLabel(status(ayah)));
      TextView text = Ui.tv(this, q.text[idx] + " ۝" + ayah, 21, Store.tx(this), false);
      text.setLineSpacing(0, 1.6f);
      text.setTextIsSelectable(true);
      card.addView(text);
      LinearLayout actions = new LinearLayout(this);
      Button play = Ui.btn(this, "▶ استمع", 0xFF3E8E5A, Color.WHITE);
      Button learningButton = Ui.btn(this, "قيد الحفظ", 0xFFE0A500, 0xFF3A2A00);
      Button done = Ui.btn(this, "✓ حفظتها", Store.theme(this)[1], Color.WHITE);
      Button reviewButton = Ui.btn(this, "مراجعة", 0xFFE6DCC3, Store.theme(this)[0]);
      actions.addView(play, new LinearLayout.LayoutParams(0, Store.dp(this, 44), 1f));
      actions.addView(learningButton, new LinearLayout.LayoutParams(0, Store.dp(this, 44), 1f));
      actions.addView(done, new LinearLayout.LayoutParams(0, Store.dp(this, 44), 1f));
      actions.addView(reviewButton, new LinearLayout.LayoutParams(0, Store.dp(this, 44), 1f));
      card.addView(actions);
      play.setOnClickListener(v -> QuranAudio.play(this, idx, null));
      learningButton.setOnClickListener(v -> setStatus(ayah, 1));
      done.setOnClickListener(v -> setStatus(ayah, 2));
      reviewButton.setOnClickListener(v -> setStatus(ayah, 3));
    }
  }

  protected void onPause() {
    QuranAudio.stop();
    super.onPause();
  }
}

