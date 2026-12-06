package com.abdullah.unlockpic;

import android.content.*;

import android.graphics.*;

import android.graphics.drawable.GradientDrawable;

import android.util.TypedValue;

import org.json.*;

import java.util.*;

public class Store {

  static final String[] DEF = {

    "سُبْحَانَ اللَّهِ وَبِحَمْدِهِ",

    "سُبْحَانَ اللَّهِ الْعَظِيمِ",

    "سُبْحَانَ اللَّهِ وَبِحَمْدِهِ، سُبْحَانَ اللَّهِ الْعَظِيمِ",

    "أَسْتَغْفِرُ اللَّهَ الْعَظِيمَ وَأَتُوبُ إِلَيْهِ",

    "أَسْتَغْفِرُ اللَّهَ الَّذِي لَا إِلَهَ إِلَّا هُوَ الْحَيَّ الْقَيُّومَ وَأَتُوبُ إِلَيْهِ",

    "اللَّهُمَّ صَلِّ وَسَلِّمْ عَلَى نَبِيِّنَا مُحَمَّدٍ ﷺ",

    "لَا حَوْلَ وَلَا قُوَّةَ إِلَّا بِاللَّهِ",

    "الْحَمْدُ لِلَّهِ",

    "اللَّهُ أَكْبَرُ",

    "لَا إِلَهَ إِلَّا اللَّهُ",

    "سُبْحَانَ اللَّهِ وَالْحَمْدُ لِلَّهِ وَلَا إِلَهَ إِلَّا اللَّهُ وَاللَّهُ أَكْبَرُ",

    "لَا إِلَهَ إِلَّا اللَّهُ وَحْدَهُ لَا شَرِيكَ لَهُ، لَهُ الْمُلْكُ وَلَهُ الْحَمْدُ وَهُوَ عَلَى كُلِّ شَيْءٍ قَدِيرٌ",

    "حَسْبِيَ اللَّهُ لَا إِلَهَ إِلَّا هُوَ عَلَيْهِ تَوَكَّلْتُ وَهُوَ رَبُّ الْعَرْشِ الْعَظِيمِ",

    "حَسْبُنَا اللَّهُ وَنِعْمَ الْوَكِيلُ",

    "مَا شَاءَ اللَّهُ لَا قُوَّةَ إِلَّا بِاللَّهِ",

    "إِنَّا لِلَّهِ وَإِنَّا إِلَيْهِ رَاجِعُونَ",

    "أَعُوذُ بِكَلِمَاتِ اللَّهِ التَّامَّاتِ مِنْ شَرِّ مَا خَلَقَ",

    "سُبْحَانَ اللَّهِ وَبِحَمْدِهِ عَدَدَ خَلْقِهِ وَرِضَا نَفْسِهِ وَزِنَةَ عَرْشِهِ وَمِدَادَ كَلِمَاتِهِ",

    "رَضِيتُ بِاللَّهِ رَبًّا وَبِالْإِسْلَامِ دِينًا وَبِمُحَمَّدٍ ﷺ نَبِيًّا",

    "بِسْمِ اللَّهِ الَّذِي لَا يَضُرُّ مَعَ اسْمِهِ شَيْءٌ فِي الْأَرْضِ وَلَا فِي السَّمَاءِ وَهُوَ السَّمِيعُ الْعَلِيمُ",

    "لَا إِلَهَ إِلَّا أَنْتَ سُبْحَانَكَ إِنِّي كُنْتُ مِنَ الظَّالِمِينَ",

    "اللَّهُمَّ إِنَّكَ عَفُوٌّ تُحِبُّ الْعَفْوَ فَاعْفُ عَنِّي",

    "يَا مُقَلِّبَ الْقُلُوبِ ثَبِّتْ قَلْبِي عَلَى دِينِكَ",

    "اللَّهُمَّ أَعِنِّي عَلَى ذِكْرِكَ وَشُكْرِكَ وَحُسْنِ عِبَادَتِكَ",

    "اللَّهُمَّ إِنِّي أَسْأَلُكَ الْهُدَى وَالتُّقَى وَالْعَفَافَ وَالْغِنَى",

    "اللَّهُمَّ اغْفِرْ لِي ذَنْبِي كُلَّهُ، دِقَّهُ وَجِلَّهُ، وَأَوَّلَهُ وَآخِرَهُ، وَعَلَانِيَتَهُ وَسِرَّهُ",

    "اللَّهُمَّ إِنِّي أَعُوذُ بِكَ مِنَ الْهَمِّ وَالْحَزَنِ، وَالْعَجْزِ وَالْكَسَلِ، وَالْبُخْلِ وَالْجُبْنِ، وَضَلَعِ الدَّيْنِ وَغَلَبَةِ الرِّجَالِ",

    "اللَّهُمَّ لَا سَهْلَ إِلَّا مَا جَعَلْتَهُ سَهْلًا، وَأَنْتَ تَجْعَلُ الْحَزْنَ إِذَا شِئْتَ سَهْلًا",

    "اللَّهُمَّ رَحْمَتَكَ أَرْجُو فَلَا تَكِلْنِي إِلَى نَفْسِي طَرْفَةَ عَيْنٍ، وَأَصْلِحْ لِي شَأْنِي كُلَّهُ، لَا إِلَهَ إِلَّا أَنْتَ",

    "اللَّهُمَّ أَصْلِحْ لِي دِينِي الَّذِي هُوَ عِصْمَةُ أَمْرِي، وَأَصْلِحْ لِي دُنْيَايَ الَّتِي فِيهَا مَعَاشِي، وَأَصْلِحْ لِي آخِرَتِي الَّتِي فِيهَا مَعَادِي، وَاجْعَلِ الْحَيَاةَ زِيَادَةً لِي فِي كُلِّ خَيْرٍ، وَاجْعَلِ الْمَوْتَ رَاحَةً لِي مِنْ كُلِّ شَرٍّ",

    "اللَّهُمَّ إِنِّي أَسْأَلُكَ الْجَنَّةَ وَأَعُوذُ بِكَ مِنَ النَّارِ",

    "اللَّهُمَّ إِنِّي أَسْأَلُكَ عِلْمًا نَافِعًا، وَرِزْقًا طَيِّبًا، وَعَمَلًا مُتَقَبَّلًا",

    "رَبَّنَا آتِنَا فِي الدُّنْيَا حَسَنَةً وَفِي الْآخِرَةِ حَسَنَةً وَقِنَا عَذَابَ النَّارِ",

    "رَبَّنَا لَا تُؤَاخِذْنَا إِنْ نَسِينَا أَوْ أَخْطَأْنَا",

    "رَبِّ اشْرَحْ لِي صَدْرِي وَيَسِّرْ لِي أَمْرِي",

    "رَبِّ زِدْنِي عِلْمًا",

    "رَبَّنَا تَقَبَّلْ مِنَّا إِنَّكَ أَنْتَ السَّمِيعُ الْعَلِيمُ",

    "رَبَّنَا ظَلَمْنَا أَنْفُسَنَا وَإِنْ لَمْ تَغْفِرْ لَنَا وَتَرْحَمْنَا لَنَكُونَنَّ مِنَ الْخَاسِرِينَ",

    "رَبَّنَا هَبْ لَنَا مِنْ أَزْوَاجِنَا وَذُرِّيَّاتِنَا قُرَّةَ أَعْيُنٍ وَاجْعَلْنَا لِلْمُتَّقِينَ إِمَامًا",

    "رَبِّ اجْعَلْنِي مُقِيمَ الصَّلَاةِ وَمِنْ ذُرِّيَّتِي، رَبَّنَا وَتَقَبَّلْ دُعَاءِ",

    "رَبَّنَا لَا تُزِغْ قُلُوبَنَا بَعْدَ إِذْ هَدَيْتَنَا وَهَبْ لَنَا مِنْ لَدُنْكَ رَحْمَةً إِنَّكَ أَنْتَ الْوَهَّابُ",

    "رَبِّ ارْحَمْهُمَا كَمَا رَبَّيَانِي صَغِيرًا",

    "رَبَّنَا اغْفِرْ لِي وَلِوَالِدَيَّ وَلِلْمُؤْمِنِينَ يَوْمَ يَقُومُ الْحِسَابُ",

    "رَبَّنَا آتِنَا مِنْ لَدُنْكَ رَحْمَةً وَهَيِّئْ لَنَا مِنْ أَمْرِنَا رَشَدًا",

    "رَبِّ إِنِّي لِمَا أَنْزَلْتَ إِلَيَّ مِنْ خَيْرٍ فَقِيرٌ",

    "اللَّهُمَّ أَحْسِنْ عَاقِبَتَنَا فِي الْأُمُورِ كُلِّهَا، وَأَجِرْنَا مِنْ خِزْيِ الدُّنْيَا وَعَذَابِ الْآخِرَةِ",

    "اللَّهُمَّ ثَبِّتْنِي بِالْقَوْلِ الثَّابِتِ فِي الْحَيَاةِ الدُّنْيَا وَفِي الْآخِرَةِ"

  };

