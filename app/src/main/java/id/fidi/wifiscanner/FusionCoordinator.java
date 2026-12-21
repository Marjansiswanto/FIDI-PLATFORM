package id.fidi.wifiscanner;

import org.json.JSONArray;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

/** B07 orchestration boundary: evaluates only caller-supplied, provenance-bearing evidence. */
public final class FusionCoordinator {
    public static final String ALGORITHM_ID = "FIDI-EVIDENCE-QUALITY";
    public static final String ALGORITHM_VERSION = "1.1.0";
    private final FusionEngine engine;
    private final ScanDb db;

    public FusionCoordinator(ScanDb db) { this.db = db; this.engine = new FusionEngine(); }

    /** Preferred ingress: normalize observations through EvidenceFactory before evaluation/persistence. */
    public FusionEngine.Result evaluateObservations(List<EvidenceFactory.Observation> observations,
                                                    long nowMs, long maxAgeMs) {
        EvidenceFactory factory = new EvidenceFactory();
        List<FusionEngine.Evidence> normalized = factory.createBatch(observations, nowMs, maxAgeMs);
        return evaluate(normalized, nowMs, maxAgeMs);
    }

    public FusionEngine.Result evaluate(List<FusionEngine.Evidence> evidence, long nowMs, long maxAgeMs) {
        List<FusionEngine.Evidence> safe = evidence == null
                ? Collections.<FusionEngine.Evidence>emptyList() : new ArrayList<>(evidence);
        FusionEngine.Result result = engine.evaluate(safe, nowMs, maxAgeMs);
        JSONArray refs = new JSONArray();
        for (FusionEngine.Evidence e : safe) {
            refs.put(new org.json.JSONObject().put("sourceType", e.sourceType)
                    .put("sourceRef", e.sourceRef == null ? org.json.JSONObject.NULL : e.sourceRef)
                    .put("observedAtMs", e.observedAtMs));
        }
        JSONArray warnings = new JSONArray();
        for (String warning : result.warnings) warnings.put(warning);
        db.insertFusionEvaluation(UUID.randomUUID().toString(), nowMs, ALGORITHM_ID,
                ALGORITHM_VERSION, result.evidenceCount, result.evidenceQuality,
                result.status, refs.toString(), warnings.toString());
        return result;
    }
}
