package id.fidi.wifiscanner;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;
import java.io.IOException;
import java.io.Writer;

/** Reconstructed SQLite layer based on schema strings recovered from v5.2.0 DEX. */
public final class ScanDb extends SQLiteOpenHelper {
    private static final String DB_NAME = "fidi_wifi_survey.db";
    private static final int DB_VERSION = 7;

    public ScanDb(Context context) { super(context, DB_NAME, null, DB_VERSION); }

    @Override public void onConfigure(SQLiteDatabase db) {
        super.onConfigure(db);
        db.setForeignKeyConstraintsEnabled(true);
    }

    @Override public void onCreate(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE observations(" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT," +
                "ssid TEXT,bssid TEXT,rssi INTEGER,frequency INTEGER,capabilities TEXT," +
                "latitude REAL,longitude REAL,accuracy REAL,observed_at INTEGER NOT NULL," +
                "scan_fresh INTEGER NOT NULL DEFAULT 0,radio_age_ms INTEGER NOT NULL DEFAULT -1)");
        db.execSQL("CREATE INDEX IF NOT EXISTS idx_observations_bssid ON observations(bssid)");
        db.execSQL("CREATE INDEX IF NOT EXISTS idx_observations_time ON observations(observed_at)");
        createGeoAtlasTables(db);
        createSensorTable(db);
        createAnchorTables(db);
        createOrbitalAndFusionTables(db);
        createGeoAtlasRegistryTables(db);
        createOnlineIntelligenceTables(db);
    }

