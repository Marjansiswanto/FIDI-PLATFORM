package id.fidi.wifiscanner;

import org.junit.Test;
import java.util.Collections;
import static org.junit.Assert.*;

public class AcquisitionFusionAdapterTest {
    @Test public void wifiRequiresPersistedFreshBatch() {
        assertTrue(AcquisitionFusionAdapter.wifiBatch(0, 1000, "scan").isEmpty());
        assertEquals(1, AcquisitionFusionAdapter.wifiBatch(3, 1000, "scan").size());
    }
    @Test public void cellularRequiresSuccessfulNonemptyAcquisition() {
        assertTrue(AcquisitionFusionAdapter.cellularBatch(2, "ERROR", 1000, "cell").isEmpty());
        assertTrue(AcquisitionFusionAdapter.cellularBatch(0, "OK", 1000, "cell").isEmpty());
        assertEquals(1, AcquisitionFusionAdapter.cellularBatch(2, "OK", 1000, "cell").size());
    }
    @Test public void policyIsExplicitlyProvisional() {
        assertTrue(AcquisitionFusionAdapter.POLICY_VERSION.contains("provisional"));
        assertEquals(0.50d, AcquisitionFusionAdapter.BASELINE_RELIABILITY, 0.0001d);
    }
}
