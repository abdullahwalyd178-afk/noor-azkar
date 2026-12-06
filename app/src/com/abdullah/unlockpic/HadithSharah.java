package com.abdullah.unlockpic;

/**
 * Meanings (sharh) for the hadith library, read from the bundled asset
 * {@code hadith_sharh.json}.
 *
 * <p>Pure Java (no Android types, no org.json) so the desktop tests can run it.
 * The asset is a small hand-maintained file: a {@code meta} object and an
 * {@code entries} array of flat objects. Each Nawawi entry carries TWO
 * sharhs side by side as paired flat fields: the Ibn Uthaymeen excerpt in
 * {@code text} / {@code source} / {@code ref} / {@code excerpt}, and the
 * sharh attributed to Ibn Daqiq al-Eid in {@code text_ibn_daqiq} /
 * {@code source_ibn_daqiq} / {@code ref_ibn_daqiq} /
 * {@code excerpt_ibn_daqiq}. Each Riyadh entry carries the same two-sharh
 * pattern: the Ibn Uthaymeen excerpt in {@code text} / {@code source} /
 * {@code ref} / {@code excerpt}, and Dalil al-Falihin in {@code text_dalil} /
 * {@code source_dalil} / {@code ref_dalil} / {@code excerpt_dalil}. Only
 * entries that were copied verbatim from a named source are listed; anything
 * else is reported as missing, never invented.</p>
 *
 * <p>Collections: {@code nawawi} (the 42 of the Arba'in), {@code qudsi} (the
 * Qudsi set) and {@code riyad} (Riyadh as-Salihin, numbered 1..1896). Entry
 * objects must stay flat (no nested objects) and their string values must not
 * contain an unescaped {@code } brace}; the parser below relies on that.
 * The {@code text} / {@code source} / {@code excerpt} fields are the FIRST
 * (Ibn Uthaymeen) sharh, so the older single-sharh methods keep working
 * unchanged; the per-sharh methods below address either sharh by key.</p>
 */
public final class HadithSharah {

  private HadithSharah() {}

  /** Asset name, as passed to {@code Store.asset}. */
  public static final String ASSET = "hadith_sharh.json";

  public static final String COLLECTION_NAWAWI = "nawawi";
  public static final String COLLECTION_QUDSI = "qudsi";
  public static final String COLLECTION_RIYAD = "riyad";

  /** Key of the first sharh in each entry: Ibn Uthaymeen (d. 1421H). */
  public static final String SHARH_UTHAYMEEN = "uthaymeen";
  /** Key of the second sharh in each entry: the sharh attributed to Ibn Daqiq al-Eid (d. 702H). */
  public static final String SHARH_IBN_DAQIQ = "ibn-daqiq";
  /** Key of the second sharh for Riyadh entries: Dalil al-Falihin by Ibn Allan (d. 1057H). */
  public static final String SHARH_DALIL = "dalil";

  /**
   * The sharh collection a hadith_v2 record belongs to, from its {@code kind}.
   * Returns "" for kinds with no sharh collection (e.g. the appended nabawi
   * record), so callers never look a record up under the wrong collection.
   */
  public static String collectionForKind(String kind) {
    if ("nawawi".equals(kind)) return COLLECTION_NAWAWI;
    if ("qudsi".equals(kind)) return COLLECTION_QUDSI;
    return "";
  }

  /**
   * The meaning text for one hadith, or "" when the asset has no entry for it.
   * This is the FIRST sharh (Ibn Uthaymeen); use {@link #lookupSharah} for
   * the other sharh.
   */
  public static String lookup(String sharhJson, String collection, int num) {
    return entryField(sharhJson, collection, num, "text");
  }

  /** The attributed source line for one entry, or "" when there is no entry. */
  public static String sourceOf(String sharhJson, String collection, int num) {
    return entryField(sharhJson, collection, num, "source");
  }

  /**
   * True when the stored text is a verbatim excerpt, not the full commentary.
   * Reads the boolean field (either {@code "excerpt":true} or
   * {@code "excerpt": true}); the old substring check missed the spaced form
   * the asset file actually uses, so the "excerpt" label never showed.
   */
  public static boolean isExcerpt(String sharhJson, String collection, int num) {
    String entry = findEntry(sharhJson, collection, num);
    return entry != null && booleanField(entry, "excerpt");
  }

