package id.fidi.wifiscanner;

import android.content.Context;
import android.content.SharedPreferences;

import java.util.Locale;
import java.util.UUID;

/**
 * B03 local anchor registry. AP identity and observer-location observations
 * are stored separately; observer coordinates are never written as AP coordinates.
 */
public final class AnchorRegistry {
    private static final String PREFS = "fidi_anchor_registry";
    private static final String KEY_OBSERVER_ID = "observer_installation_id";
    private final ScanDb db;
    private final String observerAnchorId;

    public AnchorRegistry(Context context, ScanDb db) {
        this.db = db;
        SharedPreferences prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        String installationId = prefs.getString(KEY_OBSERVER_ID, null);
        if (installationId == null || installationId.trim().isEmpty()) {
            installationId = UUID.randomUUID().toString();
            prefs.edit().putString(KEY_OBSERVER_ID, installationId).apply();
        }
        observerAnchorId = "EDGE:" + installationId;
    }

    public String getObserverAnchorId() {
        return observerAnchorId;
    }

    public void registerObserver(long observedAt) {
        db.upsertAnchor(observerAnchorId, "EDGE_NODE", "CHILD",
                observerAnchorId, "Android edge observer", "MOBILE",
                observedAt, "local_installation_identity",
                "{\"identity\":\"app_generated_uuid\",\"position_role\":\"observer\"}");
    }

    public long recordWifiObservation(String ssid, String bssid, int rssi,
                                         int frequency, String capabilities,
                                         Double observerLatitude, Double observerLongitude,
                                         Double observerAccuracy, long observedAt,
                                         boolean fresh, long radioAgeMs) {
        if (!isUsableBssid(bssid)) return -1L;
        String normalized = bssid.toUpperCase(Locale.US);
        String anchorId = "WIFI:" + normalized;
        String name = ssid == null || ssid.trim().isEmpty() ? "Hidden SSID" : ssid;
        db.upsertAnchor(anchorId, "WIFI_AP", "REFERENCE", normalized, name,
                "UNKNOWN", observedAt, "android.wifi.scan",
                "{\"source\":\"Android WifiManager\",\"physical_position\":\"NOT_ESTABLISHED\"}");
        return db.insertAnchorObservation(anchorId, observerAnchorId, observedAt,
                observerLatitude, observerLongitude, observerAccuracy,
                rssi, frequency, capabilities, fresh, radioAgeMs, "android.wifi.scan");
    }

    public long recordCellObservation(String anchorId, String technology, String identity,
                                      int dbm, String metadata,
                                      Double observerLatitude, Double observerLongitude,
                                      Double observerAccuracy, long observedAt, long radioAgeMs) {
        db.upsertAnchor(anchorId, "CELL_SECTOR", "PARENT", identity,
                technology + " cellular sector", "FIXED", observedAt,
                "android.telephony",
                "{\"source\":\"Android TelephonyManager\",\"physical_position\":\"NOT_ESTABLISHED\"}");
        Integer signal = dbm == Integer.MIN_VALUE || dbm >= 0 ? null : dbm;
        return db.insertAnchorObservation(anchorId, observerAnchorId, observedAt,
                observerLatitude, observerLongitude, observerAccuracy,
                signal, null, metadata, radioAgeMs >= 0 && radioAgeMs < 60_000L,
                radioAgeMs, "android.telephony");
    }

    private boolean isUsableBssid(String value) {
        if (value == null || !value.matches("(?i)([0-9a-f]{2}:){5}[0-9a-f]{2}")) return false;
        return !"02:00:00:00:00:00".equalsIgnoreCase(value)
                && !"00:00:00:00:00:00".equalsIgnoreCase(value);
    }
}
