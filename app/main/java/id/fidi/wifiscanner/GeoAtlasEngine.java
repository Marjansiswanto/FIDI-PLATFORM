package id.fidi.wifiscanner;

import android.content.ContentValues;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import org.json.JSONObject;

/** B09 GeoAtlas registry: thematic layers, AOI bounds and provenance-aware spatial objects. */
public final class GeoAtlasEngine {
    private final ScanDb db;

    public GeoAtlasEngine(ScanDb db) { this.db = db; }

    public static final class Aoi {
        public final String id, name;
        public final double minLat, minLon, maxLat, maxLon;
        public Aoi(String id, String name, double minLat, double minLon, double maxLat, double maxLon) {
            this.id = required(id); this.name = required(name);
            if (!validLat(minLat) || !validLat(maxLat) || !validLon(minLon) || !validLon(maxLon)
                    || minLat >= maxLat || minLon >= maxLon) throw new IllegalArgumentException("AOI bounds tidak valid");
            this.minLat=minLat; this.minLon=minLon; this.maxLat=maxLat; this.maxLon=maxLon;
        }
        public boolean contains(double lat, double lon) {
            return validLat(lat) && validLon(lon) && lat >= minLat && lat <= maxLat && lon >= minLon && lon <= maxLon;
        }
    }

    public void saveAoi(Aoi aoi, long createdAt, String sourceRef, String provenanceJson) {
        ContentValues v = new ContentValues(); v.put("aoi_id",aoi.id); v.put("name",aoi.name);
        v.put("min_lat",aoi.minLat); v.put("min_lon",aoi.minLon); v.put("max_lat",aoi.maxLat); v.put("max_lon",aoi.maxLon);
        v.put("created_at",createdAt); v.put("source_ref",sourceRef); v.put("provenance_json",provenanceJson);
        db.getWritableDatabase().insertWithOnConflict("areas_of_interest",null,v,SQLiteDatabase.CONFLICT_REPLACE);
    }

    public void upsertLayer(String id, String title, String type, boolean visible, boolean enabled,
                            Long minTime, Long maxTime, String styleJson, String sourceRef,
                            long updatedAt, String provenanceJson) {
        required(id); required(title); required(type);
        if (minTime != null && maxTime != null && minTime > maxTime) throw new IllegalArgumentException("Rentang waktu layer terbalik");
        ContentValues v = new ContentValues(); v.put("layer_id",id); v.put("title",title); v.put("layer_type",type);
        v.put("visible",visible?1:0); v.put("enabled",enabled?1:0);
        if(minTime!=null)v.put("min_time",minTime); if(maxTime!=null)v.put("max_time",maxTime);
        v.put("style_json",styleJson); v.put("source_ref",sourceRef); v.put("updated_at",updatedAt); v.put("provenance_json",provenanceJson);
        db.getWritableDatabase().insertWithOnConflict("thematic_layers",null,v,SQLiteDatabase.CONFLICT_REPLACE);
    }

    /** Stores a geometry only with explicit CRS, method, provenance and uncertainty metadata. */
    public void storeSpatialObject(String id, String type, String geometryType, String geometryJson,
                                   String crs, String sourceRef, String acquiredAt, String methodId,
                                   String methodVersion, String status, Double confidence,
                                   String uncertaintyJson, String provenanceJson, String qualityFlags) {
        required(id); required(type); required(crs); required(sourceRef); required(provenanceJson);
        if (geometryJson != null) {
            try { new JSONObject(geometryJson); } catch (Exception e) { throw new IllegalArgumentException("geometry_json harus JSON valid",e); }
        }
        if (confidence != null && (!Double.isFinite(confidence) || confidence < 0 || confidence > 1))
            throw new IllegalArgumentException("confidence harus 0..1");
        ContentValues v = new ContentValues(); v.put("object_id",id); v.put("object_type",type); v.put("geometry_type",geometryType);
        v.put("geometry_json",geometryJson); v.put("crs",crs); v.put("source_ref",sourceRef); v.put("acquired_at",acquiredAt);
        v.put("processed_at",Long.toString(System.currentTimeMillis())); v.put("method_id",methodId); v.put("method_version",methodVersion);
        v.put("status",status==null?"OBSERVED":status); if(confidence!=null)v.put("confidence",confidence);
        v.put("uncertainty_json",uncertaintyJson); v.put("provenance_json",provenanceJson); v.put("quality_flags",qualityFlags);
        db.getWritableDatabase().insertWithOnConflict("spatial_objects",null,v,SQLiteDatabase.CONFLICT_REPLACE);
    }

    public int countVisibleLayers() {
        try (Cursor c=db.getReadableDatabase().rawQuery("SELECT COUNT(*) FROM thematic_layers WHERE enabled=1 AND visible=1",null)) {
            return c.moveToFirst()?c.getInt(0):0;
        }
    }
    private static String required(String s){if(s==null||s.trim().isEmpty())throw new IllegalArgumentException("Field wajib kosong");return s.trim();}
    private static boolean validLat(double v){return Double.isFinite(v)&&v>=-90&&v<=90;}
    private static boolean validLon(double v){return Double.isFinite(v)&&v>=-180&&v<=180;}
}
