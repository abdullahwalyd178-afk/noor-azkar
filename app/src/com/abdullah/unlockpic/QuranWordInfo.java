package com.abdullah.unlockpic;

import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.util.JsonReader;
import org.json.JSONArray;

import java.io.BufferedInputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.RandomAccessFile;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.zip.GZIPInputStream;

/**
 * Data loaders for the Quran word sheet (WordSheet) and the tafsir screen.
 *
 * All data already ships on branch integration/all-features under app/assets/quran/:
 * <ul>
 *   <li>sarf — quran-morphology.txt (Quranic Arabic Corpus, GPL). Copied to internal storage
 *       once; an in-memory offset index (word key -&gt; file offset + segment count) makes a
 *       lookup read only that word's lines.</li>
 *   <li>i'rab — irab/MASAQ.db.gz (MASAQ, CC BY NC 3.0). Gunzipped to internal storage once
 *       (59 MB), opened read-only. Plus tafsir/earab.json (per-ayah prose i'rab, parsed fully
 *       once per process, keyed by global ayah number).</li>
 *   <li>qira'at — qiraat/qiraat.json.gz (per-ayah variants, stream-scanned from the gzipped
 *       asset on every lookup, nothing stored) and qiraat/mushafs-4.json.gz (full Warsh text,
 *       parsed fully once per process, joined via number_in_hafs — the dump's own number field
 *       is Quranpedia-internal and counts the Basmala as ayah 1 of every surah).</li>
 *   <li>tafsir trio — tafsir/{muyassar,saady,katheer}.json, stream-scanned per lookup.</li>
 *   <li>word timings — data/wahy/The_Holy_Quran.db, staged into app/assets/wahy/ by build.sh
 *       and copied to internal storage once. TB_Word has one start-time column per reciter
 *       (alafasy_timing, husary_timing, ...); TB_RecitationTimings is EMPTY (0 rows) and
 *       TB_Word_Info is EMPTY (0 rows) — neither is used. There is NO Yasser timing column:
 *       Yasser plays without word highlighting (see QuranAudio).</li>
 * </ul>
 *
 * Heavy first-use work (morphology index build, MASAQ gunzip, Wahy DB copy) happens lazily on
 * the first tap that needs it, never at app start.
 */
public final class QuranWordInfo {
  private static final String MORPH_ASSET = "quran/quran-morphology.txt";
  private static final String MASAQ_ASSET = "quran/irab/MASAQ.db.gz";
  private static final String EARAB_ASSET = "quran/tafsir/earab.json";
  private static final String QIRAAT_ASSET = "quran/qiraat/qiraat.json.gz";
  private static final String WARSH_ASSET = "quran/qiraat/mushafs-4.json.gz";
  private static final String WAHY_DB_ASSET = "wahy/The_Holy_Quran.db";

  private QuranWordInfo() {}

  /** One MASAQ segment row (a word may have several segments). */
  public static final class MasaqRow {
    public String word = "", segmented = "", tag = "", type = "", role = "";
    public String caseMood = "", caseMarker = "", gloss = "";
  }

  /** One qiraat variant of a phrase: the variant text and the narrators who read it so. */
  public static final class QiraatVariant {
    public String text = "";
    public final List<String> rawis = new ArrayList<String>();
  }

  /** One variant phrase inside an ayah, with all its readings. */
  public static final class QiraatGroup {
    public String phrase = "";
    public final List<QiraatVariant> variants = new ArrayList<QiraatVariant>();
  }

  /** One word timing: the global word id and its start time (seconds) inside the ayah audio. */
  public static final class WordTiming {
    public int wordId;
    public float start;
  }

  // ---- reciter -> TB_Word timing column (null = no timings for this reciter) ----
  public static String timingColumn(String reciter) {
    if (reciter == null) return null;
    if ("alafasy".equals(reciter)) return "alafasy_timing";
    if ("husary".equals(reciter)) return "husary_timing";
    if ("minshawy".equals(reciter)) return "minshawy_timing";
    if ("abdulbasit".equals(reciter)) return "abdulbasit_timing";
    if ("sudais".equals(reciter)) return "abdurrahmaanAlsudais_timing";
    if ("shaatree".equals(reciter)) return "abuBakrAshaatree_timing";
    if ("hani".equals(reciter)) return "haniRifai_timing";
    if ("shuraym".equals(reciter)) return "saoodAlShuraym_timing";
    return null; // yasser and anything else: no timing column exists in the Wahy DB
  }

