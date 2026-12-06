package com.abdullah.unlockpic;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Pure-Java helpers for the Quran word sheet (no Android classes, so this file is unit-tested
 * on a plain JDK — see tests/QuranWordDataTest.java).
 *
 * Covers: QAC morphology line parsing, MASAQ display labels, qiraat phrase matching, Arabic
 * normalization (same rules as the web demo), HTML stripping for earab/tafsir text, and the
 * position-wise Warsh-vs-Hafs word diff.
 *
 * Data sources (all already on branch integration/all-features under app/assets/quran/):
 * morphology: quran-morphology.txt (QAC, GPL); i'rab: irab/MASAQ.db.gz (CC BY NC 3.0) +
 * tafsir/earab.json; qira'at: qiraat/qiraat.json.gz + qiraat/mushafs-4.json.gz (Quranpedia);
 * tafsir trio: tafsir/{muyassar,saady,katheer}.json.
 */
public final class QuranWordData {

  private QuranWordData() {}

  /** One morphology segment: one line of quran-morphology.txt. */
  public static final class Segment {
    public int surah, ayah, word, segment;
    public String token = "";
    public String pos = "";
    public String features = "";
  }

  /** Parse one morphology line: "sura:ayah:word:segment<TAB>token<TAB>POS<TAB>features". Null when malformed. */
  public static Segment parseMorphologyLine(String line) {
    if (line == null) return null;
    String[] f = line.split("\t", -1);
    if (f.length != 4) return null;
    String[] loc = f[0].split(":", -1);
    if (loc.length != 4) return null;
    try {
      Segment s = new Segment();
      s.surah = Integer.parseInt(loc[0]);
      s.ayah = Integer.parseInt(loc[1]);
      s.word = Integer.parseInt(loc[2]);
      s.segment = Integer.parseInt(loc[3]);
      s.token = f[1];
      s.pos = f[2];
      s.features = f[3];
      if (s.surah < 1 || s.ayah < 1 || s.word < 1 || s.segment < 1) return null;
      return s;
    } catch (NumberFormatException e) {
      return null;
    }
  }

  /** Key under which a word's segments are grouped: "surah:ayah:word". */
  public static String wordKey(int surah, int ayah, int word) {
    return surah + ":" + ayah + ":" + word;
  }

  /** Value of a KEY: in a '|' separated features string (e.g. ROOT:سرح), or "" when absent. */
  public static String feature(String features, String key) {
    if (features == null || key == null) return "";
    String want = key + ":";
    for (String part : features.split("\\|", -1)) {
      if (part.startsWith(want)) return part.substring(want.length());
    }
    return "";
  }

  /** Root letters of a segment (ROOT:), "" when the segment has none (prefixes/suffixes). */
  public static String rootOf(Segment s) {
    return s == null ? "" : feature(s.features, "ROOT");
  }

  /** Lemma of a segment (LEM:), "" when absent. */
  public static String lemmaOf(Segment s) {
    return s == null ? "" : feature(s.features, "LEM");
  }

  /** The stem segment of a word: the N/V segment, falling back to the first segment. */
  public static Segment stemSegment(List<Segment> segments) {
    if (segments == null || segments.isEmpty()) return null;
    for (Segment s : segments) {
      if ("N".equals(s.pos) || "PN".equals(s.pos) || "V".equals(s.pos)) return s;
    }
    return segments.get(0);
  }

  // ---- Arabic labels (mirror app/assets/quran/morphology-terms-ar.json) ----

