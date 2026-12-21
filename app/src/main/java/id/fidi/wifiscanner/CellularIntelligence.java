package id.fidi.wifiscanner;

import android.content.Context;
import android.os.Build;
import android.os.SystemClock;
import android.telephony.CellInfo;
import android.telephony.CellInfoCdma;
import android.telephony.CellInfoGsm;
import android.telephony.CellInfoLte;
import android.telephony.CellInfoWcdma;
import android.telephony.CellInfoTdscdma;
import android.telephony.CellSignalStrength;
import android.telephony.TelephonyManager;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.List;
import java.util.Locale;

/**
 * B04 cellular observation adapter.
 * Collects cell identities and radio observations only; it never derives BTS coordinates.
 */
public final class CellularIntelligence {
    private final TelephonyManager telephony;
    private final AnchorRegistry anchors;

    public CellularIntelligence(Context context, AnchorRegistry anchors) {
        this.telephony = (TelephonyManager) context.getSystemService(Context.TELEPHONY_SERVICE);
        this.anchors = anchors;
    }

    public JSONObject scan(Double observerLat, Double observerLon, Double observerAccuracy) {
        JSONObject result = new JSONObject();
        JSONArray observations = new JSONArray();
        try {
            if (telephony == null) {
                result.put("status", "UNAVAILABLE");
                result.put("message", "Telephony service is unavailable");
                result.put("observations", observations);
                return result;
            }
            List<CellInfo> cells = telephony.getAllCellInfo();
            if (cells == null) {
                result.put("status", "NO_DATA");
                result.put("message", "Android returned no cell information");
                result.put("observations", observations);
                return result;
            }
            long now = System.currentTimeMillis();
            long elapsedNow = SystemClock.elapsedRealtimeNanos();
            for (CellInfo cell : cells) {
                if (cell == null) continue;
                CellRecord record = describe(cell);
                if (record == null) continue;
                long ageMs = -1;
                try {
                    if (Build.VERSION.SDK_INT >= 30) {
                        long stampMs = cell.getTimestampMillis();
                        long elapsedNowMs = elapsedNow / 1_000_000L;
                        if (stampMs > 0 && elapsedNowMs >= stampMs) ageMs = elapsedNowMs - stampMs;
                    } else {
                        long stampNs = cell.getTimeStamp();
                        if (stampNs > 0 && elapsedNow >= stampNs) ageMs = (elapsedNow - stampNs) / 1_000_000L;
                    }
                } catch (Exception ignored) { }
                JSONObject item = new JSONObject();
                item.put("technology", record.technology);
                item.put("identity", record.identity);
                item.put("registered", cell.isRegistered());
                item.put("dbm", record.dbm == Integer.MIN_VALUE || record.dbm >= 0 ? JSONObject.NULL : record.dbm);
                item.put("radioAgeMs", ageMs);
                item.put("metadata", record.metadata);
                observations.put(item);

                String anchorId = "CELL:" + record.identity;
                long observationId = anchors.recordCellObservation(anchorId, record.technology, record.identity,
                        record.dbm, record.metadata, observerLat, observerLon,
                        observerAccuracy, now, ageMs);
                item.put("observationId", observationId);
            }
            result.put("status", observations.length() > 0 ? "OK" : "NO_SUPPORTED_CELLS");
            result.put("count", observations.length());
            result.put("freshness_semantics", "Android CellInfo cache; getAllCellInfo does not force a radio refresh on Android Q and later");
            result.put("observations", observations);
        } catch (SecurityException e) {
            try {
                result.put("status", "PERMISSION_REQUIRED");
                result.put("message", "Android denied access to cell information");
                result.put("observations", observations);
            } catch (Exception ignored) { }
        } catch (Exception e) {
            try {
                result.put("status", "ERROR");
                result.put("message", e.getClass().getSimpleName());
                result.put("observations", observations);
            } catch (Exception ignored) { }
        }
        return result;
    }

