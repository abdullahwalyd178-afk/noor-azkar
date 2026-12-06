package com.abdullah.unlockpic;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.os.Build;

import java.io.File;
import java.io.FileOutputStream;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.text.SimpleDateFormat;
import java.util.ArrayDeque;
import java.util.Date;
import java.util.Iterator;
import java.util.Locale;

/**
 * Last-resort crash reporter: an uncaught exception is written to files/crash-last.txt together
 * with the device, the Android version, the app version and the last screens the user was on, and
 * the next launch offers to share that text. Nothing leaves the device on its own.
 *
 * The trail is a small ring of navigation notes ("المصحف صفحة 12", "ورقة الكلمة: تاب المعاني"),
 * so a report from a phone we cannot attach a debugger to still says where it happened.
 */
public final class CrashLog {
  public static final String FILE = "crash-last.txt";
  private static final int TRAIL_MAX = 24;
  private static final ArrayDeque<String> TRAIL = new ArrayDeque<String>();
  private static volatile String lastScreen = "";
  private static volatile boolean installed = false;

  private CrashLog() {}

  /** Installs the handler once. Called from App, so it is in place before any screen opens. */
  public static void install(final Context context) {
    if (installed) return;
    installed = true;
    final Context app = context.getApplicationContext() == null ? context : context.getApplicationContext();
    final Thread.UncaughtExceptionHandler previous = Thread.getDefaultUncaughtExceptionHandler();
    Thread.setDefaultUncaughtExceptionHandler(new Thread.UncaughtExceptionHandler() {
      public void uncaughtException(Thread thread, Throwable error) {
        try {
          write(app, thread, error);
        } catch (Throwable ignored) {
          // Never let the reporter itself hide the original crash.
        }
        if (previous != null) previous.uncaughtException(thread, error);
      }
    });
  }

  /** Records where the user is, for the next report. Cheap: a string into a 24-slot ring. */
  public static void nav(String where) {
    if (where == null || where.length() == 0) return;
    lastScreen = where;
    synchronized (TRAIL) {
      TRAIL.addLast(new SimpleDateFormat("HH:mm:ss", Locale.US).format(new Date()) + "  " + where);
      while (TRAIL.size() > TRAIL_MAX) TRAIL.removeFirst();
    }
  }

  public static String lastScreen() { return lastScreen; }

  private static String trail() {
    StringBuilder b = new StringBuilder();
    synchronized (TRAIL) {
      Iterator<String> it = TRAIL.iterator();
      while (it.hasNext()) b.append(it.next()).append('\n');
    }
    return b.toString();
  }

  public static void handled(Context c, Throwable error) {
    try { write(c, Thread.currentThread(), error); } catch (Throwable ignored) { }
  }

  private static synchronized void write(Context c, Thread thread, Throwable error) throws java.io.IOException {
    String header = "Noor Azkar crash report\n"
        + "time: " + new SimpleDateFormat("yyyy-MM-dd HH:mm:ss Z", Locale.US).format(new Date()) + "\n"
        + "versionCode: " + versionCode(c) + "\n"
        + "versionName: " + versionName(c) + "\n"
        + "package: " + c.getPackageName() + "\n"
        + "device: " + Build.MANUFACTURER + " " + Build.MODEL + " (" + Build.DEVICE + ")\n"
        + "android: " + Build.VERSION.RELEASE + " (API " + Build.VERSION.SDK_INT + ")\n"
        + "thread: " + (thread == null ? "?" : thread.getName()) + "\n"
        + "last screen: " + lastScreen + "\n"
        + "--- last actions ---\n" + trail()
        + "--- stack trace ---\n";
    File f = new File(c.getFilesDir(), FILE);
    FileOutputStream out = new FileOutputStream(f, false);
    try {
      out.write(header.getBytes("UTF-8"));
      PrintWriter writer = new PrintWriter(new java.io.OutputStreamWriter(out, "UTF-8"));
      error.printStackTrace(writer);
      writer.flush();
      out.getFD().sync();
    } finally {
      out.close();
    }
  }

  private static int versionCode(Context c) {
    try {
      android.content.pm.PackageInfo p = c.getPackageManager().getPackageInfo(c.getPackageName(), 0);
      return Build.VERSION.SDK_INT >= 28 ? (int) p.getLongVersionCode() : p.versionCode;
    } catch (Throwable e) {
      return -1;
    }
  }

  private static String versionName(Context c) {
    try {
      return String.valueOf(c.getPackageManager().getPackageInfo(c.getPackageName(), 0).versionName);
    } catch (Throwable e) {
      return "?";
    }
  }

  public static File file(Context c) { return new File(c.getFilesDir(), FILE); }

  public static boolean has(Context c) {
    try {
      File f = file(c);
      return f.isFile() && f.length() > 0;
    } catch (Throwable e) {
      return false;
    }
  }

  /** The whole report as text, for the share sheet. Empty when there is nothing to share. */
  public static String text(Context c) {
    try {
      java.io.FileInputStream in = new java.io.FileInputStream(file(c));
      try {
        java.io.ByteArrayOutputStream bo = new java.io.ByteArrayOutputStream();
        byte[] buf = new byte[8192];
        int n;
        while ((n = in.read(buf)) > 0) bo.write(buf, 0, n);
        return new String(bo.toByteArray(), "UTF-8");
      } finally {
        in.close();
      }
    } catch (Throwable e) {
      return "";
    }
  }

  /** Opens the share sheet with the report text (a file:// URI would throw on Android 7+). */
  public static void share(Activity a) {
    try {
      String body = text(a);
      if (body.length() == 0) return;
      Intent send = new Intent(Intent.ACTION_SEND);
      send.setType("text/plain");
      send.putExtra(Intent.EXTRA_SUBJECT, "تقرير خطأ نور الأذكار");
      send.putExtra(Intent.EXTRA_TEXT, "تقرير خطأ نور الأذكار مرفق.");
      android.net.Uri uri = android.net.Uri.parse("content://" + a.getPackageName() + ".crash/report");
      send.putExtra(Intent.EXTRA_STREAM, uri);
      send.setClipData(android.content.ClipData.newRawUri("crash report", uri));
      send.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
      a.startActivity(Intent.createChooser(send, "مشاركة تقرير الخطأ"));
    } catch (Throwable ignored) {
    }
  }

  public static void clear(Context c) {
    try { file(c).delete(); } catch (Throwable ignored) { }
  }
}