  /** The text of one named sharh for one hadith, or "" when it is absent. */
  public static String lookupSharah(String sharhJson, String collection, int num, String sharh) {
    String field = sharhTextField(sharh);
    if (field.length() == 0) return "";
    return entryField(sharhJson, collection, num, field);
  }

  /** The attributed source line for one named sharh, or "" when it is absent. */
  public static String sourceOfSharah(String sharhJson, String collection, int num, String sharh) {
    String field = sharhSourceField(sharh);
    if (field.length() == 0) return "";
    return entryField(sharhJson, collection, num, field);
  }

  /** True when the named sharh text is a verbatim excerpt, not the full commentary. */
  public static boolean isExcerptSharah(String sharhJson, String collection, int num, String sharh) {
    String field = sharhExcerptField(sharh);
    if (field.length() == 0) return false;
    String entry = findEntry(sharhJson, collection, num);
    return entry != null && booleanField(entry, field);
  }

  /** True when the named sharh exists for the hadith. */
  public static boolean hasSharah(String sharhJson, String collection, int num, String sharh) {
    return lookupSharah(sharhJson, collection, num, sharh).length() > 0;
  }

  /** Number of entries in the asset (0 when the asset is missing or malformed). */
  public static int count(String sharhJson) {
    if (sharhJson == null) return 0;
    int n = 0;
    int at = 0;
    while ((at = sharhJson.indexOf("\"collection\"", at)) >= 0) {
      n++;
      at += 12;
    }
    return n;
  }

  /**
   * Honest "not attached yet" line for a collection; names the classical source
   * that would cover it, so the gap is visible instead of silent.
   */
  public static String missingNote(String collection) {
    if (COLLECTION_NAWAWI.equals(collection)) {
      return "الشرح مش متاح للحديث ده. المرجعان اللي بيغطوه: «شرح الأربعين النووية» لابن عثيمين (ت 1421هـ) و«شرح الأربعين النووية» المنسوب إلى ابن دقيق العيد (ت 702هـ).";
    }
    if (COLLECTION_QUDSI.equals(collection)) {
      return "الشرح مش متاح للحديث ده، ومفيش شرح كلاسيكي مرفق للأحاديث القدسية.";
    }
    if (COLLECTION_RIYAD.equals(collection)) {
      return "الشرح مش متاح للحديث ده. المرجعان اللي بيغطوه: «شرح رياض الصالحين» لابن عثيمين (ت 1421هـ) و«دليل الفالحين» لابن علان (ت 1057هـ).";
    }
    return "الشرح مش متاح للحديث ده.";
  }

  private static String entryField(String json, String collection, int num, String field) {
    String entry = findEntry(json, collection, num);
    if (entry == null) return "";
    return stringField(entry, field);
  }

  /** The flat entry object for one hadith, or null when there is none. */
  // One screen asks for the same hadith several times (two sharh texts, their sources and their
  // excerpt flags). Each answer used to re-scan the whole 7.8 MB file from the start on the UI
  // thread, so the last answer is kept and reused while the same hadith is being looked at.
  private static String lastJson;
  private static String lastCollection;
  private static int lastNum;
  private static String lastEntry;

  private static synchronized String findEntry(String json, String collection, int num) {
    if (json == null || collection == null || collection.length() == 0 || num <= 0) return null;
    if (json == lastJson && num == lastNum && collection.equals(lastCollection)) return lastEntry;
    String found = scanEntry(json, collection, num);
    lastJson = json;
    lastCollection = collection;
    lastNum = num;
    lastEntry = found;
    return found;
  }

  private static String scanEntry(String json, String collection, int num) {
    int at = 0;
    while (true) {
      int key = json.indexOf("\"collection\"", at);
      if (key < 0) return null;
      int objStart = json.lastIndexOf('{', key);
      if (objStart < 0) return null;
      int objEnd = findObjectEnd(json, objStart);
      if (objEnd < 0) return null;
      String obj = json.substring(objStart, objEnd + 1);
      String found = stringField(obj, "collection");
      int foundNum = intField(obj, "num");
      if (collection.equals(found) && foundNum == num) return obj;
      at = objEnd + 1;
    }
  }

  /** Index of the '}' closing the object at {@code start}, skipping string literals. */
  private static int findObjectEnd(String json, int start) {
    boolean inString = false;
    boolean escaped = false;
    for (int i = start; i < json.length(); i++) {
      char c = json.charAt(i);
      if (escaped) {
        escaped = false;
        continue;
      }
      if (c == '\\' && inString) {
        escaped = true;
        continue;
      }
      if (c == '"') {
        inString = !inString;
        continue;
      }
      if (!inString && c == '}') return i;
    }
    return -1;
  }

