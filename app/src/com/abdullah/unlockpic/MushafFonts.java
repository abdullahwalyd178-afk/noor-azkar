package com.abdullah.unlockpic;

import android.content.Context;
import android.graphics.Typeface;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

/**
 * Page fonts for the mushaf. The 604 page fonts ship compressed in assets/wahy/qcf4_fonts.zip and
 * are extracted one page at a time into internal storage; ayah markers and surah headers use the
 * separate QCF4_BSML face.
 */
public final class MushafFonts {
  public static final String ZIP = "wahy/qcf4_fonts.zip";
  public static final String BSML = "wahy/qcf4_bsml.ttf";
  public static final int PAGES = 604;

  private MushafFonts() {}

  static File dir(Context c) {
    return new File(new File(c.getFilesDir(), "wahy"), "fonts");
  }

  static String pageEntry(int page) {
    return String.format("QCF4_tajweed_%03d.ttf", page);
  }

  /** Typeface of one mushaf page, or the default serif when it cannot be prepared. */
  public static Typeface page(Context c, int page) {
    if (page < 1 || page > PAGES) return Typeface.SERIF;
    File out = new File(dir(c), pageEntry(page));
    if (!out.exists() || out.length() < 1000L) {
      if (!extractFromZip(c, pageEntry(page), out)) return Typeface.SERIF;
    }
    try {
      return Typeface.createFromFile(out);
    } catch (Throwable e) {
      return Typeface.SERIF;
    }
  }

  /** Typeface for ayah markers and surah headers. */
  public static Typeface markers(Context c) {
    File out = new File(dir(c), "QCF4_BSML.ttf");
    if (!out.exists() || out.length() < 1000L) {
      if (!copyAsset(c, BSML, out)) return Typeface.SERIF;
    }
    try {
      return Typeface.createFromFile(out);
    } catch (Throwable e) {
      return Typeface.SERIF;
    }
  }

  static boolean copyAsset(Context c, String asset, File out) {
    InputStream in = null;
    FileOutputStream fos = null;
    try {
      in = c.getAssets().open(asset);
      File parent = out.getParentFile();
      if (parent != null) parent.mkdirs();
      File tmp = new File(out.getPath() + ".tmp");
      fos = new FileOutputStream(tmp);
      byte[] buf = new byte[8192];
      int n;
      while ((n = in.read(buf)) > 0) fos.write(buf, 0, n);
      fos.getFD().sync();
      fos.close();
      fos = null;
      in.close();
      in = null;
      return tmp.renameTo(out);
    } catch (Throwable e) {
      return false;
    } finally {
      try { if (fos != null) fos.close(); } catch (Throwable ignored) {}
      try { if (in != null) in.close(); } catch (Throwable ignored) {}
    }
  }

  static boolean extractFromZip(Context c, String entryName, File out) {
    ZipInputStream zip = null;
    FileOutputStream fos = null;
    try {
      zip = new ZipInputStream(c.getAssets().open(ZIP));
      ZipEntry entry;
      while ((entry = zip.getNextEntry()) != null) {
        String name = entry.getName();
        int slash = name.lastIndexOf('/');
        if (slash >= 0) name = name.substring(slash + 1);
        if (!entryName.equals(name)) continue;
        File parent = out.getParentFile();
        if (parent != null) parent.mkdirs();
        File tmp = new File(out.getPath() + ".tmp");
        fos = new FileOutputStream(tmp);
        byte[] buf = new byte[8192];
        int n;
        while ((n = zip.read(buf)) > 0) fos.write(buf, 0, n);
        fos.getFD().sync();
        fos.close();
        fos = null;
        return tmp.renameTo(out);
      }
      return false;
    } catch (Throwable e) {
      return false;
    } finally {
      try { if (fos != null) fos.close(); } catch (Throwable ignored) {}
      try { if (zip != null) zip.close(); } catch (Throwable ignored) {}
    }
  }
}
