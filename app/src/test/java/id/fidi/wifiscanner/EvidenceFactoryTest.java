package id.fidi.wifiscanner;

import org.junit.Test;
import java.util.Arrays;
import java.util.List;
import static org.junit.Assert.*;

public class EvidenceFactoryTest {
    @Test public void preservesProvenanceAndMarksFreshObservation() {
        EvidenceFactory.Observation o = new EvidenceFactory.Observation(
                EvidenceFactory.WIFI, "wifi-observation:42", "db:fidi_wifi_survey", 9000, .6, true);
        FusionEngine.Evidence e = new EvidenceFactory().create(o, 10000, 5000);
        assertTrue(e.provenancePresent);
        assertTrue(e.fresh);
        assertTrue(e.sourceRef.contains("prov=db:fidi_wifi_survey"));
    }

    @Test public void futureTimestampIsNotFresh() {
        EvidenceFactory.Observation o = new EvidenceFactory.Observation(
                EvidenceFactory.CELLULAR, "cell:1", "telephony-api", 11000, .5, true);
        assertFalse(new EvidenceFactory().create(o, 10000, 5000).fresh);
    }

    @Test public void rejectsUnknownSourceAndMissingProvenance() {
        EvidenceFactory f = new EvidenceFactory();
        try {
            f.create(new EvidenceFactory.Observation("UNKNOWN", "x", "p", 1, .5, true), 2, 10);
            fail("unknown source must be rejected");
        } catch (IllegalArgumentException expected) { }
        try {
            new EvidenceFactory.Observation(EvidenceFactory.SENSOR, "x", " ", 1, .5, true);
            fail("missing provenance must be rejected");
        } catch (IllegalArgumentException expected) { }
    }

    @Test public void batchDoesNotMutateInput() {
        List<EvidenceFactory.Observation> input = Arrays.asList(
                new EvidenceFactory.Observation(EvidenceFactory.SENSOR, "s1", "android-sensor", 900, .4, true),
                new EvidenceFactory.Observation(EvidenceFactory.ONLINE, "o1", "provider-record", 950, .7, true));
        assertEquals(2, new EvidenceFactory().createBatch(input, 1000, 500).size());
        assertEquals(2, input.size());
    }
}
