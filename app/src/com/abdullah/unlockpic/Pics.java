package com.abdullah.unlockpic;

import android.content.Context;
import java.io.File;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;

/**
 * The owner's own pictures for the unlock screen: kept only in the app's private folder,
 * shown one per unlock in rotation, never uploaded and never copied anywhere else.
 */
final class Pics {
  private Pics() {}

  static File dir(Context c) {
    File d = new File(c.getFilesDir(), "pics");
    if (!d.exists()) d.mkdirs();
    return d;
  }

  static File[] list(Context c) {
    File[] fs = dir(c).listFiles();
    ArrayList<File> out = new ArrayList<File>();
    if (fs != null) for (File f : fs) if (f.isFile() && f.getName().endsWith(".jpg")) out.add(f);
    File[] r = out.toArray(new File[0]);
    Arrays.sort(r, new Comparator<File>() {
      public int compare(File a, File b) { return a.getName().compareTo(b.getName()); }
    });
    return r;
  }

  static int count(Context c) { return list(c).length; }

  /** The picture for this unlock, then the next one is queued for the following unlock. */
  static File next(Context c) {
    File[] fs = list(c);
    if (fs.length == 0) return null;
    int i = Store.p(c).getInt("pics_next", 0);
    if (i < 0 || i >= fs.length) i = 0;
    File f = fs[i];
    Store.p(c).edit().putInt("pics_next", (i + 1) % fs.length).apply();
    return f;
  }

  static int clear(Context c) {
    int n = 0;
    for (File f : list(c)) if (f.delete()) n++;
    Store.p(c).edit().putInt("pics_next", 0).apply();
    return n;
  }
}
