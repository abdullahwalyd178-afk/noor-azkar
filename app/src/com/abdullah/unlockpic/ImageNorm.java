package com.abdullah.unlockpic;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.ImageDecoder;
import android.graphics.Matrix;
import android.net.Uri;
import android.os.Build;
import android.util.DisplayMetrics;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;

/**
 * Turns whatever picture the user picks (JPEG, PNG, WebP, GIF, BMP, HEIC/AVIF where the phone can
 * decode it, any size, any EXIF rotation) into one upright JPEG no bigger than the screen needs.
 * The unlock screen then only ever reads this normalised file, so it cannot fail on odd formats or
 * huge photos. Returns null when the phone cannot decode the picture.
 */
final class ImageNorm {
  private ImageNorm() {}

  /** Largest side we keep: the screen's long side, capped so a 100 MP photo cannot exhaust memory. */
  static int maxSide(Context c) {
    DisplayMetrics dm = c.getResources().getDisplayMetrics();
    return Math.max(1280, Math.min(3072, Math.max(dm.widthPixels, dm.heightPixels)));
  }

  /** Power-of-two sample size so the longest side lands between max and 2*max. */
  static int sampleFor(int w, int h, int max) {
    int s = 1;
    int longest = Math.max(w, h);
    while (longest / (s * 2) >= max) s *= 2;
    return s;
  }

  /** Copy the picked Uri to a temp file (max 60 MB), decode, rotate, save as JPEG at dst. */
  static boolean saveNormalised(Context c, Uri uri, File dst) {
    File tmp = new File(dst.getPath() + ".src");
    try {
      InputStream in = c.getContentResolver().openInputStream(uri);
      if (in == null) return false;
      OutputStream out = new FileOutputStream(tmp);
      byte[] buf = new byte[16384];
      int n;
      long total = 0;
      try {
        while ((n = in.read(buf)) > 0) {
          out.write(buf, 0, n);
          total += n;
          if (total > 60L * 1024 * 1024) return false;
        }
      } finally {
        try { out.close(); } catch (Exception ignored) { }
        try { in.close(); } catch (Exception ignored) { }
      }
      Bitmap bm = decode(tmp, maxSide(c));
      if (bm == null) return false;
      Bitmap flat = Bitmap.createBitmap(bm.getWidth(), bm.getHeight(), Bitmap.Config.RGB_565.equals(bm.getConfig()) ? Bitmap.Config.RGB_565 : Bitmap.Config.ARGB_8888);
      Canvas cv = new Canvas(flat);
      cv.drawColor(Color.BLACK); // transparent PNG/WebP areas become black, not undefined
      cv.drawBitmap(bm, 0, 0, null);
      if (flat != bm) bm.recycle();
      File out2 = new File(dst.getPath() + ".out");
      FileOutputStream fo = new FileOutputStream(out2);
      boolean ok = flat.compress(Bitmap.CompressFormat.JPEG, 92, fo);
      fo.getFD().sync();
      fo.close();
      flat.recycle();
      if (!ok || out2.length() < 100) { out2.delete(); return false; }
      if (dst.exists() && !dst.delete()) return false;
      return out2.renameTo(dst);
    } catch (Throwable t) {
      return false;
    } finally {
      tmp.delete();
    }
  }

  /** Decode with sampling and EXIF rotation; null if every decoder fails. */
  static Bitmap decode(File f, int max) {
    Bitmap bm = null;
    if (Build.VERSION.SDK_INT >= 28) {
      try {
        final int fm = max;
        bm = ImageDecoder.decodeBitmap(ImageDecoder.createSource(f), (decoder, info, src) -> {
          int w = info.getSize().getWidth(), h = info.getSize().getHeight();
          int s = sampleFor(w, h, fm);
          if (s > 1) decoder.setTargetSampleSize(s);
          decoder.setAllocator(ImageDecoder.ALLOCATOR_SOFTWARE);
        });
        return bm; // ImageDecoder already applies EXIF orientation
      } catch (Throwable ignored) {
        bm = null;
      }
    }
    try {
      BitmapFactory.Options o = new BitmapFactory.Options();
      o.inJustDecodeBounds = true;
      BitmapFactory.decodeFile(f.getPath(), o);
      if (o.outWidth <= 0 || o.outHeight <= 0) return null;
      BitmapFactory.Options d = new BitmapFactory.Options();
      d.inSampleSize = sampleFor(o.outWidth, o.outHeight, max);
      try {
        bm = BitmapFactory.decodeFile(f.getPath(), d);
      } catch (OutOfMemoryError oom) {
        d.inSampleSize *= 2;
        d.inPreferredConfig = Bitmap.Config.RGB_565;
        bm = BitmapFactory.decodeFile(f.getPath(), d);
      }
      if (bm == null) return null;
      int deg = exifDegrees(f);
      if (deg != 0) {
        Matrix m = new Matrix();
        m.postRotate(deg);
        Bitmap r = Bitmap.createBitmap(bm, 0, 0, bm.getWidth(), bm.getHeight(), m, true);
        if (r != bm) bm.recycle();
        bm = r;
      }
      return bm;
    } catch (Throwable t) {
      return null;
    }
  }

  static int exifDegrees(File f) {
    try {
      android.media.ExifInterface ex = new android.media.ExifInterface(f.getPath());
      switch (ex.getAttributeInt(android.media.ExifInterface.TAG_ORIENTATION, 1)) {
        case android.media.ExifInterface.ORIENTATION_ROTATE_90: return 90;
        case android.media.ExifInterface.ORIENTATION_ROTATE_180: return 180;
        case android.media.ExifInterface.ORIENTATION_ROTATE_270: return 270;
        default: return 0;
      }
    } catch (Throwable t) {
      return 0;
    }
  }
}
