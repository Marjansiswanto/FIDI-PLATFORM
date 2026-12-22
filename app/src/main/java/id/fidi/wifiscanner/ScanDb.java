package id.fidi.wifiscanner;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

/** Reconstructed SQLite layer based on schema strings recovered from v5.2.0 DEX. */
public final class ScanDb extends SQLiteOpenHelper {
    private static final String DB_NAME = "fidi_wifi_survey.db";
    private static final int DB_VERSION = 3;

    public ScanDb(Context context) { super(context, DB_NAME, null, DB_VERSION); }

    @Override public void onCreate(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE observations(" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT," +
                "ssid TEXT,bssid TEXT,rssi INTEGER,frequency INTEGER,capabilities TEXT," +
                "latitude REAL,longitude REAL,accuracy REAL,observed_at INTEGER NOT NULL," +
                "scan_fresh INTEGER NOT NULL DEFAULT 0,radio_age_ms INTEGER NOT NULL DEFAULT -1)");
        db.execSQL("CREATE INDEX IF NOT EXISTS idx_observations_bssid ON observations(bssid)");
        db.execSQL("CREATE INDEX IF NOT EXISTS idx_observations_time ON observations(observed_at)");
        createGeoAtlasTables(db);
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

    private void ensureColumn(SQLiteDatabase db, String name, String declaration) {
        boolean exists = false;
        try (Cursor c = db.rawQuery("PRAGMA table_info(observations)", null)) {
            int nameCol = c.getColumnIndex("name");
            while (c.moveToNext()) if (name.equalsIgnoreCase(c.getString(nameCol))) { exists = true; break; }
        }
        if (!exists) db.execSQL("ALTER TABLE observations ADD COLUMN " + name + " " + declaration);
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
