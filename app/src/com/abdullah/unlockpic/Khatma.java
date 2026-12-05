package com.abdullah.unlockpic;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/**
 * A khatma plan: a range of the Quran, a number of days, and a start date. Everything about the
 * daily portion and the commitment percentage is derived here from those three facts, so the card,
 * the reminder and the widget can never disagree. Stored in a real SQLite database (khatma.db) so a
 * plan survives the app being closed.
 */
final class Khatma {
  long id;
  String name = "";
  int startSura = 1, startAyah = 1, endSura = 114, endAyah = 6;
  int days = 30;
  String startDate = today();
  boolean active = true;
  /** Bookmark colour of this plan, as ARGB. */
  int markColor = 0xFF146356;
  /** Reminder time as minutes from midnight, and the weekdays it may fire on ("0,1,2..." Sunday = 0). */
  int remindMin = 60;
  String remindDays = "0,1,2,3,4,5,6";
  boolean loud = true, flipStop = true;
  int postponeMin = 30, repeats = 2;
  /** "verses" for the nine verses of merit, "portion" for today's own ayah. */
  String content = "verses";

  static String today() {
    return new SimpleDateFormat("yyyy-MM-dd", Locale.US).format(new Date());
  }

  static String dayOffset(int days) {
    Calendar c = Calendar.getInstance();
    c.add(Calendar.DAY_OF_YEAR, days);
    return new SimpleDateFormat("yyyy-MM-dd", Locale.US).format(c.getTime());
  }

  // ---- storage ----

  static final class Db extends SQLiteOpenHelper {
    Db(Context c) { super(c, "khatma.db", null, 2); }

    public void onCreate(SQLiteDatabase db) {
      db.execSQL("CREATE TABLE khatma(id INTEGER PRIMARY KEY AUTOINCREMENT, name TEXT,"
          + " start_sura INTEGER, start_ayah INTEGER, end_sura INTEGER, end_ayah INTEGER,"
          + " days INTEGER, start_date TEXT, active INTEGER DEFAULT 1)");
      db.execSQL("CREATE TABLE progress(khatma_id INTEGER, day TEXT, done INTEGER DEFAULT 0,"
          + " PRIMARY KEY(khatma_id, day))");
    }

    public void onUpgrade(SQLiteDatabase db, int from, int to) {
      if (from < 2) {
        db.execSQL("ALTER TABLE khatma ADD COLUMN mark_color INTEGER DEFAULT " + 0xFF146356);
        db.execSQL("ALTER TABLE khatma ADD COLUMN remind_min INTEGER DEFAULT 60");
        db.execSQL("ALTER TABLE khatma ADD COLUMN remind_days TEXT DEFAULT '0,1,2,3,4,5,6'");
        db.execSQL("ALTER TABLE khatma ADD COLUMN loud INTEGER DEFAULT 1");
        db.execSQL("ALTER TABLE khatma ADD COLUMN flip_stop INTEGER DEFAULT 1");
        db.execSQL("ALTER TABLE khatma ADD COLUMN postpone_min INTEGER DEFAULT 30");
        db.execSQL("ALTER TABLE khatma ADD COLUMN repeats INTEGER DEFAULT 2");
        db.execSQL("ALTER TABLE khatma ADD COLUMN content TEXT DEFAULT 'verses'");
      }
    }
  }

  static List<Khatma> all(Context c) {
    List<Khatma> out = new ArrayList<Khatma>();
    Cursor cur = new Db(c).getReadableDatabase()
        .query("khatma", null, null, null, null, null, "active DESC, id ASC");
    try {
      while (cur.moveToNext()) out.add(read(cur));
    } finally {
      cur.close();
    }
    return out;
  }

  static Khatma byId(Context c, long id) {
    Cursor cur = new Db(c).getReadableDatabase()
        .query("khatma", null, "id=?", new String[]{String.valueOf(id)}, null, null, null);
    try {
      return cur.moveToNext() ? read(cur) : null;
    } finally {
      cur.close();
    }
  }

  /** The plan the home card, the reminder and the widget all read from. */
  static Khatma active(Context c) {
    for (Khatma k : all(c)) if (k.active) return k;
    return null;
  }

  private static Khatma read(Cursor cur) {
    Khatma k = new Khatma();
    k.id = cur.getLong(cur.getColumnIndexOrThrow("id"));
    k.name = cur.getString(cur.getColumnIndexOrThrow("name"));
    k.startSura = cur.getInt(cur.getColumnIndexOrThrow("start_sura"));
    k.startAyah = cur.getInt(cur.getColumnIndexOrThrow("start_ayah"));
    k.endSura = cur.getInt(cur.getColumnIndexOrThrow("end_sura"));
    k.endAyah = cur.getInt(cur.getColumnIndexOrThrow("end_ayah"));
    k.days = cur.getInt(cur.getColumnIndexOrThrow("days"));
    k.startDate = cur.getString(cur.getColumnIndexOrThrow("start_date"));
    k.active = cur.getInt(cur.getColumnIndexOrThrow("active")) != 0;
    k.markColor = cur.getInt(cur.getColumnIndexOrThrow("mark_color"));
    k.remindMin = cur.getInt(cur.getColumnIndexOrThrow("remind_min"));
    String rd = cur.getString(cur.getColumnIndexOrThrow("remind_days"));
    k.remindDays = rd == null || rd.length() == 0 ? "0,1,2,3,4,5,6" : rd;
    k.loud = cur.getInt(cur.getColumnIndexOrThrow("loud")) != 0;
    k.flipStop = cur.getInt(cur.getColumnIndexOrThrow("flip_stop")) != 0;
    k.postponeMin = cur.getInt(cur.getColumnIndexOrThrow("postpone_min"));
    k.repeats = cur.getInt(cur.getColumnIndexOrThrow("repeats"));
    String ct = cur.getString(cur.getColumnIndexOrThrow("content"));
    k.content = ct == null || ct.length() == 0 ? "verses" : ct;
    return k;
  }

