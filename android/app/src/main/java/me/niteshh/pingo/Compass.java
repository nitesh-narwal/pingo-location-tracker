package me.niteshh.pingo;

import android.content.Context;
import android.hardware.GeomagneticField;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import org.json.JSONException;
import org.json.JSONObject;

/** Which way the phone faces, as a bearing from true north, only while the page is showing it. */
final class Compass implements SensorEventListener {

    private static final long MIN_GAP_MS = 100;
    private static final double MIN_CHANGE_DEGREES = 1;

    private final Context context;
    private final SensorManager sensors;
    private final float[] rotation = new float[9];
    private final float[] remapped = new float[9];
    private final float[] angles = new float[3];

    private boolean running;
    private double declination;
    private long declinationAt;
    private long lastEmit;
    private double lastDegrees = -1000;

    Compass(Context context) {
        this.context = context.getApplicationContext();
        sensors = (SensorManager) this.context.getSystemService(Context.SENSOR_SERVICE);
    }

    boolean available() {
        return sensors != null && sensors.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR) != null;
    }

    void start() {
        if (running || !available()) return;
        running = sensors.registerListener(this, sensors.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR),
                SensorManager.SENSOR_DELAY_UI);
    }

    void stop() {
        if (!running) return;
        sensors.unregisterListener(this);
        running = false;
        lastDegrees = -1000;
    }

    @Override
    public void onSensorChanged(SensorEvent event) {
        SensorManager.getRotationMatrixFromVector(rotation, event.values);
        float[] matrix = rotation;
        // Held upright (like looking at a map while walking) the screen faces you: measure the way the camera points.
        if (Math.abs(rotation[8]) <= 0.5) {
            SensorManager.remapCoordinateSystem(rotation, SensorManager.AXIS_X, SensorManager.AXIS_Z, remapped);
            matrix = remapped;
        }
        SensorManager.getOrientation(matrix, angles);
        double degrees = (Math.toDegrees(angles[0]) + declination() + 360) % 360;

        long now = System.currentTimeMillis();
        if (now - lastEmit < MIN_GAP_MS) return;
        if (Math.abs(delta(degrees, lastDegrees)) < MIN_CHANGE_DEGREES) return;
        lastEmit = now;
        lastDegrees = degrees;
        try {
            Bus.live("heading", new JSONObject().put("degrees", Math.round(degrees * 10) / 10.0));
        } catch (JSONException e) {
            // not a number: nothing to say
        }
    }

    /** Magnetic north is not true north; the difference depends on where you are. */
    private double declination() {
        long now = System.currentTimeMillis();
        if (now - declinationAt > 10 * 60_000) {
            declinationAt = now;
            Fix fix = Store.get(context).lastFix();
            if (fix != null) {
                declination = new GeomagneticField((float) fix.latitude, (float) fix.longitude, 0, now).getDeclination();
            }
        }
        return declination;
    }

    private static double delta(double a, double b) {
        double d = (a - b + 540) % 360 - 180;
        return d;
    }

    @Override
    public void onAccuracyChanged(Sensor sensor, int accuracy) { }
}
