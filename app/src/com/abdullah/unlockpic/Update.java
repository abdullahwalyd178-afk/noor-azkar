package com.abdullah.unlockpic;

import android.app.Activity;
import android.content.Intent;
import android.content.pm.PackageInfo;
import android.net.Uri;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.widget.Toast;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;

/**
 * Updates through GitHub Releases: reads the newest published release of the public repository,
 * compares its tag with the installed versionCode, downloads the release APK inside the app and
 * opens the Android installer on it.
 *
 * Nothing is installed silently: Android always shows its own install screen and the user taps
 * "install". The first time, Android also asks the user to allow this app to install apps.
 */
public final class Update {
  public interface Callback { void onResult(boolean newer, int remote, String apkUrl, String error); }
  public interface Progress {
    void onProgress(int percent, long bytes);
    void onDone(File apk, String error);
  }

  static final String REPO = "https://github.com/abdullahwalyd178-afk/noor-azkar";
  static final String RELEASES = REPO + "/releases";
  static final String API_LATEST =
      "https://api.github.com/repos/abdullahwalyd178-afk/noor-azkar/releases/latest";
  static final String UA = "NoorAzkar-Android";

  private Update() {}

  public static int localVersionCode(Activity a) {
    try {
      PackageInfo p = a.getPackageManager().getPackageInfo(a.getPackageName(), 0);
      if (Build.VERSION.SDK_INT >= 28) return (int) p.getLongVersionCode();
      return p.versionCode;
    } catch (Throwable e) {
      return -1;
    }
  }

  private static HttpURLConnection open(String url) throws Exception {
    HttpURLConnection c = (HttpURLConnection) new URL(url).openConnection();
    c.setConnectTimeout(10000);
    c.setReadTimeout(15000);
    c.setInstanceFollowRedirects(true);
    c.setRequestProperty("User-Agent", UA);
    c.setRequestProperty("Accept", "application/vnd.github+json");
    return c;
  }

  /** Follow only bounded HTTPS redirects to GitHub's own release CDN hosts. */
  private static HttpURLConnection openReleaseAsset(String value) throws Exception {
    URL current = new URL(value);
    for (int hop = 0; hop < 6; hop++) {
      HttpURLConnection connection = (HttpURLConnection) current.openConnection();
      connection.setConnectTimeout(10000);
      connection.setReadTimeout(30000);
      connection.setInstanceFollowRedirects(false);
      connection.setRequestProperty("User-Agent", UA);
      connection.setRequestProperty("Accept", "application/octet-stream");
      int code;
      try {
        code = connection.getResponseCode();
      } catch (Exception error) {
        connection.disconnect();
        throw error;
      }
      if (code >= 300 && code < 400) {
        String location = connection.getHeaderField("Location");
        connection.disconnect();
        if (location == null || location.trim().isEmpty()) throw new Exception("missing redirect location");
        URL next = new URL(current, location);
        if (!ReleaseInfo.isAllowedRedirectUrl(next.toString())) throw new SecurityException("untrusted redirect");
        current = next;
        continue;
      }
      return connection;
    }
    throw new Exception("too many redirects");
  }

  /** What one look at the newest release produced. */
  private static final class Found {
    int version = -1;
    String apk = "";
    String error;
  }

  /** Decides whether a look gave a usable update, and says what is wrong when it did not. */
  private static String judge(Found f) {
    if (f.version <= 0) return "آخر إصدار مالوش رقم واضح.";
    if (f.apk.length() == 0) return "آخر إصدار مالوش ملف APK مرفق.";
    if (!ReleaseInfo.isAllowedApkUrl(f.apk)) return "رابط ملف التحديث غير موثوق؛ لن يتم تنزيله.";
    return null;
  }

  /** Asks the GitHub API for the newest release. Never downloads here. */
  private static Found viaApi() throws Exception {
    Found f = new Found();
    HttpURLConnection c = open(API_LATEST);
    try {
      int code = c.getResponseCode();
      if (code == 404) {
        f.error = "التحديثات مش متاحة دلوقتي. لو الريبو بقى خاص، التطبيق مش بيعرف يشوف الإصدارات، ونزّل النسخة الجديدة من اللينك اللي بيوصلك.";
        return f;
      }
      if (code == 403 || code == 429) {
        f.error = "GitHub رافض الطلبات دلوقتي (حد الطلبات). جرّب بعد شوية.";
        return f;
      }
      if (code != 200) {
        f.error = "GitHub رد بخطأ " + code + ".";
        return f;
      }
      StringBuilder b = new StringBuilder();
      BufferedReader r = new BufferedReader(new InputStreamReader(c.getInputStream(), "UTF-8"));
      String line;
      while ((line = r.readLine()) != null) b.append(line).append('\n');
      r.close();
      String json = b.toString();
      f.version = ReleaseInfo.versionFromTag(ReleaseInfo.tag(json));
      f.apk = ReleaseInfo.apkUrl(json);
      f.error = judge(f);
      return f;
    } finally {
      c.disconnect();
    }
  }

