package com.abdullah.unlockpic;
import android.app.Activity;
import android.content.Context;
import android.graphics.*;
import android.hardware.*;
import android.os.Bundle;
import android.view.*;
import android.widget.*;
/** Qibla direction from the selected city or manual coordinates (offline). Live arrow uses the rotation sensor when the phone has one. */
public class QiblaActivity extends Activity implements SensorEventListener {
  private SensorManager sm; private Sensor rot; private TextView status; private TextView facingView; private CompassView cv; private double qibla = Double.NaN;
  protected void onCreate(Bundle b) { super.onCreate(b); }
  protected void onResume() {
    super.onResume();
    LinearLayout root = Ui.page(this, "🧭 اتجاه القبلة", -1);
    double[] ll = PrayerTimes.latlng(this);
    qibla = Qibla.bearing(ll[0], ll[1]);
    String where = Store.p(this).getBoolean("pcustom", false)
        ? (Store.p(this).getString("pname", "").length() > 0 ? Store.p(this).getString("pname", "") : "إحداثيات يدوية")
        : PrayerTimes.CITY[PrayerTimes.cityIndex(this)];
    LinearLayout c = Ui.card(this, root, "من موقعك المختار في صفحة الصلاة");
    c.addView(Ui.tv(this, Double.isNaN(qibla) ? "الموقع غير صالح" : "الاتجاه: " + Math.round(qibla) + "° من الشمال الحقيقي (في اتجاه عقارب الساعة)", 18, Store.tx(this), true));
    c.addView(Ui.tv(this, Double.isNaN(qibla) ? "" : "المسافة التقريبية: " + Math.round(Qibla.distanceKm(ll[0], ll[1])) + " كم  •  " + where, 14, Color.GRAY, false));
    // big degree readout, like the Muslim Prayer reference (189° dial)
    TextView deg = Ui.tv(this, Double.isNaN(qibla) ? "—" : Math.round(qibla) + "°", 44, Store.dark(this) ? Store.theme(this)[2] : Store.theme(this)[1], true);
    deg.setGravity(Gravity.CENTER);
    deg.setPadding(Store.dp(this, 16), Store.dp(this, 4), Store.dp(this, 16), 0);
    root.addView(deg);
    TextView degSub = Ui.tv(this, "زاوية القبلة من الشمال  •  " + where, 13, Color.GRAY, false);
    degSub.setGravity(Gravity.CENTER);
    root.addView(degSub);
    facingView = Ui.tv(this, "", 16, Color.GRAY, true);
    facingView.setGravity(Gravity.CENTER);
    facingView.setPadding(Store.dp(this, 16), Store.dp(this, 10), Store.dp(this, 16), 0);
    root.addView(facingView);
    cv = new CompassView(this);
    root.addView(cv, new LinearLayout.LayoutParams(-1, Store.dp(this, 300)));
    status = Ui.tv(this, "", 13, Color.GRAY, false);
    status.setPadding(Store.dp(this, 18), 0, Store.dp(this, 18), Store.dp(this, 20));
    root.addView(status);
    sm = (SensorManager) getSystemService(Context.SENSOR_SERVICE);
    rot = sm == null ? null : sm.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR);
    if (rot != null) { sm.registerListener(this, rot, SensorManager.SENSOR_DELAY_UI); status.setText("السهم الأخضر هو القبلة. لف الهاتف أفقيًا وبعيدًا عن المعادن والمغناطيس. لو الحساس غير معاير حرّك الهاتف على شكل 8. الاتجاه تقريبي، وتأكد بعلامة المسجد أو بوصلة موثوقة."); }
    else status.setText("هذا الهاتف ما فيهوش حساس اتجاه. استخدم الرقم أعلاه مع بوصلة: القبلة بالدرجات من الشمال.");
    cv.setBearing(0, qibla);
  }
  protected void onPause() { super.onPause(); if (sm != null) sm.unregisterListener(this); }
  public void onSensorChanged(SensorEvent e) {
    float[] R = new float[9], o = new float[3];
    SensorManager.getRotationMatrixFromVector(R, e.values);
    SensorManager.getOrientation(R, o);
    double az = (Math.toDegrees(o[0]) + 360) % 360;
    if (cv != null) cv.setBearing(az, qibla);
    // facing state: within 5° of the qibla bearing the screen says so and the dial turns green
    if (!Double.isNaN(qibla)) {
      double diff = Math.abs((az - qibla + 540) % 360 - 180);
      boolean facing = diff < 5;
      if (cv != null) cv.setFacing(facing);
      if (facingView != null) {
        facingView.setText(facing ? "✓ أنت متجه للقبلة الآن" : "لف الهاتف حتى يتحول السهم للأخضر");
        facingView.setTextColor(facing ? 0xFF2E9E5B : Color.GRAY);
      }
    }
  }
  public void onAccuracyChanged(Sensor s, int a) {}
  static class CompassView extends View {
    private double heading, qibla = Double.NaN; private boolean facing; private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    CompassView(Context c) { super(c); }
    void setBearing(double h, double q) { heading = h; qibla = q; invalidate(); }
    void setFacing(boolean f) { if (f != facing) { facing = f; invalidate(); } }
    protected void onDraw(Canvas cv) {
      float w = getWidth(), h = getHeight(), r = Math.min(w, h) / 2f - 20, cx = w / 2, cy = h / 2;
      p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(facing ? 10 : 6); p.setColor(facing ? 0xFF2E9E5B : Store.theme(getContext())[1]); cv.drawCircle(cx, cy, r, p);
      p.setStyle(Paint.Style.FILL); p.setTextSize(36); p.setTextAlign(Paint.Align.CENTER); p.setColor(Store.tx(getContext()));
      cv.save(); cv.rotate((float) -heading, cx, cy);
      cv.drawText("N", cx, cy - r + 44, p);
      cv.restore();
      if (!Double.isNaN(qibla)) {
        cv.save(); cv.rotate((float) (qibla - heading), cx, cy);
        p.setColor(0xFF2E9E5B); p.setStyle(Paint.Style.FILL);
        Path a = new Path(); a.moveTo(cx, cy - r + 10); a.lineTo(cx - 28, cy + 20); a.lineTo(cx, cy); a.lineTo(cx + 28, cy + 20); a.close();
        cv.drawPath(a, p);
        p.setColor(Store.tx(getContext())); p.setTextSize(30); cv.drawText("🕋", cx, cy - r - 2 + 0, p);
        cv.restore();
      }
    }
  }
}
