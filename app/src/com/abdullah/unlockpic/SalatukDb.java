package com.abdullah.unlockpic;

import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.zip.GZIPInputStream;

/**
 * Offline city lookup over the Salatuk database (data/salatuk/database/SalatukDB.db).
 *
 * The database is stored on the branch gzipped (SalatukDB.db.gz, ~10 MB) because GitHub's web
 * upload refuses files over 25 MB. The APK must bundle it as an asset at
 * app/assets/salatuk/SalatukDB.db.gz; on first use it is gunzipped once into internal storage
 * (getFilesDir()/salatuk/SalatukDB.db, ~26 MB) and opened read-only from there.
 *
 * All queries run on the caller's thread: call search() from a background thread, never from the
 * UI thread (a LIKE over 218,034 rows takes a few hundred ms on a phone).
 */
public final class SalatukDb {
  public static final String ASSET_PATH = "salatuk/SalatukDB.db.gz";
  public static final String DB_NAME = "SalatukDB.db";

  private SalatukDb() {}

  /** One city row from the `cities` table. */
  public static final class City {
    public final String nameEn, nameAr, countryCode, timezone, calcMethod;
    public final double lat, lng;
    public City(String nameEn, String nameAr, String countryCode, double lat, double lng, String timezone, String calcMethod) {
      this.nameEn = nameEn; this.nameAr = nameAr; this.countryCode = countryCode;
      this.lat = lat; this.lng = lng; this.timezone = timezone; this.calcMethod = calcMethod;
    }
    /** "الجيزة (Giza)" when both names exist, otherwise whichever exists. */
    public String displayName() {
      boolean ar = nameAr != null && nameAr.length() > 0, en = nameEn != null && nameEn.length() > 0;
      if (ar && en) return nameAr + " (" + nameEn + ")";
      if (ar) return nameAr;
      return en ? nameEn : "";
    }
  }

  static File dbFile(Context c) {
    return new File(new File(c.getFilesDir(), "salatuk"), DB_NAME);
  }

  /** True when the gzipped asset is bundled in this build. */
  public static boolean bundled(Context c) {
    try {
      InputStream in = c.getAssets().open(ASSET_PATH);
      in.close();
      return true;
    } catch (Throwable ignored) {
      return false;
    }
  }

  /**
   * Gunzip the bundled asset into internal storage on first use. Returns true when a readable
   * database file exists afterwards. False when the asset is not bundled or the copy failed.
   */
  public static boolean ensureReady(Context c) {
    try {
      File out = dbFile(c);
      if (out.exists() && out.length() > 1000000L) return true;
      InputStream raw;
      try {
        raw = c.getAssets().open(ASSET_PATH);
      } catch (Throwable e) {
        return false; // asset not bundled in this build
      }
      File dir = out.getParentFile();
      if (dir != null) dir.mkdirs();
      File tmp = new File(dir, DB_NAME + ".tmp");
      GZIPInputStream gz = new GZIPInputStream(raw);
      FileOutputStream fos = new FileOutputStream(tmp);
      byte[] buf = new byte[8192];
      int n;
      while ((n = gz.read(buf)) > 0) fos.write(buf, 0, n);
      fos.getFD().sync();
      fos.close();
      gz.close();
      if (!tmp.renameTo(out)) return false;
      return out.exists() && out.length() > 1000000L;
    } catch (Throwable e) {
      return false;
    }
  }

  /** Map a Salatuk calc_method string to a PrayerCalc method (see AdhanPlan). */
  public static int mapMethod(String raw) { return AdhanPlan.mapMethod(raw); }

  /**
   * Search cities by Arabic or English name. Prefix matches come first, then substring matches,
   * then alphabetical. Returns at most `limit` rows, possibly empty. Never throws: on any error
   * it returns an empty list.
   */
  public static List<City> search(Context c, String query, int limit) {
    List<City> out = new ArrayList<City>();
    if (query == null) return out;
    String q = query.trim();
    if (q.length() < 2) return out;
    if (!ensureReady(c)) return out;
    SQLiteDatabase db = null;
    Cursor cur = null;
    try {
      db = SQLiteDatabase.openDatabase(dbFile(c).getPath(), null, SQLiteDatabase.OPEN_READONLY);
      String like = "%" + q.replace("%", "").replace("_", "") + "%";
      String pre = q.replace("%", "").replace("_", "") + "%";
      cur = db.rawQuery(
          "SELECT city_name, city_name_ar, country_code, latitude, longitude, timezone, calc_method"
          + " FROM cities WHERE city_name_ar LIKE ? OR city_name LIKE ?"
          + " ORDER BY CASE WHEN city_name_ar LIKE ? OR city_name LIKE ? THEN 0 ELSE 1 END,"
          + " city_name_ar LIMIT ?",
          new String[]{like, like, pre, pre, String.valueOf(Math.max(1, Math.min(50, limit)))});
      while (cur.moveToNext()) {
        String en = cur.isNull(0) ? "" : cur.getString(0);
        String ar = cur.isNull(1) ? "" : cur.getString(1);
        String cc = cur.isNull(2) ? "" : cur.getString(2);
        double la = cur.getDouble(3), lo = cur.getDouble(4);
        String tz = cur.isNull(5) ? "" : cur.getString(5);
        String cm = cur.isNull(6) ? "" : cur.getString(6);
        out.add(new City(en, ar, cc, la, lo, tz, cm));
      }
    } catch (Throwable ignored) {
    } finally {
      try { if (cur != null) cur.close(); } catch (Throwable ignored) { }
      try { if (db != null) db.close(); } catch (Throwable ignored) { }
    }
    return out;
  }
}
