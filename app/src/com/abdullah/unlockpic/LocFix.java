package com.abdullah.unlockpic;

import android.Manifest;
import android.annotation.SuppressLint;
import android.app.Activity;
import android.content.Context;
import android.content.pm.PackageManager;
import android.location.Location;
import android.location.LocationListener;
import android.location.LocationManager;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;

/**
 * One-shot location for the prayer times. Uses the platform LocationManager (GPS / network provider) only:
 * no Play Services, no geocoding and no network request from this app.
 */
public final class LocFix {
  public static final int REQ = 42;
  private static final long MAX_AGE_MS = 15 * 60 * 1000L;

  public interface Callback {
    void onLocation(double lat, double lng, float accuracyM, String source);
    void onError(String message);
  }

  private LocFix() {}

  public static boolean granted(Context c) {
    return c.checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
        || c.checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED;
  }

  public static void request(Activity a) {
    a.requestPermissions(new String[]{Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION}, REQ);
  }

  // granted() is checked first; a permission revoked in between is caught by the try/catch below.
  @SuppressLint("MissingPermission")
  public static void get(final Activity a, final Callback cb) {
    if (!granted(a)) { cb.onError("لم يُسمح بالوصول للموقع"); return; }
    final LocationManager lm = a.getSystemService(LocationManager.class);
    if (lm == null) { cb.onError("خدمة الموقع غير متاحة على هذا الجهاز"); return; }

    Location best = null;
    for (String p : new String[]{LocationManager.GPS_PROVIDER, LocationManager.NETWORK_PROVIDER, LocationManager.PASSIVE_PROVIDER}) {
      try {
        if (!lm.isProviderEnabled(p)) continue;
        Location l = lm.getLastKnownLocation(p);
        if (l != null && (best == null || l.getTime() > best.getTime())) best = l;
      } catch (Throwable ignored) { }
    }
    if (best != null && System.currentTimeMillis() - best.getTime() < MAX_AGE_MS) {
      cb.onLocation(best.getLatitude(), best.getLongitude(), best.getAccuracy(), "آخر موقع معروف");
      return;
    }

    final Handler h = new Handler(Looper.getMainLooper());
    final boolean[] done = {false};
    final LocationListener listener = new LocationListener() {
      public void onLocationChanged(Location l) {
        if (done[0] || l == null) return;
        done[0] = true;
        h.removeCallbacksAndMessages(null);
        try { lm.removeUpdates(this); } catch (Throwable ignored) { }
        cb.onLocation(l.getLatitude(), l.getLongitude(), l.getAccuracy(), "موقع جديد");
      }
      public void onStatusChanged(String p, int s, Bundle b) { }
      public void onProviderEnabled(String p) { }
      public void onProviderDisabled(String p) { }
    };
    int requested = 0;
    for (String p : new String[]{LocationManager.NETWORK_PROVIDER, LocationManager.GPS_PROVIDER}) {
      try {
        if (!lm.isProviderEnabled(p)) continue;
        lm.requestSingleUpdate(p, listener, Looper.getMainLooper());
        requested++;
      } catch (Throwable ignored) { }
    }
    if (requested == 0) {
      if (best != null) cb.onLocation(best.getLatitude(), best.getLongitude(), best.getAccuracy(), "آخر موقع معروف (قديم)");
      else cb.onError("الموقع مغلق. فعّل GPS أو حدّد المدينة يدويًا");
      return;
    }
    h.postDelayed(new Runnable() {
      public void run() {
        if (done[0]) return;
        done[0] = true;
        try { lm.removeUpdates(listener); } catch (Throwable ignored) { }
        cb.onError("ماجبتش الموقع في الوقت. جرّب في مكان مفتوح أو حدّد المدينة يدويًا");
      }
    }, 25000L);
  }
}

