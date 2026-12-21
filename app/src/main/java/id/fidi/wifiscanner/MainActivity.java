package id.fidi.wifiscanner;

import android.Manifest;
import android.app.Activity;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.net.Uri;
import android.content.pm.PackageManager;
import android.location.Location;
import android.location.LocationListener;
import android.location.LocationManager;
import android.net.wifi.ScanResult;
import android.net.wifi.WifiManager;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.ViewGroup;
import android.webkit.WebChromeClient;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.Toast;
import org.json.JSONArray;
import org.json.JSONObject;
import java.util.List;
import java.io.OutputStream;
import java.io.OutputStreamWriter;
import java.nio.charset.StandardCharsets;

/** Reconstructed native host. Original source was not present in the supplied APK archive. */
public final class MainActivity extends Activity implements AndroidBridge.Actions {
    private static final int REQ_PERM = 41;
    private static final int REQ_ACTIVITY = 42;
    private static final int REQ_EXPORT_CSV = 43;
    private WebView web;
    private WifiManager wifi;
    private LocationManager locations;
    private ScanDb db;
    private SensorBridge sensorBridge;
    private AnchorRegistry anchorRegistry;
    private CellularIntelligence cellularIntelligence;
    private GeoAtlasEngine geoAtlasEngine;
    private OnlineIntelligence onlineIntelligence;
    private FusionCoordinator fusionCoordinator;
    private Location fix;
    private boolean receiverRegistered;
    private boolean locationPermissionPending;
    private boolean activityPermissionRequested;
    private final Handler main = new Handler(Looper.getMainLooper());

