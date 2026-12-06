package com.abdullah.unlockpic;

/** Grants one read-only report attachment, never arbitrary files or paths. */
public final class CrashReportProvider extends android.content.ContentProvider {
  public boolean onCreate() { return true; }
  private void check(android.net.Uri uri) {
    if (!"/report".equals(uri.getPath())) throw new IllegalArgumentException("Unknown report");
  }
  public String getType(android.net.Uri uri) { check(uri); return "text/plain"; }
  public android.os.ParcelFileDescriptor openFile(android.net.Uri uri, String mode) throws java.io.FileNotFoundException {
    check(uri);
    if (!"r".equals(mode)) throw new java.io.FileNotFoundException("Read only");
    return android.os.ParcelFileDescriptor.open(CrashLog.file(getContext()), android.os.ParcelFileDescriptor.MODE_READ_ONLY);
  }
  public android.database.Cursor query(android.net.Uri uri, String[] projection, String selection, String[] args, String order) {
    check(uri);
    android.database.MatrixCursor c = new android.database.MatrixCursor(new String[]{"_display_name", "_size"});
    c.addRow(new Object[]{CrashLog.FILE, CrashLog.file(getContext()).length()});
    return c;
  }
  public android.net.Uri insert(android.net.Uri uri, android.content.ContentValues v) { throw new UnsupportedOperationException(); }
  public int delete(android.net.Uri uri, String s, String[] a) { throw new UnsupportedOperationException(); }
  public int update(android.net.Uri uri, android.content.ContentValues v, String s, String[] a) { throw new UnsupportedOperationException(); }
}