  // ---- cached QuranIndex (loads quran_uthmani.txt once per process) ----
  private static QuranIndex quranIndexCache;
  public static synchronized QuranIndex quranIndex(Context c) {
    if (quranIndexCache == null) {
      try {
        quranIndexCache = QuranIndex.parse(Store.asset(c, "quran_uthmani.txt"));
      } catch (Throwable e) {
        quranIndexCache = null;
        return null;
      }
    }
    return quranIndexCache;
  }

  /** Full Hafs text of one ayah, or "" when it cannot be read. */
  public static String ayahText(Context c, int sura, int ayah) {
    try {
      QuranIndex q = quranIndex(c);
      if (q == null) return "";
      int i = q.indexOf(sura, ayah);
      return i < 0 ? "" : q.text[i];
    } catch (Throwable e) {
      return "";
    }
  }

  // ================= morphology =================

  private static File morphologyFile(Context c) {
    File out = new File(new File(c.getFilesDir(), "quran"), "quran-morphology.txt");
    if (out.exists() && out.length() > 6000000L) return out;
    InputStream in = null;
    FileOutputStream fos = null;
    try {
      in = c.getAssets().open(MORPH_ASSET);
      File dir = out.getParentFile();
      if (dir != null) dir.mkdirs();
      File tmp = new File(dir, "quran-morphology.txt.tmp");
      fos = new FileOutputStream(tmp);
      byte[] buf = new byte[8192];
      int n;
      while ((n = in.read(buf)) > 0) fos.write(buf, 0, n);
      fos.getFD().sync();
      fos.close();
      fos = null;
      in.close();
      in = null;
      if (!tmp.renameTo(out)) return null;
      return out.exists() && out.length() > 6000000L ? out : null;
    } catch (Throwable e) {
      return null;
    } finally {
      try { if (fos != null) fos.close(); } catch (Throwable ignored) {}
      try { if (in != null) in.close(); } catch (Throwable ignored) {}
    }
  }

  private static int morphKey(int sura, int ayah, int word) {
    return sura * 100000 + ayah * 1000 + word;
  }

  private static int parseMorphKey(byte[] data, int start, int end) {
    // line starts with "sura:ayah:word:segment<TAB>..." — all ASCII at the head
    int[] v = new int[3];
    int part = 0, cur = 0, digits = 0;
    for (int i = start; i < end; i++) {
      byte b = data[i];
      if (b == '\t') break;
      if (b == ':') {
        if (part > 2) return -1;
        v[part] = cur;
        part++;
        cur = 0;
        digits = 0;
        if (part == 3) {
          // sura:ayah:word collected; the segment number follows — stop here
          if (v[0] < 1 || v[0] > 114 || v[1] < 1 || v[2] < 1) return -1;
          return morphKey(v[0], v[1], v[2]);
        }
      } else if (b >= '0' && b <= '9') {
        cur = cur * 10 + (b - '0');
        digits++;
        if (digits > 4) return -1;
      } else {
        return -1;
      }
    }
    return -1; // no third colon found (malformed line)
  }

  private static Map<Integer, Long> morphIndexCache;

  private static synchronized Map<Integer, Long> morphologyIndex(Context c) {
    if (morphIndexCache != null) return morphIndexCache;
    File f = morphologyFile(c);
    if (f == null) return null;
    Map<Integer, Long> idx = new HashMap<Integer, Long>();
    try {
      try (RandomAccessFile input = new RandomAccessFile(f, "r")) {
        int curKey = -1, curCount = 0;
        long curStart = 0;
        while (input.getFilePointer() < input.length()) {
          long offset = input.getFilePointer();
          String line = input.readLine(); // only the ASCII location prefix is inspected
          if (line == null) break;
          byte[] prefix = line.substring(0, Math.min(line.length(), 48)).getBytes("US-ASCII");
          int key = parseMorphKey(prefix, 0, prefix.length);
          if (key != curKey) {
            if (curKey >= 0) idx.put(curKey, (curStart << 8) | curCount);
            curKey = key; curStart = offset; curCount = 1;
          } else if (key >= 0) curCount++;
        }
        if (curKey >= 0) idx.put(curKey, (curStart << 8) | curCount);
      }

    } catch (Throwable e) {
      return null;
    }
    morphIndexCache = idx;
    return idx;
  }

