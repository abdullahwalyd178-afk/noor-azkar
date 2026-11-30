package com.abdullah.unlockpic;

import android.content.ContentProvider;
import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.MatrixCursor;
import android.net.Uri;
import android.os.ParcelFileDescriptor;
import android.provider.OpenableColumns;

import java.io.File;
import java.io.FileNotFoundException;

/**
 * Hands the downloaded update APK to the Android installer.
 *
 * The provider is not exported and holds no paths: only a file name inside the app's own
 * "update" folder can be read, and only read. The installer gets a temporary read grant for
 * the one URI passed to it.
 */
public class ApkProvider extends ContentProvider {
  static final String AUTHORITY = "com.abdullah.unlockpic.apk";

  /** Where a downloaded update waits for the installer. */
  static File updateDir(Context c) {
    File d = c.getExternalFilesDir("update");
    if (d == null) d = new File(c.getFilesDir(), "update");
    return d;
  }

  static Uri uriFor(File apk) {
    return Uri.parse("content://" + AUTHORITY + "/" + apk.getName());
  }

  public boolean onCreate() {
    return true;
  }

  private File fileFor(Uri uri) throws FileNotFoundException {
    String name = uri == null ? null : uri.getLastPathSegment();
    if (name == null || name.contains("/") || name.contains("..") || !name.endsWith(".apk")) {
      throw new FileNotFoundException("bad name");
    }
    File f = new File(updateDir(getContext()), name);
    if (!f.isFile()) throw new FileNotFoundException(name);
    return f;
  }

  public ParcelFileDescriptor openFile(Uri uri, String mode) throws FileNotFoundException {
    if (mode != null && mode.contains("w")) throw new FileNotFoundException("read only");
    return ParcelFileDescriptor.open(fileFor(uri), ParcelFileDescriptor.MODE_READ_ONLY);
  }

  public Cursor query(Uri uri, String[] projection, String selection, String[] selectionArgs,
                      String sortOrder) {
    try {
      File f = fileFor(uri);
      MatrixCursor c = new MatrixCursor(
          new String[] {OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE});
      c.addRow(new Object[] {f.getName(), f.length()});
      return c;
    } catch (FileNotFoundException e) {
      return null;
    }
  }

  public String getType(Uri uri) {
    return "application/vnd.android.package-archive";
  }

  public Uri insert(Uri uri, ContentValues values) {
    throw new UnsupportedOperationException("read only");
  }

  public int delete(Uri uri, String selection, String[] selectionArgs) {
    throw new UnsupportedOperationException("read only");
  }

  public int update(Uri uri, ContentValues values, String selection, String[] selectionArgs) {
    throw new UnsupportedOperationException("read only");
  }
}

