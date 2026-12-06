package com.abdullah.unlockpic;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.text.SpannableStringBuilder;
import android.text.Spanned;
import android.text.style.ForegroundColorSpan;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import java.util.List;

/**
 * Tap-a-word sheet for the mushaf screen (the Wahy-style popup): the tapped word on top,
 * four tabs below it — المعنى / التصريف / الإعراب / القراءات — then the tafsir button, the
 * note editor, last-read, the khatmah card, and the reciter bar.
 *
 * Data (all bundled, no network except the reciter audio stream):
 * المعنى — word_meanings_v1.json via WahyContent (already wired before this work);
 * التصريف — QAC morphology (QuranWordInfo.morphology);
 * الإعراب — MASAQ (QuranWordInfo.masaq) + earab prose (QuranWordInfo.earab);
 * القراءات — Quranpedia qiraat + full Warsh text (QuranWordInfo.qiraat / warshText).
 * The reciter bar plays the ayah with QuranAudio (Yasser al-Dosari by default, Alafasy
 * as the second reciter); it plays real audio and reports honestly when it cannot.
 */
public class WordSheet extends Activity {
  private int surah = 1, ayah = 1, wordNo = 1, wordId = -1;
  private String surahName = "";
  private String tappedWord = "";
  private int ayahWordCount = 0;
  private LinearLayout tabContent;
  private Button[] tabBtns;
  private int activeTab = 0;
  private static final String[] TABS = {"المعنى", "التصريف", "الإعراب", "القراءات"};
  private TextView playState;

  protected void onCreate(Bundle state) {
    super.onCreate(state);
    surah = Math.max(1, getIntent().getIntExtra("surah", 1));
    ayah = Math.max(1, getIntent().getIntExtra("ayah", 1));
    wordNo = getIntent().getIntExtra("word", 0);
    wordId = getIntent().getIntExtra("wordId", -1);
    surahName = WahyGlyphs.surahName(this, surah);
    if (wordNo <= 0 && wordId > 0) {
      wordNo = QuranWordInfo.wordNumberInAyah(this, surah, ayah, wordId);
    }
    if (wordNo <= 0) wordNo = 1;
    resolveTappedWord();
    build();
  }

  private void resolveTappedWord() {
    List<QuranWordData.Segment> segs = QuranWordInfo.morphology(this, surah, ayah, wordNo);
    QuranWordData.Segment stem = QuranWordData.stemSegment(segs);
    if (stem != null && stem.token.length() > 0) tappedWord = stem.token;
    String text = QuranWordInfo.ayahText(this, surah, ayah);
    List<String> words = QuranWordData.words(text);
    ayahWordCount = words.size();
    if (tappedWord.length() == 0 && wordNo >= 1 && wordNo <= words.size()) {
      tappedWord = words.get(wordNo - 1);
    }
    if (ayahWordCount == 0 && !segs.isEmpty()) ayahWordCount = wordNo;
  }

  private void build() {
    LinearLayout root = Ui.page(this, "معنى الكلمة", -1);

    // Header: the tapped word + its place.
    LinearLayout hc = Ui.card(this, root, null);
    TextView w = Ui.tv(this, tappedWord.length() > 0 ? tappedWord : "—", 30, Store.tx(this), true);
    w.setGravity(android.view.Gravity.CENTER);
    hc.addView(w);
    String place = "سورة " + (surahName.length() > 0 ? surahName : String.valueOf(surah))
        + " — الآية " + ayah + " • كلمة " + wordNo
        + (ayahWordCount > 0 ? " من " + ayahWordCount : "");
    TextView p = Ui.tv(this, place, 14, Store.tx2(this), false);
    p.setGravity(android.view.Gravity.CENTER);
    hc.addView(p);

    // Tabs.
    LinearLayout tabs = new LinearLayout(this);
    tabs.setOrientation(LinearLayout.HORIZONTAL);
    tabs.setPadding(Store.dp(this, 12), Store.dp(this, 10), Store.dp(this, 12), 0);
    tabBtns = new Button[TABS.length];
    for (int i = 0; i < TABS.length; i++) {
      final int k = i;
      Button b = new Button(this);
      b.setText(TABS[i]);
      b.setAllCaps(false);
      b.setTextSize(15);
      b.setOnClickListener(v -> showTab(k));
      LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, Store.dp(this, 46), 1f);
      lp.setMargins(Store.dp(this, 3), 0, Store.dp(this, 3), 0);
      tabs.addView(b, lp);
      tabBtns[i] = b;
    }
    root.addView(tabs);