  /** Morphology segments of one word (empty when the word is not in the corpus). */
  public static List<QuranWordData.Segment> morphology(Context c, int sura, int ayah, int word) {
    List<QuranWordData.Segment> out = new ArrayList<QuranWordData.Segment>();
    Map<Integer, Long> idx = morphologyIndex(c);
    if (idx == null) return out;
    Long packed = idx.get(morphKey(sura, ayah, word));
    if (packed == null) return out;
    long offset = packed.longValue() >>> 8;
    int count = (int) (packed.longValue() & 0xFFL);
    RandomAccessFile raf = null;
    try {
      raf = new RandomAccessFile(morphologyFile(c), "r");
      raf.seek(offset);
      for (int i = 0; i < count; i++) {
        String line = readUtf8Line(raf);
        if (line == null) break;
        QuranWordData.Segment s = QuranWordData.parseMorphologyLine(line);
        if (s != null) out.add(s);
      }
    } catch (Throwable ignored) {
      out.clear();
    } finally {
      try { if (raf != null) raf.close(); } catch (Throwable ignored) {}
    }
    return out;
  }

  // ================= MASAQ i'rab =================

  private static File masaqDbFile(Context c) {
    File out = new File(new File(c.getFilesDir(), "quran"), "MASAQ.db");
    if (out.exists() && out.length() > 50000000L) return out;
    InputStream in = null;
    FileOutputStream fos = null;
    try {
      in = new GZIPInputStream(c.getAssets().open(MASAQ_ASSET));
      File dir = out.getParentFile();
      if (dir != null) dir.mkdirs();
      File tmp = new File(dir, "MASAQ.db.tmp");
      fos = new FileOutputStream(tmp);
      byte[] buf = new byte[8192];
      int n;
      while ((n = in.read(buf)) > 0) fos.write(buf, 0, n);
      fos.getFD().sync();
      fos.close();
      fos = null;
      in.close();
      in = null;
      if (!tmp.renameTo(out)) return null;
      return out.exists() && out.length() > 50000000L ? out : null;
    } catch (Throwable e) {
      return null;
    } finally {
      try { if (fos != null) fos.close(); } catch (Throwable ignored) {}
      try { if (in != null) in.close(); } catch (Throwable ignored) {}
    }
  }

  /** MASAQ segments of one word, in segment order (empty when the word is not covered). */
  public static List<MasaqRow> masaq(Context c, int sura, int ayah, int word) {
    List<MasaqRow> out = new ArrayList<MasaqRow>();
    File f = masaqDbFile(c);
    if (f == null) return out;
    SQLiteDatabase db = null;
    Cursor cur = null;
    try {
      db = SQLiteDatabase.openDatabase(f.getPath(), null, SQLiteDatabase.OPEN_READONLY);
      cur = db.rawQuery("SELECT Word, Segmented_Word, Morph_Tag, Morph_Type, Syntactic_Role,"
          + " Case_Mood, Case_Mood_Marker, Gloss FROM MASAQ"
          + " WHERE Sura_No = ? AND Verse_No = ? AND Word_No = ? ORDER BY Segment_No",
          new String[]{String.valueOf(sura), String.valueOf(ayah), String.valueOf(word)});
      while (cur.moveToNext()) {
        MasaqRow r = new MasaqRow();
        r.word = str(cur, 0);
        r.segmented = str(cur, 1);
        r.tag = str(cur, 2);
        r.type = str(cur, 3);
        r.role = str(cur, 4);
        r.caseMood = str(cur, 5);
        r.caseMarker = str(cur, 6);
        r.gloss = str(cur, 7);
        out.add(r);
      }
    } catch (Throwable ignored) {
      out.clear();
    } finally {
      if (cur != null) cur.close();
      if (db != null) db.close();
    }
    return out;
  }

  // ================= earab (prose i'rab) =================

  private static Map<Integer, String> earabCache;

