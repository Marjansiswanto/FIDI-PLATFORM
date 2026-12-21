package id.fidi.wifiscanner;

import android.content.ContentValues;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import org.json.JSONArray;
import org.json.JSONObject;

/** B10 controlled HTTPS source adapter with attribution, licensing, bounded fetch and explicit cache freshness. */
public final class OnlineIntelligence {
    private static final int MAX_RESPONSE_BYTES = 2 * 1024 * 1024;
    private final ScanDb db;
    public OnlineIntelligence(ScanDb db) { this.db=db; }

    public static final class Source {
        public final String id,title,endpoint,licenseRef,schemaVersion,attribution;
        public final long freshnessThresholdMs,cacheTtlMs;
        public Source(String id,String title,String endpoint,String licenseRef,String schemaVersion,String attribution,
                      long freshnessThresholdMs,long cacheTtlMs) {
            this.id=req(id);this.title=req(title);this.endpoint=req(endpoint);this.licenseRef=req(licenseRef);
            this.schemaVersion=req(schemaVersion);this.attribution=req(attribution);
            if(!this.endpoint.startsWith("https://") || this.endpoint.length()>2048 || this.endpoint.contains("@"))
                throw new IllegalArgumentException("Endpoint wajib HTTPS tanpa user-info");
            if(freshnessThresholdMs<=0||cacheTtlMs<=0)throw new IllegalArgumentException("TTL/freshness harus positif");
            this.freshnessThresholdMs=freshnessThresholdMs;this.cacheTtlMs=cacheTtlMs;
        }
    }
    public static final class FetchResult {
        public final String status,payload; public final long retrievedAt; public final boolean fromCache;
        FetchResult(String s,String p,long t,boolean c){status=s;payload=p;retrievedAt=t;fromCache=c;}
    }

    public void register(Source source,long now) {
        ContentValues v=new ContentValues();v.put("source_id",source.id);v.put("title",source.title);v.put("endpoint",source.endpoint);
        v.put("license_ref",source.licenseRef);v.put("schema_version",source.schemaVersion);v.put("attribution",source.attribution);
        v.put("freshness_threshold_ms",source.freshnessThresholdMs);v.put("cache_ttl_ms",source.cacheTtlMs);
        v.put("enabled",1);v.put("updated_at",now);v.put("provenance_json","{\"registration\":\"operator_configured\"}");
        db.getWritableDatabase().insertWithOnConflict("online_sources",null,v,SQLiteDatabase.CONFLICT_REPLACE);
    }

    /** Fetches only an explicitly registered source. Redirects are disabled; responses are size/time bounded. */
    public FetchResult fetch(String sourceId,String cacheKey,long now) {
        req(sourceId); req(cacheKey);
        if (cacheKey.length() > 256) throw new IllegalArgumentException("cacheKey terlalu panjang");
        SQLiteDatabase sql=db.getWritableDatabase();
        SourceRow source=loadSource(sql,sourceId);
        if(source==null)return new FetchResult("SOURCE_NOT_REGISTERED",null,0,false);
        String stalePayload=null; long staleRetrievedAt=0;
        try(Cursor c=sql.rawQuery("SELECT payload,retrieved_at,expires_at FROM online_cache WHERE cache_key=? AND source_id=?",
                new String[]{cacheKey,sourceId})) {
            if(c.moveToFirst()) {
                if(c.getLong(2)>now) return new FetchResult("CACHED",c.getString(0),c.getLong(1),true);
                stalePayload=c.getString(0); staleRetrievedAt=c.getLong(1);
            }
        }
        HttpURLConnection connection=null;
        try {
            connection=(HttpURLConnection)new URL(source.endpoint).openConnection();
            connection.setRequestMethod("GET");connection.setConnectTimeout(8000);connection.setReadTimeout(12000);
            connection.setInstanceFollowRedirects(false);connection.setRequestProperty("Accept","application/json");
            connection.setRequestProperty("User-Agent","FIDI-SCIE/5.4 (source-attributed-client)");
            int status=connection.getResponseCode();
            if(status<200||status>=300) return stalePayload!=null
                    ? new FetchResult("STALE_CACHE_HTTP_"+status,stalePayload,staleRetrievedAt,true)
                    : new FetchResult("HTTP_UNAVAILABLE_"+status,null,0,false);
            String contentType=connection.getContentType();
            if(contentType==null || !contentType.toLowerCase(java.util.Locale.ROOT).contains("json"))
                return stalePayload!=null ? new FetchResult("STALE_CACHE_INVALID_CONTENT_TYPE",stalePayload,staleRetrievedAt,true)
                        : new FetchResult("INVALID_CONTENT_TYPE",null,0,false);
            try(InputStream in=connection.getInputStream();ByteArrayOutputStream out=new ByteArrayOutputStream()) {
                byte[] buffer=new byte[8192];int n,total=0;
                while((n=in.read(buffer))!=-1){total+=n;if(total>MAX_RESPONSE_BYTES)return new FetchResult("RESPONSE_TOO_LARGE",null,0,false);out.write(buffer,0,n);}
                String payload=new String(out.toByteArray(),StandardCharsets.UTF_8);
                try {
                    String trimmed=payload.trim();
                    if (trimmed.startsWith("{")) new JSONObject(trimmed);
                    else if (trimmed.startsWith("[")) new JSONArray(trimmed);
                    else throw new IllegalArgumentException("JSON root wajib object/array");
                } catch(Exception invalidJson) {
                    return stalePayload!=null ? new FetchResult("STALE_CACHE_INVALID_JSON",stalePayload,staleRetrievedAt,true)
                            : new FetchResult("INVALID_JSON",null,0,false);
                }
                if (source.cacheTtlMs > Long.MAX_VALUE-now) return new FetchResult("CACHE_EXPIRY_OVERFLOW",null,0,false);
                long expires=now+source.cacheTtlMs;
                ContentValues v=new ContentValues();v.put("cache_key",cacheKey);v.put("source_id",sourceId);v.put("payload",payload);
                v.put("content_type",contentType);v.put("retrieved_at",now);v.put("expires_at",expires);v.put("http_status",status);
                v.put("response_ref",source.endpoint);
                sql.insertWithOnConflict("online_cache",null,v,SQLiteDatabase.CONFLICT_REPLACE);
                return new FetchResult("LIVE_RETRIEVED",payload,now,false);
            }
        } catch(Exception e) { return stalePayload!=null
                ? new FetchResult("STALE_CACHE_NETWORK_UNAVAILABLE",stalePayload,staleRetrievedAt,true)
                : new FetchResult("NETWORK_UNAVAILABLE",null,0,false); }
        finally { if(connection!=null)connection.disconnect(); }
    }

    public String freshnessState(long retrievedAt,long now,long thresholdMs) {
        if(retrievedAt<=0||now<retrievedAt)return "UNKNOWN";
        return now-retrievedAt<=thresholdMs?"FRESH":"STALE";
    }
    private SourceRow loadSource(SQLiteDatabase sql,String id) {
        try(Cursor c=sql.rawQuery("SELECT endpoint,cache_ttl_ms FROM online_sources WHERE source_id=? AND enabled=1",new String[]{id})) {
            return c.moveToFirst()?new SourceRow(c.getString(0),c.getLong(1)):null;
        }
    }
    private static final class SourceRow {final String endpoint;final long cacheTtlMs;SourceRow(String e,long t){endpoint=e;cacheTtlMs=t;}}
    private static String req(String s){if(s==null||s.trim().isEmpty())throw new IllegalArgumentException("Field sumber wajib kosong");return s.trim();}
}
