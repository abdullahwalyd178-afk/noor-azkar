package com.abdullah.unlockpic;

import android.app.Activity;
import android.content.pm.PackageInfo;
import android.os.Handler;
import android.os.Looper;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Update check against the public repository: reads versionCode from app/build.gradle on main.
 * It only tells the user; it never installs anything.
 */
public final class Update {
  public interface Callback { void onResult(boolean newer, int remote, String error); }

  static final String URL_BUILD_GRADLE = "https://raw.githubusercontent.com/abdullahwalyd178-afk/noor-azkar/main/app/build.gradle";
  static final String REPO = "https://github.com/abdullahwalyd178-afk/noor-azkar";

  private Update() {}

  public static int localVersionCode(Activity a) {
    try {
      PackageInfo p = a.getPackageManager().getPackageInfo(a.getPackageName(), 0);
      if (android.os.Build.VERSION.SDK_INT >= 28) return (int) p.getLongVersionCode();
      return p.versionCode;
    } catch (Throwable e) {
      return -1;
    }
  }

  public static void check(final Activity a, final Callback cb) {
    final Handler h = new Handler(Looper.getMainLooper());
    new Thread(new Runnable() {
      public void run() {
        int remote = -1;
        String err = null;
        try {
          HttpURLConnection c = (HttpURLConnection) new URL(URL_BUILD_GRADLE).openConnection();
          c.setConnectTimeout(8000);
          c.setReadTimeout(8000);
          StringBuilder b = new StringBuilder();
          BufferedReader r = new BufferedReader(new InputStreamReader(c.getInputStream(), "UTF-8"));
          String line;
          while ((line = r.readLine()) != null) b.append(line).append('\n');
          r.close();
          Matcher m = Pattern.compile("versionCode\\s+(\\d+)").matcher(b);
          if (m.find()) remote = Integer.parseInt(m.group(1));
          else err = "مفيش رقم إصدار في الملف";
        } catch (Throwable e) {
          err = "تعذّر الاتصال بالإنترنت";
        }
        final int rr = remote;
        final String ee = err;
        final int local = localVersionCode(a);
        h.post(new Runnable() { public void run() { cb.onResult(rr > local && rr > 0, rr, ee); } });
      }
    }).start();
  }
}