  /** Value of a string field inside one flat object, JSON-unescaped, or "". */
  private static String stringField(String obj, String field) {
    int key = obj.indexOf("\"" + field + "\"");
    if (key < 0) return "";
    int colon = obj.indexOf(':', key + field.length() + 2);
    if (colon < 0) return "";
    int quote = obj.indexOf('"', colon + 1);
    if (quote < 0) return "";
    return parseJsonString(obj, quote);
  }

  /** JSON field holding the text of one sharh key, or "" for an unknown key. */
  private static String sharhTextField(String sharh) {
    if (SHARH_IBN_DAQIQ.equals(sharh)) return "text_ibn_daqiq";
    if (SHARH_DALIL.equals(sharh)) return "text_dalil";
    if (SHARH_UTHAYMEEN.equals(sharh)) return "text";
    return "";
  }

  /** JSON field holding the source line of one sharh key, or "" for an unknown key. */
  private static String sharhSourceField(String sharh) {
    if (SHARH_IBN_DAQIQ.equals(sharh)) return "source_ibn_daqiq";
    if (SHARH_DALIL.equals(sharh)) return "source_dalil";
    if (SHARH_UTHAYMEEN.equals(sharh)) return "source";
    return "";
  }

  /** JSON field holding the excerpt flag of one sharh key, or "" for an unknown key. */
  private static String sharhExcerptField(String sharh) {
    if (SHARH_IBN_DAQIQ.equals(sharh)) return "excerpt_ibn_daqiq";
    if (SHARH_DALIL.equals(sharh)) return "excerpt_dalil";
    if (SHARH_UTHAYMEEN.equals(sharh)) return "excerpt";
    return "";
  }

  /** Value of a boolean field inside one flat object; false when absent or malformed. */
  private static boolean booleanField(String obj, String field) {
    int key = obj.indexOf("\"" + field + "\"");
    if (key < 0) return false;
    int colon = obj.indexOf(':', key + field.length() + 2);
    if (colon < 0) return false;
    int i = colon + 1;
    while (i < obj.length() && (obj.charAt(i) == ' ' || obj.charAt(i) == '\n' || obj.charAt(i) == '\r' || obj.charAt(i) == '\t')) i++;
    return obj.startsWith("true", i);
  }

  /** Value of an integer field inside one flat object, or -1. */
  private static int intField(String obj, String field) {
    int key = obj.indexOf("\"" + field + "\"");
    if (key < 0) return -1;
    int colon = obj.indexOf(':', key + field.length() + 2);
    if (colon < 0) return -1;
    int i = colon + 1;
    while (i < obj.length() && (obj.charAt(i) == ' ' || obj.charAt(i) == '\n' || obj.charAt(i) == '\r' || obj.charAt(i) == '\t')) i++;
    int start = i;
    if (i < obj.length() && obj.charAt(i) == '-') i++;
    while (i < obj.length() && obj.charAt(i) >= '0' && obj.charAt(i) <= '9') i++;
    if (i == start || (i == start + 1 && obj.charAt(start) == '-')) return -1;
    try {
      return Integer.parseInt(obj.substring(start, i));
    } catch (NumberFormatException e) {
      return -1;
    }
  }

  /** Reads a JSON string starting at the opening quote, honouring backslash escapes. */
  private static String parseJsonString(String s, int quote) {
    StringBuilder out = new StringBuilder();
    int i = quote + 1;
    while (i < s.length()) {
      char c = s.charAt(i);
      if (c == '"') return out.toString();
      if (c == '\\' && i + 1 < s.length()) {
        char e = s.charAt(i + 1);
        if (e == 'n') {
          out.append('\n');
          i += 2;
        } else if (e == 't') {
          out.append('\t');
          i += 2;
        } else if (e == 'r') {
          out.append('\r');
          i += 2;
        } else if (e == 'b') {
          out.append('\b');
          i += 2;
        } else if (e == 'f') {
          out.append('\f');
          i += 2;
        } else if (e == 'u' && i + 5 < s.length()) {
          try {
            out.append((char) Integer.parseInt(s.substring(i + 2, i + 6), 16));
          } catch (NumberFormatException ignored) {
          }
          i += 6;
        } else {
          out.append(e);
          i += 2;
        }
        continue;
      }
      out.append(c);
      i++;
    }
    return out.toString();
  }
}
