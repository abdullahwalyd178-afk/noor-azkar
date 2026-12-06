import com.abdullah.unlockpic.TajweedRules;

import java.util.List;

/**
 * Plain-JDK tests for TajweedRules: the colouring the text reader shows must come from marks that
 * are actually in the Uthmani script, and must not fire on words that carry no such mark.
 */
public class TajweedRulesTest {
  static int pass = 0, fail = 0;

  static void ok(boolean c, String msg) { if (c) pass++; else { fail++; System.out.println("FAIL: " + msg); } }

  static int count(String ayah, int rule) { return TajweedRules.counts(ayah)[rule]; }

  public static void main(String[] args) {
    // غنة: noon or meem with a shadda
    ok(count("إِنَّ", TajweedRules.GHUNNA) == 1, "إِنَّ has one ghunna");
    ok(count("ثُمَّ", TajweedRules.GHUNNA) == 1, "ثُمَّ has one ghunna");
    ok(count("عَمَّ", TajweedRules.GHUNNA) == 1, "عَمَّ has one ghunna");

    // إخفاء: noon sakinah + one of the ikhfa letters
    ok(count("أَنْزَلَ", TajweedRules.IKHFA) == 1, "أَنْزَلَ is ikhfa (ن + ز)");
    ok(count("مِنْ قَبْلِ", TajweedRules.IKHFA) == 1, "مِنْ قَبْلِ is ikhfa (ن + ق)");

    // إدغام: noon sakinah + one of يرملون
    ok(count("مِن مَّاءٍ", TajweedRules.IDGHAM) == 1, "مِن مَّاءٍ is idgham (ن + م)");
    ok(count("مِن رَّبِّهِمْ", TajweedRules.IDGHAM) == 1, "مِن رَّبِّهِمْ is idgham (ن + ر)");

    // إقلاب: noon sakinah + ب
    ok(count("مِن بَعْدِ", TajweedRules.IQLAB) == 1, "مِن بَعْدِ is iqlab (ن + ب)");

    // إظهار: noon sakinah + one of ءهعحغخ
    ok(count("مِنْ عِلْمٍ", TajweedRules.IZHAR) == 1, "مِنْ عِلْمٍ is izhar (ن + ع)");
    ok(count("أَنْعَمْتَ", TajweedRules.IZHAR) == 1, "أَنْعَمْتَ is izhar (ن + ع)");

    // قلقلة: ق ط ب ج د with a sukoon
    ok(count("يَقْطَعُ", TajweedRules.QALQALAH) == 1, "يَقْطَعُ has qalqalah on the qaf");
    ok(count("يَجْعَلُ", TajweedRules.QALQALAH) == 1, "يَجْعَلُ has qalqalah on the jeem");

    // Nothing is coloured without an explicit mark in the script.
    ok(count("كِتَابٌ", TajweedRules.QALQALAH) == 0, "كِتَابٌ is not coloured (stopping qalqalah is not in the script)");
    ok(count("أَحَدٌ", TajweedRules.QALQALAH) == 0, "أَحَدٌ is not coloured (waqf-only qalqalah)");
    ok(TajweedRules.spans("قُلْ هُوَ اللَّهُ أَحَدٌ").isEmpty(), "no rule fires on a plain ayah");
    ok(TajweedRules.spans("بِسْمِ اللَّهِ الرَّحْمَٰنِ الرَّحِيمِ").isEmpty(), "the basmala carries no coloured rule");

    // Spans are in reading order, inside the text, and never overlap.
    String ayah = "إِنَّ اللَّهَ مَعَ الَّذِينَ اتَّقَوْا وَالَّذِينَ هُم مُّحْسِنُونَ";
    List<TajweedRules.Span> spans = TajweedRules.spans(ayah);
    ok(!spans.isEmpty(), "a full ayah yields spans");
    int previousEnd = -1;
    boolean ordered = true, inside = true;
    for (TajweedRules.Span s : spans) {
      if (s.start < previousEnd) ordered = false;
      if (s.start < 0 || s.end > ayah.length() || s.start >= s.end) inside = false;
      previousEnd = s.end;
    }
    ok(ordered, "spans do not overlap and are in order");
    ok(inside, "every span lies inside the ayah text");

    // A span covers the letter and its marks, never a bare mark alone.
    TajweedRules.Span first = TajweedRules.spans("إِنَّ").get(0);
    ok(first.start == 2 && first.end == 5, "the ghunna span covers نَّ whole (got " + first + ")");

    // The model is not used here: this class must stay free of Android and of any asset loading.
    ok(TajweedRules.NAMES.length == 6, "six rules are named for the legend");

    System.out.println("TajweedRulesTest: " + pass + " passed, " + fail + " failed");
    if (fail > 0) System.exit(1);
  }
}
