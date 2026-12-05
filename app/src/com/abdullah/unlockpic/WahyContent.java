package com.abdullah.unlockpic;

import android.content.Context;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

/**
 * Read-only access to the two Wahy-derived content files that ship as assets:
 *
 * <ul>
 *   <li>{@code mutashabih_v1.json} — 1,932 cards. Each card has a base position (surah, ayah and a
 *       word range), the other places the same wording occurs, and the Arabic explanation of the
 *       difference. 26 cards carry no distinction; those are shown without one.</li>
 *   <li>{@code ayah_fawaid_v1.json} — 1,575 ayah benefits ("منتخب الفوائد"), each linked to an
 *       ayah by surah name and ayah range, with the speaker, the work and the volume/page.</li>
 * </ul>
 *
 * Both files are parsed once per process and kept in memory; lookups are plain loops over the
 * parsed arrays, which is fast enough for a single ayah.
 */
public final class WahyContent {
  public static final String MUTASHABIH = "mutashabih_v1.json";
  public static final String FAWAID = "ayah_fawaid_v1.json";
  public static final String MEANINGS = "word_meanings_v1.json";
  private static JSONObject mnCache;

  private static JSONObject mutCache;
  private static JSONObject fawCache;

  private WahyContent() {}

  /** One mutashabih card, flattened for display. */
  public static final class Card {
    public int baseSurah, baseAyah, baseFromIndex, baseToIndex;
    public String distinction = "";
    public final List<int[]> places = new ArrayList<int[]>(); // {surah, ayah, fromIndex, toIndex}
  }

  /** One ayah benefit, flattened for display. */
  public static final class Fawaid {
    public String benefit = "", speaker = "", source = "", partPage = "", type = "", category = "";
    public int fromAyah, toAyah;
  }

  public static synchronized JSONObject mutashabih(Context c) {
    if (mutCache == null) mutCache = parse(Store.asset(c, MUTASHABIH));
    return mutCache;
  }

  public static synchronized JSONObject fawaid(Context c) {
    if (fawCache == null) fawCache = parse(Store.asset(c, FAWAID));
    return fawCache;
  }

  public static synchronized JSONObject meaningsDoc(Context c) {
    if (mnCache == null) mnCache = parse(Store.asset(c, MEANINGS));
    return mnCache;
  }

  /**
   * Word meanings (غريب القرآن) for one ayah: each entry is {book name, word, meaning}, in the
   * source order, text untouched. Empty when the sources list nothing for the ayah.
   */
  public static List<String[]> meanings(JSONObject doc, int surah, int ayah) {
    List<String[]> out = new ArrayList<String[]>();
    try {
      JSONArray arr = doc.optJSONObject("ayahs").optJSONArray(surah + ":" + ayah);
      if (arr == null) return out;
      JSONArray books = doc.optJSONArray("books");
      for (int i = 0; i < arr.length(); i++) {
        JSONArray e = arr.getJSONArray(i);
        String name = "";
        for (int k = 0; books != null && k < books.length(); k++) {
          if (books.getJSONObject(k).optInt("id") == e.optInt(0)) name = books.getJSONObject(k).optString("name");
        }
        out.add(new String[] {name, e.optString(1), e.optString(2)});
      }
    } catch (Throwable ignored) {
    }
    return out;
  }

  private static JSONObject parse(String text) {
    try {
      if (text != null && text.length() > 2) return new JSONObject(text);
    } catch (Throwable ignored) {
    }
    return new JSONObject();
  }

  /** Cards whose base position is this ayah, or that list this ayah among their other places. */
  public static List<Card> cardsForAyah(JSONObject db, int surah, int ayah) {
    List<Card> out = new ArrayList<Card>();
    if (db == null) return out;
    JSONObject cards = db.optJSONObject("cards");
    if (cards == null) return out;
    java.util.Iterator<String> it = cards.keys();
    while (it.hasNext()) {
      JSONObject o = cards.optJSONObject(it.next());
      if (o == null) continue;
      JSONObject base = o.optJSONObject("base");
      boolean match = base != null && base.optInt("surah") == surah && base.optInt("aya") == ayah;
      JSONArray places = o.optJSONArray("places");
      if (!match && places != null) {
        for (int i = 0; i < places.length(); i++) {
          JSONObject p = places.optJSONObject(i);
          if (p != null && p.optInt("surah") == surah && p.optInt("aya") == ayah) { match = true; break; }
        }
      }
      if (!match) continue;
      Card card = new Card();
      if (base != null) {
        card.baseSurah = base.optInt("surah");
        card.baseAyah = base.optInt("aya");
        card.baseFromIndex = base.optInt("fromIndex");
        card.baseToIndex = base.optInt("toIndex");
      }
      card.distinction = o.optString("distinction", "");
      if (places != null) {
        for (int i = 0; i < places.length(); i++) {
          JSONObject p = places.optJSONObject(i);
          if (p == null) continue;
          card.places.add(new int[]{p.optInt("surah"), p.optInt("aya"), p.optInt("fromIndex"), p.optInt("toIndex")});
        }
      }
      out.add(card);
    }
    return out;
  }

  /** Benefits attached to this ayah, matched by surah name and ayah range (no string matching). */
  public static List<Fawaid> fawaidForAyah(JSONObject db, String surahName, int ayah) {
    List<Fawaid> out = new ArrayList<Fawaid>();
    if (db == null || surahName == null || surahName.length() == 0) return out;
    JSONArray entries = db.optJSONArray("entries");
    if (entries == null) return out;
    String want = Store.normArabic(surahName);
    for (int i = 0; i < entries.length(); i++) {
      JSONObject o = entries.optJSONObject(i);
      if (o == null) continue;
      if (!want.equals(Store.normArabic(o.optString("surah", "")))) continue;
      int from = o.optInt("from_ayah", 0), to = o.optInt("to_ayah", from);
      if (ayah < from || ayah > Math.max(from, to)) continue;
      Fawaid f = new Fawaid();
      f.benefit = o.optString("benefit", "");
      f.speaker = o.optString("speaker", "");
      f.source = o.optString("source", "");
      f.partPage = o.optString("part_page", "");
      f.type = o.optString("type", "");
      f.category = o.optString("category", "");
      f.fromAyah = from;
      f.toAyah = to;
      out.add(f);
    }
    return out;
  }

  /** Short Arabic label for a surah number, falling back to the number itself. */
  public static String surahLabel(Context c, int surah) {
    String name = WahyGlyphs.surahName(c, surah);
    return name.length() > 0 ? name : ("سورة " + surah);
  }
}