  private static synchronized Map<Integer, String> earabMap(Context c) {
    if (earabCache != null) return earabCache;
    Map<Integer, String> map = new HashMap<Integer, String>();
    InputStream in = null;
    try {
      in = c.getAssets().open(EARAB_ASSET);
      JsonReader r = new JsonReader(new InputStreamReader(in, "UTF-8"));
      r.beginArray();
      while (r.hasNext()) {
        int id = -1;
        int sura = -1, aya = -1;
        String text = null;
        r.beginObject();
        while (r.hasNext()) {
          String name = r.nextName();
          if ("id".equals(name)) id = r.nextInt();
          else if ("sura".equals(name)) sura = r.nextInt();
          else if ("aya".equals(name)) aya = r.nextInt();
          else if ("text".equals(name)) text = r.nextString();
          else r.skipValue();
        }
        r.endObject();
        if (text != null) {
          if (id > 0) map.put(id, text);
          if (sura > 0 && aya > 0) {
            QuranIndex q = quranIndex(c);
            if (q != null) {
              int gi = q.indexOf(sura, aya);
              if (gi >= 0) map.put(gi + 1, text);
            }
          }
        }
      }
      r.endArray();
      r.close();
    } catch (Throwable ignored) {
    } finally {
      try { if (in != null) in.close(); } catch (Throwable ignored) {}
    }
    earabCache = map;
    return map;
  }

  /** Prose i'rab of a whole ayah (HTML stripped), or "" when the ayah is not covered. */
  public static String earab(Context c, int sura, int ayah) {
    try {
      QuranIndex q = quranIndex(c);
      if (q == null) return "";
      int gi = q.indexOf(sura, ayah);
      if (gi < 0) return "";
      String raw = earabMap(c).get(gi + 1);
      return raw == null ? "" : QuranWordData.stripHtml(raw);
    } catch (Throwable e) {
      return "";
    }
  }

  /**
   * Prepares the i'rab tab off the UI thread: the MASAQ database is gunzipped once (a no-op when
   * the unpacked file is already there) and the prose i'rab map is parsed once per process. Safe
   * to call on every start; it never throws.
   */
  public static void warmIrab(Context c) {
    try { masaqDbFile(c); } catch (Throwable ignored) {}
    try { earabMap(c); } catch (Throwable ignored) {}
  }

  // ================= qira'at =================

  /** Variant groups of one ayah (empty when the ayah has no recorded variants). */
  public static List<QiraatGroup> qiraat(Context c, int sura, int ayah) {
    qiraatError = null;
    List<QiraatGroup> out = new ArrayList<QiraatGroup>();
    InputStream in = null;
    try {
      in = new GZIPInputStream(new BufferedInputStream(c.getAssets().open(QIRAAT_ASSET), 65536));
      JsonReader r = new JsonReader(new InputStreamReader(in, "UTF-8"));
      out = readQiraatRoot(r, sura, ayah);
      r.close();
    } catch (Throwable e) {
      // A parse failure is reported, never cached: the next open retries and the sheet says so.
      qiraatError = String.valueOf(e);
      out = new ArrayList<QiraatGroup>();
    } finally {
      try { if (in != null) in.close(); } catch (Throwable ignored) {}
    }
    return out;
  }

  /**
   * The Quranpedia dumps wrap everything in {"license":…,"schema":…,"data":[…]}; a bare array is
   * also accepted so an unwrapped dump keeps working. Reading the envelope as if it were the list
   * is what made this tab empty for every ayah.
   */
  private static List<QiraatGroup> readQiraatRoot(JsonReader r, int sura, int ayah)
      throws java.io.IOException {
    List<QiraatGroup> out = new ArrayList<QiraatGroup>();
    if (r.peek() == android.util.JsonToken.BEGIN_OBJECT) {
      r.beginObject();
      while (r.hasNext()) {
        String name = r.nextName();
        if ("data".equals(name)) {
          out = readQiraatAyahList(r, sura, ayah);
        } else {
          r.skipValue();
        }
      }
      r.endObject();
      return out;
    }
    return readQiraatAyahList(r, sura, ayah);
  }

  /** Scans the array of {surah, ayah, qiraat} entries for the one ayah asked about. */
  private static List<QiraatGroup> readQiraatAyahList(JsonReader r, int sura, int ayah)
      throws java.io.IOException {
    List<QiraatGroup> out = new ArrayList<QiraatGroup>();
    r.beginArray();
    boolean found = false;
    while (!found && r.hasNext()) {
      int s = -1, a = -1;
      List<QiraatGroup> groups = null;
      r.beginObject();
      while (r.hasNext()) {
        String name = r.nextName();
        if ("surah".equals(name)) s = r.nextInt();
        else if ("ayah".equals(name)) a = r.nextInt();
        else if ("qiraat".equals(name)) groups = readQiraatGroups(r);
        else r.skipValue();
      }
      r.endObject();
      if (s == sura && a == ayah && groups != null) {
        out.addAll(groups);
        found = true;
      }
    }
    if (!found) {
      while (r.hasNext()) r.skipValue();
    }
    r.endArray();
    return out;
  }

