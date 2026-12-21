package id.fidi.wifiscanner;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** B07: deterministic evidence scoring. Scores evidence quality, never asserts object identity/location. */
public final class FusionEngine {
    public static final class Evidence {
        public final String sourceType, sourceRef;
        public final long observedAtMs;
        public final double sourceReliability;
        public final boolean provenancePresent, fresh;
        public Evidence(String sourceType, String sourceRef, long observedAtMs,
                        double sourceReliability, boolean provenancePresent, boolean fresh) {
            if (sourceType == null || sourceType.trim().isEmpty()) throw new IllegalArgumentException("sourceType wajib");
            if (!Double.isFinite(sourceReliability) || sourceReliability < 0 || sourceReliability > 1)
                throw new IllegalArgumentException("sourceReliability harus 0..1");
            this.sourceType=sourceType; this.sourceRef=sourceRef; this.observedAtMs=observedAtMs;
            this.sourceReliability=sourceReliability; this.provenancePresent=provenancePresent; this.fresh=fresh;
        }
    }
    public static final class Result {
        public final double evidenceQuality;
        public final int evidenceCount;
        public final String status;
        public final List<String> warnings;
        Result(double q, int n, String s, List<String> w) { evidenceQuality=q; evidenceCount=n; status=s; warnings=Collections.unmodifiableList(w); }
    }
    public Result evaluate(List<Evidence> input, long evaluationTimeMs, long maxAgeMs) {
        if (maxAgeMs <= 0) throw new IllegalArgumentException("maxAgeMs harus positif");
        List<String> warnings = new ArrayList<>();
        if (input == null || input.isEmpty()) return new Result(0,0,"INSUFFICIENT_EVIDENCE",Collections.singletonList("Tidak ada evidence"));
        double weighted=0, weights=0; int usable=0;
        for (Evidence e : input) {
            long age = evaluationTimeMs >= e.observedAtMs ? evaluationTimeMs-e.observedAtMs : Long.MAX_VALUE;
            if (!e.provenancePresent) { warnings.add("PROVENANCE_MISSING:"+e.sourceType); continue; }
            if (!e.fresh || age > maxAgeMs) { warnings.add("STALE_OR_UNCONFIRMED:"+e.sourceType); continue; }
            double recency = Math.max(0d, 1d - ((double) age / (double) maxAgeMs));
            double weight = e.sourceReliability;
            weighted += weight * recency; weights += weight; usable++;
        }
        double score = weights == 0 ? 0 : weighted/weights;
        String status = usable < 2 ? "SINGLE_OR_INSUFFICIENT_SOURCE" : "EVIDENCE_AGGREGATED_REVIEW_REQUIRED";
        if (usable < input.size()) warnings.add("Sebagian evidence dikecualikan; lihat warning");
        warnings.add("Skor adalah kualitas evidence, bukan probabilitas identitas atau koordinat objek");
        return new Result(score,usable,status,warnings);
    }
}
