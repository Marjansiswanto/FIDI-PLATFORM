package id.fidi.wifiscanner;

import org.junit.Test;
import static org.junit.Assert.*;

/** Contract tests for the evidence-quality boundary; no identity/location inference is permitted. */
public class FusionCoordinatorContractTest {
    @Test public void evidenceFactoryRejectsUnknownSource() {
        EvidenceFactory factory = new EvidenceFactory();
        try {
            factory.create(new EvidenceFactory.Observation("UNKNOWN", "ref", "prov", 1000, 0.8, true), 1100, 5000);
            fail("Unknown source must be rejected");
        } catch (IllegalArgumentException expected) { }
    }

    @Test public void evidenceFactoryMarksFutureObservationNotFresh() {
        EvidenceFactory factory = new EvidenceFactory();
        FusionEngine.Evidence evidence = factory.create(
                new EvidenceFactory.Observation(EvidenceFactory.WIFI, "bssid-hash", "scan-log", 2000, 0.7, true),
                1000, 5000);
        assertFalse(evidence.fresh);
        assertTrue(evidence.sourceRef.contains("prov=scan-log"));
    }

    @Test public void engineRejectsInvalidReliability() {
        try {
            new FusionEngine.Evidence("WIFI", "ref-1", 1000, 1.2, true, true);
            fail("Reliability outside 0..1 must be rejected");
        } catch (IllegalArgumentException expected) { }
    }

    @Test public void oneSourceNeverBecomesConfirmedIdentity() {
        FusionEngine engine = new FusionEngine();
        java.util.List<FusionEngine.Evidence> evidence = java.util.Collections.singletonList(
                new FusionEngine.Evidence("CELL", "cell:abc", 1000, 0.9, true, true));
        FusionEngine.Result result = engine.evaluate(evidence, 1100, 5000);
        assertEquals("SINGLE_OR_INSUFFICIENT_SOURCE", result.status);
        assertTrue(result.warnings.toString().contains("bukan probabilitas identitas"));
    }

    @Test public void missingProvenanceIsExcluded() {
        FusionEngine engine = new FusionEngine();
        java.util.List<FusionEngine.Evidence> evidence = java.util.Collections.singletonList(
                new FusionEngine.Evidence("ORBITAL", "norad:123", 1000, 1.0, false, true));
        FusionEngine.Result result = engine.evaluate(evidence, 1100, 5000);
        assertEquals(0, result.evidenceCount);
        assertEquals(0.0, result.evidenceQuality, 0.000001);
    }
}
