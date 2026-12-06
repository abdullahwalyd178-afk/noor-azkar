package com.abdullah.unlockpic;

import android.content.Context;
import org.json.JSONArray;
import org.json.JSONObject;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Set;

/**
 * The one way the app reads a packaged JSON document.
 *
 * Two root causes are fixed here rather than at each screen:
 *
 * <ul>
 *   <li>Every screen used to parse the same file again, so riyad_v1.json (0.95 MB) could exist as
 *       five separate parsed copies at once and hadith_sharh.json (7.8 MB) as three. A parsed
 *       document is now created once per process and shared; a failed parse is never cached, so
 *       the next screen retries instead of showing an empty screen for ever.</li>
 *   <li>A missing or malformed asset used to throw {@code JSONException} straight out of
 *       {@code new JSONObject(Store.asset(...))} on screens that had no try/catch. The accessors
 *       below never throw and never return null: a failure yields an empty document and one
 *       visible warning, and the screen degrades to its own "no data" text.</li>
 * </ul>
 */
public final class Json {
  private static final HashMap<String, JSONObject> OBJECTS = new HashMap<String, JSONObject>();
  private static final HashMap<String, JSONArray> ARRAYS = new HashMap<String, JSONArray>();
  private static final Set<String> WARNED = new HashSet<String>();

  private Json() {}

  /** The parsed object, shared for the process; empty (never null) when the asset is unusable. */
  public static JSONObject object(Context c, String name) {
    synchronized (OBJECTS) {
      JSONObject hit = OBJECTS.get(name);
      if (hit != null) return hit;
    }
    JSONObject parsed = null;
    String text = Store.asset(c, name);
    if (text != null && text.length() > 1) {
      try {
        parsed = new JSONObject(text);
      } catch (Throwable error) {
        warn(c, name, error);
      }
    } else {
      warn(c, name, null);
    }
    if (parsed == null) return new JSONObject();
    synchronized (OBJECTS) {
      if (parsed.length() > 0) OBJECTS.put(name, parsed);
    }
    return parsed;
  }

  /** The parsed array, shared for the process; empty (never null) when the asset is unusable. */
  public static JSONArray array(Context c, String name) {
    synchronized (ARRAYS) {
      JSONArray hit = ARRAYS.get(name);
      if (hit != null) return hit;
    }
    JSONArray parsed = null;
    String text = Store.asset(c, name);
    if (text != null && text.length() > 1) {
      try {
        parsed = new JSONArray(text);
      } catch (Throwable error) {
        warn(c, name, error);
      }
    } else {
      warn(c, name, null);
    }
    if (parsed == null) return new JSONArray();
    synchronized (ARRAYS) {
      if (parsed.length() > 0) ARRAYS.put(name, parsed);
    }
    return parsed;
  }

  /** Drops every cached document; used by the tests and after a restore replaces the assets. */
  public static void clear() {
    synchronized (OBJECTS) { OBJECTS.clear(); }
    synchronized (ARRAYS) { ARRAYS.clear(); }
    synchronized (WARNED) { WARNED.clear(); }
  }

  private static void warn(Context c, String name, Throwable error) {
    if (error != null) CrashLog.handled(c, error);
    synchronized (WARNED) {
      if (!WARNED.add(name)) return; // one warning per file per run, never a toast storm
    }
    try {
      final Context app = c.getApplicationContext();
      new android.os.Handler(android.os.Looper.getMainLooper()).post(() ->
          android.widget.Toast.makeText(app,
              "تعذّر تحميل أحد ملفات المحتوى (" + name + ").",
              android.widget.Toast.LENGTH_LONG).show());
    } catch (Throwable ignored) {
    }
  }
}