    private final BroadcastReceiver scanReceiver = new BroadcastReceiver() {
        @Override public void onReceive(Context context, Intent intent) {
            boolean fresh = intent.getBooleanExtra(WifiManager.EXTRA_RESULTS_UPDATED, false);
            publishScan(fresh);
        }
    };

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        wifi = (WifiManager) getApplicationContext().getSystemService(WIFI_SERVICE);
        locations = (LocationManager) getSystemService(LOCATION_SERVICE);
        db = new ScanDb(this);
        sensorBridge = new SensorBridge(this, db, new SensorBridge.Listener() {
            @Override public void onSensorStatus(String json) {
                publishSensorStatus(json);
            }
            @Override public void onSensorEvidence(EvidenceFactory.Observation observation) {
                if (fusionCoordinator == null) return;
                try {
                    long now = System.currentTimeMillis();
                    fusionCoordinator.evaluateObservations(
                            java.util.Collections.singletonList(observation), now, 15_000L);
                } catch (Exception ignored) { }
            }
        });
        anchorRegistry = new AnchorRegistry(this, db);
        anchorRegistry.registerObserver(System.currentTimeMillis());
        cellularIntelligence = new CellularIntelligence(this, anchorRegistry);
        geoAtlasEngine = new GeoAtlasEngine(db);
        onlineIntelligence = new OnlineIntelligence(db);
        fusionCoordinator = new FusionCoordinator(db);
        LinearLayout root = new LinearLayout(this); root.setOrientation(LinearLayout.VERTICAL);
        LinearLayout actions = new LinearLayout(this);
        Button scan = new Button(this); scan.setText(R.string.scan_wifi); scan.setOnClickListener(v -> scanWifi());
        Button cell = new Button(this); cell.setText(R.string.scan_cell); cell.setOnClickListener(v -> scanCellular());
        Button export = new Button(this); export.setText(R.string.export_csv); export.setOnClickListener(v -> exportCsv());
        actions.addView(scan, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
        actions.addView(cell, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
        actions.addView(export, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
        root.addView(actions);
        web = new WebView(this); web.getSettings().setJavaScriptEnabled(true);
        web.getSettings().setDomStorageEnabled(true);
        web.setWebViewClient(new WebViewClient() {
            @Override public void onPageFinished(WebView view, String url) {
                super.onPageFinished(view, url);
                if (sensorBridge != null) sensorBridge.publishStatus();
            }
        }); web.setWebChromeClient(new WebChromeClient());
        web.addJavascriptInterface(new AndroidBridge(this), "AndroidBridge");
        root.addView(web, new LinearLayout.LayoutParams(-1, 0, 1)); setContentView(root);
        web.loadUrl("file:///android_asset/map.html");
        if (hasPermissions()) startLocation(); else {
            locationPermissionPending = true;
            requestPermissions(new String[]{Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION}, REQ_PERM);
        }
        IntentFilter filter = new IntentFilter(WifiManager.SCAN_RESULTS_AVAILABLE_ACTION);
        if (android.os.Build.VERSION.SDK_INT >= 33) {
            registerReceiver(scanReceiver, filter, Context.RECEIVER_NOT_EXPORTED);
        } else {
            registerReceiver(scanReceiver, filter);
        }
        receiverRegistered = true;
    }

    private void publishSensorStatus(String json) {
        final WebView target = web;
        if (target == null) return;
        target.post(() -> target.evaluateJavascript(
                "window.showSensorData && window.showSensorData(" + JSONObject.quote(json) + ")", null));
    }

    private void startSensorsIfPermitted() {
        if (sensorBridge == null) return;
        if (android.os.Build.VERSION.SDK_INT >= 29 &&
                checkSelfPermission(Manifest.permission.ACTIVITY_RECOGNITION) != PackageManager.PERMISSION_GRANTED &&
                !activityPermissionRequested) {
            android.content.SharedPreferences prefs = getSharedPreferences("fidi_permissions", MODE_PRIVATE);
            boolean promptedBefore = prefs.getBoolean("activity_recognition_prompted", false);
            if (!promptedBefore) {
                activityPermissionRequested = true;
                prefs.edit().putBoolean("activity_recognition_prompted", true).apply();
                requestPermissions(new String[]{Manifest.permission.ACTIVITY_RECOGNITION}, REQ_ACTIVITY);
                return;
            }
        }
        sensorBridge.start();
    }

    @Override protected void onResume() {
        super.onResume();
        if (!locationPermissionPending) startSensorsIfPermitted();
    }

    @Override protected void onPause() {
        if (sensorBridge != null) sensorBridge.stop();
        super.onPause();
    }

    private boolean hasPermissions() {
        return checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED ||
                checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED;
    }

    @Override public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] results) {
        super.onRequestPermissionsResult(requestCode, permissions, results);
        if (requestCode == REQ_PERM) {
            locationPermissionPending = false;
            if (hasPermissions()) startLocation();
            startSensorsIfPermitted();
        } else if (requestCode == REQ_ACTIVITY) {
            if (sensorBridge != null) sensorBridge.start();
        }
    }

    private void startLocation() {
        if (!hasPermissions()) return;
        try {
            Location last = locations.getLastKnownLocation(LocationManager.GPS_PROVIDER);
            if (last != null) fix = last;
            locations.requestLocationUpdates(LocationManager.GPS_PROVIDER, 3000L, 2f, locationListener, Looper.getMainLooper());
            publishCurrent(wifi != null ? wifi.getScanResults() : null, false, false);
        } catch (SecurityException ignored) { }
    }

    private final LocationListener locationListener = location -> { fix = location; publishCurrent(wifi != null ? wifi.getScanResults() : null, false, false); };

    @Override public void scanWifi() {
        if (wifi == null) { toast("WiFi tidak tersedia"); return; }
        if (!hasPermissions()) { toast("Izin lokasi diperlukan untuk hasil scan WiFi"); return; }
        boolean started = wifi.startScan();
        if (!started) publishScan(false); // Android may throttle scans; returned list can be cached.
        toast(started ? "Permintaan scan dikirim Android" : "Scan dibatasi Android; menampilkan hasil yang tersedia");
    }

    private void publishScan(boolean fresh) { publishCurrent(wifi != null ? wifi.getScanResults() : null, fresh, fresh); }