  private static final Map<String, String> POS_LABELS = new HashMap<String, String>();
  private static final Map<String, String> FORM_LABELS = new HashMap<String, String>();
  private static final Map<String, String> CASE_LABELS = new HashMap<String, String>();
  static {
    POS_LABELS.put("N", "اسم");
    POS_LABELS.put("PN", "اسم علم");
    POS_LABELS.put("PRON", "ضمير");
    POS_LABELS.put("V", "فعل");
    POS_LABELS.put("P", "حرف جر");
    POS_LABELS.put("CONJ", "حرف عطف");
    POS_LABELS.put("NEG", "حرف نفي");
    POS_LABELS.put("ACC", "حرف نصب");
    POS_LABELS.put("AMD", "حرف استثناء");
    POS_LABELS.put("ANS", "حرف جواب");
    POS_LABELS.put("AVR", "حرف تحضيض");
    POS_LABELS.put("CAUS", "حرف سببية");
    POS_LABELS.put("CERT", "حرف تحقيق");
    POS_LABELS.put("CIRC", "حرف حال");
    POS_LABELS.put("COM", "حرف مقارنة");
    POS_LABELS.put("COND", "حرف شرط");
    POS_LABELS.put("EQ", "حرف مساواة");
    POS_LABELS.put("EXH", "حرف تحضيض");
    POS_LABELS.put("EXL", "حرف استثناء");
    POS_LABELS.put("FUT", "حرف استقبال");
    POS_LABELS.put("INC", "حرف ابتداء");
    POS_LABELS.put("INT", "حرف استفهام");
    POS_LABELS.put("INTR", "حرف اعتراض");
    POS_LABELS.put("LOC", "ظرف مكان");
    POS_LABELS.put("PRP", "حرف غاية");
    POS_LABELS.put("REM", "حرف استدراك");
    POS_LABELS.put("RES", "حرف حصر");
    POS_LABELS.put("RET", "حرف رجوع");
    POS_LABELS.put("SUP", "حرف زائد");
    POS_LABELS.put("SUR", "حرف مفاجأة");
    POS_LABELS.put("VOC", "حرف نداء");
    POS_LABELS.put("ADJ", "صفة");
    POS_LABELS.put("ADV", "ظرف");
    POS_LABELS.put("NUM", "عدد");
    POS_LABELS.put("DET", "أداة تعريف");
    POS_LABELS.put("T", "زمان");
    FORM_LABELS.put("VN", "مصدر");
    FORM_LABELS.put("ACT_PCPL", "اسم فاعل");
    FORM_LABELS.put("PASS_PCPL", "اسم مفعول");
    FORM_LABELS.put("PERF", "ماض");
    FORM_LABELS.put("IMPF", "مضارع");
    FORM_LABELS.put("IMPV", "أمر");
    CASE_LABELS.put("NOM", "مرفوع");
    CASE_LABELS.put("ACC", "منصوب");
    CASE_LABELS.put("GEN", "مجرور");
  }

  /** Arabic label for a part-of-speech tag; the raw tag when unknown. */
  public static String posLabel(String pos) {
    if (pos == null) return "";
    String l = POS_LABELS.get(pos);
    return l != null ? l : pos;
  }

  /** Arabic label for a word-form tag (VN/ACT_PCPL/...); "" when the tag is not a form. */
  public static String formLabel(String tag) {
    if (tag == null) return "";
    String l = FORM_LABELS.get(tag);
    return l != null ? l : "";
  }

  /** Arabic label for a case tag (NOM/ACC/GEN); "" when unknown. */
  public static String caseLabel(String tag) {
    if (tag == null) return "";
    String l = CASE_LABELS.get(tag);
    return l != null ? l : "";
  }

  /** Human-readable "نوع الكلمة" for a segment: form label + POS label (+ case when present). */
  public static String wordType(Segment s) {
    if (s == null) return "";
    StringBuilder b = new StringBuilder();
    for (String part : s.features.split("\\|", -1)) {
      String f = formLabel(part);
      if (f.length() > 0) {
        if (b.length() > 0) b.append("، ");
        b.append(f);
      }
    }
    String pos = posLabel(s.pos);
    if (pos.length() > 0) {
      if (b.length() > 0) b.append("، ");
      b.append(pos);
    }
    for (String part : s.features.split("\\|", -1)) {
      String c = caseLabel(part);
      if (c.length() > 0) {
        if (b.length() > 0) b.append("، ");
        b.append(c);
        break;
      }
    }
    return b.toString();
  }