  long save(Context c) {
    ContentValues v = new ContentValues();
    v.put("name", name);
    v.put("start_sura", startSura);
    v.put("start_ayah", startAyah);
    v.put("end_sura", endSura);
    v.put("end_ayah", endAyah);
    v.put("days", days);
    v.put("start_date", startDate);
    v.put("active", active ? 1 : 0);
    v.put("mark_color", markColor);
    v.put("remind_min", remindMin);
    v.put("remind_days", remindDays);
    v.put("loud", loud ? 1 : 0);
    v.put("flip_stop", flipStop ? 1 : 0);
    v.put("postpone_min", postponeMin);
    v.put("repeats", repeats);
    v.put("content", content);
    SQLiteDatabase db = new Db(c).getWritableDatabase();
    if (id > 0) {
      db.update("khatma", v, "id=?", new String[]{String.valueOf(id)});
    } else {
      id = db.insert("khatma", null, v);
    }
    return id;
  }

  /** Make this plan the active one; the others stay saved but stop driving the card and reminder. */
  static void makeActive(Context c, long id) {
    SQLiteDatabase db = new Db(c).getWritableDatabase();
    ContentValues off = new ContentValues();
    off.put("active", 0);
    db.update("khatma", off, null, null);
    ContentValues on = new ContentValues();
    on.put("active", 1);
    db.update("khatma", on, "id=?", new String[]{String.valueOf(id)});
  }

  /** Forget every day marked done for this plan. */
  static void resetProgress(Context c, long id) {
    new Db(c).getWritableDatabase().delete("progress", "khatma_id=?",
        new String[]{String.valueOf(id)});
  }

  static void delete(Context c, long id) {
    SQLiteDatabase db = new Db(c).getWritableDatabase();
    db.delete("khatma", "id=?", new String[]{String.valueOf(id)});
    db.delete("progress", "khatma_id=?", new String[]{String.valueOf(id)});
  }

  /** Mark one day's portion as finished (or undo it). */
  static void setDone(Context c, long id, String day, boolean done) {
    ContentValues v = new ContentValues();
    v.put("khatma_id", id);
    v.put("day", day);
    v.put("done", done ? 1 : 0);
    new Db(c).getWritableDatabase()
        .insertWithOnConflict("progress", null, v, SQLiteDatabase.CONFLICT_REPLACE);
  }

  static boolean doneOn(Context c, long id, String day) {
    Cursor cur = new Db(c).getReadableDatabase().query("progress", new String[]{"done"},
        "khatma_id=? AND day=?", new String[]{String.valueOf(id), day}, null, null, null);
    try {
      return cur.moveToNext() && cur.getInt(0) != 0;
    } finally {
      cur.close();
    }
  }

  static int doneCount(Context c, long id) {
    Cursor cur = new Db(c).getReadableDatabase().rawQuery(
        "SELECT COUNT(*) FROM progress WHERE khatma_id=? AND done=1", new String[]{String.valueOf(id)});
    try {
      return cur.moveToNext() ? cur.getInt(0) : 0;
    } finally {
      cur.close();
    }
  }

  // ---- the arithmetic ----

  int startOrd(QuranIndex qi) {
    int i = qi.indexOf(startSura, startAyah);
    return i < 0 ? 0 : i;
  }

  int endOrd(QuranIndex qi) {
    int i = qi.indexOf(endSura, endAyah);
    return i < 0 ? qi.count - 1 : i;
  }

  int total(QuranIndex qi) {
    return Math.max(1, endOrd(qi) - startOrd(qi) + 1);
  }

  /** Ayat per day, rounded up so the last day is never short. */
  int perDay(QuranIndex qi) {
    return Math.max(1, (int) Math.ceil(total(qi) / (double) Math.max(1, days)));
  }

  /** How many whole days have passed since the plan started (0 on the first day). */
  int dayIndex(String day) {
    SimpleDateFormat f = new SimpleDateFormat("yyyy-MM-dd", Locale.US);
    try {
      Date a = f.parse(startDate), b = f.parse(day);
      long ms = b.getTime() - a.getTime();
      return (int) Math.max(0, ms / 86400000L);
    } catch (Exception e) {
      return 0;
    }
  }

  /** First and last ayah index of one day's portion, clamped to the plan's range. */
  int[] portion(QuranIndex qi, String day) {
    int s = startOrd(qi), e = endOrd(qi);
    int per = perDay(qi);
    int from = s + dayIndex(day) * per;
    int to = Math.min(e, from + per - 1);
    if (from > e) { from = e; to = e; }
    return new int[]{from, to};
  }

  /** Portion number of that day, 1-based, for "الورد الحالي (14)". */
  int portionNumber(String day) {
    return Math.max(1, dayIndex(day) + 1);
  }

  /** Finished ayat so far, from the days marked done. */
  int doneAyahs(QuranIndex qi, Context c) {
    return Math.min(total(qi), doneCount(c, id) * perDay(qi));
  }

  int percent(QuranIndex qi, Context c) {
    return (int) Math.round(100.0 * doneAyahs(qi, c) / total(qi));
  }

  /** Days that passed without the portion being marked: the "متأخر (74 جلسة)" count. */
  int lateSessions(Context c) {
    return Math.max(0, dayIndex(today()) - doneCount(c, id));
  }
}
