package com.abdullah.unlockpic;

import android.content.Context;
import android.graphics.Color;
import android.text.SpannableStringBuilder;
import android.text.Spanned;
import android.text.style.ForegroundColorSpan;

import org.json.JSONArray;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.zip.GZIPInputStream;

/**
 * Three bundled tafsirs, read offline from assets/tafsir/&lt;key&gt;/&lt;surah&gt;.gz (gzip of
 * [[fromAyah,toAyah,text],...]). Source: spa5k/tafsir_api (open data). The words are stored
 * untouched; {@link #clean} only reflows them for reading (drops the {1} ayah markers, turns the
 * source's braces into ornate Quran brackets, joins hard-wrapped lines into paragraphs).
 */
public final class Tafsir {
  public static final String[] KEYS = {"muyassar", "kathir", "saadi"};
  public static final String[] NAMES = {"التفسير الميسر", "تفسير ابن كثير", "تفسير السعدي"};
  public static final String[] SHORT = {"الميسر", "ابن كثير", "السعدي"};
  public static final String[] AUTHORS = {"مجمع الملك فهد", "ابن كثير (ت 774هـ)", "السعدي (ت 1376هـ)"};

  private Tafsir() {}

  /** The tafsir text covering this ayah, or an empty string when none is bundled. */
  public static String forAyah(Context c, String key, int surah, int ayah) {
    try {
      InputStream in = new GZIPInputStream(c.getAssets().open("tafsir/" + key + "/" + surah + ".gz"));
      ByteArrayOutputStream out = new ByteArrayOutputStream();
      byte[] buf = new byte[16384];
      int n;
      while ((n = in.read(buf)) > 0) out.write(buf, 0, n);
      in.close();
      JSONArray rows = new JSONArray(out.toString("UTF-8"));
      for (int i = 0; i < rows.length(); i++) {
        JSONArray r = rows.getJSONArray(i);
        if (ayah >= r.getInt(0) && ayah <= r.getInt(1)) return r.getString(2);
      }
    } catch (Throwable ignored) {
    }
    return "";
  }

  /** Reflow the source text for reading. Wording is never changed, only the layout. */
  public static String clean(String raw) {
    if (raw == null) return "";
    String s = raw.replace('\u00A0', ' ').replace("\r", "");
    // "{1}" / "{1، 2}" are the source's ayah markers, not text: they start a new paragraph.
    s = s.replaceAll("\\{\\s*\\d+\\s*(?:[\u060C,\\-\u2013]\\s*\\d+\\s*)*\\}", "\n\n");
    // Any remaining braces quote the Quran itself; draw them as ornate brackets.
    s = s.replace('{', '\uFD3F').replace('}', '\uFD3E');
    String[] blocks = s.split("\n\\s*\n");
    StringBuilder out = new StringBuilder();
    for (String b : blocks) {
      String p = b.replaceAll("[ \\t]*\\n[ \\t]*", " ").replaceAll(" {2,}", " ").trim();
      if (p.isEmpty()) continue;
      if (out.length() > 0) out.append("\n\n");
      out.append(p);
    }
    return out.toString();
  }

  /** One entry per paragraph, ready for one TextView each. */
  public static List<String> paragraphs(String cleaned) {
    List<String> out = new ArrayList<String>();
    if (cleaned == null) return out;
    for (String p : cleaned.split("\n\n")) {
      String t = p.trim();
      if (t.length() > 0) out.add(t);
    }
    return out;
  }

  /** The same text with the Quran quotations in green, so the tafsir reads like the mushaf. */
  public static CharSequence styled(String cleaned, int quoteColor) {
    SpannableStringBuilder b = new SpannableStringBuilder(cleaned == null ? "" : cleaned);
    int i = 0;
    while (i < b.length()) {
      int open = b.toString().indexOf('\uFD3F', i);
      if (open < 0) break;
      int close = b.toString().indexOf('\uFD3E', open + 1);
      if (close < 0) break;
      b.setSpan(new ForegroundColorSpan(quoteColor), open, close + 1, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
      i = close + 1;
    }
    return b;
  }

  static int contrastInk() {
    return Color.rgb(0x2A, 0x21, 0x18);
  }
}