  // ---- MASAQ display labels (English codes -> Arabic) ----

  private static final Map<String, String> TAG_LABELS = new HashMap<String, String>();
  private static final Map<String, String> ROLE_LABELS = new HashMap<String, String>();
  private static final Map<String, String> MASAQ_CASE_LABELS = new HashMap<String, String>();
  static {
    TAG_LABELS.put("GERUND", "مصدر");
    TAG_LABELS.put("DET", "أداة تعريف");
    TAG_LABELS.put("PREP", "حرف جر");
    TAG_LABELS.put("NOUN", "اسم");
    TAG_LABELS.put("NOUN_ABSTRACT", "اسم");
    TAG_LABELS.put("NOUN_PROP", "اسم علم");
    TAG_LABELS.put("IV", "فعل مضارع");
    TAG_LABELS.put("PV", "فعل ماض");
    TAG_LABELS.put("CV", "فعل أمر");
    TAG_LABELS.put("OBJ_PRON", "ضمير مفعول");
    TAG_LABELS.put("SUBJ_PRON", "ضمير فاعل");
    TAG_LABELS.put("POSS_PRON", "ضمير ملكية");
    TAG_LABELS.put("CASE_DEF_ACC", "تنوين نصب");
    TAG_LABELS.put("CASE_DEF_NOM", "تنوين رفع");
    TAG_LABELS.put("CASE_DEF_GEN", "تنوين جر");
    TAG_LABELS.put("CASE_INDEF_ACC", "تنوين نصب");
    TAG_LABELS.put("CASE_INDEF_NOM", "تنوين رفع");
    TAG_LABELS.put("CASE_INDEF_GEN", "تنوين جر");
    TAG_LABELS.put("IMPERF_PREF", "بادئة مضارع");
    TAG_LABELS.put("CONJ", "حرف عطف");
    TAG_LABELS.put("NEG", "حرف نفي");
    TAG_LABELS.put("DEM_PRON", "اسم إشارة");
    TAG_LABELS.put("REL_PRON", "اسم موصول");
    TAG_LABELS.put("INTERROG", "أداة استفهام");
    TAG_LABELS.put("COND", "أداة شرط");
    ROLE_LABELS.put("SUBJ", "مبتدأ / فاعل");
    ROLE_LABELS.put("CONJ_N", "معطوف");
    ROLE_LABELS.put("PREP_OBJ", "مجرور");
    ROLE_LABELS.put("OBJ", "مفعول به");
    ROLE_LABELS.put("AGNT", "فاعل");
    ROLE_LABELS.put("NON_INFLECT", "مبني");
    ROLE_LABELS.put("PRED", "خبر");
    ROLE_LABELS.put("ADJ", "نعت");
    ROLE_LABELS.put("ADV", "حال / ظرف");
    ROLE_LABELS.put("GEN", "مضاف إليه");
    ROLE_LABELS.put("VOC", "منادى");
    MASAQ_CASE_LABELS.put("NOMINATIVE", "مرفوع");
    MASAQ_CASE_LABELS.put("ACCUSATIVE", "منصوب");
    MASAQ_CASE_LABELS.put("GENITIVE", "مجرور");
    MASAQ_CASE_LABELS.put("INVARIABLE", "مبني");
  }

  public static String tagLabel(String tag) {
    if (tag == null) return "";
    String l = TAG_LABELS.get(tag);
    return l != null ? l : tag;
  }

  public static String roleLabel(String role) {
    if (role == null) return "";
    String l = ROLE_LABELS.get(role);
    return l != null ? l : role;
  }

  public static String masaqCaseLabel(String c) {
    if (c == null) return "";
    String l = MASAQ_CASE_LABELS.get(c);
    return l != null ? l : c;
  }

  // ---- Arabic normalization (same rules as the web demo) ----

