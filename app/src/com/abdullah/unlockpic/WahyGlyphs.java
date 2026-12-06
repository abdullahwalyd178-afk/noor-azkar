package com.abdullah.unlockpic;

import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;

/**
 * Offline mushaf pages from the bundled glyph database (assets/wahy/quran_glyphs.db).
 *
 * The database holds one row per drawn glyph: page, line, order, the font code point, the glyph
 * type (1 = word, 2 = ayah marker, 6 = surah header), and the sura/ayah/word it belongs to. It is
 * copied from assets into internal storage once, then opened read-only.
 *
 * The glyph word_id is the Wahy DB's global word id (TB_Word.ID): wordNumberInAyah resolves it
 * to the word's 1-based number inside its ayah, which is the key the morphology / MASAQ data
 * uses. This is verified in CI by tests/test_quran_word_ids.py (2:229 has 46 distinct type-1
 * word ids, matching the morphology word count).
 */
public final class WahyGlyphs {
  public static final String ASSET = "wahy/quran_glyphs.db";
  public static final String DB_NAME = "quran_glyphs.db";
  public static final int PAGES = 604;

  private WahyGlyphs() {}

  /** One drawn glyph on a page. */
  public static final class Glyph {
    public final String code;
    public final int type, sura, ayah, wordId;
    Glyph(String code, int type, int sura, int ayah, int wordId) {
      this.code = code; this.type = type; this.sura = sura; this.ayah = ayah; this.wordId = wordId;
    }
    public boolean isWord() { return type == 1; }
    public boolean isMarker() { return type == 2; }
    public boolean isBanner() { return type == 6; }
  }

  /** One mushaf line: its glyphs in reading order. */
  public static final class Line {
    public final int number;
    public final List<Glyph> glyphs = new ArrayList<Glyph>();
    Line(int number) { this.number = number; }
  }

  static File dbFile(Context c) {
    return new File(new File(c.getFilesDir(), "wahy"), DB_NAME);
  }

  /** Copy the bundled database into internal storage once. False when the asset is missing. */
  public static boolean ensureReady(Context c) {
    File out = dbFile(c);
    if (out.exists() && out.length() > 1000000L) return true;
    InputStream in = null;
    FileOutputStream fos = null;
    try {
      in = c.getAssets().open(ASSET);
      File dir = out.getParentFile();
      if (dir != null) dir.mkdirs();
      File tmp = new File(dir, DB_NAME + ".tmp");
      fos = new FileOutputStream(tmp);
      byte[] buf = new byte[8192];
      int n;
      while ((n = in.read(buf)) > 0) fos.write(buf, 0, n);
      fos.getFD().sync();
      fos.close();
      fos = null;
      in.close();
      in = null;
      if (!tmp.renameTo(out)) return false;
      return out.exists() && out.length() > 1000000L;
    } catch (Throwable e) {
      return false;
    } finally {
      try { if (fos != null) fos.close(); } catch (Throwable ignored) {}
      try { if (in != null) in.close(); } catch (Throwable ignored) {}
    }
  }

  /** All lines of one page (1..604), empty when the database is unavailable. */
  public static List<Line> page(Context c, int page) {
    List<Line> out = new ArrayList<Line>();
    if (page < 1 || page > PAGES) return out;
    if (!ensureReady(c)) return out;
    SQLiteDatabase db = null;
    Cursor cur = null;
    try {
      db = SQLiteDatabase.openDatabase(dbFile(c).getPath(), null, SQLiteDatabase.OPEN_READONLY);
      cur = db.rawQuery(
          "SELECT line, code, type, sura, ayah, word_id FROM glyph WHERE page = ? ORDER BY line, ord",
          new String[]{String.valueOf(page)});
      Line line = null;
      int last = -1;
      while (cur.moveToNext()) {
        int number = cur.getInt(0);
        if (line == null || number != last) {
          line = new Line(number);
          out.add(line);
          last = number;
        }
        line.glyphs.add(new Glyph(cur.getString(1), cur.getInt(2), cur.getInt(3), cur.getInt(4), cur.getInt(5)));
      }
    } catch (Throwable ignored) {
      out.clear();
    } finally {
      if (cur != null) cur.close();
      if (db != null) db.close();
    }
    return out;
  }

  /** Arabic surah name, or an empty string when it cannot be read. */
  public static String surahName(Context c, int sura) {
    return one(c, "SELECT name FROM surah WHERE id = ?", sura);
  }