    tabContent = new LinearLayout(this);
    tabContent.setOrientation(LinearLayout.VERTICAL);
    root.addView(tabContent);

    // Tafsir button.
    Button tafsir = Ui.btn(this, "تفاسير الآية", Store.theme(this)[2], Store.theme(this)[0]);
    tafsir.setOnClickListener(v -> {
      Intent it = new Intent(this, TafsirActivity.class);
      it.putExtra("surah", surah);
      it.putExtra("ayah", ayah);
      startActivity(it);
    });
    root.addView(tafsir);

    buildNoteCard(root);
    buildLastReadCard(root);
    buildKhatmahCard(root);
    buildReciterCard(root);

    showTab(0);
  }

  private void paintTabs() {
    for (int i = 0; i < tabBtns.length; i++) {
      boolean on = i == activeTab;
      tabBtns[i].setBackground(Store.box(
          on ? Store.theme(this)[2] : Store.cardBg(this), 12, this,
          on ? 0 : (Store.dark(this) ? 0xFF394354 : 0xFFE8E5DC), 1));
      tabBtns[i].setTextColor(on ? Store.theme(this)[0] : Store.tx(this));
    }
  }

  private void showTab(int k) {
    activeTab = k;
    paintTabs();
    tabContent.removeAllViews();
    if (k == 0) showMeanings();
    else if (k == 1) showSarf();
    else if (k == 2) showIrab();
    else showQiraat();
  }

  // ---- tab 1: المعنى (already wired before this work; now filtered to the tapped word) ----
  private void showMeanings() {
    LinearLayout card = Ui.card(this, tabContent, "معاني الكلمات");
    List<String[]> all = WahyContent.meanings(WahyContent.meaningsDoc(this), surah, ayah);
    if (all.isEmpty()) {
      card.addView(Ui.tv(this, "مفيش معاني كلمات مسجّلة للآية دي في المصادر.", 14, Color.GRAY, false));
      return;
    }
    String want = QuranWordData.norm(tappedWord);
    boolean anyMatch = false;
    for (String[] m : all) {
      if (want.length() > 0 && QuranWordData.norm(m[1]).contains(want)) { anyMatch = true; break; }
    }
    String lastBook = null;
    for (String[] m : all) {
      if (anyMatch && want.length() > 0 && !QuranWordData.norm(m[1]).contains(want)) continue;
      if (!m[0].equals(lastBook)) {
        lastBook = m[0];
        TextView bt = Ui.tv(this, "من كتاب: " + m[0], 12, Color.GRAY, true);
        bt.setPadding(0, Store.dp(this, 10), 0, Store.dp(this, 2));
        card.addView(bt);
      }
      TextView row = Ui.tv(this, m[1] + " : " + m[2], 15, Store.tx(this), false);
      row.setLineSpacing(0, 1.4f);
      row.setTextIsSelectable(true);
      row.setPadding(0, Store.dp(this, 4), 0, Store.dp(this, 4));
      card.addView(row);
    }
    card.addView(Ui.tv(this,
        "المصدر: الموسوعة القرآنية quranpedia.net — خدمة غريب القرآن (نسخة 2026-12-01). النصوص كما هي من الكتب.",
        11, Color.GRAY, false));
  }

  // ---- tab 2: التصريف (QAC morphology) ----
  private void showSarf() {
    LinearLayout card = Ui.card(this, tabContent, "التصريف");
    List<QuranWordData.Segment> segs = QuranWordInfo.morphology(this, surah, ayah, wordNo);
    if (segs.isEmpty()) {
      card.addView(Ui.tv(this, "مفيش بيانات صرف للكلمة دي في المصدر (Quranic Arabic Corpus).",
          14, Color.GRAY, false));
    } else {
      QuranWordData.Segment stem = QuranWordData.stemSegment(segs);
      if (stem != null) {
        String root = QuranWordData.rootOf(stem);
        String lemma = QuranWordData.lemmaOf(stem);
        if (root.length() > 0) addRow(card, "الجذر", root);
        if (lemma.length() > 0) addRow(card, "الصيغة", lemma);
        String type = QuranWordData.wordType(stem);
        if (type.length() > 0) addRow(card, "نوع الكلمة", type);
      }
      for (QuranWordData.Segment s : segs) {
        String desc = QuranWordData.posLabel(s.pos);
        String form = "";
        for (String part : s.features.split("\\|", -1)) {
          String f = QuranWordData.formLabel(part);
          if (f.length() > 0) { form = f; break; }
        }
        if (form.length() > 0) desc = form + "، " + desc;
        addRow(card, s.token, desc);
      }
    }
    card.addView(Ui.tv(this, "المصدر: Quranic Arabic Corpus — morphology (رخصة GPL).",
        11, Color.GRAY, false));
  }

  // ---- tab 3: الإعراب (MASAQ + earab prose) ----
  private void showIrab() {
    LinearLayout card = Ui.card(this, tabContent, "الإعراب");
    List<QuranWordInfo.MasaqRow> rows = QuranWordInfo.masaq(this, surah, ayah, wordNo);
    if (rows.isEmpty()) {
      card.addView(Ui.tv(this, "مفيش إعراب مسجّل للكلمة دي في قاعدة MASAQ.", 14, Color.GRAY, false));
    } else {
      for (QuranWordInfo.MasaqRow r : rows) {
        StringBuilder desc = new StringBuilder();
        if (r.tag.length() > 0) desc.append(QuranWordData.tagLabel(r.tag));
        if (r.role.length() > 0) {
          if (desc.length() > 0) desc.append("، ");
          desc.append(QuranWordData.roleLabel(r.role));
        }
        if (r.caseMood.length() > 0) {
          if (desc.length() > 0) desc.append("، ");
          desc.append(QuranWordData.masaqCaseLabel(r.caseMood));
          if (r.caseMarker.length() > 0) desc.append(" (").append(r.caseMarker).append(")");
        }
        if (r.gloss.length() > 0) {
          if (desc.length() > 0) desc.append(" — ");
          desc.append(r.gloss);
        }
        addRow(card, r.segmented.length() > 0 ? r.segmented : r.word, desc.toString());
      }
    }
    card.addView(Ui.tv(this, "المصدر: MASAQ (رخصة CC BY NC 3.0).", 11, Color.GRAY, false));

    String prose = QuranWordInfo.earab(this, surah, ayah);
    LinearLayout pc = Ui.card(this, tabContent, "إعراب الآية كاملة");
    if (prose.length() == 0) {
      pc.addView(Ui.tv(this, "مفيش إعراب نصّي للآية دي في المصدر.", 14, Color.GRAY, false));
    } else {
      TextView t = Ui.tv(this, prose, 15, Store.tx(this), false);
      t.setLineSpacing(0, 1.4f);
      t.setTextIsSelectable(true);
      pc.addView(t);
    }
    pc.addView(Ui.tv(this, "المصدر: islamic-data-assets — earab.", 11, Color.GRAY, false));
  }

  // ---- tab 4: القراءات (Quranpedia variants + full Warsh text) ----
  private void showQiraat() {
    LinearLayout card = Ui.card(this, tabContent, "القراءات");
    List<QuranWordInfo.QiraatGroup> groups = QuranWordInfo.qiraat(this, surah, ayah);
    if (groups.isEmpty()) {
      String err = QuranWordInfo.qiraatError();
      card.addView(Ui.tv(this, err != null
          ? "تعذّر قراءة ملف القراءات (صيغة غير متوقعة)."
          : "مفيش قراءات مسجّلة للآية دي في المصدر.", 14, Color.GRAY, false));
    } else {
      for (QuranWordInfo.QiraatGroup g : groups) {
        boolean match = QuranWordData.phraseMatchesWord(g.phrase, tappedWord);
        TextView ph = Ui.tv(this, (match ? "◂ " : "") + g.phrase, 17, Store.tx(this), match);
        ph.setPadding(0, Store.dp(this, 8), 0, Store.dp(this, 2));
        card.addView(ph);
        for (QuranWordInfo.QiraatVariant v : g.variants) {
          StringBuilder sb = new StringBuilder();
          sb.append("«").append(v.text).append("»");
          if (!v.rawis.isEmpty()) {
            sb.append("\n");
            for (int i = 0; i < v.rawis.size(); i++) {
              if (i > 0) sb.append("، ");
              sb.append(v.rawis.get(i));
            }
          }
          TextView row = Ui.tv(this, sb.toString(), 14, Store.tx2(this), false);
          row.setLineSpacing(0, 1.35f);
          row.setPadding(Store.dp(this, 8), Store.dp(this, 2), 0, Store.dp(this, 4));
          card.addView(row);
        }
      }
    }
    card.addView(Ui.tv(this, "المصدر: الموسوعة القرآنية quranpedia.net — القراءات (نسخة 2026-12-01).",
        11, Color.GRAY, false));

    LinearLayout wc = Ui.card(this, tabContent, "نص الآية برواية ورش عن نافع");
    String warsh = QuranWordInfo.warshText(this, surah, ayah);
    String hafs = QuranWordInfo.ayahText(this, surah, ayah);
    if (warsh == null || warsh.length() == 0) {
      String err = QuranWordInfo.warshError();
      wc.addView(Ui.tv(this, err != null
          ? "تعذّر قراءة ملف مصحف ورش (صيغة غير متوقعة)."
          : "نص ورش مش متاح للآية دي في المصدر.", 14, Color.GRAY, false));
    } else {
      boolean[] diff = QuranWordData.warshDiff(hafs, warsh);
      TextView t;
      if (diff == null) {
        t = Ui.tv(this, warsh, 18, Store.tx(this), false);
        wc.addView(Ui.tv(this, "عدد كلمات النصين مختلف، فالكلمات المختلفة مش مميّزة.", 12, Color.GRAY, false));
      } else {
        SpannableStringBuilder sb = new SpannableStringBuilder();
        List<String> words = QuranWordData.words(warsh);
        int gold = Store.dark(this) ? 0xFFFFD27A : 0xFF8A5B2A;
        for (int i = 0; i < words.size(); i++) {
          int start = sb.length();
          sb.append(words.get(i));
          if (i < diff.length && diff[i]) {
            sb.setSpan(new ForegroundColorSpan(gold), start, sb.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
          }
          if (i + 1 < words.size()) sb.append(' ');
        }
        t = Ui.tv(this, "", 18, Store.tx(this), false);
        t.setText(sb);
      }
      t.setLineSpacing(0, 1.5f);
      t.setTextIsSelectable(true);
      wc.addView(t);
      wc.addView(Ui.tv(this, "الكلمات المميّزة باللون الذهبي مختلفة عن رواية حفص.", 12, Color.GRAY, false));
    }
    wc.addView(Ui.tv(this, "المصدر: الموسوعة القرآنية quranpedia.net — مصحف ورش (نسخة 2026-12-01).",
        11, Color.GRAY, false));
  }

  private void addRow(LinearLayout card, String head, String body) {
    TextView h = Ui.tv(this, head, 17, Store.tx(this), true);
    h.setPadding(0, Store.dp(this, 6), 0, 0);
    card.addView(h);
    if (body != null && body.length() > 0) {
      TextView b = Ui.tv(this, body, 14, Store.tx2(this), false);
      b.setLineSpacing(0, 1.35f);
      b.setTextIsSelectable(true);
      card.addView(b);
    }
  }

  // ---- ملاحظة ----
  private void buildNoteCard(LinearLayout root) {
    LinearLayout card = Ui.card(this, root, "ملاحظة");
    final EditText ed = new EditText(this);
    ed.setText(QuranNotes.note(this, surah, ayah));
    ed.setHint("اكتب ملاحظتك على الآية دي…");
    ed.setTextSize(15);
    ed.setMinLines(2);
    card.addView(ed);
    Button save = Ui.btn(this, "حفظ الملاحظة", Store.theme(this)[2], Store.theme(this)[0]);
    save.setOnClickListener(v -> {
      QuranNotes.setNote(this, surah, ayah, ed.getText().toString());
      Toast.makeText(this, "اتحفظت", Toast.LENGTH_SHORT).show();
    });
    card.addView(save);
  }

  // ---- آخر قراءة ----
  private void buildLastReadCard(LinearLayout root) {
    LinearLayout card = Ui.card(this, root, "آخر قراءة");
    int[] last = QuranNotes.lastRead(this);
    if (last == null) {
      card.addView(Ui.tv(this, "لسه مفيش قراءة مسجّلة.", 14, Color.GRAY, false));
    } else {
      String name = WahyGlyphs.surahName(this, last[0]);
      card.addView(Ui.tv(this, "سورة " + (name.length() > 0 ? name : String.valueOf(last[0]))
          + " — الآية " + last[1], 15, Store.tx(this), false));
      Button go = Ui.btn(this, "الانتقال لآخر قراءة", Store.theme(this)[2], Store.theme(this)[0]);
      go.setOnClickListener(v -> {
        int page = WahyGlyphs.pageOf(this, last[0], last[1]);
        Intent it = new Intent(this, MushafActivity.class);
        if (page > 0) it.putExtra("page", page);
        startActivity(it);
      });
      card.addView(go);
    }
  }

  // ---- ختمتي ----
  private void buildKhatmahCard(LinearLayout root) {
    final LinearLayout card = Ui.card(this, root, "ختمتي");
    refreshKhatmahCard(card);
  }

  private void refreshKhatmahCard(final LinearLayout card) {
    card.removeAllViews();
    TextView heading = Ui.tv(this, "ختمتي", 17, Store.dark(this) ? Store.theme(this)[2] : Store.theme(this)[0], true);
    heading.setPadding(0, 0, 0, Store.dp(this, 9));
    card.addView(heading);
    if (!QuranNotes.hasKhatmah(this)) {
      card.addView(Ui.tv(this, "ابدأ ختمة للقرآن كله من الآية دي، والورد صفحة في الجلسة.",
          14, Color.GRAY, false));
      Button start = Ui.btn(this, "ابدأ ختمة من هنا", Store.theme(this)[2], Store.theme(this)[0]);
      start.setOnClickListener(v -> {
        QuranNotes.createKhatmah(this, surah, ayah);
        refreshKhatmahCard(card);
      });
      card.addView(start);
      return;
    }
    String summary = QuranNotes.khatmahSummary(this);
    if (summary.length() > 0) {
      TextView s = Ui.tv(this, summary, 15, Store.tx(this), false);
      s.setLineSpacing(0, 1.4f);
      card.addView(s);
    }
    Button done = Ui.btn(this, "أتممت الورد", Store.theme(this)[2], Store.theme(this)[0]);
    done.setOnClickListener(v -> {
      if (QuranNotes.completeWird(this)) {
        Toast.makeText(this, "تقبّل الله — اتنقلت للورد اللي بعده", Toast.LENGTH_SHORT).show();
        refreshKhatmahCard(card);
      } else {
        Toast.makeText(this, "الختمة خلصت، ما شاء الله", Toast.LENGTH_SHORT).show();
      }
    });
    card.addView(done);
  }

  // ---- شريط التلاوة ----
  private void buildReciterCard(LinearLayout root) {
    LinearLayout card = Ui.card(this, root, "التلاوة");
    final Button reciterBtn = Ui.btn(this, "القارئ: " + QuranAudio.reciterLabel(this),
        Store.dark(this) ? 0xFF343B4D : 0xFFE6DCC3, Store.tx(this));
    reciterBtn.setOnClickListener(v -> {
      QuranAudio.toggleReciter(this);
      reciterBtn.setText("القارئ: " + QuranAudio.reciterLabel(this));
      if (playState != null) playState.setText(honestTimingNote());
    });
    card.addView(reciterBtn);

    playState = Ui.tv(this, honestTimingNote(), 13, Store.tx2(this), false);
    card.addView(playState);

    Button play = Ui.btn(this, "▶ استماع للآية", Store.theme(this)[2], Store.theme(this)[0]);
    play.setOnClickListener(v -> {
      if (QuranAudio.playingAyah() >= 0) {
        QuranAudio.stop();
        play.setText("▶ استماع للآية");
        playState.setText(honestTimingNote());
        return;
      }
      play.setText("■ إيقاف");
      playState.setText("بيتشغّل…");
      QuranAudio.playAyah(this, surah, ayah, () -> {
        play.setText("▶ استماع للآية");
        playState.setText(honestTimingNote());
      });
    });
    card.addView(play);
  }

  private String honestTimingNote() {
    if (QuranWordInfo.timingColumn(QuranAudio.reciter(this)) == null) {
      return "القارئ الحالي مفيش ليه توقيتات كلمات في البيانات، فالتشغيل من غير تظليل الكلمات.";
    }
    return "التشغيل بيتظلّل كلمة كلمة على صفحة المصحف (من توقيتات وحي).";
  }

  protected void onDestroy() {
    super.onDestroy();
    QuranAudio.stop();
  }
}
