package id.fidi.wifiscanner;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * B01/B04/B05 -> B07 adapter.
 * Creates one evidence item per confirmed acquisition batch; it does not
 * interpret RSSI/cell identity as a physical coordinate or object identity.
 */
public final class AcquisitionFusionAdapter {
    public static final String POLICY_ID = "FIDI-ACQUISITION-BASELINE";
    public static final String POLICY_VERSION = "0.1.0-provisional";
    // Provisional engineering weights, not empirically calibrated probabilities.
    public static final double BASELINE_RELIABILITY = 0.50d;

    private AcquisitionFusionAdapter() {}

    public static List<EvidenceFactory.Observation> wifiBatch(
            int persistedCount, long acquiredAtMs, String acquisitionRef) {
        if (persistedCount <= 0) return Collections.emptyList();
        return Collections.singletonList(new EvidenceFactory.Observation(
                EvidenceFactory.WIFI, required(acquisitionRef),
                "android:WifiManager.SCAN_RESULTS_AVAILABLE_ACTION;policy=" + POLICY_ID + ":" + POLICY_VERSION,
                acquiredAtMs, BASELINE_RELIABILITY, true));
    }

    public static List<EvidenceFactory.Observation> cellularBatch(
            int observationCount, String status, long acquiredAtMs, String acquisitionRef) {
        if (observationCount <= 0 || !"OK".equals(status)) return Collections.emptyList();
        return Collections.singletonList(new EvidenceFactory.Observation(
                EvidenceFactory.CELLULAR, required(acquisitionRef),
                "android:TelephonyManager.getAllCellInfo;cache_semantics=platform_defined;policy="
                        + POLICY_ID + ":" + POLICY_VERSION,
                acquiredAtMs, BASELINE_RELIABILITY, true));
    }

    public static List<EvidenceFactory.Observation> combine(
            List<EvidenceFactory.Observation> first, List<EvidenceFactory.Observation> second) {
        List<EvidenceFactory.Observation> out = new ArrayList<>();
        if (first != null) out.addAll(first);
        if (second != null) out.addAll(second);
        return Collections.unmodifiableList(out);
    }

    private static String required(String value) {
        if (value == null || value.trim().isEmpty()) throw new IllegalArgumentException("acquisitionRef wajib");
        return value.trim();
    }
}
