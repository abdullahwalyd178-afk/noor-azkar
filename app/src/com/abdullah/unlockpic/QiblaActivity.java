package com.abdullah.unlockpic;
import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.graphics.*;
import android.hardware.*;
import android.os.Bundle;
import android.os.Vibrator;
import android.view.*;
import android.widget.*;

/**
 * Qibla compass. The direction comes from a great-circle bearing to the Kaaba
 * (21.4225N, 39.8262E) computed from the coordinates chosen in the prayer screen, so it works
 * offline. The needle follows the device's rotation-vector sensor (falling back to
 * accelerometer + magnetometer) with a low-pass filter so it does not jitter. When the phone
 * points at the qibla within a few degrees the dial turns green and the phone gives one short
 * buzz.
 */
public class QiblaActivity extends Activity implements SensorEventListener {
  private SensorManager sm;
  private Sensor rotVec, accel, mag;
  private TextView status, degreeView, distView, calibView;
  private CompassView cv;
  private double qibla = Double.NaN;
  private double lat, lng;
  private float[] g = new float[3], m = new float[3];
  private boolean hasG, hasM, aligned;
  private double smoothX = Double.NaN, smoothY = Double.NaN;
  private Vibrator vib;

  protected void onCreate(Bundle b) { super.onCreate(b); }