    private CellRecord describe(CellInfo cell) {
        try {
            if (cell instanceof CellInfoLte) {
                CellInfoLte info = (CellInfoLte) cell;
                android.telephony.CellIdentityLte id = info.getCellIdentity();
                String mcc = Build.VERSION.SDK_INT >= 28 ? id.getMccString() : String.valueOf(id.getMcc());
                String mnc = Build.VERSION.SDK_INT >= 28 ? id.getMncString() : String.valueOf(id.getMnc());
                return make("LTE", mcc, mnc, "TAC=" + id.getTac() + ";CI=" + id.getCi() + ";EARFCN=" + id.getEarfcn(),
                        id.getCi(), info.getCellSignalStrength());
            }
            if (cell instanceof CellInfoWcdma) {
                CellInfoWcdma info = (CellInfoWcdma) cell;
                android.telephony.CellIdentityWcdma id = info.getCellIdentity();
                String mcc = Build.VERSION.SDK_INT >= 28 ? id.getMccString() : String.valueOf(id.getMcc());
                String mnc = Build.VERSION.SDK_INT >= 28 ? id.getMncString() : String.valueOf(id.getMnc());
                return make("WCDMA", mcc, mnc, "LAC=" + id.getLac() + ";CID=" + id.getCid() + ";UARFCN=" + id.getUarfcn(),
                        id.getCid(), info.getCellSignalStrength());
            }
            if (cell instanceof CellInfoGsm) {
                CellInfoGsm info = (CellInfoGsm) cell;
                android.telephony.CellIdentityGsm id = info.getCellIdentity();
                String mcc = Build.VERSION.SDK_INT >= 28 ? id.getMccString() : String.valueOf(id.getMcc());
                String mnc = Build.VERSION.SDK_INT >= 28 ? id.getMncString() : String.valueOf(id.getMnc());
                return make("GSM", mcc, mnc, "LAC=" + id.getLac() + ";CID=" + id.getCid() + ";ARFCN=" + id.getArfcn(),
                        id.getCid(), info.getCellSignalStrength());
            }
            if (Build.VERSION.SDK_INT >= 28 && cell instanceof CellInfoTdscdma) {
                CellInfoTdscdma info = (CellInfoTdscdma) cell;
                android.telephony.CellIdentityTdscdma id = info.getCellIdentity();
                String mcc = Build.VERSION.SDK_INT >= 28 ? id.getMccString() : String.valueOf(id.getMcc());
                String mnc = Build.VERSION.SDK_INT >= 28 ? id.getMncString() : String.valueOf(id.getMnc());
                int uarfcn = Build.VERSION.SDK_INT >= 29 ? id.getUarfcn() : -1;
                return make("TDSCDMA", mcc, mnc,
                        "LAC=" + id.getLac() + ";CID=" + id.getCid() + ";UARFCN=" + uarfcn,
                        id.getCid(), info.getCellSignalStrength());
            }
            if (cell instanceof CellInfoCdma) {
                CellInfoCdma info = (CellInfoCdma) cell;
                android.telephony.CellIdentityCdma id = info.getCellIdentity();
                return make("CDMA", String.valueOf(id.getSystemId()), String.valueOf(id.getNetworkId()),
                        "BASE_STATION=" + id.getBasestationId(), id.getBasestationId(),
                        info.getCellSignalStrength());
            }
            if (Build.VERSION.SDK_INT >= 29 && cell instanceof android.telephony.CellInfoNr) {
                android.telephony.CellInfoNr info = (android.telephony.CellInfoNr) cell;
                android.telephony.CellIdentityNr id = (android.telephony.CellIdentityNr) info.getCellIdentity();
                return make("NR", id.getMccString(), id.getMncString(),
                        "TAC=" + id.getTac() + ";NCI=" + id.getNci() + ";NRARFCN=" + id.getNrarfcn(),
                        id.getNci(), info.getCellSignalStrength());
            }
        } catch (Exception ignored) { }
        return null;
    }

    private CellRecord make(String technology, String mcc, String mnc,
                            String details, long cellId, CellSignalStrength signal) {
        if (cellId < 0 || cellId == Integer.MAX_VALUE || cellId == Long.MAX_VALUE) return null;
        String identity = technology + "|MCC=" + safe(mcc) + "|MNC=" + safe(mnc)
                + "|" + details;
        int dbm = signal == null ? Integer.MIN_VALUE : signal.getDbm();
        return new CellRecord(technology, identity, details + ";CELL_ID=" + cellId, dbm);
    }

    private String safe(String value) {
        return value == null || "null".equalsIgnoreCase(value) ? "UNKNOWN" : value;
    }

    private static final class CellRecord {
        final String technology;
        final String identity;
        final String metadata;
        final int dbm;
        CellRecord(String technology, String identity, String metadata, int dbm) {
            this.technology = technology;
            this.identity = identity.toUpperCase(Locale.US);
            this.metadata = metadata;
            this.dbm = dbm;
        }
    }
}
