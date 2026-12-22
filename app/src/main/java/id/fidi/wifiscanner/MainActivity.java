package id.fidi.wifiscanner;

import android.Manifest;
import android.app.Activity;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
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

/** Reconstructed native host. Original source was not present in the supplied APK archive. */
public final class MainActivity extends Activity implements AndroidBridge.Actions {
    private static final int REQ_PERM = 41;
    private WebView web;
    private WifiManager wifi;
    private LocationManager locations;
    private ScanDb db;
    private Location fix;
    private boolean receiverRegistered;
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
        LinearLayout root = new LinearLayout(this); root.setOrientation(LinearLayout.VERTICAL);
        LinearLayout actions = new LinearLayout(this);
        Button scan = new Button(this); scan.setText(R.string.scan_wifi); scan.setOnClickListener(v -> scanWifi());
        Button export = new Button(this); export.setText(R.string.export_csv); export.setOnClickListener(v -> exportCsv());
        actions.addView(scan, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
        actions.addView(export, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
        root.addView(actions);
        web = new WebView(this); web.getSettings().setJavaScriptEnabled(true);
        web.getSettings().setDomStorageEnabled(true);
        web.setWebViewClient(new WebViewClient()); web.setWebChromeClient(new WebChromeClient());
        web.addJavascriptInterface(new AndroidBridge(this), "AndroidBridge");
        root.addView(web, new LinearLayout.LayoutParams(-1, 0, 1)); setContentView(root);
        web.loadUrl("file:///android_asset/map.html");
        if (hasPermissions()) startLocation(); else requestPermissions(new String[]{Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION}, REQ_PERM);
        IntentFilter filter = new IntentFilter(WifiManager.SCAN_RESULTS_AVAILABLE_ACTION);
        if (android.os.Build.VERSION.SDK_INT >= 33) {
            registerReceiver(scanReceiver, filter, Context.RECEIVER_NOT_EXPORTED);
        } else {
            registerReceiver(scanReceiver, filter);
        }
        receiverRegistered = true;
    }

    private boolean hasPermissions() {
        return checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED ||
                checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED;
    }

    @Override public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] results) {
        super.onRequestPermissionsResult(requestCode, permissions, results);
        if (requestCode == REQ_PERM && hasPermissions()) startLocation();
    }

    private void startLocation() {
        if (!hasPermissions()) return;
        try {
            Location last = locations.getLastKnownLocation(LocationManager.GPS_PROVIDER);
            if (last != null) fix = last;
            locations.requestLocationUpdates(LocationManager.GPS_PROVIDER, 3000L, 2f, locationListener, Looper.getMainLooper());
            publishCurrent(wifi != null ? wifi.getScanResults() : null, false);
        } catch (SecurityException ignored) { }
    }

    private final LocationListener locationListener = location -> { fix = location; publishCurrent(wifi != null ? wifi.getScanResults() : null, false); };

    @Override public void scanWifi() {
        if (wifi == null) { toast("WiFi tidak tersedia"); return; }
        if (!hasPermissions()) { toast("Izin lokasi diperlukan untuk hasil scan WiFi"); return; }
        boolean started = wifi.startScan();
        if (!started) publishScan(false); // Android may throttle scans; returned list can be cached.
        toast(started ? "Permintaan scan dikirim Android" : "Scan dibatasi Android; menampilkan hasil yang tersedia");
    }

    private void publishScan(boolean fresh) { publishCurrent(wifi != null ? wifi.getScanResults() : null, fresh); }

    private void publishCurrent(List<ScanResult> results, boolean fresh) {
        JSONArray aps = new JSONArray();
        if (results != null) for (ScanResult r : results) {
            long ageMs = -1;
            try { if (r.timestamp > 0) ageMs = Math.max(0, android.os.SystemClock.elapsedRealtimeNanos()/1_000_000L - r.timestamp/1000L); } catch (Exception ignored) { }
            try {
                JSONObject a = new JSONObject(); a.put("ssid", r.SSID); a.put("bssid", r.BSSID);
                a.put("rssi", r.level); a.put("freq", r.frequency); a.put("channel", channelFor(r.frequency));
                a.put("ageMs", ageMs); a.put("fresh", fresh && ageMs >= 0 && ageMs < 15000);
                aps.put(a);
                if (fix != null) db.insert(r.SSID, r.BSSID, r.level, r.frequency, r.capabilities,
                        fix.getLatitude(), fix.getLongitude(), fix.getAccuracy(), System.currentTimeMillis(),
                        fresh && ageMs >= 0 && ageMs < 15000, ageMs);
            } catch (Exception ignored) { }
        }
        final double lat = fix == null ? Double.NaN : fix.getLatitude();
        final double lon = fix == null ? Double.NaN : fix.getLongitude();
        final double acc = fix == null ? Double.NaN : fix.getAccuracy();
        final String payload = aps.toString();
        main.post(() -> { if (web != null) web.evaluateJavascript("window.showData(" + lat + "," + lon + "," + acc + "," + payload + ")", null); });
    }

    private int channelFor(int mhz) {
        if (mhz >= 2412 && mhz <= 2472) return (mhz - 2407) / 5;
        if (mhz == 2484) return 14;
        if (mhz >= 5000 && mhz < 5900) return (mhz - 5000) / 5;
        if (mhz >= 5955 && mhz <= 7115) return (mhz - 5950) / 5;
        return -1;
    }

    @Override public void exportCsv() {
        // Export flow is intentionally deferred until SAF destination and schema tests are implemented.
        toast("Ekspor CSV belum diaktifkan pada scaffold rekonstruksi; data tetap tersimpan lokal.");
    }

    private void toast(String s) { Toast.makeText(this, s, Toast.LENGTH_SHORT).show(); }
    @Override protected void onDestroy() {
        if (receiverRegistered) unregisterReceiver(scanReceiver);
        if (locations != null && hasPermissions()) locations.removeUpdates(locationListener);
        if (web != null) web.destroy();
        if (db != null) db.close();
        super.onDestroy();
    }
}