  private static List<QiraatGroup> readQiraatGroups(JsonReader r) throws java.io.IOException {
    List<QiraatGroup> groups = new ArrayList<QiraatGroup>();
    r.beginArray();
    while (r.hasNext()) {
      QiraatGroup g = new QiraatGroup();
      r.beginObject();
      while (r.hasNext()) {
        String name = r.nextName();
        if ("ayah_word".equals(name)) g.phrase = r.nextString();
        else if ("qiraat".equals(name)) {
          r.beginArray();
          while (r.hasNext()) {
            QiraatVariant v = new QiraatVariant();
            r.beginObject();
            while (r.hasNext()) {
              String n2 = r.nextName();
              if ("qiraa_text".equals(n2)) v.text = r.nextString();
              else if ("rewayat".equals(n2)) {
                r.beginArray();
                while (r.hasNext()) {
                  String rawi = readRawiName(r);
                  if (rawi.length() > 0 && !v.rawis.contains(rawi)) v.rawis.add(rawi);
                }
                r.endArray();
              } else r.skipValue();
            }
            r.endObject();
            if (v.text.length() > 0) g.variants.add(v);
          }
          r.endArray();
        } else r.skipValue();
      }
      r.endObject();
      if (g.phrase.length() > 0 && !g.variants.isEmpty()) groups.add(g);
    }
    r.endArray();
    return groups;
  }

  /**
   * One entry of a variant's "rewayat": {"rawi": {"full_name":…,"name":…}, "audio":…}. The
   * name lives inside the nested "rawi" object; reading it at the top level returned nothing.
   */
  private static String readRawiName(JsonReader r) throws java.io.IOException {
    String full = "", name = "";
    r.beginObject();
    while (r.hasNext()) {
      String n = r.nextName();
      if ("rawi".equals(n)) {
        r.beginObject();
        while (r.hasNext()) {
          String n2 = r.nextName();
          if ("full_name".equals(n2)) full = r.nextString();
          else if ("name".equals(n2)) name = r.nextString();
          else r.skipValue();
        }
        r.endObject();
      } else if ("full_name".equals(n)) full = r.nextString();
      else if ("name".equals(n)) name = r.nextString();
      else r.skipValue();
    }
    r.endObject();
    return full.length() > 0 ? full : name;
  }

  // ================= Warsh text =================

  private static Map<Integer, String> warshCache;

  /** Why the last read of a Quranpedia dump produced nothing, or null when it parsed. */
  private static String qiraatError;
  private static String warshError;

  public static String qiraatError() { return qiraatError; }

  public static String warshError() { return warshError; }

  private static synchronized Map<Integer, String> warshMap(Context c) {
    if (warshCache != null) return warshCache;
    warshError = null;
    Map<Integer, String> map = new HashMap<Integer, String>();
    boolean ok = false;
    InputStream in = null;
    try {
      in = new GZIPInputStream(new BufferedInputStream(c.getAssets().open(WARSH_ASSET), 65536));
      JsonReader r = new JsonReader(new InputStreamReader(in, "UTF-8"));
      readWarshRoot(r, map);
      r.close();
      ok = !map.isEmpty();
      if (!ok) warshError = "no ayah text in " + WARSH_ASSET;
    } catch (Throwable e) {
      warshError = String.valueOf(e);
      ok = false;
    } finally {
      try { if (in != null) in.close(); } catch (Throwable ignored) {}
    }
    // Only a real parse is cached: a failure must not become a permanently empty answer.
    if (ok) warshCache = map;
    return map;
  }

  /**
   * The dump is {"license":..,"schema":..,"data":{"name":"...","surahs":[...]}}; some dumps carry
   * a list of mushafs under "data" instead. Reading the envelope as a list of ayahs is what made
   * the Warsh card empty for every ayah.
   */
  private static void readWarshRoot(JsonReader r, Map<Integer, String> map)
      throws java.io.IOException {
    if (r.peek() == android.util.JsonToken.BEGIN_OBJECT) {
      r.beginObject();
      while (r.hasNext()) {
        String name = r.nextName();
        if ("data".equals(name)) readWarshData(r, map);
        else r.skipValue();
      }
      r.endObject();
      return;
    }
    readWarshData(r, map);
  }

