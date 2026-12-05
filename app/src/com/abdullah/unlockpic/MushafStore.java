package com.abdullah.unlockpic;

import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

/** Bookmarks, ayah notes and reciter choice for the mushaf reader. Stored only on the device. */
public final class MushafStore {
  private MushafStore() {}

  public static final String[] RECITER_NAMES = {
      "مشاري العفاسي", "ياسر الدوسري", "محمود خليل الحصري", "محمد صديق المنشاوي",
      "ماهر المعيقلي", "عبد الباسط عبد الصمد (مرتل)", "عبد الرحمن السديس", "سعود الشريم"};
  /** Folder names on everyayah.com, each checked to serve 002255.mp3 (HTTP 200). */
  public static final String[] RECITER_DIRS = {
      "Alafasy_128kbps", "Yasser_Ad-Dussary_128kbps", "Husary_128kbps", "Minshawy_Murattal_128kbps",
      "MaherAlMuaiqly128kbps", "Abdul_Basit_Murattal_192kbps", "Abdurrahmaan_As-Sudais_192kbps", "Saood_ash-Shuraym_128kbps"};

  private static SharedPreferences p(Context c) { return Store.p(c); }

  public static int reciter(Context c) {
    return Math.max(0, Math.min(RECITER_DIRS.length - 1, p(c).getInt("mushaf_reciter", 0)));
  }
  public static void setReciter(Context c, int i) { p(c).edit().putInt("mushaf_reciter", i).apply(); }

  public static String audioUrl(Context c, int sura, int ayah) {
    return "https://everyayah.com/data/" + RECITER_DIRS[reciter(c)] + "/"
        + String.format(java.util.Locale.US, "%03d%03d", sura, ayah) + ".mp3";
  }

  // ---- bookmarks: "s:a" keys, newest first ----
  public static List<String> bookmarks(Context c) {
    List<String> out = new ArrayList<String>();
    for (String s : p(c).getString("mushaf_bm", "").split(";")) if (s.matches("\\d+:\\d+")) out.add(s);
    return out;
  }
  public static boolean isBookmarked(Context c, int s, int a) { return bookmarks(c).contains(s + ":" + a); }
  /** Toggle; returns true when the ayah is now bookmarked. */
  public static boolean toggleBookmark(Context c, int s, int a) {
    List<String> l = bookmarks(c);
    String k = s + ":" + a;
    boolean now = !l.remove(k);
    if (now) l.add(0, k);
    p(c).edit().putString("mushaf_bm", android.text.TextUtils.join(";", l)).apply();
    return now;
  }

  // ---- notes ----
  public static String note(Context c, int s, int a) {
    try { return new JSONObject(p(c).getString("mushaf_notes", "{}")).optString(s + ":" + a, ""); }
    catch (Throwable t) { return ""; }
  }
  public static void setNote(Context c, int s, int a, String text) {
    try {
      JSONObject o = new JSONObject(p(c).getString("mushaf_notes", "{}"));
      if (text == null || text.trim().length() == 0) o.remove(s + ":" + a); else o.put(s + ":" + a, text.trim());
      p(c).edit().putString("mushaf_notes", o.toString()).apply();
    } catch (Throwable ignored) { }
  }

  // ---- last read: remembered ayah on screen ----
  public static void setLastRead(Context c, int s, int a, int page) {
    p(c).edit().putString("mushaf_last", s + ":" + a + ":" + page).apply();
  }
  /** {sura, ayah, page} or null. */
  public static int[] lastRead(Context c) {
    String[] v = p(c).getString("mushaf_last", "").split(":");
    if (v.length != 3) return null;
    try { return new int[]{Integer.parseInt(v[0]), Integer.parseInt(v[1]), Integer.parseInt(v[2])}; }
    catch (NumberFormatException e) { return null; }
  }

  // ---- folders for bookmarks ----
  public static List<String> folders(Context c) {
    List<String> out = new ArrayList<String>();
    for (String s : p(c).getString("mushaf_folders", "").split(";")) {
      String t = s.trim();
      if (t.length() > 0 && !out.contains(t)) out.add(t);
    }
    return out;
  }
  public static void addFolder(Context c, String name) {
    if (name == null) return;
    String t = name.trim().replace(";", "").replace(":", "");
    if (t.length() == 0) return;
    List<String> l = folders(c);
    if (l.contains(t)) return;
    l.add(t);
    p(c).edit().putString("mushaf_folders", android.text.TextUtils.join(";", l)).apply();
  }
  public static String folderOf(Context c, int s, int a) {
    try { return new JSONObject(p(c).getString("mushaf_bm_folder", "{}")).optString(s + ":" + a, ""); }
    catch (Throwable t) { return ""; }
  }
  public static void setFolder(Context c, int s, int a, String folder) {
    try {
      JSONObject o = new JSONObject(p(c).getString("mushaf_bm_folder", "{}"));
      if (folder == null || folder.length() == 0) o.remove(s + ":" + a); else o.put(s + ":" + a, folder);
      p(c).edit().putString("mushaf_bm_folder", o.toString()).apply();
    } catch (Throwable ignored) { }
  }
}
