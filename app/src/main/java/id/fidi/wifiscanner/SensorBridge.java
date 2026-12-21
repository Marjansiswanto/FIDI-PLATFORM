package id.fidi.wifiscanner;

import android.content.Context;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

/**
 * B02 internal Android sensor bridge.
 *
 * Acquires only sensors exposed by the handset. Each sensor is sampled at the
 * Android normal rate and persisted at most once per second to avoid unbounded
 * local database growth. Sensor values retain their native units and are not
 * represented as calibrated measurements unless Android reports that state.
 */
public final class SensorBridge implements SensorEventListener {
    public interface Listener {
        void onSensorStatus(String json);
        default void onSensorEvidence(EvidenceFactory.Observation observation) { }
    }

    private static final long MIN_PERSIST_INTERVAL_NS = 1_000_000_000L;

    private static final int[] SENSOR_TYPES = new int[] {
            Sensor.TYPE_ACCELEROMETER,
            Sensor.TYPE_GYROSCOPE,
            Sensor.TYPE_MAGNETIC_FIELD,
            Sensor.TYPE_GYROSCOPE_UNCALIBRATED,
            Sensor.TYPE_ACCELEROMETER_UNCALIBRATED,
            Sensor.TYPE_LIGHT,
            Sensor.TYPE_PROXIMITY,
            Sensor.TYPE_GRAVITY,
            Sensor.TYPE_LINEAR_ACCELERATION,
            Sensor.TYPE_ROTATION_VECTOR,
            Sensor.TYPE_MAGNETIC_FIELD_UNCALIBRATED,
            Sensor.TYPE_GAME_ROTATION_VECTOR,
            Sensor.TYPE_SIGNIFICANT_MOTION,
            Sensor.TYPE_STEP_DETECTOR
    };

    private final SensorManager manager;
    private final ScanDb db;
    private final Listener listener;
    private final Handler main = new Handler(Looper.getMainLooper());
    private final ExecutorService writer = Executors.newSingleThreadExecutor();
    private final Map<Integer, Long> lastPersisted = new HashMap<>();
    private final List<Sensor> available = new ArrayList<>();
    private volatile boolean running;
    private volatile int registeredCount;
    private volatile boolean closed;

    public SensorBridge(Context context, ScanDb db, Listener listener) {
        this.manager = (SensorManager) context.getSystemService(Context.SENSOR_SERVICE);
        this.db = db;
        this.listener = listener;
        discover();
    }

    private void discover() {
        available.clear();
        if (manager == null) return;
        for (int type : SENSOR_TYPES) {
            Sensor sensor = manager.getDefaultSensor(type);
            if (sensor != null) available.add(sensor);
        }
    }

    public synchronized void start() {
        if (closed || running || manager == null) return;
        running = true;
        registeredCount = 0;
        for (Sensor sensor : available) {
            try {
                if (manager.registerListener(this, sensor, SensorManager.SENSOR_DELAY_NORMAL)) registeredCount++;
            } catch (SecurityException ignored) {
                // Some activity-related sensors require ACTIVITY_RECOGNITION permission.
            }
        }
        publishStatus();
    }

    public synchronized void stop() {
        if (!running) return;
        running = false;
        if (manager != null) manager.unregisterListener(this);
        registeredCount = 0;
        publishStatus();
    }

    public synchronized void close() {
        if (closed) return;
        stop();
        closed = true;
        writer.shutdown();
        try {
            if (!writer.awaitTermination(10, TimeUnit.SECONDS)) writer.shutdownNow();
        } catch (InterruptedException e) {
            writer.shutdownNow();
            Thread.currentThread().interrupt();
        }
    }

    public void publishStatus() {
        final String payload = buildStatusJson();
        if (listener != null) main.post(() -> listener.onSensorStatus(payload));
    }