  /** "data" is one mushaf object, or an array of them. */
  private static void readWarshData(JsonReader r, Map<Integer, String> map)
      throws java.io.IOException {
    android.util.JsonToken t = r.peek();
    if (t == android.util.JsonToken.BEGIN_ARRAY) {
      r.beginArray();
      while (r.hasNext()) readWarshMushaf(r, map);
      r.endArray();
    } else if (t == android.util.JsonToken.BEGIN_OBJECT) {
      readWarshMushaf(r, map);
    } else {
      r.skipValue();
    }
  }

  /** One mushaf: its own Basmala, then its "surahs" array. */
  private static void readWarshMushaf(JsonReader r, Map<Integer, String> map)
      throws java.io.IOException {
    String bismillah = null;
    r.beginObject();
    while (r.hasNext()) {
      String name = r.nextName();
      if ("bismillah".equals(name)) bismillah = r.nextString();
      else if ("surahs".equals(name)) {
        r.beginArray();
        while (r.hasNext()) readWarshSurah(r, map);
        r.endArray();
      } else {
        r.skipValue();
      }
    }
    r.endObject();
    // The dump's own Basmala is the Warsh reading of al-Fatiha 1:1 (which Hafs counts as ayah 1).
    if (bismillah != null && bismillah.length() > 0) map.put(1000 + 1, bismillah);
  }

  /** One entry of the dump's "ayahs": the text plus the Hafs ayah numbers it covers. */
  private static final class WarshAyah {
    List<Integer> ids;
    String text;
  }

  /**
   * One surah. number_in_hafs is the surah-local Hafs ayah number of the text: several numbers on
   * one entry mean one Warsh ayah covers several Hafs ayat, and a repeated number means Warsh
   * splits one Hafs ayah into two, so the parts are joined in dump order.
   */
  private static void readWarshSurah(JsonReader r, Map<Integer, String> map)
      throws java.io.IOException {
    int sid = -1;
    List<WarshAyah> ayahs = new ArrayList<WarshAyah>();
    r.beginObject();
    while (r.hasNext()) {
      String name = r.nextName();
      if ("id".equals(name)) sid = r.nextInt();
      else if ("ayahs".equals(name)) {
        r.beginArray();
        while (r.hasNext()) {
          WarshAyah a = readWarshAyah(r);
          if (a != null) ayahs.add(a);
        }
        r.endArray();
      } else {
        r.skipValue();
      }
    }
    r.endObject();
    if (sid <= 0) return;
    for (WarshAyah a : ayahs) {
      for (int hafs : a.ids) {
        if (hafs < 1) continue;
        int key = sid * 1000 + hafs;
        String prev = map.get(key);
        map.put(key, prev == null ? a.text : prev + " " + a.text);
      }
    }
  }

  private static WarshAyah readWarshAyah(JsonReader r) throws java.io.IOException {
    WarshAyah a = new WarshAyah();
    r.beginObject();
    while (r.hasNext()) {
      String name = r.nextName();
      if ("number_in_hafs".equals(name)) {
        a.ids = new ArrayList<Integer>();
        r.beginArray();
        while (r.hasNext()) {
          try { a.ids.add(r.nextInt()); } catch (Throwable e) { r.skipValue(); }
        }
        r.endArray();
      } else if ("text".equals(name)) {
        a.text = r.nextString();
      } else {
        r.skipValue();
      }
    }
    r.endObject();
    return (a.ids == null || a.ids.isEmpty() || a.text == null || a.text.length() == 0) ? null : a;
  }

  /** Full Warsh text of one ayah, or null when it is not in the dump. */
  public static String warshText(Context c, int sura, int ayah) {
    try {
      return warshMap(c).get(sura * 1000 + ayah);
    } catch (Throwable e) {
      return null;
    }
  }

  // ================= tafsir trio =================

  /** The three books, and the folder each one's per-surah gzip lives in. */
  private static final String[] TAFSIR_BOOKS = {"muyassar", "saady", "katheer"};
  private static final String[] TAFSIR_GZ_DIRS = {"muyassar", "saadi", "kathir"};

