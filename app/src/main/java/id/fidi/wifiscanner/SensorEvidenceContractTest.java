package id.fidi.wifiscanner;

import org.junit.Test;
import static org.junit.Assert.*;

public class SensorEvidenceContractTest {
    @Test public void sensorObservationReferencesPersistedReading() {
        EvidenceFactory.Observation o = new EvidenceFactory.Observation(
                EvidenceFactory.SENSOR, "sensor-reading:42",
                "android:SensorManager;type=ACCELEROMETER;units=native",
                1000L, AcquisitionFusionAdapter.BASELINE_RELIABILITY, true);
        assertEquals(EvidenceFactory.SENSOR, o.sourceType);
        assertEquals("sensor-reading:42", o.sourceRef);
        assertTrue(o.acquisitionConfirmed);
    }
    @Test public void sensorEvidenceExpiresOutsideFreshnessWindow() {
        EvidenceFactory factory = new EvidenceFactory();
        EvidenceFactory.Observation o = new EvidenceFactory.Observation(
                EvidenceFactory.SENSOR, "sensor-reading:42", "android:SensorManager",
                1000L, 0.5d, true);
        FusionEngine.Evidence e = factory.create(o, 20000L, 15000L);
        assertFalse(e.fresh);
    }
}
