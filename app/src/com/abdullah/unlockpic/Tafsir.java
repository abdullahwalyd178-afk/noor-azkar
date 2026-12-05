package com.abdullah.unlockpic;

import android.content.Context;

import org.json.JSONArray;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.util.zip.GZIPInputStream;

/**
 * Three bundled tafsirs, read offline from assets/tafsir/&lt;key&gt;/&lt;surah&gt;.gz (gzip of
 * [[fromAyah,toAyah,text],...]). Source: spa5k/tafsir_api (open data); text is stored untouched.
 */
public final class Tafsir {
  public static final String[] KEYS = {"muyassar", "kathir", "saadi"};
  public static final String[] NAMES = {"التفسير الميسر", "تفسير ابن كثير", "تفسير السعدي"};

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
}
