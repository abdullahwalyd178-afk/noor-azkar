package com.abdullah.unlockpic;

import android.app.Activity;
import android.graphics.Color;
import android.os.Bundle;
import android.text.Spannable;
import android.text.SpannableStringBuilder;
import android.text.style.ForegroundColorSpan;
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
  private LinearLayout legend;
  private Button tajweedToggle;
  /** When on, the page text is coloured with the rules TajweedRules can decide from the script. */
  private boolean tajweed;

  protected void onCreate(Bundle state) {
    super.onCreate(state);
    tajweed = Store.p(this).getBoolean("reader_tajweed", false);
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
    index = QuranWordInfo.quranIndex(this);
    if (index == null) {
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

    Button pickSurah = Ui.btn(this, "🔍 اختر السورة / الجزء", Store.theme(this)[2], Store.theme(this)[0]);
    pickSurah.setOnClickListener(v -> showSurahPicker());
    controls.addView(pickSurah);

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
    tajweedToggle = Ui.btn(this, "", 0xFFE6DCC3, Store.theme(this)[0]);
    nav.addView(tajweedToggle, new LinearLayout.LayoutParams(0, Store.dp(this, 46), 1f));
    tajweedToggle.setOnClickListener(v -> {
      tajweed = !tajweed;
      CrashLog.nav(tajweed ? "القارئ النصي: تشغيل التجويد" : "القارئ النصي: إيقاف التجويد");
      Store.p(this).edit().putBoolean("reader_tajweed", tajweed).apply();
      renderPage();
      Toast.makeText(this, tajweed ? "ألوان التجويد مفعّلة" : "ألوان التجويد متوقفة", Toast.LENGTH_SHORT).show();
    });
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

    legend = new LinearLayout(this);
    legend.setOrientation(LinearLayout.HORIZONTAL);
    legend.setVisibility(View.GONE);
    for (int rule = 0; rule < TajweedRules.NAMES.length; rule++) {
      TextView chip = Ui.tv(this, "● " + TajweedRules.NAMES[rule], 12, TajweedRules.COLORS[rule], true);
      chip.setPadding(0, Store.dp(this, 4), Store.dp(this, 10), Store.dp(this, 4));
      legend.addView(chip);
    }
    root.addView(legend);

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

  /**
   * Surah picker dialog (agreed design): tabs السور / الأجزاء + search. Surah rows show the name,
   * ayah count and start page; juz' rows show the starting ayah and page. The second tab lists
   * the 30 juz' starts — true 240-rub' boundaries are not on the branch, so they are not claimed.
   */
  private void showSurahPicker() {
    final int[] T = Store.theme(this);
    final int[] counts = new int[QuranIndex.SURAHS + 1];
    for (int i = 0; i < index.count; i++) counts[index.surah[i]]++;
    final int[] juzFirst = new int[QuranIndex.JUZ + 1];
    java.util.Arrays.fill(juzFirst, -1);
    for (int i = 0; i < index.count; i++) if (juzFirst[index.juz[i]] < 0) juzFirst[index.juz[i]] = i;
    final int curSurah = index.surah[index.firstOnPage(page)];
    final int curJuz = index.juz[index.firstOnPage(page)];

    LinearLayout root = new LinearLayout(this);
    root.setOrientation(LinearLayout.VERTICAL);
    root.setPadding(Store.dp(this, 16), Store.dp(this, 12), Store.dp(this, 16), Store.dp(this, 12));
    LinearLayout tabs = new LinearLayout(this);
    tabs.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
    final Button tabSurah = new Button(this); tabSurah.setText("السور"); tabSurah.setAllCaps(false);
    final Button tabJuz = new Button(this); tabJuz.setText("الأجزاء"); tabJuz.setAllCaps(false);
    tabs.addView(tabSurah, new LinearLayout.LayoutParams(0, -2, 1f));
    tabs.addView(tabJuz, new LinearLayout.LayoutParams(0, -2, 1f));
    root.addView(tabs);
    final android.widget.EditText search = new android.widget.EditText(this);
    search.setSingleLine(true);
    search.setHint("ابحث عن سورة");
    root.addView(search);
    final android.widget.ScrollView sv = new android.widget.ScrollView(this);
    final LinearLayout list = new LinearLayout(this);
    list.setOrientation(LinearLayout.VERTICAL);
    sv.addView(list);
    root.addView(sv, new LinearLayout.LayoutParams(-1, Store.dp(this, 380)));

    final int[] tab = {0};
    final String[] query = {""};
    final android.app.AlertDialog[] holder = new android.app.AlertDialog[1];
    final Runnable rebuild = new Runnable() {
      public void run() {
        list.removeAllViews();
        String qn = Store.normArabic(query[0].trim());
        if (tab[0] == 0) {
          for (int s = 1; s <= QuranIndex.SURAHS; s++) {
            if (qn.length() > 0 && !Store.normArabic(index.surahLabel(s)).contains(qn)
                && !String.valueOf(s).contains(qn)) continue;
            final int pg = index.pageOfSurah(s);
            LinearLayout row = new LinearLayout(QuranReaderActivity.this);
            row.setGravity(android.view.Gravity.CENTER_VERTICAL);
            row.setPadding(Store.dp(QuranReaderActivity.this, 10), Store.dp(QuranReaderActivity.this, 12), Store.dp(QuranReaderActivity.this, 10), Store.dp(QuranReaderActivity.this, 12));
            boolean sel = s == curSurah;
            row.setBackground(Store.box(sel ? T[2] : (Store.dark(QuranReaderActivity.this) ? 0xFF222733 : 0xFFF6EFE2), 14, QuranReaderActivity.this, sel ? T[0] : 0, sel ? 2 : 0));
            TextView nm = Ui.tv(QuranReaderActivity.this, (sel ? "🕋 " : "") + s + ". " + index.surahLabel(s), 16, sel ? Color.WHITE : Store.tx(QuranReaderActivity.this), sel);
            row.addView(nm, new LinearLayout.LayoutParams(0, -2, 1f));
            row.addView(Ui.tv(QuranReaderActivity.this, counts[s] + " آية  •  ص " + pg, 13, sel ? Color.WHITE : Store.tx2(QuranReaderActivity.this), false));
            row.addView(Ui.tv(QuranReaderActivity.this, "▶", 14, sel ? Color.WHITE : Store.tx2(QuranReaderActivity.this), false));
            row.setOnClickListener(v -> { setPage(pg); if (holder[0] != null) holder[0].dismiss(); });
            LinearLayout.LayoutParams rl = new LinearLayout.LayoutParams(-1, -2);
            rl.topMargin = Store.dp(QuranReaderActivity.this, 6);
            list.addView(row, rl);
          }
        } else {
          for (int j = 1; j <= QuranIndex.JUZ; j++) {
            if (qn.length() > 0 && !String.valueOf(j).contains(qn)
                && !Store.normArabic(index.surahLabel(index.surah[juzFirst[j]])).contains(qn)) continue;
            final int pg = index.page[juzFirst[j]];
            LinearLayout row = new LinearLayout(QuranReaderActivity.this);
            row.setGravity(android.view.Gravity.CENTER_VERTICAL);
            row.setPadding(Store.dp(QuranReaderActivity.this, 10), Store.dp(QuranReaderActivity.this, 12), Store.dp(QuranReaderActivity.this, 10), Store.dp(QuranReaderActivity.this, 12));
            boolean sel = j == curJuz;
            row.setBackground(Store.box(sel ? T[2] : (Store.dark(QuranReaderActivity.this) ? 0xFF222733 : 0xFFF6EFE2), 14, QuranReaderActivity.this, sel ? T[0] : 0, sel ? 2 : 0));
            TextView nm = Ui.tv(QuranReaderActivity.this, "الجزء " + j, 16, sel ? Color.WHITE : Store.tx(QuranReaderActivity.this), sel);
            row.addView(nm, new LinearLayout.LayoutParams(0, -2, 1f));
            row.addView(Ui.tv(QuranReaderActivity.this, "يبدأ من " + index.ref(juzFirst[j]) + "  •  ص " + pg, 13, sel ? Color.WHITE : Store.tx2(QuranReaderActivity.this), false));
            row.addView(Ui.tv(QuranReaderActivity.this, "▶", 14, sel ? Color.WHITE : Store.tx2(QuranReaderActivity.this), false));
            row.setOnClickListener(v -> { setPage(pg); if (holder[0] != null) holder[0].dismiss(); });
            LinearLayout.LayoutParams rl = new LinearLayout.LayoutParams(-1, -2);
            rl.topMargin = Store.dp(QuranReaderActivity.this, 6);
            list.addView(row, rl);
          }
        }
        if (list.getChildCount() == 0) list.addView(Ui.tv(QuranReaderActivity.this, "مفيش نتيجة مطابقة.", 14, Store.tx2(QuranReaderActivity.this), false));
      }
    };
    Runnable paintTabs = new Runnable() {
      public void run() {
        tabSurah.setBackground(Store.box(tab[0] == 0 ? T[2] : (Store.dark(QuranReaderActivity.this) ? 0xFF343B4D : 0xFFEFE8D8), 16, QuranReaderActivity.this, 0, 0));
        tabSurah.setTextColor(tab[0] == 0 ? Color.WHITE : Store.tx(QuranReaderActivity.this));
        tabJuz.setBackground(Store.box(tab[0] == 1 ? T[2] : (Store.dark(QuranReaderActivity.this) ? 0xFF343B4D : 0xFFEFE8D8), 16, QuranReaderActivity.this, 0, 0));
        tabJuz.setTextColor(tab[0] == 1 ? Color.WHITE : Store.tx(QuranReaderActivity.this));
      }
    };
    tabSurah.setOnClickListener(v -> { tab[0] = 0; search.setHint("ابحث عن سورة"); paintTabs.run(); rebuild.run(); });
    tabJuz.setOnClickListener(v -> { tab[0] = 1; search.setHint("ابحث برقم الجزء أو السورة"); paintTabs.run(); rebuild.run(); });
    search.addTextChangedListener(new android.text.TextWatcher() {
      public void beforeTextChanged(CharSequence s, int st, int c, int a) {}
      public void onTextChanged(CharSequence s, int st, int b, int c) { query[0] = s.toString(); rebuild.run(); }
      public void afterTextChanged(android.text.Editable s) {}
    });
    paintTabs.run();
    android.app.AlertDialog dialog = new android.app.AlertDialog.Builder(this)
        .setTitle("اختر السورة")
        .setView(root)
        .setNegativeButton("إلغاء", null)
        .create();
    holder[0] = dialog;
    rebuild.run();
    dialog.show();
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

  /**
   * The page as one spannable: same layout as QuranIndex.render, with a colour per tajweed rule.
   * Ayah numbering and surah headings are kept uncoloured so nothing else shifts meaning.
   */
  private CharSequence colouredPage(int from, int to) {
    SpannableStringBuilder out = new SpannableStringBuilder();
    int current = -1;
    for (int i = Math.max(0, from); i <= Math.min(index.count - 1, to); i++) {
      if (index.surah[i] != current) {
        current = index.surah[i];
        if (out.length() > 0) out.append("\n\n");
        out.append(index.surahLabel(current)).append('\n');
        if (index.basmala[current] != null) out.append(index.basmala[current]).append('\n');
      }
      String ayah = index.text[i];
      int base = out.length();
      out.append(ayah);
      for (TajweedRules.Span span : TajweedRules.spans(ayah)) {
        out.setSpan(new ForegroundColorSpan(TajweedRules.COLORS[span.rule]),
            base + span.start, base + span.end, Spannable.SPAN_EXCLUSIVE_EXCLUSIVE);
      }
      out.append(" ۝").append(String.valueOf(index.ayah[i])).append('\n');
    }
    return out;
  }

  private void setPage(int value) {
    page = clampPage(value);
    targetIndex = -1;
    Store.p(this).edit().putInt("quran_reader_page", page).apply();
    renderPage();
  }

  private void renderPage() {
    CrashLog.nav("القارئ النصي: صفحة " + page + (tajweed ? " (تجويد)" : ""));
    int from = index.firstOnPage(page);
    int to = index.lastOnPage(page);
    if (to < from) to = from;
    heading.setText("صفحة " + page + " من " + QuranIndex.PAGES + "  •  " + index.ref(from));
    CharSequence pageText;
    if (tajweed) {
      try {
        pageText = colouredPage(from, to);
      } catch (Throwable error) {
        // Colouring is cosmetic: never lose the page because a rule span went wrong.
        pageText = index.render(from, to);
        tajweed = false;
        CrashLog.handled(this, error);
        Toast.makeText(this, "تعذّر التلوين، تم عرض النص بدون ألوان.", Toast.LENGTH_SHORT).show();
      }
    } else {
      pageText = index.render(from, to);
    }
    body.setText(pageText);
    if (legend != null) legend.setVisibility(tajweed ? View.VISIBLE : View.GONE);
    if (tajweedToggle != null) tajweedToggle.setText(tajweed ? "التجويد: مفعّل" : "التجويد: متوقف");
    body.setTextSize(Wird.textSize(this));
    pageInput.setText(String.valueOf(page));
    surahSpinner.setSelection(Math.max(0, index.surah[from] - 1));
  }

  protected void onPause() {
    QuranAudio.stop();
    super.onPause();
  }
}