    private void publishCurrent(List<ScanResult> results, boolean fresh, boolean persistObservations) {
        JSONArray aps = new JSONArray();
        java.util.ArrayList<Long> wifiObservationIds = new java.util.ArrayList<>();
        if (results != null) for (ScanResult r : results) {
            long ageMs = -1;
            try { if (r.timestamp > 0) ageMs = Math.max(0, android.os.SystemClock.elapsedRealtimeNanos()/1_000_000L - r.timestamp/1000L); } catch (Exception ignored) { }
            try {
                JSONObject a = new JSONObject(); a.put("ssid", r.SSID); a.put("bssid", r.BSSID);
                a.put("rssi", r.level); a.put("freq", r.frequency); a.put("channel", WifiIntelligence.channelForFrequency(r.frequency));
                a.put("ageMs", ageMs); a.put("fresh", fresh && ageMs >= 0 && ageMs < 15000);
                aps.put(a);
                long observedAt = System.currentTimeMillis();
                boolean isFresh = WifiIntelligence.isFreshObservation(fresh, ageMs);
                Double observerLat = fix == null ? null : fix.getLatitude();
                Double observerLon = fix == null ? null : fix.getLongitude();
                Double observerAccuracy = fix == null ? null : (double) fix.getAccuracy();
                if (persistObservations && anchorRegistry != null) {
                    long observationId = anchorRegistry.recordWifiObservation(
                            r.SSID, r.BSSID, r.level, r.frequency, r.capabilities,
                            observerLat, observerLon, observerAccuracy, observedAt, isFresh, ageMs);
                    if (isFresh && observationId > 0) wifiObservationIds.add(observationId);
                }
                if (persistObservations && fix != null) db.insert(r.SSID, r.BSSID, r.level, r.frequency, r.capabilities,
                        fix.getLatitude(), fix.getLongitude(), fix.getAccuracy(), observedAt,
                        isFresh, ageMs);
            } catch (Exception ignored) { }
        }
        if (persistObservations && !wifiObservationIds.isEmpty() && fusionCoordinator != null) {
            long acquiredAt = System.currentTimeMillis();
            StringBuilder linkedRefs = new StringBuilder();
            for (Long id : wifiObservationIds) {
                if (linkedRefs.length() > 0) linkedRefs.append(',');
                linkedRefs.append("anchor_observations:").append(id);
            }
            String acquisitionRef = "wifi-scan:" + acquiredAt + ":" + wifiObservationIds.size()
                    + "|records=" + linkedRefs;
            try {
                fusionCoordinator.evaluateObservations(
                        AcquisitionFusionAdapter.wifiBatch(freshPersistedCount, acquiredAt, acquisitionRef),
                        acquiredAt, 30_000L);
            } catch (Exception ignored) { }
        }
        final double lat = fix == null ? Double.NaN : fix.getLatitude();
        final double lon = fix == null ? Double.NaN : fix.getLongitude();
        final double acc = fix == null ? Double.NaN : fix.getAccuracy();
        final String payload = aps.toString();
        main.post(() -> { if (web != null) web.evaluateJavascript("window.showData(" + lat + "," + lon + "," + acc + "," + payload + ")", null); });
    }

    @Override public void scanCellular() {
        if (android.os.Build.VERSION.SDK_INT >= 23 &&
                checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            toast("Izin lokasi presisi diperlukan untuk observasi seluler");
            return;
        }
        performCellularScan();
    }

    private void performCellularScan() {
        if (cellularIntelligence == null) return;
        Double observerLat = fix == null ? null : fix.getLatitude();
        Double observerLon = fix == null ? null : fix.getLongitude();
        Double observerAccuracy = fix == null ? null : (double) fix.getAccuracy();
        JSONObject result = cellularIntelligence.scan(observerLat, observerLon, observerAccuracy);
        if ("OK".equals(result.optString("status")) && fusionCoordinator != null) {
            org.json.JSONArray rows = result.optJSONArray("observations");
            StringBuilder refs = new StringBuilder();
            if (rows != null) for (int i = 0; i < rows.length(); i++) {
                org.json.JSONObject row = rows.optJSONObject(i);
                long id = row == null ? -1L : row.optLong("observationId", -1L);
                if (id > 0) {
                    if (refs.length() > 0) refs.append(',');
                    refs.append("anchor_observations:").append(id);
                }
            }
            if (refs.length() > 0) {
                long acquiredAt = System.currentTimeMillis();
                String acquisitionRef = "cell-scan:" + acquiredAt + "|records=" + refs;
                try {
                    fusionCoordinator.evaluateObservations(
                            AcquisitionFusionAdapter.cellularBatch(result.optInt("count", 0),
                                    result.optString("status"), acquiredAt, acquisitionRef),
                            acquiredAt, 60_000L);
                } catch (Exception ignored) { }
            }
        }
        String payload = result.toString();
        if (web != null) web.post(() -> web.evaluateJavascript(
                "window.showCellData && window.showCellData(" + JSONObject.quote(payload) + ")", null));
        toast("Observasi seluler: " + result.optInt("count", 0) + " · " + result.optString("status", "UNKNOWN"));
    }