  /**
   * The same answer from GitHub's plain release pages, without the API: /releases/latest redirects
   * to the newest tag, and the release's file list page carries the APK link. These pages are not
   * subject to the anonymous API limit (60 calls an hour per IP, shared behind mobile networks).
   */
  private static Found viaWeb() throws Exception {
    HttpURLConnection c = (HttpURLConnection) new URL(RELEASES + "/latest").openConnection();
    String tag;
    try {
      c.setConnectTimeout(10000);
      c.setReadTimeout(15000);
      c.setInstanceFollowRedirects(false);
      c.setRequestProperty("User-Agent", UA);
      int code = c.getResponseCode();
      if (code < 300 || code >= 400) return null;
      tag = ReleaseInfo.tagFromLocation(c.getHeaderField("Location"));
    } finally {
      c.disconnect();
    }
    if (tag.length() == 0) return null;
    HttpURLConnection a =
        (HttpURLConnection) new URL(RELEASES + "/expanded_assets/" + tag).openConnection();
    try {
      a.setConnectTimeout(10000);
      a.setReadTimeout(15000);
      a.setRequestProperty("User-Agent", UA);
      if (a.getResponseCode() != 200) return null;
      StringBuilder b = new StringBuilder();
      BufferedReader r = new BufferedReader(new InputStreamReader(a.getInputStream(), "UTF-8"));
      String line;
      while ((line = r.readLine()) != null && b.length() < 200000) b.append(line).append('\n');
      r.close();
      Found f = new Found();
      f.version = ReleaseInfo.versionFromTag(tag);
      f.apk = ReleaseInfo.apkUrlFromAssetsPage(b.toString());
      f.error = judge(f);
      return f;
    } finally {
      a.disconnect();
    }
  }

  /** Reads the newest release and compares it with the installed build. Never downloads here. */
  public static void check(final Activity a, final Callback cb) {
    final Handler h = new Handler(Looper.getMainLooper());
    final int local = localVersionCode(a);
    new Thread(new Runnable() {
      public void run() {
        Found f = null;
        try {
          f = viaApi();
        } catch (Throwable ignored) {
          f = null;
        }
        if (f == null || f.error != null) {
          Found web = null;
          try {
            web = viaWeb();
          } catch (Throwable ignored) {
            web = null;
          }
          if (web != null) f = web;
        }
        String err = null;
        if (f == null) err = "تعذّر الاتصال بـ GitHub. اتأكد من الإنترنت.";
        else if (f.error != null) err = f.error;
        final int remote = f == null ? -1 : f.version;
        final String apk = f == null ? "" : f.apk;
        final boolean newer = err == null && ReleaseInfo.isNewer(remote, local);
        final String ee = err;
        h.post(new Runnable() {
          public void run() { cb.onResult(newer, remote, apk, ee); }
        });
      }
    }).start();
  }

  /** True when Android will let this app open its installer without asking for permission first. */
  public static boolean canInstall(Activity a) {
    if (Build.VERSION.SDK_INT >= 26) {
      try {
        return a.getPackageManager().canRequestPackageInstalls();
      } catch (Throwable e) {
        return false;
      }
    }
    return true;
  }

