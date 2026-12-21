package id.fidi.wifiscanner;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** B07 ingress boundary. Converts normalized observations into evidence without inventing identity or coordinates. */
public final class EvidenceFactory {
    public static final String VERSION = "1.0.0";
    public static final String SENSOR = "SENSOR";
    public static final String WIFI = "WIFI";
    public static final String CELLULAR = "CELLULAR";
    public static final String ORBITAL = "ORBITAL";
    public static final String ONLINE = "ONLINE";

    public static final class Observation {
        public final String sourceType, sourceRef, provenanceRef;
        public final long observedAtMs;
        public final double sourceReliability;
        public final boolean acquisitionConfirmed;
        public Observation(String sourceType, String sourceRef, String provenanceRef,
                           long observedAtMs, double sourceReliability, boolean acquisitionConfirmed) {
            this.sourceType = require(sourceType, "sourceType");
            this.sourceRef = require(sourceRef, "sourceRef");
            this.provenanceRef = require(provenanceRef, "provenanceRef");
            if (observedAtMs <= 0) throw new IllegalArgumentException("observedAtMs harus positif");
            if (!Double.isFinite(sourceReliability) || sourceReliability < 0 || sourceReliability > 1)
                throw new IllegalArgumentException("sourceReliability harus 0..1");
            this.observedAtMs = observedAtMs;
            this.sourceReliability = sourceReliability;
            this.acquisitionConfirmed = acquisitionConfirmed;
        }
    }

    /** Unknown source types are rejected rather than silently admitted into fusion. */
    public FusionEngine.Evidence create(Observation o, long evaluationTimeMs, long maxAgeMs) {
        if (o == null) throw new IllegalArgumentException("Observation wajib");
        if (!isSupported(o.sourceType)) throw new IllegalArgumentException("Unsupported sourceType: " + o.sourceType);
        if (maxAgeMs <= 0 || evaluationTimeMs <= 0) throw new IllegalArgumentException("Waktu evaluasi tidak valid");
        long age = evaluationTimeMs >= o.observedAtMs ? evaluationTimeMs - o.observedAtMs : Long.MAX_VALUE;
        boolean fresh = o.acquisitionConfirmed && age <= maxAgeMs;
        // Provenance is explicit and retained in sourceRef; no coordinate/identity is synthesized here.
        return new FusionEngine.Evidence(o.sourceType, o.sourceRef + "|prov=" + o.provenanceRef,
                o.observedAtMs, o.sourceReliability, true, fresh);
    }

    public List<FusionEngine.Evidence> createBatch(List<Observation> observations, long nowMs, long maxAgeMs) {
        if (observations == null || observations.isEmpty()) return Collections.emptyList();
        List<FusionEngine.Evidence> out = new ArrayList<>();
        for (Observation o : observations) out.add(create(o, nowMs, maxAgeMs));
        return Collections.unmodifiableList(out);
    }

    private static boolean isSupported(String s) {
        return SENSOR.equals(s) || WIFI.equals(s) || CELLULAR.equals(s) || ORBITAL.equals(s) || ONLINE.equals(s);
    }
    private static String require(String s, String field) {
        if (s == null || s.trim().isEmpty()) throw new IllegalArgumentException(field + " wajib");
        return s.trim();
    }
}
