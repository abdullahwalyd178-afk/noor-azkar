package com.abdullah.unlockpic;

import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;

/** Opens the book database that ships with this private build. It is only read here. */
public final class RiyadDb {
  private static SQLiteDatabase db;

  private RiyadDb() {}

  public static synchronized SQLiteDatabase get(Context c) {
    if (db != null && db.isOpen()) return db;
    File f = new File(c.getFilesDir(), "riad.sqlite");
    if (!f.exists() || f.length() < 1024) {
      InputStream in = null;
      OutputStream out = null;
      try {
        in = c.getAssets().open("riad.sqlite");
        out = new FileOutputStream(f);
        byte[] buf = new byte[65536];
        int n;
        while ((n = in.read(buf)) > 0) out.write(buf, 0, n);
        out.flush();
      } catch (Exception e) {
        // fall through: openDatabase below will report the problem
      } finally {
        try { if (in != null) in.close(); } catch (Exception ignored) {}
        try { if (out != null) out.close(); } catch (Exception ignored) {}
      }
    }
    db = SQLiteDatabase.openDatabase(f.getPath(), null, SQLiteDatabase.OPEN_READONLY);
    return db;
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