  /** First page of a sura/ayah, or 0 when it cannot be resolved. */
  public static int pageOf(Context c, int sura, int ayah) {
    if (!ensureReady(c)) return 0;
    SQLiteDatabase db = null;
    Cursor cur = null;
    try {
      db = SQLiteDatabase.openDatabase(dbFile(c).getPath(), null, SQLiteDatabase.OPEN_READONLY);
      cur = db.rawQuery("SELECT MIN(page) FROM glyph WHERE sura = ? AND ayah = ?",
          new String[]{String.valueOf(sura), String.valueOf(ayah)});
      if (cur.moveToNext()) return cur.getInt(0);
    } catch (Throwable ignored) {
    } finally {
      if (cur != null) cur.close();
      if (db != null) db.close();
    }
    return 0;
  }

  /**
   * 1-based number of a global word id inside its ayah (the key the morphology / MASAQ data
   * uses), or -1 when the word id is not a word glyph of that ayah. Word ids are assigned in
   * Quran order, so counting the distinct smaller ids of the ayah gives the position; the
   * duplicate id 33535 (sura 15, ayah 7, the same word twice) resolves to the first occurrence.
   */
  public static int wordNumberInAyah(Context c, int sura, int ayah, int wordId) {
    if (wordId <= 0 || !ensureReady(c)) return -1;
    SQLiteDatabase db = null;
    Cursor cur = null;
    try {
      db = SQLiteDatabase.openDatabase(dbFile(c).getPath(), null, SQLiteDatabase.OPEN_READONLY);
      cur = db.rawQuery("SELECT COUNT(*) FROM glyph WHERE sura = ? AND ayah = ? AND type = 1 AND word_id = ?",
          new String[]{String.valueOf(sura), String.valueOf(ayah), String.valueOf(wordId)});
      if (!cur.moveToNext() || cur.getInt(0) == 0) return -1;
      cur.close();
      cur = null;
      cur = db.rawQuery("SELECT COUNT(DISTINCT word_id) FROM glyph"
          + " WHERE sura = ? AND ayah = ? AND type = 1 AND word_id < ?",
          new String[]{String.valueOf(sura), String.valueOf(ayah), String.valueOf(wordId)});
      if (cur.moveToNext()) return cur.getInt(0) + 1;
    } catch (Throwable ignored) {
    } finally {
      if (cur != null) cur.close();
      if (db != null) db.close();
    }
    return -1;
  }

  /**
   * Global word ids of one ayah's word glyphs, in mushaf order (deduplicated). Used to fetch
   * per-word recitation timings for the ayah. Ordered by page, line, ord — an ayah can span
   * pages, so ordering by ord alone would interleave glyphs from different pages.
   */
  public static List<Integer> wordIdsForAyah(Context c, int sura, int ayah) {
    List<Integer> out = new ArrayList<Integer>();
    if (!ensureReady(c)) return out;
    SQLiteDatabase db = null;
    Cursor cur = null;
    try {
      db = SQLiteDatabase.openDatabase(dbFile(c).getPath(), null, SQLiteDatabase.OPEN_READONLY);
      cur = db.rawQuery("SELECT word_id FROM glyph WHERE sura = ? AND ayah = ? AND type = 1 ORDER BY page, line, ord",
          new String[]{String.valueOf(sura), String.valueOf(ayah)});
      while (cur.moveToNext()) {
        int id = cur.getInt(0);
        if (id > 0 && !out.contains(id)) out.add(id);
      }
    } catch (Throwable ignored) {
      out.clear();
    } finally {
      if (cur != null) cur.close();
      if (db != null) db.close();
    }
    return out;
  }

  /** Arabic text of one word (by word id) from the bundled word table, or empty. */
  public static String wordArabic(Context c, int wordId) {
    return one(c, "SELECT arabic FROM word WHERE id = ?", wordId);
  }

  private static String one(Context c, String sql, int arg) {
    if (!ensureReady(c)) return "";
    SQLiteDatabase db = null;
    Cursor cur = null;
    try {
      db = SQLiteDatabase.openDatabase(dbFile(c).getPath(), null, SQLiteDatabase.OPEN_READONLY);
      cur = db.rawQuery(sql, new String[]{String.valueOf(arg)});
      if (cur.moveToNext()) {
        String s = cur.getString(0);
        return s == null ? "" : s;
      }
    } catch (Throwable ignored) {
    } finally {
      if (cur != null) cur.close();
      if (db != null) db.close();
    }
    return "";
  }
}
