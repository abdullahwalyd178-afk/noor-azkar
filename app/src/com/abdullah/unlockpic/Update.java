package com.abdullah.unlockpic;

import android.app.Activity;
import android.content.Intent;
import android.content.pm.PackageInfo;
import android.net.Uri;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;

/**
 * Tells the user when a newer release exists. Nothing is downloaded or installed here: the card on
 * the home screen opens the release page in the browser and the user decides there.
 *
 * The check reads the public "latest release" of the repository without a token. It runs at most
 * once a day, and any failure (offline, rate limit, unexpected JSON) is silent: no error screen, no
 * retry loop, the app just carries on.
 */
public final class Update {
  public interface Callback { void onResult(boolean newer, int remote, String apkUrl, String error); }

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

  /** What one look at the newest release produced. Only the version matters for the card. */
  private static final class Found {
    int version = -1;
    String error;
  }

  /** Asks the GitHub API for the newest release tag. */
  private static Found viaApi() throws Exception {
    Found f = new Found();
    HttpURLConnection c = open(API_LATEST);
    try {
      if (c.getResponseCode() != 200) {
        f.error = "github " + c.getResponseCode();
        return f;
      }
      StringBuilder b = new StringBuilder();
      BufferedReader r = new BufferedReader(new InputStreamReader(c.getInputStream(), "UTF-8"));
      String line;
      while ((line = r.readLine()) != null) b.append(line).append('\n');
      r.close();
      f.version = ReleaseInfo.versionFromTag(ReleaseInfo.tag(b.toString()));
      if (f.version <= 0) f.error = "no version in the release";
      return f;
    } finally {
      c.disconnect();
    }
  }

  /**
   * The same answer from GitHub's plain release pages, without the API: /releases/latest redirects
   * to the newest tag. Those pages are not subject to the anonymous API limit (60 calls an hour
   * per IP, shared behind mobile networks).
   */
  private static Found viaWeb() throws Exception {
    HttpURLConnection c = (HttpURLConnection) new URL(RELEASES + "/latest").openConnection();
    try {
      c.setConnectTimeout(10000);
      c.setReadTimeout(15000);
      c.setInstanceFollowRedirects(false);
      c.setRequestProperty("User-Agent", UA);
      int code = c.getResponseCode();
      if (code < 300 || code >= 400) return null;
      String tag = ReleaseInfo.tagFromLocation(c.getHeaderField("Location"));
      if (tag.length() == 0) return null;
      Found f = new Found();
      f.version = ReleaseInfo.versionFromTag(tag);
      if (f.version <= 0) f.error = "no version in the tag";
      return f;
    } finally {
      c.disconnect();
    }
  }

  /** Reads the newest release and compares it with the installed build. Never downloads anything. */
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
          if (web != null && web.error == null) f = web;
        }
        final boolean newer = f != null && f.error == null && ReleaseInfo.isNewer(f.version, local);
        final int remote = f == null ? -1 : f.version;
        final String error = f == null ? "unreachable" : f.error;
        h.post(new Runnable() {
          public void run() {
            if (!a.isFinishing() && !a.isDestroyed()) cb.onResult(newer, remote, "", error);
          }
        });
      }
    }).start();
  }

  /** Opens the newest release page in the browser; the user downloads from there. */
  public static void openReleasePage(Activity a) {
    try {
      Intent i = new Intent(Intent.ACTION_VIEW, Uri.parse(RELEASES + "/latest"));
      i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
      a.startActivity(i);
    } catch (Throwable ignored) {
      // No browser installed: nothing to do, the card simply does not act.
    }
  }
}