    @Override public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        // Additive migration only: preserve all legacy observations and never drop tables.
        if (tableExists(db, "observations")) {
            ensureColumn(db, "scan_fresh", "INTEGER NOT NULL DEFAULT 0");
            ensureColumn(db, "radio_age_ms", "INTEGER NOT NULL DEFAULT -1");
            db.execSQL("CREATE INDEX IF NOT EXISTS idx_observations_bssid ON observations(bssid)");
            db.execSQL("CREATE INDEX IF NOT EXISTS idx_observations_time ON observations(observed_at)");
        }
        createGeoAtlasTables(db);
        createSensorTable(db);
        createAnchorTables(db);
        createOrbitalAndFusionTables(db);
        createGeoAtlasRegistryTables(db);
        createOnlineIntelligenceTables(db);
    }

    private boolean tableExists(SQLiteDatabase db, String table) {
        try (Cursor c = db.rawQuery("SELECT 1 FROM sqlite_master WHERE type='table' AND name=?", new String[]{table})) {
            return c.moveToFirst();
        }
    }

    private void createGeoAtlasTables(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE IF NOT EXISTS spatial_objects (" +
                "object_id TEXT PRIMARY KEY, object_type TEXT NOT NULL, geometry_type TEXT, " +
                "geometry_json TEXT, crs TEXT NOT NULL DEFAULT 'EPSG:4326', source_ref TEXT, " +
                "acquired_at TEXT, processed_at TEXT, method_id TEXT, method_version TEXT, " +
                "status TEXT NOT NULL DEFAULT 'observed', confidence REAL, uncertainty_json TEXT, " +
                "provenance_json TEXT, quality_flags TEXT)");
        db.execSQL("CREATE INDEX IF NOT EXISTS idx_spatial_objects_type ON spatial_objects(object_type)");
        db.execSQL("CREATE INDEX IF NOT EXISTS idx_spatial_objects_status ON spatial_objects(status)");
        db.execSQL("CREATE TABLE IF NOT EXISTS processing_runs (" +
                "run_id TEXT PRIMARY KEY, algorithm_id TEXT NOT NULL, algorithm_version TEXT, " +
                "parameters_json TEXT, input_refs_json TEXT, output_refs_json TEXT, " +
                "started_at TEXT, completed_at TEXT, result_status TEXT, warnings_json TEXT)");
    }


    private void createSensorTable(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE IF NOT EXISTS sensor_readings (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT," +
                "sensor_type INTEGER NOT NULL, sensor_type_name TEXT NOT NULL," +
                "sensor_name TEXT, vendor TEXT, observed_at INTEGER NOT NULL," +
                "elapsed_realtime_ns INTEGER NOT NULL, accuracy INTEGER NOT NULL DEFAULT -1," +
                "values_json TEXT NOT NULL)");
        db.execSQL("CREATE INDEX IF NOT EXISTS idx_sensor_readings_type_time " +
                "ON sensor_readings(sensor_type, observed_at)");
    }

    public long insertSensorReading(int sensorType, String sensorTypeName,
                                    String sensorName, String vendor,
                                    long observedAt, long elapsedRealtimeNs,
                                    int accuracy, float[] values) {
        org.json.JSONArray array = new org.json.JSONArray();
        if (values != null) for (float value : values) array.put(value);
        ContentValues row = new ContentValues();
        row.put("sensor_type", sensorType);
        row.put("sensor_type_name", sensorTypeName);
        row.put("sensor_name", sensorName);
        row.put("vendor", vendor);
        row.put("observed_at", observedAt);
        row.put("elapsed_realtime_ns", elapsedRealtimeNs);
        row.put("accuracy", accuracy);
        row.put("values_json", array.toString());
        return getWritableDatabase().insertOrThrow("sensor_readings", null, row);
    }


    private void createAnchorTables(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE IF NOT EXISTS anchors (" +
                "anchor_id TEXT PRIMARY KEY, anchor_type TEXT NOT NULL, anchor_role TEXT NOT NULL," +
                "identity_value TEXT, display_name TEXT, mobility_state TEXT NOT NULL DEFAULT 'UNKNOWN'," +
                "first_seen_at INTEGER NOT NULL, last_seen_at INTEGER NOT NULL," +
                "status TEXT NOT NULL DEFAULT 'ACTIVE', source_ref TEXT, provenance_json TEXT)");
        db.execSQL("CREATE INDEX IF NOT EXISTS idx_anchors_type_role ON anchors(anchor_type, anchor_role)");
        db.execSQL("CREATE INDEX IF NOT EXISTS idx_anchors_last_seen ON anchors(last_seen_at)");
        db.execSQL("CREATE TABLE IF NOT EXISTS anchor_observations (" +
                "observation_id INTEGER PRIMARY KEY AUTOINCREMENT, anchor_id TEXT NOT NULL," +
                "observer_anchor_id TEXT, observed_at INTEGER NOT NULL," +
                "observer_latitude REAL, observer_longitude REAL, observer_accuracy REAL," +
                "rssi INTEGER, frequency INTEGER, capabilities TEXT," +
                "scan_fresh INTEGER NOT NULL DEFAULT 0, radio_age_ms INTEGER NOT NULL DEFAULT -1," +
                "source_ref TEXT, FOREIGN KEY(anchor_id) REFERENCES anchors(anchor_id))");
        db.execSQL("CREATE INDEX IF NOT EXISTS idx_anchor_obs_anchor_time " +
                "ON anchor_observations(anchor_id, observed_at)");
    }

    public void upsertAnchor(String anchorId, String anchorType, String anchorRole,
                             String identityValue, String displayName, String mobilityState,
                             long observedAt, String sourceRef, String provenanceJson) {
        ContentValues row = new ContentValues();
        row.put("anchor_id", anchorId);
        row.put("anchor_type", anchorType);
        row.put("anchor_role", anchorRole);
        row.put("identity_value", identityValue);
        row.put("display_name", displayName);
        row.put("mobility_state", mobilityState);
        row.put("last_seen_at", observedAt);
        row.put("status", "ACTIVE");
        row.put("source_ref", sourceRef);
        row.put("provenance_json", provenanceJson);
        SQLiteDatabase database = getWritableDatabase();
        database.beginTransaction();
        try {
            try (Cursor cursor = database.rawQuery("SELECT first_seen_at FROM anchors WHERE anchor_id=?",
                    new String[]{anchorId})) {
                row.put("first_seen_at", cursor.moveToFirst() ? cursor.getLong(0) : observedAt);
            }
            int updated = database.update("anchors", row, "anchor_id=?", new String[]{anchorId});
            if (updated == 0) database.insertOrThrow("anchors", null, row);
            database.setTransactionSuccessful();
        } finally {
            database.endTransaction();
        }
    }

    public long insertAnchorObservation(String anchorId, String observerAnchorId,
                                        long observedAt, Double observerLatitude,
                                        Double observerLongitude, Double observerAccuracy,
                                        Integer rssi, Integer frequency, String capabilities,
                                        boolean fresh, long radioAgeMs, String sourceRef) {
        ContentValues row = new ContentValues();
        row.put("anchor_id", anchorId);
        row.put("observer_anchor_id", observerAnchorId);
        row.put("observed_at", observedAt);
        if (observerLatitude != null) row.put("observer_latitude", observerLatitude);
        if (observerLongitude != null) row.put("observer_longitude", observerLongitude);
        if (observerAccuracy != null) row.put("observer_accuracy", observerAccuracy);
        if (rssi != null) row.put("rssi", rssi);
        if (frequency != null) row.put("frequency", frequency);
        row.put("capabilities", capabilities);
        row.put("scan_fresh", fresh ? 1 : 0);
        row.put("radio_age_ms", radioAgeMs);
        row.put("source_ref", sourceRef);
        return getWritableDatabase().insertOrThrow("anchor_observations", null, row);
    }

    /** Additive B06/B07 persistence. Existing survey rows and tables are preserved. */
    private void createOrbitalAndFusionTables(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE IF NOT EXISTS orbital_catalog (" +
                "object_id TEXT PRIMARY KEY, name TEXT NOT NULL, norad_id TEXT NOT NULL," +
                "object_type TEXT NOT NULL, source_id TEXT NOT NULL, source_uri TEXT NOT NULL," +
                "epoch_utc TEXT NOT NULL, tle_line1 TEXT, tle_line2 TEXT, license TEXT," +
                "retrieved_at TEXT NOT NULL, record_status TEXT NOT NULL DEFAULT 'CATALOG_ONLY', provenance_json TEXT NOT NULL)");
        db.execSQL("CREATE INDEX IF NOT EXISTS idx_orbital_norad ON orbital_catalog(norad_id)");
        db.execSQL("CREATE INDEX IF NOT EXISTS idx_orbital_epoch ON orbital_catalog(epoch_utc)");
        db.execSQL("CREATE TABLE IF NOT EXISTS fusion_evaluations (" +
                "evaluation_id TEXT PRIMARY KEY, evaluated_at INTEGER NOT NULL, algorithm_id TEXT NOT NULL," +
                "algorithm_version TEXT NOT NULL, evidence_count INTEGER NOT NULL, evidence_quality REAL NOT NULL," +
                "result_status TEXT NOT NULL, evidence_refs_json TEXT NOT NULL, warnings_json TEXT NOT NULL)");
        db.execSQL("CREATE INDEX IF NOT EXISTS idx_fusion_evaluated_at ON fusion_evaluations(evaluated_at)");
    }

    public long insertFusionEvaluation(String evaluationId, long evaluatedAt, String algorithmId,
            String algorithmVersion, int evidenceCount, double evidenceQuality, String resultStatus,
            String evidenceRefsJson, String warningsJson) {
        ContentValues v = new ContentValues();
        v.put("evaluation_id", evaluationId); v.put("evaluated_at", evaluatedAt);
        v.put("algorithm_id", algorithmId); v.put("algorithm_version", algorithmVersion);
        v.put("evidence_count", evidenceCount); v.put("evidence_quality", evidenceQuality);
        v.put("result_status", resultStatus); v.put("evidence_refs_json", evidenceRefsJson);
        v.put("warnings_json", warningsJson);
        return getWritableDatabase().insertOrThrow("fusion_evaluations", null, v);
    }



    /** Read-only evidence inspector feed; never upgrades evidence into object identity. */
    public org.json.JSONArray getRecentFusionEvaluations(int limit) {
        int safeLimit = Math.max(1, Math.min(limit, 100));
        org.json.JSONArray out = new org.json.JSONArray();
        String sql = "SELECT evaluation_id,evaluated_at,algorithm_id,algorithm_version," +
                "evidence_count,evidence_quality,result_status,evidence_refs_json,warnings_json " +
                "FROM fusion_evaluations ORDER BY evaluated_at DESC LIMIT ?";
        try (Cursor c = getReadableDatabase().rawQuery(sql, new String[]{String.valueOf(safeLimit)})) {
            while (c.moveToNext()) {
                org.json.JSONObject row = new org.json.JSONObject();
                row.put("evaluationId", c.getString(0));
                row.put("evaluatedAt", c.getLong(1));
                row.put("algorithmId", c.getString(2));
                row.put("algorithmVersion", c.getString(3));
                row.put("evidenceCount", c.getInt(4));
                row.put("evidenceQuality", c.getDouble(5));
                row.put("resultStatus", c.getString(6));
                org.json.JSONArray evidenceRefs = new org.json.JSONArray(c.getString(7));
                row.put("evidenceRefs", evidenceRefs);
                row.put("sourceRecords", getEvidenceSourceRecords(evidenceRefs));
                row.put("warnings", new org.json.JSONArray(c.getString(8)));
                out.put(row);
            }
        } catch (Exception ignored) { }
        return out;
    }

    /** Resolve only durable source row IDs already embedded in evidence references. */
    private org.json.JSONArray getEvidenceSourceRecords(org.json.JSONArray evidenceRefs) {
        org.json.JSONArray records = new org.json.JSONArray();
        if (evidenceRefs == null) return records;
        for (int i = 0; i < evidenceRefs.length(); i++) {
            org.json.JSONObject ref = evidenceRefs.optJSONObject(i);
            if (ref == null) continue;
            String sourceRef = ref.optString("sourceRef", "");
            if (sourceRef.startsWith("sensor-reading:")) {
                String idText = sourceRef.substring("sensor-reading:".length()).trim();
                try {
                    long id = Long.parseLong(idText);
                    try (Cursor c = getReadableDatabase().rawQuery(
                            "SELECT id,sensor_type_name,sensor_name,vendor,observed_at,accuracy,values_json " +
                            "FROM sensor_readings WHERE id=?", new String[]{String.valueOf(id)})) {
                        if (c.moveToFirst()) {
                            org.json.JSONObject item = new org.json.JSONObject();
                            item.put("recordType", "SENSOR"); item.put("recordId", id);
                            item.put("sensorType", c.getString(1)); item.put("sensorName", c.getString(2));
                            item.put("vendor", c.getString(3)); item.put("observedAt", c.getLong(4));
                            item.put("accuracy", c.getInt(5)); item.put("values", new org.json.JSONArray(c.getString(6)));
                            item.put("coordinateRole", "NO_COORDINATE_IN_RECORD"); records.put(item);
                        }
                    }
                } catch (Exception ignored) { }
            }
            int marker = sourceRef.indexOf("|records=");
            if (marker >= 0) {
                String[] ids = sourceRef.substring(marker + 9).split(",");
                for (String token : ids) {
                    String prefix = "anchor_observations:";
                    if (!token.startsWith(prefix)) continue;
                    try {
                        long id = Long.parseLong(token.substring(prefix.length()));
                        try (Cursor c = getReadableDatabase().rawQuery(
                                "SELECT o.observation_id,o.anchor_id,a.anchor_type,a.display_name,a.identity_value," +
                                "o.observed_at,o.rssi,o.frequency,o.capabilities,o.scan_fresh,o.radio_age_ms," +
                                "o.observer_latitude,o.observer_longitude,o.observer_accuracy " +
                                "FROM anchor_observations o LEFT JOIN anchors a ON a.anchor_id=o.anchor_id " +
                                "WHERE o.observation_id=?", new String[]{String.valueOf(id)})) {
                            if (c.moveToFirst()) {
                                org.json.JSONObject item = new org.json.JSONObject();
                                item.put("recordType", "ANCHOR_OBSERVATION"); item.put("recordId", id);
                                item.put("anchorId", c.getString(1)); item.put("anchorType", c.getString(2));
                                item.put("displayName", c.getString(3)); item.put("identity", c.getString(4));
                                item.put("observedAt", c.getLong(5));
                                if (!c.isNull(6)) item.put("rssiDbm", c.getInt(6));
                                if (!c.isNull(7)) item.put("frequencyMhz", c.getInt(7));
                                item.put("metadata", c.getString(8)); item.put("fresh", c.getInt(9) == 1);
                                item.put("radioAgeMs", c.getLong(10));
                                if (!c.isNull(11) && !c.isNull(12)) {
                                    item.put("observerLatitude", c.getDouble(11));
                                    item.put("observerLongitude", c.getDouble(12));
                                    if (!c.isNull(13)) item.put("observerAccuracyM", c.getDouble(13));
                                }
                                item.put("coordinateRole", "OBSERVER_POSITION_NOT_TRANSMITTER_POSITION");
                                records.put(item);
                            }
                        }
                    } catch (Exception ignored) { }
                }
            }
        }
        return records;
    }

    /** B08/B09/B10 additive registries. No legacy table is dropped or rebuilt. */
    private void createGeoAtlasRegistryTables(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE IF NOT EXISTS thematic_layers (" +
                "layer_id TEXT PRIMARY KEY, title TEXT NOT NULL, layer_type TEXT NOT NULL, " +
                "visible INTEGER NOT NULL DEFAULT 1, enabled INTEGER NOT NULL DEFAULT 1, " +
                "min_time INTEGER, max_time INTEGER, style_json TEXT, source_ref TEXT, " +
                "updated_at INTEGER NOT NULL, provenance_json TEXT)");
        db.execSQL("CREATE INDEX IF NOT EXISTS idx_thematic_layers_enabled ON thematic_layers(enabled, visible)");
        db.execSQL("CREATE TABLE IF NOT EXISTS areas_of_interest (" +
                "aoi_id TEXT PRIMARY KEY, name TEXT NOT NULL, min_lat REAL NOT NULL, min_lon REAL NOT NULL, " +
                "max_lat REAL NOT NULL, max_lon REAL NOT NULL, created_at INTEGER NOT NULL, " +
                "source_ref TEXT, provenance_json TEXT)");
    }

    private void createOnlineIntelligenceTables(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE IF NOT EXISTS online_sources (" +
                "source_id TEXT PRIMARY KEY, title TEXT NOT NULL, endpoint TEXT NOT NULL, " +
                "license_ref TEXT NOT NULL, schema_version TEXT NOT NULL, attribution TEXT, " +
                "freshness_threshold_ms INTEGER NOT NULL, cache_ttl_ms INTEGER NOT NULL, " +
                "enabled INTEGER NOT NULL DEFAULT 0, updated_at INTEGER NOT NULL, provenance_json TEXT)");
        db.execSQL("CREATE TABLE IF NOT EXISTS online_cache (" +
                "cache_key TEXT PRIMARY KEY, source_id TEXT NOT NULL, payload TEXT NOT NULL, " +
                "content_type TEXT, retrieved_at INTEGER NOT NULL, expires_at INTEGER NOT NULL, " +
                "http_status INTEGER, response_ref TEXT, FOREIGN KEY(source_id) REFERENCES online_sources(source_id))");
        db.execSQL("CREATE INDEX IF NOT EXISTS idx_online_cache_expiry ON online_cache(source_id, expires_at)");
    }

    private void ensureColumn(SQLiteDatabase db, String name, String declaration) {
        boolean exists = false;
        try (Cursor c = db.rawQuery("PRAGMA table_info(observations)", null)) {
            int nameCol = c.getColumnIndex("name");
            while (c.moveToNext()) if (name.equalsIgnoreCase(c.getString(nameCol))) { exists = true; break; }
        }
        if (!exists) db.execSQL("ALTER TABLE observations ADD COLUMN " + name + " " + declaration);
    }


    public int writeObservationsCsv(Writer writer) throws IOException {
        int exported = 0;
        writer.write("id,ssid,bssid,rssi,frequency,capabilities,latitude,longitude,accuracy,observed_at,scan_fresh,radio_age_ms\r\n");
        try (Cursor cursor = getReadableDatabase().rawQuery(
                "SELECT id,ssid,bssid,rssi,frequency,capabilities,latitude,longitude,accuracy,observed_at,scan_fresh,radio_age_ms " +
                "FROM observations ORDER BY observed_at ASC,id ASC", null)) {
            while (cursor.moveToNext()) {
                for (int i = 0; i < cursor.getColumnCount(); i++) {
                    if (i > 0) writer.write(",");
                    writer.write(CsvEscaper.escape(cursor.isNull(i) ? null : cursor.getString(i)));
                }
                writer.write("\r\n");
                exported++;
            }
        }
        writer.flush();
        return exported;
    }

    public long insert(String ssid, String bssid, int rssi, int frequency, String capabilities,
                       double lat, double lon, float accuracy, long observedAt,
                       boolean fresh, long radioAgeMs) {
        ContentValues v = new ContentValues();
        v.put("ssid", ssid); v.put("bssid", bssid); v.put("rssi", rssi);
        v.put("frequency", frequency); v.put("capabilities", capabilities);
        v.put("latitude", lat); v.put("longitude", lon); v.put("accuracy", accuracy);
        v.put("observed_at", observedAt); v.put("scan_fresh", fresh ? 1 : 0);
        v.put("radio_age_ms", radioAgeMs);
        return getWritableDatabase().insertOrThrow("observations", null, v);
    }
}