  /**
   * One book's tafsir of one ayah (raw HTML kept; strip at display), or null when missing.
   *
   * The 15.9 MB per-book JSON dumps are no longer packaged: they were three copies of the same
   * text already shipped as assets/tafsir/<book>/<surah>.gz, and they pushed the APK past 220 MB.
   * The JSON is still read when it is present (a checkout that has it), otherwise the bundled
   * per-surah gzip answers.
   */
  public static String tafsir(Context c, String book, int sura, int ayah) {
    if (book == null) return null;
    int slot = -1;
    for (int i = 0; i < TAFSIR_BOOKS.length; i++) if (TAFSIR_BOOKS[i].equals(book)) slot = i;
    if (slot < 0) return null;
    String fromJson = tafsirFromJson(c, book, sura, ayah);
    return fromJson != null ? fromJson : tafsirFromGzip(c, TAFSIR_GZ_DIRS[slot], sura, ayah);
  }

  /** assets/tafsir/<book>/<surah>.gz holds [[fromAyah, toAyah, text], ...] for one surah. */
  private static String tafsirFromGzip(Context c, String dir, int sura, int ayah) {
    InputStream in = null;
    try {
      in = new GZIPInputStream(c.getAssets().open("tafsir/" + dir + "/" + sura + ".gz"));
      ByteArrayOutputStream out = new ByteArrayOutputStream();
      byte[] buf = new byte[16384];
      int n;
      while ((n = in.read(buf)) > 0) out.write(buf, 0, n);
      JSONArray rows = new JSONArray(out.toString("UTF-8"));
      for (int i = 0; i < rows.length(); i++) {
        JSONArray r = rows.getJSONArray(i);
        if (ayah >= r.getInt(0) && ayah <= r.getInt(1)) return r.getString(2);
      }
    } catch (Throwable ignored) {
    } finally {
      try { if (in != null) in.close(); } catch (Throwable ignored) {}
    }
    return null;
  }

  private static String tafsirFromJson(Context c, String book, int sura, int ayah) {
    InputStream in = null;
    try {
      QuranIndex q = quranIndex(c);
      int globalId = q == null ? -1 : q.indexOf(sura, ayah) + 1;
      in = new BufferedInputStream(c.getAssets().open("quran/tafsir/" + book + ".json"), 65536);
      JsonReader r = new JsonReader(new InputStreamReader(in, "UTF-8"));
      r.beginArray();
      while (r.hasNext()) {
        int id = -1, s = -1, a = -1;
        String text = null;
        r.beginObject();
        while (r.hasNext()) {
          String name = r.nextName();
          if ("id".equals(name)) id = r.nextInt();
          else if ("sura".equals(name)) s = r.nextInt();
          else if ("aya".equals(name)) a = r.nextInt();
          else if ("text".equals(name)) text = r.nextString();
          else r.skipValue();
        }
        r.endObject();
        if ((s == sura && a == ayah) || (globalId > 0 && id == globalId)) {
          r.close();
          return text;
        }
      }
      r.endArray();
      r.close();
    } catch (Throwable ignored) {
    } finally {
      try { if (in != null) in.close(); } catch (Throwable ignored) {}
    }
    return null;
  }

  // ================= word timings (Wahy DB) =================

  private static File wahyDbFile(Context c) {
    File out = new File(new File(c.getFilesDir(), "wahy"), "The_Holy_Quran.db");
    if (out.exists() && out.length() > 10000000L) return out;
    InputStream in = null;
    FileOutputStream fos = null;
    try {
      in = c.getAssets().open(WAHY_DB_ASSET);
      File dir = out.getParentFile();
      if (dir != null) dir.mkdirs();
      File tmp = new File(dir, "The_Holy_Quran.db.tmp");
      fos = new FileOutputStream(tmp);
      byte[] buf = new byte[8192];
      int n;
      while ((n = in.read(buf)) > 0) fos.write(buf, 0, n);
      fos.getFD().sync();
      fos.close();
      fos = null;
      in.close();
      in = null;
      if (!tmp.renameTo(out)) return null;
      return out.exists() && out.length() > 10000000L ? out : null;
    } catch (Throwable e) {
      return null;
    } finally {
      try { if (fos != null) fos.close(); } catch (Throwable ignored) {}
      try { if (in != null) in.close(); } catch (Throwable ignored) {}
    }
  }

