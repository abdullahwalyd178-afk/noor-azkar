package com.abdullah.unlockpic;

public final class QiblaTest {
  static int passed, failed;
  static void near(String n, double got, double want, double tol) {
    if (Math.abs(got - want) <= tol) passed++; else { failed++; System.err.println("FAIL " + n + " got " + got + " want " + want); }
  }
  static void ok(String n, boolean c) { if (c) passed++; else { failed++; System.err.println("FAIL " + n); } }
  public static void main(String[] a) {
    near("Cairo", Qibla.bearing(30.0444, 31.2357), 135.6, 1.0);
    near("London", Qibla.bearing(51.5074, -0.1278), 118.99, 1.0);
    near("NewYork", Qibla.bearing(40.7128, -74.0060), 58.5, 1.0);
    near("Jakarta", Qibla.bearing(-6.2, 106.8), 295.1, 1.5);
    near("Makkah itself distance", Qibla.distanceKm(21.4225, 39.8262), 0, 0.01);
    near("Cairo distance", Qibla.distanceKm(30.0444, 31.2357), 1287, 15);
    ok("NaN lat", Double.isNaN(Qibla.bearing(Double.NaN, 0)));
    ok("lat range", Double.isNaN(Qibla.bearing(91, 0)));
    ok("lng range", Double.isNaN(Qibla.bearing(0, 181)));
    // dua / dhikr display classification
    ok("dua allahumma", AzkarExpansion.isDua("اللَّهُمَّ إِنِّي أَسْأَلُكَ الْجَنَّةَ"));
    ok("dua rabbi", AzkarExpansion.isDua("رَبِّ زِدْنِي عِلْمًا"));
    ok("dua rabbana", AzkarExpansion.isDua("رَبَّنَا آتِنَا فِي الدُّنْيَا حَسَنَةً"));
    ok("dhikr subhanallah", !AzkarExpansion.isDua("سُبْحَانَ اللَّهِ وَبِحَمْدِهِ"));
    ok("dhikr Allahu akbar not dua", !AzkarExpansion.isDua("اللَّهُ أَكْبَرُ"));
    ok("dhikr hasbi", !AzkarExpansion.isDua("حَسْبِيَ اللَّهُ لَا إِلَهَ إِلَّا هُوَ"));
    ok("null safe", !AzkarExpansion.isDua(null));
    System.out.println("QiblaTest passed=" + passed + " failed=" + failed);
    if (failed > 0) System.exit(1);
  }
}
