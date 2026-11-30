package com.abdullah.unlockpic;

/** Pure-Java great-circle initial bearing from a place to the Kaaba (no Android dependency, unit tested). */
final class Qibla {
  static final double KAABA_LAT = 21.4225, KAABA_LNG = 39.8262;
  private Qibla() {}

  /** Degrees clockwise from true north, 0..360. NaN for invalid input. */
  static double bearing(double lat, double lng) {
    if (Double.isNaN(lat) || Double.isNaN(lng) || Math.abs(lat) > 90 || Math.abs(lng) > 180) return Double.NaN;
    double p1 = Math.toRadians(lat), p2 = Math.toRadians(KAABA_LAT), dl = Math.toRadians(KAABA_LNG - lng);
    double y = Math.sin(dl) * Math.cos(p2);
    double x = Math.cos(p1) * Math.sin(p2) - Math.sin(p1) * Math.cos(p2) * Math.cos(dl);
    double b = Math.toDegrees(Math.atan2(y, x));
    return (b + 360) % 360;
  }

  /** Distance in km (haversine). */
  static double distanceKm(double lat, double lng) {
    double p1 = Math.toRadians(lat), p2 = Math.toRadians(KAABA_LAT);
    double dp = p2 - p1, dl = Math.toRadians(KAABA_LNG - lng);
    double a = Math.sin(dp / 2) * Math.sin(dp / 2) + Math.cos(p1) * Math.cos(p2) * Math.sin(dl / 2) * Math.sin(dl / 2);
    return 6371.0 * 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
  }
}