  /**
   * Start time (seconds) of one global word id inside its ayah audio for the given reciter,
   * or -1 when the reciter has no timings (Yasser) or the word is not covered.
   */
  public static float wordTiming(Context c, int globalWordId, String reciter) {
    String col = timingColumn(reciter);
    if (col == null || globalWordId <= 0) return -1f;
    File f = wahyDbFile(c);
    if (f == null) return -1f;
    SQLiteDatabase db = null;
    Cursor cur = null;
    try {
      db = SQLiteDatabase.openDatabase(f.getPath(), null, SQLiteDatabase.OPEN_READONLY);
      cur = db.rawQuery("SELECT " + col + " FROM TB_Word WHERE ID = ?",
          new String[]{String.valueOf(globalWordId)});
      if (cur.moveToNext()) {
        String v = cur.getString(0);
        if (v != null && v.length() > 0) return Float.parseFloat(v);
      }
    } catch (Throwable ignored) {
    } finally {
      if (cur != null) cur.close();
      if (db != null) db.close();
    }
    return -1f;
  }

  /**
   * Start times of every word of one ayah for the given reciter (word ids come from the glyph
   * database, in mushaf order). Empty when the reciter has no timings.
   */
  public static List<WordTiming> wordTimingsForAyah(Context c, int sura, int ayah, String reciter) {
    List<WordTiming> out = new ArrayList<WordTiming>();
    String col = timingColumn(reciter);
    if (col == null) return out;
    List<Integer> ids = WahyGlyphs.wordIdsForAyah(c, sura, ayah);
    if (ids.isEmpty()) return out;
    File f = wahyDbFile(c);
    if (f == null) return out;
    SQLiteDatabase db = null;
    Cursor cur = null;
    try {
      db = SQLiteDatabase.openDatabase(f.getPath(), null, SQLiteDatabase.OPEN_READONLY);
      StringBuilder in = new StringBuilder();
      for (int i = 0; i < ids.size(); i++) {
        if (i > 0) in.append(',');
        in.append(ids.get(i));
      }
      cur = db.rawQuery("SELECT ID, " + col + " FROM TB_Word WHERE ID IN (" + in.toString() + ")", null);
      Map<Integer, Float> byId = new HashMap<Integer, Float>();
      while (cur.moveToNext()) {
        String v = cur.getString(1);
        if (v != null && v.length() > 0) {
          try { byId.put(cur.getInt(0), Float.parseFloat(v)); } catch (Throwable ignored) {}
        }
      }
      for (int id : ids) {
        Float t = byId.get(id);
        if (t != null) {
          WordTiming w = new WordTiming();
          w.wordId = id;
          w.start = t.floatValue();
          out.add(w);
        }
      }
    } catch (Throwable ignored) {
      out.clear();
    } finally {
      if (cur != null) cur.close();
      if (db != null) db.close();
    }
    return out;
  }

  /** 1-based word number of a global word id inside its ayah (-1 when it cannot be resolved). */
  public static int wordNumberInAyah(Context c, int sura, int ayah, int globalWordId) {
    return WahyGlyphs.wordNumberInAyah(c, sura, ayah, globalWordId);
  }

  // ---- small helpers ----
  private static String str(Cursor cur, int col) {
    try {
      String s = cur.getString(col);
      return s == null ? "" : s;
    } catch (Throwable e) {
      return "";
    }
  }

  private static byte[] readAll(InputStream in) throws java.io.IOException {
    ByteArrayOutputStream bo = new ByteArrayOutputStream();
    byte[] buf = new byte[65536];
    int n;
    while ((n = in.read(buf)) > 0) bo.write(buf, 0, n);
    in.close();
    return bo.toByteArray();
  }

  private static String readUtf8Line(RandomAccessFile raf) throws java.io.IOException {
    ByteArrayOutputStream bo = new ByteArrayOutputStream();
    int b;
    while ((b = raf.read()) != -1) {
      if (b == '\n') break;
      bo.write(b);
    }
    if (bo.size() == 0 && b == -1) return null;
    byte[] bytes = bo.toByteArray();
    int len = bytes.length;
    if (len > 0 && bytes[len - 1] == '\r') len--;
    return new String(bytes, 0, len, "UTF-8");
  }
}
