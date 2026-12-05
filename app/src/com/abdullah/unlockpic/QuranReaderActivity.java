package com.abdullah.unlockpic;

import android.app.Activity;
import android.graphics.Color;
import android.os.Bundle;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import java.util.ArrayList;
import java.util.List;

/** Offline Uthmani mushaf reader with page/surah navigation, bookmarks and optional streamed ayah audio. */
public class QuranReaderActivity extends Activity {
  private QuranIndex index;
  private int page = 1;
  private int targetIndex = -1;
  private TextView heading;
  private TextView body;
  private EditText pageInput;
  private Spinner surahSpinner;

  protected void onCreate(Bundle state) {
    super.onCreate(state);
    // Default: the 604-page mushaf. Plain text only when asked ("text"), or when audio is requested.
    if (!getIntent().getBooleanExtra("text", false) && !getIntent().getBooleanExtra("play", false)
        && WahyGlyphs.ensureReady(this)) {
      int rs = getIntent().getIntExtra("surah", 0), ra = getIntent().getIntExtra("ayah", 0);
      int pg = getIntent().getIntExtra("page", 0);
      if (rs > 0 && ra > 0) pg = WahyGlyphs.pageOf(this, rs, ra);
      android.content.Intent open = new android.content.Intent(this, MushafActivity.class);
      if (pg > 0) open.putExtra("page", pg);
      startActivity(open);
      finish();
      return;
    }
    LinearLayout root = Ui.page(this, "المصحف الشريف", -1);
    try {
      index = QuranIndex.parse(Store.asset(this, "quran_uthmani.txt"));
    } catch (Exception error) {
      root.addView(Ui.tv(this, "تعذّر تحميل نص المصحف. أعد تثبيت التطبيق أو استخدم نسخة سليمة.", 15, 0xFFC0392B, true));
      Ui.tint(root, this);
      return;
    }
    if (index.count != QuranIndex.AYAHS) {
      root.addView(Ui.tv(this, "ملف المصحف غير مكتمل؛ لن نعرض نصًا جزئيًا على أنه مصحف كامل.", 15, 0xFFC0392B, true));
      Ui.tint(root, this);
      return;
    }

    int requestedSurah = getIntent().getIntExtra("surah", 0);
    int requestedAyah = getIntent().getIntExtra("ayah", 0);
    if (requestedSurah > 0 && requestedAyah > 0) {
      targetIndex = index.indexOf(requestedSurah, requestedAyah);
    }
    if (targetIndex >= 0) {
      page = index.page[targetIndex];
    } else {
      String bookmark = Store.p(this).getString("quran_reader_bookmark", "");
      int savedIndex = bookmarkIndex(bookmark);
      if (savedIndex >= 0) page = index.page[savedIndex];
      else page = Store.p(this).getInt("quran_reader_page", 1);
    }
    if (getIntent().getIntExtra("page", 0) > 0 && targetIndex < 0) page = getIntent().getIntExtra("page", page);
    page = clampPage(page);


    LinearLayout controls = Ui.card(this, root, "التنقّل في المصحف");
    List<String> surahNames = new ArrayList<String>();
    for (int s = 1; s <= QuranIndex.SURAHS; s++) {
      surahNames.add(s + ". " + index.surahLabel(s));
    }
    surahSpinner = new Spinner(this);
    surahSpinner.setAdapter(new ArrayAdapter<String>(this, android.R.layout.simple_spinner_dropdown_item, surahNames));
    controls.addView(surahSpinner);

    Button goSurah = Ui.btn(this, "انتقل إلى السورة", Store.theme(this)[1], Color.WHITE);
    goSurah.setOnClickListener(v -> {
      int selected = surahSpinner.getSelectedItemPosition() + 1;
      setPage(index.pageOfSurah(selected));
    });
    controls.addView(goSurah);

    pageInput = new EditText(this);
    pageInput.setSingleLine(true);
    pageInput.setInputType(android.text.InputType.TYPE_CLASS_NUMBER);
    pageInput.setHint("رقم الصفحة من 1 إلى 604");
    controls.addView(pageInput);
    Button goPage = Ui.btn(this, "اذهب إلى الصفحة", 0xFFE6DCC3, Store.theme(this)[0]);
    goPage.setOnClickListener(v -> {
      try {
        int requested = Integer.parseInt(pageInput.getText().toString().trim());
        if (requested < 1 || requested > QuranIndex.PAGES) throw new NumberFormatException();
        setPage(requested);
      } catch (NumberFormatException error) {
        Toast.makeText(this, "اكتب رقم صفحة من 1 إلى 604", Toast.LENGTH_SHORT).show();
      }
    });
    controls.addView(goPage);

    heading = Ui.tv(this, "", 15, Store.theme(this)[0], true);
    root.addView(heading);

    LinearLayout nav = new LinearLayout(this);
    Button previous = Ui.btn(this, "الصفحة السابقة", Store.theme(this)[1], Color.WHITE);
    Button next = Ui.btn(this, "الصفحة التالية", Store.theme(this)[1], Color.WHITE);
    nav.addView(previous, new LinearLayout.LayoutParams(0, Store.dp(this, 46), 1f));
    nav.addView(next, new LinearLayout.LayoutParams(0, Store.dp(this, 46), 1f));
    previous.setOnClickListener(v -> setPage(page - 1));
    next.setOnClickListener(v -> setPage(page + 1));
    root.addView(nav);

    body = Ui.tv(this, "", Wird.textSize(this), Store.tx(this), false);
    body.setTextSize(Wird.textSize(this));
    body.setLineSpacing(0, 1.8f);
    body.setTextIsSelectable(true);
    body.setPadding(Store.dp(this, 16), Store.dp(this, 18), Store.dp(this, 16), Store.dp(this, 18));
    body.setBackground(Store.box(Store.dark(this) ? 0xFF1B2028 : 0xFFFDF8EC, 16, this,
        Store.dark(this) ? 0xFF394354 : 0xFFE8E5DC, 1));
    root.addView(body);

    LinearLayout actions = new LinearLayout(this);
    Button bookmark = Ui.btn(this, "🔖 حفظ موضع القراءة", Store.theme(this)[2], Store.theme(this)[0]);
    Button play = Ui.btn(this, "▶ استمع للآية", 0xFF3E8E5A, Color.WHITE);
    Button stop = Ui.btn(this, "■ إيقاف", 0xFFE6DCC3, Store.theme(this)[0]);
    actions.addView(bookmark, new LinearLayout.LayoutParams(0, Store.dp(this, 48), 1f));
    actions.addView(play, new LinearLayout.LayoutParams(0, Store.dp(this, 48), 1f));
    actions.addView(stop, new LinearLayout.LayoutParams(0, Store.dp(this, 48), 1f));
    root.addView(actions);

    bookmark.setOnClickListener(v -> {
      int from = index.firstOnPage(page);
      int selected = targetIndex >= from && targetIndex <= index.lastOnPage(page) ? targetIndex : from;
      String ref = index.surah[selected] + ":" + index.ayah[selected];
      Store.p(this).edit().putString("quran_reader_bookmark", ref)
          .putInt("quran_reader_page", page).apply();
      Toast.makeText(this, "اتحفظ موضع القراءة: " + index.ref(selected), Toast.LENGTH_SHORT).show();
    });
    play.setOnClickListener(v -> {
      int from = index.firstOnPage(page);
      int selected = targetIndex >= from && targetIndex <= index.lastOnPage(page) ? targetIndex : from;
      QuranAudio.play(this, selected, null);
    });
    stop.setOnClickListener(v -> QuranAudio.stop());

    Button wird = Ui.btn(this, "افتح خطة ورد القرآن", 0xFFE6DCC3, Store.theme(this)[0]);
    wird.setOnClickListener(v -> startActivity(new android.content.Intent(this, WirdActivity.class)));
    root.addView(wird);

    Ui.tint(root, this);
    renderPage();
    if (getIntent().getBooleanExtra("play", false) && targetIndex >= 0) {
      QuranAudio.play(this, targetIndex, null);
    }
  }

  private int clampPage(int value) {
    return Math.max(1, Math.min(QuranIndex.PAGES, value));
  }

  private int bookmarkIndex(String value) {
    if (value == null) return -1;
    String[] parts = value.split(":");
    if (parts.length != 2) return -1;
    try {
      int s = Integer.parseInt(parts[0]);
      int a = Integer.parseInt(parts[1]);
      return index.indexOf(s, a);
    } catch (NumberFormatException error) {
      return -1;
    }
  }

  private void setPage(int value) {
    page = clampPage(value);
    targetIndex = -1;
    Store.p(this).edit().putInt("quran_reader_page", page).apply();
    renderPage();
  }

  private void renderPage() {
    int from = index.firstOnPage(page);
    int to = index.lastOnPage(page);
    if (to < from) to = from;
    heading.setText("صفحة " + page + " من " + QuranIndex.PAGES + "  •  " + index.ref(from));
    body.setText(index.render(from, to));
    body.setTextSize(Wird.textSize(this));
    pageInput.setText(String.valueOf(page));
    surahSpinner.setSelection(Math.max(0, index.surah[from] - 1));
  }

  protected void onPause() {
    QuranAudio.stop();
    super.onPause();
  }
}
