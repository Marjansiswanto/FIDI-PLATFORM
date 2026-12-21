package id.fidi.wifiscanner;

import android.content.ContentValues;
import android.database.sqlite.SQLiteDatabase;
import org.json.JSONObject;

/** B06: provenance-first orbital catalog ingestion. This stores source records; it does not claim live tracking. */
public final class OrbitalIntelligence {
    public static final String STATUS_CATALOG_ONLY = "CATALOG_ONLY";
    private final ScanDb db;

    public OrbitalIntelligence(ScanDb db) { this.db = db; }

    public static final class CatalogRecord {
        public final String objectId, name, noradId, objectType, sourceId, sourceUri;
        public final String epochUtc, tleLine1, tleLine2, license, retrievedAt;
        public CatalogRecord(String objectId, String name, String noradId, String objectType,
                             String sourceId, String sourceUri, String epochUtc,
                             String tleLine1, String tleLine2, String license, String retrievedAt) {
            this.objectId=required(objectId); this.name=required(name); this.noradId=required(noradId);
            this.objectType=required(objectType); this.sourceId=required(sourceId);
            this.sourceUri=required(sourceUri); this.epochUtc=required(epochUtc);
            this.tleLine1=tleLine1; this.tleLine2=tleLine2; this.license=license;
            this.retrievedAt=required(retrievedAt);
            if ((tleLine1 == null) != (tleLine2 == null)) throw new IllegalArgumentException("TLE harus dua baris atau tidak ada");
            if (tleLine1 != null && (!tleLine1.startsWith("1 ") || !tleLine2.startsWith("2 ")))
                throw new IllegalArgumentException("Format TLE tidak valid secara struktural");
        }
        private static String required(String s) { if (s == null || s.trim().isEmpty()) throw new IllegalArgumentException("Field wajib kosong"); return s.trim(); }
    }

    public long ingest(CatalogRecord r) {
        ContentValues v = new ContentValues();
        v.put("object_id", r.objectId); v.put("name", r.name); v.put("norad_id", r.noradId);
        v.put("object_type", r.objectType); v.put("source_id", r.sourceId); v.put("source_uri", r.sourceUri);
        v.put("epoch_utc", r.epochUtc); v.put("tle_line1", r.tleLine1); v.put("tle_line2", r.tleLine2);
        v.put("license", r.license); v.put("retrieved_at", r.retrievedAt);
        v.put("record_status", STATUS_CATALOG_ONLY);
        v.put("provenance_json", new JSONObject().put("sourceId",r.sourceId).put("sourceUri",r.sourceUri)
                .put("retrievedAt",r.retrievedAt).put("license",r.license == null ? JSONObject.NULL : r.license).toString());
        SQLiteDatabase s = db.getWritableDatabase();
        return s.insertWithOnConflict("orbital_catalog", null, v, SQLiteDatabase.CONFLICT_REPLACE);
    }
}