  /**
   * Normalize Arabic for comparison: strip tashkeel (U+064B–U+0655), the superscript alef
   * (U+0670), tatweel, and the small Quranic annotation marks (U+06D6–U+06DC, U+06DF–U+06E8,
   * U+06EA–U+06ED — e.g. the trailing mark on تَسْرِيحٌۢ); normalize أإآٱ to ا, ى to ي, ة to ه.
   */
  public static String norm(String s) {
    if (s == null) return "";
    StringBuilder b = new StringBuilder(s.length());
    for (int i = 0; i < s.length(); i++) {
      char c = s.charAt(i);
      if ((c >= '\u064B' && c <= '\u0655') || c == '\u0670' || c == '\u0640'
          || (c >= '\u06D6' && c <= '\u06DC') || (c >= '\u06DF' && c <= '\u06E8')
          || (c >= '\u06EA' && c <= '\u06ED')) continue;
      if (c == '\u0623' || c == '\u0625' || c == '\u0622' || c == '\u0671') c = '\u0627';
      else if (c == '\u0649') c = '\u064A';
      else if (c == '\u0629') c = '\u0647';
      b.append(c);
    }
    return b.toString();
  }

  /** True when a qiraat variant phrase covers the tapped word (phrase containment, either way). */
  public static boolean phraseMatchesWord(String phrase, String tappedWord) {
    String p = norm(phrase);
    String t = norm(tappedWord);
    if (p.length() == 0 || t.length() == 0) return false;
    if (p.contains(t) || t.contains(p)) return true;
    int sp = p.indexOf(' ');
    String first = sp > 0 ? p.substring(0, sp) : p;
    return t.contains(first);
  }

  /** Strip HTML tags and collapse whitespace (earab / tafsir display). */
  public static String stripHtml(String html) {
    if (html == null) return "";
    String s = html.replaceAll("<[^>]*>", " ");
    s = s.replace("&nbsp;", " ").replace("&quot;", "\"").replace("&amp;", "&")
        .replace("&lt;", "<").replace("&gt;", ">");
    return s.replaceAll("\\s+", " ").trim();
  }

  /**
   * Letter-preserving normalization for the Warsh-vs-Hafs diff: strip tashkeel, tatweel and the
   * small Quranic annotation marks, but KEEP the base letters (أ/إ/آ/ٱ, ى, ة, ئ, ؤ and the
   * dagger alef U+0670) — those are exactly the orthographic differences between the readings
   * (e.g. Hafs تَأْخُذُوا vs Warsh تَاخُذُوا, Hafs مَـٰلِكِ vs Warsh مَلِكِ).
   */
  public static String normLetters(String s) {
    if (s == null) return "";
    StringBuilder b = new StringBuilder(s.length());
    for (int i = 0; i < s.length(); i++) {
      char c = s.charAt(i);
      if ((c >= '\u064B' && c <= '\u0655') || c == '\u0640'
          || (c >= '\u06D6' && c <= '\u06DC') || (c >= '\u06DF' && c <= '\u06E8')
          || (c >= '\u06EA' && c <= '\u06ED')) continue;
      b.append(c);
    }
    return b.toString();
  }

  /**
   * Position-wise Warsh-vs-Hafs word diff: true[i] when word i differs under normLetters().
   * Returns null when the two texts have different word counts (show Warsh unmarked instead).
   */
  public static boolean[] warshDiff(String hafsText, String warshText) {
    if (hafsText == null || warshText == null) return null;
    String[] h = hafsText.trim().split("\\s+");
    String[] w = warshText.trim().split("\\s+");
    if (h.length != w.length) return null;
    boolean[] diff = new boolean[h.length];
    for (int i = 0; i < h.length; i++) diff[i] = !normLetters(h[i]).equals(normLetters(w[i]));
    return diff;
  }

  /** Split text into words on whitespace (empty-safe). */
  public static List<String> words(String text) {
    List<String> out = new ArrayList<String>();
    if (text == null) return out;
    for (String w : text.trim().split("\\s+")) {
      if (w.length() > 0) out.add(w);
    }
    return out;
  }
}
