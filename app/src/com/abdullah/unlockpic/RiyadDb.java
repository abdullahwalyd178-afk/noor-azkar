package com.abdullah.unlockpic;

import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;

/**
 * Opens the book database that ships with this private build. It is only read here.
 *
 * Two things used to break here: the 26 MB copy and the open ran on whatever thread asked first
 * (usually the UI thread), and a missing or half-copied file threw SQLiteException straight out of
 * {@code RiyadDb.get(...).rawQuery(...)}. Now the copy can be warmed from a worker thread, and a
 * database that cannot be opened yields an empty in-memory database with the same tables, so every
 * query returns no rows and the screens show their "no data" text instead of crashing.
 */
public final class RiyadDb {
  private static SQLiteDatabase db;
  private static SQLiteDatabase empty;
  private static final String ASSET = "riad.sqlite";

  private RiyadDb() {}

  /** Opens the book database, or an empty stand-in when it cannot be opened. Never null. */
  public static synchronized SQLiteDatabase get(Context c) {
    if (db != null && db.isOpen()) return db;
    try {
      if (ensure(c)) {
        db = SQLiteDatabase.openDatabase(file(c).getPath(), null, SQLiteDatabase.OPEN_READONLY);
        if (db != null && db.isOpen()) return db;
      }
    } catch (Throwable error) {
      CrashLog.handled(c, error);
      db = null;
    }
    if (empty == null) empty = emptyDatabase();
    return empty;
  }

  static File file(Context c) { return new File(c.getFilesDir(), ASSET); }

  /** Copies the bundled database once. Safe from a worker thread; true when the file is ready. */
  public static synchronized boolean ensure(Context c) {
    File f = file(c);
    if (f.exists() && f.length() > 1024L) return true;
    InputStream in = null;
    FileOutputStream out = null;
    try {
      in = c.getAssets().open(ASSET);
      File tmp = new File(f.getPath() + ".tmp");
      out = new FileOutputStream(tmp);
      byte[] buf = new byte[65536];
      int n;
      while ((n = in.read(buf)) > 0) out.write(buf, 0, n);
      out.getFD().sync();
      out.close();
      out = null;
      in.close();
      in = null;
      if (!tmp.renameTo(f)) return false;
      return f.exists() && f.length() > 1024L;
    } catch (Throwable error) {
      CrashLog.handled(c, error);
      return false;
    } finally {
      try { if (out != null) out.close(); } catch (Throwable ignored) {}
      try { if (in != null) in.close(); } catch (Throwable ignored) {}
    }
  }

  /** The two tables the readers query, with no rows. */
  private static SQLiteDatabase emptyDatabase() {
    SQLiteDatabase d = SQLiteDatabase.create(null);
    d.execSQL("create table if not exists content(bookno text, hadethno text, hadethtext text,"
        + " hadethsharh text, hadethtakhreg text, rawy_name text, sura text, ayano text, aya text,"
        + " tafser text, bookname text)");
    d.execSQL("create table if not exists rwah(name text, trgma text)");
    return d;
  }

  public static int parseInt(String s) {
    try {
      return Integer.parseInt(s.trim());
    } catch (Exception e) {
      return 0;
    }
  }

  public static String str(Cursor c, String col) {
    int i = c.getColumnIndex(col);
    if (i < 0 || c.isNull(i)) return "";
    String s = c.getString(i);
    return s == null ? "" : s;
  }
}