  static String normArabic(String value) { return ArabicSearch.normalize(value); }

  // WP4: both defaults are now true — a fresh install opens in the dark warm
  // "comfortable night mode" (0xFF17130F bg, 0xFFF2E7D6 text). Settings can
  // still turn either off; warm-on forces dark-on in SettingsActivity, and
  // warm=true with dark=false stays a valid light-warm state.
  static boolean dark(Context c) { return p(c).getBoolean("dark", true); }

  /** Comfortable night mode: the dark theme with a warm, low-blue palette. */

  static boolean warm(Context c) { return p(c).getBoolean("warm", true); }

  static float fs(Context c) { int k = p(c).getInt("fs", 1); return k == 0 ? 0.9f : (k == 2 ? 1.2f : (k == 3 ? 1.4f : 1f)); }

  static int bg(Context c) { return dark(c) ? (warm(c) ? 0xFF17130F : 0xFF14171F) : (warm(c) ? 0xFFF6EFE2 : 0xFFF4EFE4); }

  static int cardBg(Context c) { return dark(c) ? (warm(c) ? 0xFF231D17 : 0xFF222733) : Color.WHITE; }

  static int tx(Context c) { return dark(c) ? (warm(c) ? 0xFFF2E7D6 : 0xFFEDEDF2) : 0xFF222222; }

