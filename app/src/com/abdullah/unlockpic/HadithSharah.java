package com.abdullah.unlockpic;

/**
 * Meanings (sharh) for the hadith library, read from the bundled asset
 * {@code hadith_sharh.json}.
 *
 * <p>Pure Java (no Android types, no org.json) so the desktop tests can run it.
 * The asset is a small hand-maintained file: a {@code meta} object and an
 * {@code entries} array of flat objects ({@code collection}, {@code num},
 * {@code text}, {@code source}, {@code ref}, {@code excerpt}). Only entries
 * that were copied verbatim from a named public-domain / openly licensed
 * source are listed; anything else is reported as missing, never invented.</p>
 *
 * <p>Collections: {@code nawawi} (the 42 of the Arba'in), {@code qudsi} (the
 * Qudsi set) and {@code riyad} (Riyadh as-Salihin, numbered 1..1896). Entry
 * objects must stay flat (no nested objects) and their string values must not
 * contain an unescaped {@code } brace}; the parser below relies on that.</p>
 */
public final class HadithSharah {

  private HadithSharah() {}

  /** Asset name, as passed to {@code Store.asset}. */
  public static final String ASSET = "hadith_sharh.json";

  public static final String COLLECTION_NAWAWI = "nawawi";
  public static final String COLLECTION_QUDSI = "qudsi";
  public static final String COLLECTION_RIYAD = "riyad";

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

  /** The meaning text for one hadith, or "" when the asset has no entry for it. */
  public static String lookup(String sharhJson, String collection, int num) {
    return entryField(sharhJson, collection, num, "text");
  }

  /** The attributed source line for one entry, or "" when there is no entry. */
  public static String sourceOf(String sharhJson, String collection, int num) {
    return entryField(sharhJson, collection, num, "source");
  }

  /** True when the stored text is a verbatim excerpt, not the full commentary. */
  public static boolean isExcerpt(String sharhJson, String collection, int num) {
    String entry = findEntry(sharhJson, collection, num);
    return entry != null && entry.contains("\"excerpt\":true");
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
      return "لم يُرفق شرح لهذا الحديث بعد. الشرح المقترح: «شرح الأربعين النووية» المنسوب لابن دقيق العيد (ت 702هـ).";
    }
    if (COLLECTION_QUDSI.equals(collection)) {
      return "لم يُرفق شرح لهذا الحديث بعد، ولا يوجد شرح كلاسيكي مرفق للأحاديث القدسية حتى الآن.";
    }
    if (COLLECTION_RIYAD.equals(collection)) {
      return "لم يُرفق شرح لهذا الحديث بعد. الشرح المقترح: «دليل الفالحين» لابن علان (ت 1057هـ).";
    }
    return "لم يُرفق شرح لهذا الحديث بعد.";
  }

  private static String entryField(String json, String collection, int num, String field) {
    String entry = findEntry(json, collection, num);
    if (entry == null) return "";
    return stringField(entry, field);
  }

  /** The flat entry object for one hadith, or null when there is none. */
  private static String findEntry(String json, String collection, int num) {
    if (json == null || collection == null || collection.length() == 0 || num <= 0) return null;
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