    @Override public String getWifiTargetsJson() {
        StringBuilder json = new StringBuilder();
        try (java.io.BufferedReader reader = new java.io.BufferedReader(
                new java.io.InputStreamReader(getAssets().open("wifi_targets.json"), StandardCharsets.UTF_8))) {
            String line;
            while ((line = reader.readLine()) != null) json.append(line);
            return json.toString();
        } catch (Exception e) {
            return "[]";
        }
    }

    @Override public void requestEvidenceInspector() {
        final String payload = db.getRecentFusionEvaluations(50).toString();
        final WebView target = web;
        if (target != null) target.post(() -> target.evaluateJavascript(
                "window.showEvidenceInspector && window.showEvidenceInspector(" +
                        JSONObject.quote(payload) + ")", null));
    }

    @Override public void setThematicLayer(String id, String title, String type, boolean visible) {
        try {
            geoAtlasEngine.upsertLayer(id,title,type,visible,true,null,null,null,"local:operator",System.currentTimeMillis(),
                    "{\"source\":\"operator\",\"status\":\"configured\"}");
            toast("Layer disimpan: " + title);
        } catch (Exception e) { toast("Layer ditolak: " + e.getMessage()); }
    }

    @Override public void saveAoi(String id, String name, double minLat, double minLon, double maxLat, double maxLon) {
        try {
            geoAtlasEngine.saveAoi(new GeoAtlasEngine.Aoi(id,name,minLat,minLon,maxLat,maxLon),System.currentTimeMillis(),
                    "local:operator","{\"source\":\"operator\"}");
            toast("AOI tersimpan: " + name);
        } catch (Exception e) { toast("AOI ditolak: " + e.getMessage()); }
    }

    @Override public void exportCsv() {
        Intent intent = new Intent(Intent.ACTION_CREATE_DOCUMENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType("text/csv");
        intent.putExtra(Intent.EXTRA_TITLE, "fidi_wifi_observations.csv");
        try {
            startActivityForResult(intent, REQ_EXPORT_CSV);
        } catch (Exception e) {
            toast("Pemilih lokasi ekspor tidak tersedia");
        }
    }

    @Override protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode != REQ_EXPORT_CSV || resultCode != RESULT_OK || data == null) return;
        Uri destination = data.getData();
        if (destination == null || db == null) {
            toast("Lokasi ekspor tidak valid");
            return;
        }
        try (OutputStream stream = getContentResolver().openOutputStream(destination);
             OutputStreamWriter writer = stream == null ? null : new OutputStreamWriter(stream, StandardCharsets.UTF_8)) {
            if (writer == null) throw new java.io.IOException("Unable to open destination");
            int rows = db.writeObservationsCsv(writer);
            toast("Ekspor CSV selesai: " + rows + " observasi");
        } catch (Exception e) {
            toast("Ekspor CSV gagal: " + e.getMessage());
        }
    }

    private void toast(String s) { Toast.makeText(this, s, Toast.LENGTH_SHORT).show(); }
    @Override protected void onDestroy() {
        if (receiverRegistered) unregisterReceiver(scanReceiver);
        if (locations != null && hasPermissions()) locations.removeUpdates(locationListener);
        if (sensorBridge != null) sensorBridge.close();
        if (web != null) web.destroy();
        if (db != null) db.close();
        super.onDestroy();
    }
}