    private String buildStatusJson() {
        JSONArray items = new JSONArray();
        for (int type : SENSOR_TYPES) {
            Sensor sensor = manager == null ? null : manager.getDefaultSensor(type);
            JSONObject item = new JSONObject();
            try {
                item.put("type", type);
                item.put("typeName", typeName(type));
                item.put("available", sensor != null);
                item.put("name", sensor == null ? JSONObject.NULL : sensor.getName());
                item.put("vendor", sensor == null ? JSONObject.NULL : sensor.getVendor());
                item.put("wakeUp", sensor != null && sensor.isWakeUpSensor());
                item.put("minDelayUs", sensor == null ? JSONObject.NULL : sensor.getMinDelay());
                items.put(item);
            } catch (Exception ignored) { }
        }
        JSONObject root = new JSONObject();
        try {
            root.put("running", running);
            root.put("availableCount", available.size());
            root.put("expectedCount", SENSOR_TYPES.length);
            root.put("registeredCount", registeredCount);
            root.put("sensors", items);
        } catch (Exception ignored) { }
        return root.toString();
    }

    @Override public void onSensorChanged(SensorEvent event) {
        if (closed || event == null || event.sensor == null || event.values == null) return;
        final int type = event.sensor.getType();
        final long eventNs = event.timestamp;
        synchronized (lastPersisted) {
            long previous = lastPersisted.containsKey(type) ? lastPersisted.get(type) : 0L;
            if (eventNs > 0 && eventNs - previous < MIN_PERSIST_INTERVAL_NS) return;
            lastPersisted.put(type, eventNs);
        }

        final float[] values = event.values.clone();
        final int accuracy = event.accuracy;
        final String name = event.sensor.getName();
        final String vendor = event.sensor.getVendor();
        final long elapsedNs = SystemClock.elapsedRealtimeNanos();
        final long observedAtMs = eventNs > 0 ? System.currentTimeMillis() - Math.max(0L, elapsedNs - eventNs) / 1_000_000L : System.currentTimeMillis();
        try {
            writer.execute(() -> {
                long rowId = db.insertSensorReading(type, typeName(type), name, vendor,
                        observedAtMs, eventNs, accuracy, values);
                if (listener != null && rowId > 0) {
                    String sourceRef = "sensor-reading:" + rowId;
                    String provenance = "android:SensorManager;type=" + typeName(type)
                            + ";accuracy=" + accuracy + ";units=native;policy="
                            + AcquisitionFusionAdapter.POLICY_ID + ":" + AcquisitionFusionAdapter.POLICY_VERSION;
                    listener.onSensorEvidence(new EvidenceFactory.Observation(
                            EvidenceFactory.SENSOR, sourceRef, provenance, observedAtMs,
                            AcquisitionFusionAdapter.BASELINE_RELIABILITY, true));
                }
            });
        } catch (RuntimeException ignored) {
            // Executor may already be shutting down during Activity teardown.
        }
    }

    @Override public void onAccuracyChanged(Sensor sensor, int accuracy) {
        publishStatus();
    }

    public static String typeName(int type) {
        switch (type) {
            case Sensor.TYPE_ACCELEROMETER: return "ACCELEROMETER";
            case Sensor.TYPE_GYROSCOPE: return "GYROSCOPE";
            case Sensor.TYPE_MAGNETIC_FIELD: return "MAGNETOMETER";
            case Sensor.TYPE_GYROSCOPE_UNCALIBRATED: return "UNCALI_GYRO";
            case Sensor.TYPE_ACCELEROMETER_UNCALIBRATED: return "UNCALI_ACC";
            case Sensor.TYPE_LIGHT: return "LIGHT";
            case Sensor.TYPE_PROXIMITY: return "PROXIMITY";
            case Sensor.TYPE_GRAVITY: return "GRAVITY";
            case Sensor.TYPE_LINEAR_ACCELERATION: return "LINEARACCEL";
            case Sensor.TYPE_ROTATION_VECTOR: return "ROTATION_VECTOR";
            case Sensor.TYPE_MAGNETIC_FIELD_UNCALIBRATED: return "UNCALI_MAG";
            case Sensor.TYPE_GAME_ROTATION_VECTOR: return "GAME_ROTATION_VECTOR";
            case Sensor.TYPE_SIGNIFICANT_MOTION: return "SIGNIFICANT_MOTION";
            case Sensor.TYPE_STEP_DETECTOR: return "STEP_DETECTOR";
            default: return "SENSOR_" + type;
        }
    }
}