  /** Opens the Android screen where the user allows this app to install apps. */
  public static void askInstallPermission(Activity a) {
    try {
      a.startActivity(new Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
          Uri.parse("package:" + a.getPackageName())));
    } catch (Throwable e) {
      openReleases(a);
    }
  }

  /**
   * The update the user already agreed to and is waiting on Android's install permission.
   * It is remembered so the download continues by itself when the user comes back.
   */
  public static void rememberPending(Activity a, int version, String apkUrl) {
    Store.p(a).edit().putInt("upd_pend_ver", version).putString("upd_pend_url", apkUrl == null ? "" : apkUrl).apply();
  }

  public static void clearPending(Activity a) {
    Store.p(a).edit().remove("upd_pend_ver").remove("upd_pend_url").apply();
  }

  public static int pendingVersion(Activity a) {
    return Store.p(a).getInt("upd_pend_ver", 0);
  }

  public static String pendingUrl(Activity a) {
    String url = Store.p(a).getString("upd_pend_url", "");
    return url == null ? "" : url;
  }

  public static void openReleases(Activity a) {
    try {
      a.startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(RELEASES)));
    } catch (Throwable e) {
      Toast.makeText(a, "تعذّر فتح المتصفح", Toast.LENGTH_SHORT).show();
    }
  }

  /** Downloads only an HTTPS GitHub release APK into the app's own folder. */
  public static void download(final Activity a, final String apkUrl, final int version,
                              final Progress cb) {
    final Handler h = new Handler(Looper.getMainLooper());
    final File dir = ApkProvider.updateDir(a);
    new Thread(new Runnable() {
      public void run() {
        File out = null;
        File part = null;
        String err = null;
        HttpURLConnection connection = null;
        try {
          if (version <= 0 || !ReleaseInfo.isAllowedApkUrl(apkUrl)) throw new SecurityException("invalid release URL or version");
          if (!dir.isDirectory() && !dir.mkdirs()) throw new Exception("no dir");
          out = new File(dir, ReleaseInfo.downloadName(version));
          part = new File(dir, ReleaseInfo.downloadName(version) + ".part");
          if (out.isFile() && out.length() > 0) {
            // A file only gets its final name after the size and APK-header checks, so one that is
            // already there for this version is complete: hand it to the installer, do not re-download.
            if (part.exists()) part.delete();
            final File ready = out;
            h.post(new Runnable() { public void run() { cb.onDone(ready, null); } });
            return;
          }
          File[] old = dir.listFiles();
          if (old != null) for (File file : old) {
            if (file.getName().endsWith(".apk") || file.getName().endsWith(".part")) file.delete();
          }
          connection = openReleaseAsset(apkUrl);
          int code = connection.getResponseCode();
          if (code != 200) throw new Exception("http " + code);
          if (!ReleaseInfo.isAllowedRedirectUrl(connection.getURL().toString())) {
            throw new SecurityException("unexpected download redirect");
          }
          long total = connection.getContentLengthLong();
          if (total > ReleaseInfo.MAX_APK_BYTES) throw new Exception("apk too large");

          try (InputStream in = connection.getInputStream();
               OutputStream os = new FileOutputStream(part)) {
            byte[] buffer = new byte[16384];
            long done = 0;
            int count;
            int lastShown = -1;
            while ((count = in.read(buffer)) > 0) {
              done += count;
              if (done > ReleaseInfo.MAX_APK_BYTES) throw new Exception("apk too large");
              os.write(buffer, 0, count);
              if (total > 0) {
                int percent = (int) Math.min(100L, done * 100L / total);
                if (percent != lastShown) {
                  lastShown = percent;
                  final int progress = percent;
                  final long downloaded = done;
                  h.post(new Runnable() { public void run() { cb.onProgress(progress, downloaded); } });
                }
              } else {
                final long downloaded = done;
                h.post(new Runnable() { public void run() { cb.onProgress(-1, downloaded); } });
              }
            }
            os.flush();
          }

          if (total > 0 && part.length() != total) throw new Exception("size");
          byte[] header = new byte[4];
          try (FileInputStream input = new FileInputStream(part)) {
            int got = input.read(header);
            if (!ReleaseInfo.looksLikeApk(header, got)) throw new Exception("not apk");
          }
          if (!part.renameTo(out)) throw new Exception("rename");
          part = null;
        } catch (Throwable e) {
          err = "التنزيل مكملش. جرّب تاني، أو نزّل الـAPK من صفحة الإصدارات.";
          if (part != null) part.delete();
          out = null;
        } finally {
          if (connection != null) connection.disconnect();
        }
        final File completed = out;
        final String error = err;
        h.post(new Runnable() {
          public void run() { cb.onDone(completed, error); }
        });
      }
    }).start();
  }

  /** Opens the Android installer on a downloaded APK. The user still has to tap "install". */
  public static void install(Activity a, File apk) {
    if (apk == null || !apk.isFile()) {
      Toast.makeText(a, "ملف التحديث مش موجود. نزّله تاني.", Toast.LENGTH_LONG).show();
      return;
    }
    try {
      Intent i = new Intent(Intent.ACTION_VIEW);
      i.setDataAndType(ApkProvider.uriFor(apk), "application/vnd.android.package-archive");
      i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_ACTIVITY_NEW_TASK);
      a.startActivity(i);
      return;
    } catch (Throwable ignored) {
      // Some builds refuse ACTION_VIEW for a package; the explicit installer action is the fallback.
    }
    try {
      Intent i = new Intent(Intent.ACTION_INSTALL_PACKAGE);
      i.setDataAndType(ApkProvider.uriFor(apk), "application/vnd.android.package-archive");
      i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_ACTIVITY_NEW_TASK);
      a.startActivity(i);
    } catch (Throwable e) {
      Toast.makeText(a, "تعذّر فتح شاشة التثبيت. نزّل الـAPK من صفحة الإصدارات.", Toast.LENGTH_LONG).show();
      openReleases(a);
    }
  }
}
