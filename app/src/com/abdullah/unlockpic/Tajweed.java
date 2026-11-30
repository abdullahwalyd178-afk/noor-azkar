package com.abdullah.unlockpic;

import android.app.Activity;
import android.content.res.AssetManager;
import android.media.MediaPlayer;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * التجويد: الحفظ (نص السورة + تلاوتها) والمقاطع الصوتية للدروس.
 * كل الملفات محلية جوّه التطبيق؛ مفيش أي طلب شبكة.
 */
public class Tajweed extends Activity {
  private static final String MEM = "tj/mem";
  private static final String COURSE = "tj/course";

  private String tab = "mem";
  private LinearLayout tabsRow;
  private LinearLayout body;
  private ScrollView scroll;
  private TextView head;
  private MediaPlayer player;
  private String playing;

  protected void onCreate(Bundle b) {
    super.onCreate(b);
    String start = getIntent() == null ? null : getIntent().getStringExtra("tab");
    if (start != null && start.length() > 0) tab = start;
    LinearLayout all = new LinearLayout(this);
    all.setOrientation(LinearLayout.VERTICAL);
    all.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
    all.setBackgroundColor(Ui0.bgColor(this));

    LinearLayout band = new LinearLayout(this);
    band.setOrientation(LinearLayout.VERTICAL);
    band.setBackground(Ui0.band(this, "").getBackground());
    band.setPadding(Ui0.dp(this, 8), Ui0.dp(this, 8), Ui0.dp(this, 8), Ui0.dp(this, 8));
    LinearLayout top = new LinearLayout(this);
    top.setGravity(Gravity.CENTER_VERTICAL);
    Button back = flat("رجوع", 0xFFFFFFFF);
    back.setOnClickListener(v -> finish());
    top.addView(back);
    Button rights = flat("الحقوق", 0xFFFFFFFF);
    rights.setOnClickListener(v -> startActivity(new android.content.Intent(this, About.class)));
    top.addView(rights);
    head = Ui0.tv(this, "التجويد", 15, 0xFFFFFFFF, true);
    head.setGravity(Gravity.CENTER);
    top.addView(head, new LinearLayout.LayoutParams(0, -2, 1f));
    band.addView(top);
    all.addView(band);

    tabsRow = new LinearLayout(this);
    tabsRow.setGravity(Gravity.CENTER);
    tabsRow.setBackgroundColor(Ui0.cardColor(this));
    tabsRow.setPadding(Ui0.dp(this, 4), Ui0.dp(this, 8), Ui0.dp(this, 4), Ui0.dp(this, 8));
    all.addView(tabsRow);

    scroll = new ScrollView(this);
    scroll.setFillViewport(true);
    body = new LinearLayout(this);
    body.setOrientation(LinearLayout.VERTICAL);
    int p = Ui0.dp(this, 12);
    body.setPadding(p, p, p, Ui0.dp(this, 20));
    scroll.addView(body);
    all.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1f));

    setContentView(all);
    buildTabs();
    render();
  }

  private void buildTabs() {
    tabsRow.removeAllViews();
    String[][] defs = {{"lessons", "الدروس"}, {"mem", "الحفظ"}, {"curriculum", "المنهج"}};
    for (final String[] d : defs) {
      final boolean on = d[0].equals(tab);
      Button b = flat(d[1], on ? 0xFFFFFFFF : Ui0.txColor(this));
      b.setTextSize(13);
      b.setBackground(Ui0.round(on ? Ui0.ACC : Ui0.cardColor(this), 12, on ? 0 : Ui0.LINE, this));
      b.setOnClickListener(v -> {
        tab = d[0];
        buildTabs();
        render();
      });
      LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, Ui0.dp(this, 42), 1f);
      lp.setMargins(Ui0.dp(this, 4), 0, Ui0.dp(this, 4), 0);
      tabsRow.addView(b, lp);
    }
  }

  private void render() {
    body.removeAllViews();
    if ("curriculum".equals(tab)) renderCurriculum();
    else if ("mem".equals(tab)) renderMem();
    else renderLessons();
  }


  /** النصوص الشرحية للتجويد: مقدمة علم التجويد، والمصحف الملوّن بالأحكام. */
  private void renderSharh() {
    TextView note = Ui0.tv(this, "نصوص التجويد زي ما هي في التطبيق الأصلي، من غير أي تعديل.", 12, Ui0.tx2Color(this), false);
    note.setPadding(0, 0, 0, Ui0.dp(this, 8));
    body.addView(note);

    LinearLayout intro = Ui0.card(this);
    intro.addView(Ui0.tv(this, "مقدمة في علم التجويد", 16, Ui0.txColor(this), true));
    TextView is = Ui0.tv(this, "نص تعريفي عن التجويد وأحكامه · مكتوب بالإنجليزي زي الأصل", 12, Ui0.tx2Color(this), false);
    is.setPadding(0, Ui0.dp(this, 3), 0, 0);
    intro.addView(is);
    intro.setOnClickListener(v -> startActivity(new android.content.Intent(this, TajweedIntro.class)));
    body.addView(intro);

    LinearLayout mushaf = Ui0.card(this);
    mushaf.addView(Ui0.tv(this, "المصحف الملوّن للتجويد", 16, Ui0.txColor(this), true));
    TextView ms = Ui0.tv(this, "619 صفحة · أحكام التجويد بالألوان · بيتفتح جوّه التطبيق", 12, Ui0.tx2Color(this), false);
    ms.setPadding(0, Ui0.dp(this, 3), 0, 0);
    mushaf.addView(ms);
    mushaf.setOnClickListener(v -> startActivity(
        new android.content.Intent(this, PdfActivity.class).putExtra("asset", "tj/kk.pdf")));
    body.addView(mushaf);
  }

  private void renderCurriculum() {
    TextView note = Ui0.tv(this, "أسماء الدروس زي ما هي في التطبيق الأصلي. الدروس اللي ليها سورة بتفتح نصّها في تاب الحفظ.", 12, Ui0.tx2Color(this), false);
    note.setPadding(0, 0, 0, Ui0.dp(this, 8));
    body.addView(note);
    String[] heads = {"الحروف والحركات", "أحكام المد", "أحكام النون والميم", "السور"};
    int[] headAt = {0, 12, 23, 33};
    for (int i = 0; i < Lessons.LESSONS.length; i++) {
      for (int h = 0; h < headAt.length; h++) {
        if (headAt[h] == i) {
          TextView sec = Ui0.tv(this, heads[h], 14, Ui0.ACC, true);
          sec.setPadding(0, Ui0.dp(this, 10), 0, Ui0.dp(this, 4));
          body.addView(sec);
        }
      }
      final String title = Lessons.LESSONS[i][0];
      final int surah = Integer.parseInt(Lessons.LESSONS[i][1]);
      final int part = Integer.parseInt(Lessons.LESSONS[i][2]);
      LinearLayout card = Ui0.card(this);
      card.addView(Ui0.tv(this, title, 16, Ui0.txColor(this), false));
      if (surah > 0) {
        TextView sub = Ui0.tv(this, part > 0 ? "سورة " + surah + " · الجزء " + part : "سورة " + surah, 12, Ui0.tx2Color(this), false);
        sub.setPadding(0, Ui0.dp(this, 3), 0, 0);
        card.addView(sub);
      }
      card.setOnClickListener(v -> {
        String f = findMemo(surah, part);
        if (f != null) openMemo(f, surahName(surah), part > 0 ? "الجزء " + part : "");
        else toast("الدرس ده ملوش نص حفظ في البيانات المحلية");
      });
      body.addView(card);
    }
  }

  private String findMemo(int surah, int part) {
    if (surah <= 0) return null;
    for (String f : names(MEM, ".txt")) {
      if (leadingNumber(f) != surah) continue;
      int fp = 0;
      String base = f.substring(0, f.length() - 4);
      int i = base.lastIndexOf('_');
      if (i >= 0) {
        try {
          fp = Integer.parseInt(base.substring(i + 1));
        } catch (Exception ignored) {
        }
      }
      if (part == 0 || fp == part) return f;
    }
    return null;
  }


  private static final String[][] LESSON_NAMES = {
      {"Letters", "حروف"},
      {"Fathah", "فتحة"},
      {"Kasrah", "كسرة"},
      {"Dammah", "ضمة"},
      {"JazmorSukoon", "السكون"},
      {"MaddLetterAlif", "مد الألف"},
      {"MaddLetterYaa", "مد الياء"},
      {"MaddLetterWaaw", "مد الواو"},
      {"Tanween", "تنوين"},
      {"Shadda", "شدة"},
      {"MoonandSunLetters", "القمرية والشمسية"},
      {"Lafzatullah", "لفظة الله"},
      {"Qalqalah", "قلقلة"},
      {"Saktah", "سكتة"},
      {"LessonXXX", "مقاطع من غير درس محدد"},
  };

  private static String lessonLabel(String key) {
    if (key.startsWith("memorize/")) {
      String rest = key.substring("memorize/".length());
      int num = leadingNumber(rest + ".x");
      int part = 0;
      int i = rest.lastIndexOf('_');
      if (i > 0) {
        try {
          part = Integer.parseInt(rest.substring(i + 1));
        } catch (Exception ignored) {
        }
      }
      return surahName(num) + (part > 0 ? " · الجزء " + part : "");
    }
    for (String[] p : LESSON_NAMES) {
      if (p[0].equals(key)) return p[1];
    }
    return key;
  }

  private void renderLessons() {
    Map<String, Integer> counts = new LinkedHashMap<String, Integer>();
    for (String[] c : ClipMap.CLIPS) {
      Integer n = counts.get(c[1]);
      counts.put(c[1], n == null ? 1 : n + 1);
    }
    TextView note = Ui0.tv(this, "كل مقطع تحت درسُه، والنص اللي في الكارت هو المثال اللي بيتدرّب عليه. المعلَّم بـ«تقريبي» ربطه مبني على تحليل صوتي مش على بيانات صريحة من التطبيق الأصلي.", 12, Ui0.tx2Color(this), false);
    note.setPadding(0, 0, 0, Ui0.dp(this, 8));
    body.addView(note);
    for (Map.Entry<String, Integer> e : counts.entrySet()) {
      final String key = e.getKey();
      LinearLayout card = Ui0.card(this);
      card.addView(Ui0.tv(this, lessonLabel(key), 17, Ui0.txColor(this), true));
      TextView s = Ui0.tv(this, e.getValue() + " مقطع", 12, Ui0.tx2Color(this), false);
      s.setPadding(0, Ui0.dp(this, 3), 0, 0);
      card.addView(s);
      card.setOnClickListener(v -> openLesson(key));
      body.addView(card);
    }
  }

  private void openLesson(String key) {
    body.removeAllViews();
    LinearLayout back = Ui0.card(this);
    back.addView(Ui0.tv(this, "→ رجوع لكل الدروس", 13, Ui0.ACC, true));
    back.setOnClickListener(v -> render());
    body.addView(back);

    TextView head = Ui0.tv(this, lessonLabel(key), 19, Ui0.txColor(this), true);
    head.setPadding(0, Ui0.dp(this, 8), 0, Ui0.dp(this, 6));
    body.addView(head);

    int n = 0;
    for (final String[] c : ClipMap.CLIPS) {
      if (!c[1].equals(key)) continue;
      n++;
      LinearLayout card = Ui0.card(this);
      String txt = c[2];
      card.addView(Ui0.tv(this, txt.length() == 0 ? "مقطع " + n : txt, 21, Ui0.txColor(this), false));
      TextView sub = Ui0.tv(this, "مقطع " + n + (c[3].equals("1") ? "" : " · تقريبي"), 11, Ui0.tx2Color(this), false);
      sub.setPadding(0, Ui0.dp(this, 4), 0, 0);
      card.addView(sub);
      final String what = lessonLabel(key) + " · مقطع " + n;
      card.setOnClickListener(v -> playAsset(c[0], what));
      body.addView(card);
    }
    scroll.scrollTo(0, 0);
  }

  private void renderMem() {
    String[] names = names(MEM, ".txt");
    if (names.length == 0) {
      body.addView(Ui0.tv(this, "مفيش نصوص حفظ مضافة.", 15, Ui0.tx2Color(this), false));
      return;
    }
    TextView note = Ui0.tv(this, "اضغط على السورة تشوف نصّها وتسمع تلاوتها لو موجودة.", 12, Ui0.tx2Color(this), false);
    note.setPadding(0, 0, 0, Ui0.dp(this, 8));
    body.addView(note);
    for (String f : names) {
      int num = leadingNumber(f);
      String label = surahName(num);
      String part = partLabel(f);
      LinearLayout card = Ui0.card(this);
      card.addView(Ui0.tv(this, label, 17, Ui0.txColor(this), true));
      String sub = part.length() == 0 ? "سورة " + num : "سورة " + num + " · " + part;
      TextView s = Ui0.tv(this, sub, 12, Ui0.tx2Color(this), false);
      s.setPadding(0, Ui0.dp(this, 3), 0, 0);
      card.addView(s);
      card.setOnClickListener(v -> openMemo(f, label, part));
      body.addView(card);
    }
  }

  private void openMemo(String file, String label, String part) {
    body.removeAllViews();
    LinearLayout card = Ui0.card(this);
    card.addView(Ui0.tv(this, label + (part.length() == 0 ? "" : " · " + part), 17, Ui0.txColor(this), true));
    TextView text = Ui0.tv(this, readText(MEM + "/" + file), 20, Ui0.txColor(this), false);
    text.setLineSpacing(Ui0.dp(this, 6), 1.7f);
    text.setTextIsSelectable(true);
    text.setPadding(0, Ui0.dp(this, 10), 0, Ui0.dp(this, 6));
    card.addView(text);

    String audio = memoAudio(leadingNumber(file));
    if (audio != null) {
      Button play = flat("شغّل التلاوة", 0xFFFFFFFF);
      play.setBackground(Ui0.round(Ui0.ACC, 12, 0, this));
      play.setOnClickListener(v -> playAsset(MEM + "/" + audio, "التلاوة"));
      LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, Ui0.dp(this, 46));
      lp.setMargins(0, Ui0.dp(this, 10), 0, 0);
      card.addView(play, lp);
    } else {
      TextView no = Ui0.tv(this, "التلاوة مش مرفقة للسورة دي في النسخة المحلية.", 12, Ui0.tx2Color(this), false);
      no.setPadding(0, Ui0.dp(this, 10), 0, 0);
      card.addView(no);
    }
    body.addView(card);
    scroll.scrollTo(0, 0);
  }

  private String memoAudio(int num) {
    String[] names = names(MEM, null);
    String want = String.format("mem%03d", num);
    for (String n : names) {
      if (n.equalsIgnoreCase(want + ".mp3") || n.equalsIgnoreCase(want + ".m4a")) return n;
    }
    return null;
  }

  private void playAsset(String assetPath, String what) {
    if (assetPath.equals(playing) && player != null && player.isPlaying()) {
      player.pause();
      playing = null;
      toast("اتوقف: " + what);
      return;
    }
    stopPlayer();
    try {
      File out = new File(getCacheDir(), "tj_" + Math.abs(assetPath.hashCode()) + assetPath.substring(assetPath.lastIndexOf('.')));
      if (!out.exists() || out.length() == 0) {
        InputStream in = getAssets().open(assetPath);
        FileOutputStream fo = new FileOutputStream(out);
        byte[] buf = new byte[65536];
        int n;
        while ((n = in.read(buf)) > 0) fo.write(buf, 0, n);
        fo.close();
        in.close();
      }
      player = new MediaPlayer();
      player.setDataSource(out.getPath());
      player.prepare();
      player.start();
      playing = assetPath;
      toast("بيشتغل: " + what);
    } catch (Exception e) {
      toast("مش قادر يشغّل الملف ده");
      stopPlayer();
    }
  }

  private void stopPlayer() {
    if (player != null) {
      try {
        player.stop();
      } catch (Exception ignored) {
      }
      player.release();
      player = null;
    }
    playing = null;
  }

  protected void onDestroy() {
    stopPlayer();
    super.onDestroy();
  }

  private String[] names(String dir, String suffix) {
    try {
      AssetManager am = getAssets();
      String[] all = am.list(dir);
      if (all == null) return new String[0];
      List<String> out = new ArrayList<String>();
      for (String n : all) {
        if (suffix == null || n.endsWith(suffix)) out.add(n);
      }
      String[] arr = out.toArray(new String[0]);
      Arrays.sort(arr);
      return arr;
    } catch (Exception e) {
      return new String[0];
    }
  }

  private String readText(String assetPath) {
    try {
      InputStream in = getAssets().open(assetPath);
      ByteArrayOutputStream bo = new ByteArrayOutputStream();
      byte[] buf = new byte[8192];
      int n;
      while ((n = in.read(buf)) > 0) bo.write(buf, 0, n);
      in.close();
      String s = new String(bo.toByteArray(), "UTF-8");
      if (s.startsWith("\ufeff")) s = s.substring(1);
      return s;
    } catch (Exception e) {
      return "مش قادر أقرا النص.";
    }
  }

  private static int leadingNumber(String name) {
    int i = name.indexOf('_');
    if (i < 0) i = name.indexOf('.');
    String s = i > 0 ? name.substring(0, i) : name;
    StringBuilder d = new StringBuilder();
    for (int k = 0; k < s.length(); k++) {
      char c = s.charAt(k);
      if (c >= '0' && c <= '9') d.append(c);
      else if (d.length() > 0) break;
    }
    try {
      return Integer.parseInt(d.toString());
    } catch (Exception e) {
      return 0;
    }
  }

  private static String partLabel(String name) {
    String base = name.endsWith(".txt") ? name.substring(0, name.length() - 4) : name;
    int i = base.lastIndexOf('_');
    if (i < 0) return "";
    String tail = base.substring(i + 1);
    try {
      return "الجزء " + Integer.parseInt(tail);
    } catch (Exception e) {
      return "";
    }
  }

  private static String surahName(int n) {
    switch (n) {
      case 1: return "الفاتحة";
      case 36: return "يس";
      case 48: return "الفتح";
      case 67: return "الملك";
      case 68: return "القلم";
      case 78: return "النبأ";
      case 93: return "الضحى";
      case 94: return "الشرح";
      case 95: return "التين";
      case 96: return "العلق";
      case 97: return "القدر";
      case 98: return "البينة";
      case 99: return "الزلزلة";
      case 100: return "العاديات";
      case 101: return "القارعة";
      case 102: return "التكاثر";
      case 103: return "العصر";
      case 104: return "الهمزة";
      case 105: return "الفيل";
      case 106: return "قريش";
      case 107: return "الماعون";
      case 108: return "الكوثر";
      case 109: return "الكافرون";
      case 110: return "النصر";
      case 111: return "المسد";
      case 112: return "الإخلاص";
      case 113: return "الفلق";
      case 114: return "الناس";
      default: return "سورة رقم " + n;
    }
  }

  private Button flat(String label, int fg) {
    Button b = new Button(this);
    b.setText(label);
    b.setAllCaps(false);
    b.setTextSize(13);
    b.setTextColor(fg);
    b.setBackgroundColor(0x00000000);
    b.setMinWidth(Ui0.dp(this, 56));
    b.setMinHeight(Ui0.dp(this, 42));
    return b;
  }

  private void toast(String m) {
    android.widget.Toast.makeText(this, m, android.widget.Toast.LENGTH_SHORT).show();
  }
}