  static int tx2(Context c) { return dark(c) ? (warm(c) ? 0xFFC9B9A2 : 0xFFB4B9C6) : 0xFF666666; }

  static String asset(Context c, String name) {
    try (java.io.InputStream in = c.getAssets().open(name);
         java.io.ByteArrayOutputStream bo = new java.io.ByteArrayOutputStream()) {
      byte[] buf = new byte[8192]; int n;
      while ((n = in.read(buf)) > 0) bo.write(buf, 0, n);
      return bo.toString("UTF-8");
    } catch (Exception e) {
      CrashLog.handled(c, e);
      new android.os.Handler(android.os.Looper.getMainLooper()).post(() ->
          android.widget.Toast.makeText(c.getApplicationContext(), "تعذّر تحميل أحد ملفات المحتوى.", android.widget.Toast.LENGTH_SHORT).show());
      return "[]";
    }
  }

  static String today() { return new java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US).format(new java.util.Date()); }

  static int zget(Context c, String key) { return p(c).getInt("zp|" + today() + "|" + key, -1); }

  static void zput(Context c, String key, int v) { p(c).edit().putInt("zp|" + today() + "|" + key, v).apply(); }

  static boolean isFav(Context c, String id) { return p(c).getStringSet("favs", new HashSet<String>()).contains(id); }

  static void toggleFav(Context c, String id) {

    Set<String> s = new HashSet<String>(p(c).getStringSet("favs", new HashSet<String>()));

    if (!s.remove(id)) s.add(id);

    p(c).edit().putStringSet("favs", s).apply();

  }

  static SharedPreferences p(Context c) { return c.getSharedPreferences("s", 0); }

  static JSONArray azkar(Context c) {

    String s = p(c).getString("azkar2", null);

    try { if (s != null) return new JSONArray(s); } catch (Exception e) {}

    JSONArray a = new JSONArray();

    try {

      for (String t : DEF) a.put(new JSONObject().put("t", t).put("n", 1).put("on", true).put("b", true));

    } catch (Exception e) {}

    try {

      JSONArray old = new JSONArray(p(c).getString("azkar", "[]"));

      for (int i = 0; i < old.length(); i++) { JSONObject o = old.optJSONObject(i); if (o != null && !o.optBoolean("b", true)) a.put(o); }

    } catch (Exception e) {}

    saveAzkar(c, a);

    return a;

  }

  static void saveAzkar(Context c, JSONArray a) { p(c).edit().putString("azkar2", a.toString()).apply(); }

  static List<String> expanded(Context c) {

    List<AzkarExpansion.Entry> entries = new ArrayList<AzkarExpansion.Entry>();

    JSONArray a = azkar(c);

    for (int i = 0; i < a.length(); i++) {

      JSONObject o = a.optJSONObject(i);

      if (o == null) continue;

      String kind = !o.optBoolean("b", false) ? "pc_custom" : (AzkarExpansion.isDua(o.optString("t", "")) ? "pc_dua" : "pc_dhikr");

      if (!p(c).getBoolean(kind, true)) continue;

      entries.add(new AzkarExpansion.Entry(

          o.optString("t", ""), o.optBoolean("on", true), o.optInt("n", 1)));

    }

    return AzkarExpansion.expand(entries);

  }

  static String nextPopupZekr(Context c) {

    List<String> l = expanded(c);

    if (l.isEmpty()) return null;

    int i = p(c).getInt("idx", 0);

    p(c).edit().putInt("idx", i + 1).apply();

    return l.get(i % l.size());

  }

  static String randomZekr(Context c) {

    List<String> l = expanded(c);

    if (l.isEmpty()) return "اللهم صلِّ وسلِّم على نبينا محمد ﷺ";

    return l.get(new Random().nextInt(l.size()));

  }

  static int dp(Context c, float v) {

    return (int) TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, v, c.getResources().getDisplayMetrics());

  }

  static GradientDrawable box(int color, int radiusDp, Context c, int strokeColor, int strokeDp) {

    GradientDrawable g = new GradientDrawable();

    g.setColor(color); g.setCornerRadius(dp(c, radiusDp));

    if (strokeDp > 0) g.setStroke(dp(c, strokeDp), strokeColor);

    return g;

  }

  static GradientDrawable grad(int c1, int c2, int radiusDp, Context c, int strokeColor, int strokeDp) {

    GradientDrawable g = new GradientDrawable(GradientDrawable.Orientation.TL_BR, new int[]{c1, c2});

    g.setCornerRadius(dp(c, radiusDp));

    if (strokeDp > 0) g.setStroke(dp(c, strokeDp), strokeColor);

    return g;

  }


  static final int[][] THEMES = {

    {0xFF06214F, 0xFF0B5FCC, 0xFFF0C43C}, {0xFF0B3D2E, 0xFF1F8A5B, 0xFFF4D35E},

    {0xFF2A1450, 0xFF6A3FC8, 0xFFFFC857}, {0xFF101418, 0xFF2B3A55, 0xFFF0C43C},

    {0xFF4A0F1E, 0xFF7A1F36, 0xFFE8C068},

    {0xFF5A3410, 0xFFC77A2E, 0xFFFFE2A8}, {0xFF5A1F3A, 0xFFD0668F, 0xFFFFD6E4},

    {0xFF0B3A63, 0xFF3E8FD0, 0xFFDDF0FF}, {0xFF4A3A12, 0xFFB8962E, 0xFFFFF1B8}};

  static final String[] THEME_NAMES = {"أزرق وذهبي", "أخضر", "بنفسجي", "داكن", "عنابي وذهبي", "عنبر الشروق", "وردي", "أزرق سماوي", "أصفر المصحف"};

  static int[] theme(Context c) { return THEMES[Math.max(0, Math.min(THEMES.length - 1, p(c).getInt("theme", 1)))]; }

  static org.json.JSONArray deeds(Context c) {

    String today = new java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US).format(new java.util.Date());

    org.json.JSONArray a;

    try { a = new org.json.JSONArray(p(c).getString("deeds", "")); } catch (Exception e) {

      a = new org.json.JSONArray();

      String[] d = {"ورد القرآن", "أذكار الصباح", "أذكار المساء", "صلاة الضحى", "الصلاة على النبي ﷺ", "صدقة"};

      try { for (String x : d) a.put(new org.json.JSONObject().put("t", x).put("d", false)); } catch (Exception ex) {}

    }

    if (!today.equals(p(c).getString("deeds_day", ""))) {

      for (int i = 0; i < a.length(); i++) { try { a.getJSONObject(i).put("d", false); } catch (Exception e) {} }

      p(c).edit().putString("deeds_day", today).apply();

      saveDeeds(c, a);

    }

    return a;

  }

  static void saveDeeds(Context c, org.json.JSONArray a) { p(c).edit().putString("deeds", a.toString()).apply(); }

}