  protected void onResume() {
    super.onResume();
    LinearLayout root = Ui.page(this, "اتجاه القبلة", -1);
    double[] ll = PrayerTimes.latlng(this);
    lat = ll[0]; lng = ll[1];
    qibla = Qibla.bearing(lat, lng);
    boolean ok = !Double.isNaN(qibla) && (lat != 0 || lng != 0);

    cv = new CompassView(this);
    cv.setQibla(qibla);
    LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(-1, Store.dp(this, 360));
    clp.setMargins(Store.dp(this, 12), Store.dp(this, 10), Store.dp(this, 12), 0);
    root.addView(cv, clp);

    degreeView = Ui.tv(this, ok ? "0°" : "—", 44, Store.tx(this), true);
    degreeView.setGravity(Gravity.CENTER);
    root.addView(degreeView);
    TextView qv = Ui.tv(this, ok ? Num.latin("زاوية القبلة " + Math.round(qibla) + "° من الشمال الحقيقي") : "الموقع غير صالح", 16, Store.theme(this)[2], true);
    qv.setGravity(Gravity.CENTER);
    root.addView(qv);
    distView = Ui.tv(this, ok ? Num.latin("المسافة للكعبة " + Math.round(Qibla.distanceKm(lat, lng)) + " كم · " + Num.n(Math.round(lat * 1000) / 1000.0, 3) + "N " + Num.n(Math.round(lng * 1000) / 1000.0, 3) + "E") : "", 13, Color.GRAY, false);
    distView.setGravity(Gravity.CENTER);
    root.addView(distView);

    calibView = Ui.tv(this, "", 13, 0xFFB4541E, false);
    calibView.setGravity(Gravity.CENTER);
    calibView.setPadding(Store.dp(this, 16), Store.dp(this, 8), Store.dp(this, 16), 0);
    root.addView(calibView);

    status = Ui.tv(this, "وجّه التليفون أفقيًا وبعيد عن المعادن والمغناطيس. لو الحساس مش معاير حرّكه على شكل 8.", 13, Color.GRAY, false);
    status.setPadding(Store.dp(this, 18), Store.dp(this, 10), Store.dp(this, 18), Store.dp(this, 8));
    root.addView(status);

    Button city = Ui.btn(this, "غيّر المدينة أو الإحداثيات", Store.theme(this)[2], Store.theme(this)[0]);
    city.setOnClickListener(v -> startActivity(new Intent(this, PrayerActivity.class)));
    LinearLayout wrap = new LinearLayout(this);
    wrap.setPadding(Store.dp(this, 16), Store.dp(this, 4), Store.dp(this, 16), Store.dp(this, 20));
    wrap.addView(city);
    root.addView(wrap);

    vib = (Vibrator) getSystemService(Context.VIBRATOR_SERVICE);
    sm = (SensorManager) getSystemService(Context.SENSOR_SERVICE);
    if (sm != null) {
      rotVec = sm.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR);
      if (rotVec != null) sm.registerListener(this, rotVec, SensorManager.SENSOR_DELAY_GAME);
      accel = sm.getDefaultSensor(Sensor.TYPE_ACCELEROMETER);
      mag = sm.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD);
      if (rotVec == null && accel != null && mag != null) {
        sm.registerListener(this, accel, SensorManager.SENSOR_DELAY_GAME);
        sm.registerListener(this, mag, SensorManager.SENSOR_DELAY_GAME);
      }
      if (rotVec == null && (accel == null || mag == null)) {
        status.setText("التليفون ده ما فيهوش حساس اتجاه. استخدم زاوية القبلة المكتوبة فوق مع بوصلة عادية.");
      }
    }
  }

  protected void onPause() { super.onPause(); if (sm != null) sm.unregisterListener(this); }

  public void onSensorChanged(SensorEvent e) {
    float[] R = new float[9];
    if (e.sensor.getType() == Sensor.TYPE_ROTATION_VECTOR) {
      SensorManager.getRotationMatrixFromVector(R, e.values);
    } else if (e.sensor.getType() == Sensor.TYPE_ACCELEROMETER) {
      g = e.values.clone(); hasG = true;
    } else if (e.sensor.getType() == Sensor.TYPE_MAGNETIC_FIELD) {
      m = e.values.clone(); hasM = true;
    }
    if (e.sensor.getType() != Sensor.TYPE_ROTATION_VECTOR) {
      if (!(hasG && hasM)) return;
      if (!SensorManager.getRotationMatrix(R, null, g, m)) return;
    }
    float[] o = new float[3];
    SensorManager.getOrientation(R, o);
    double az = (Math.toDegrees(o[0]) + 360) % 360;

    // low-pass filter on the unit vector so the needle glides instead of jumping
    double rx = Math.sin(Math.toRadians(az)), ry = Math.cos(Math.toRadians(az));
    if (Double.isNaN(smoothX)) { smoothX = rx; smoothY = ry; }
    else { smoothX = smoothX * 0.82 + rx * 0.18; smoothY = smoothY * 0.82 + ry * 0.18; }
    double heading = (Math.toDegrees(Math.atan2(smoothX, smoothY)) + 360) % 360;

    if (cv != null) cv.setHeading(heading);
    if (degreeView != null) degreeView.setText(Num.n(Math.round(heading), 0) + "°");
    double diff = Math.abs(((heading - qibla + 540) % 360) - 180);
    boolean near = diff <= 4;
    if (cv != null) cv.setAligned(near);
    if (near && !aligned) {
      aligned = true;
      if (vib != null) { try { vib.vibrate(45); } catch (Throwable ignored) { } }
      if (status != null) status.setText("أنت في اتجاه القبلة ✓");
    } else if (!near && aligned) {
      aligned = false;
      if (status != null) status.setText("لف شوية لحد ما القرص يبقى أخضر.");
    }
  }

  public void onAccuracyChanged(Sensor s, int acc) {
    if (calibView == null) return;
    if (acc == SensorManager.SENSOR_STATUS_UNRELIABLE || acc == SensorManager.SENSOR_STATUS_ACCURACY_LOW) {
      calibView.setText("الحساس محتاج معايرة: حرّك التليفون على شكل 8 كام مرة.");
    } else {
      calibView.setText("");
    }
  }

  /** Dial: gold rim, ticks, cardinal letters, qibla needle with the Kaaba, green when aligned. */
  static class CompassView extends View {
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private double heading = 0, qibla = Double.NaN;
    private boolean aligned;
    CompassView(Context c) { super(c); }
    void setQibla(double q) { qibla = q; invalidate(); }
    void setHeading(double h) { heading = h; invalidate(); }
    void setAligned(boolean a) { if (a != aligned) { aligned = a; invalidate(); } }

    protected void onDraw(Canvas cv) {
      int[] T = Store.theme(getContext());
      float w = getWidth(), h = getHeight();
      float r = Math.min(w, h) / 2f - 26, cx = w / 2f, cy = h / 2f;

      // dial plate
      p.setStyle(Paint.Style.FILL);
      p.setColor(Store.dark(getContext()) ? 0xFF16211C : 0xFFFBF7EC);
      cv.drawCircle(cx, cy, r, p);
      p.setStyle(Paint.Style.STROKE);
      p.setStrokeWidth(6);
      p.setColor(0xFFD6B060);
      cv.drawCircle(cx, cy, r, p);
      p.setStrokeWidth(2);
      cv.drawCircle(cx, cy, r - 14, p);

      cv.save();
      cv.rotate((float) -heading, cx, cy);
      // ticks
      for (int deg = 0; deg < 360; deg += 5) {
        boolean major = deg % 45 == 0;
        p.setColor(major ? 0xFFD6B060 : (Store.dark(getContext()) ? 0x66FFFFFF : 0x55000000));
        p.setStrokeWidth(major ? 4 : 2);
        double a = Math.toRadians(deg - 90);
        float x1 = cx + (float) Math.cos(a) * (r - 16), y1 = cy + (float) Math.sin(a) * (r - 16);
        float x2 = cx + (float) Math.cos(a) * (r - (major ? 34 : 24)), y2 = cy + (float) Math.sin(a) * (r - (major ? 34 : 24));
        cv.drawLine(x1, y1, x2, y2, p);
      }
      // cardinal letters
      p.setStyle(Paint.Style.FILL);
      p.setTextAlign(Paint.Align.CENTER);
      p.setTextSize(r * 0.15f);
      p.setColor(Store.tx(getContext()));
      String[] card = {"ش", "ق", "ج", "غ"};
      for (int i = 0; i < 4; i++) {
        double a = Math.toRadians(i * 90 - 90);
        float x = cx + (float) Math.cos(a) * (r - 62), y = cy + (float) Math.sin(a) * (r - 62) + r * 0.055f;
        cv.drawText(card[i], x, y, p);
      }
      // needle toward the qibla
      if (!Double.isNaN(qibla)) {
        cv.save();
        cv.rotate((float) qibla, cx, cy);
        p.setColor(aligned ? 0xFF2E9E5B : 0xFFD6B060);
        Path needle = new Path();
        needle.moveTo(cx, cy - r + 26);
        needle.lineTo(cx - r * 0.10f, cy + r * 0.16f);
        needle.lineTo(cx, cy + r * 0.06f);
        needle.lineTo(cx + r * 0.10f, cy + r * 0.16f);
        needle.close();
        cv.drawPath(needle, p);
        // kaaba mark at the tip
        p.setColor(0xFF1A1A1A);
        cv.drawRect(cx - r * 0.055f, cy - r - 2, cx + r * 0.055f, cy - r + 22, p);
        p.setColor(0xFFD6B060);
        cv.drawRect(cx - r * 0.055f, cy - r + 6, cx + r * 0.055f, cy - r + 12, p);
        cv.restore();
      }
      cv.restore();

      // centre
      p.setColor(aligned ? 0xFF2E9E5B : T[1]);
      cv.drawCircle(cx, cy, r * 0.09f, p);
      p.setColor(0xFFFBF7EC);
      cv.drawCircle(cx, cy, r * 0.035f, p);
    }
  }
}
