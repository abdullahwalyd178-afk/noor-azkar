package com.abdullah.unlockpic;

import android.app.Activity;
import android.location.Address;
import android.location.Geocoder;
import android.os.Handler;
import android.os.Looper;

import java.util.List;
import java.util.Locale;

/**
 * Turns coordinates into a place name: the platform Geocoder when the network is up, and a bundled short list of
 * cities as an offline fallback (nearest by distance). No key, no third-party service.
 */
public final class Geo {
  public interface Callback { void onPlace(String name, boolean online); }

  static final String[] CITY = {"الجيزة", "القاهرة", "الإسكندرية", "أسوان", "الأقصر", "المنصورة", "طنطا", "أسيوط", "بورسعيد", "الإسماعيلية", "السويس", "دمياط", "الفيوم", "المنيا", "سوهاج", "قنا", "شرم الشيخ", "الغردقة", "مكة المكرمة", "المدينة المنورة", "الرياض", "جدة", "الدمام", "الطائف"};
  static final double[][] LL = {{30.0131, 31.2089}, {30.0444, 31.2357}, {31.2001, 29.9187}, {24.0889, 32.8998}, {25.6872, 32.6396}, {31.0409, 31.3785}, {30.7865, 31.0004}, {27.1783, 31.1859}, {31.2653, 32.3019}, {30.5965, 32.2715}, {29.9668, 32.5498}, {31.4165, 31.8133}, {29.3084, 30.8428}, {28.1099, 30.7503}, {26.5591, 31.6957}, {26.1551, 32.7160}, {27.9158, 34.3300}, {27.2579, 33.8116}, {21.4225, 39.8262}, {24.4672, 39.6111}, {24.7136, 46.6753}, {21.4858, 39.1925}, {26.4207, 50.0888}, {21.2703, 40.4158}};

  private Geo() {}

  public static String nearest(double lat, double lng) {
    int best = -1;
    double bd = Double.MAX_VALUE;
    for (int i = 0; i < LL.length; i++) {
      double d = dist(lat, lng, LL[i][0], LL[i][1]);
      if (d < bd) { bd = d; best = i; }
    }
    if (best < 0) return "";
    return CITY[best] + (bd > 60 ? " (أقرب مدينة معروفة)" : "");
  }

  static double dist(double lat1, double lng1, double lat2, double lng2) {
    double R = 6371.0;
    double dLat = Math.toRadians(lat2 - lat1), dLng = Math.toRadians(lng2 - lng1);
    double a = Math.sin(dLat / 2) * Math.sin(dLat / 2)
        + Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2)) * Math.sin(dLng / 2) * Math.sin(dLng / 2);
    return 2 * R * Math.asin(Math.min(1, Math.sqrt(a)));
  }

  /** Resolves the place name off the main thread and calls back on the main thread. */
  public static void resolve(final Activity a, final double lat, final double lng, final Callback cb) {
    final Handler h = new Handler(Looper.getMainLooper());
    new Thread(new Runnable() {
      public void run() {
        String name = null;
        try {
          Geocoder g = new Geocoder(a, Locale.getDefault());
          List<Address> l = g.getFromLocation(lat, lng, 1);
          if (l != null && !l.isEmpty()) {
            Address ad = l.get(0);
            String city = ad.getLocality() != null ? ad.getLocality() : ad.getSubAdminArea();
            String country = ad.getCountryName();
            if (city != null && city.length() > 0) name = country == null ? city : city + "، " + country;
          }
        } catch (Throwable ignored) { }
        final String found = name;
        final boolean online = found != null;
        final String fallback = nearest(lat, lng);
        h.post(new Runnable() { public void run() { cb.onPlace(online ? found : fallback, online); } });
      }
    }).start();
  }
}

