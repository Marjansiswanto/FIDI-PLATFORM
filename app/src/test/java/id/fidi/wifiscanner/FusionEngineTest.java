package id.fidi.wifiscanner;

import org.junit.Test;
import java.util.Arrays;
import static org.junit.Assert.*;

public class FusionEngineTest {
    @Test public void excludesStaleAndUnprovenancedEvidence() {
        FusionEngine engine = new FusionEngine();
        FusionEngine.Result result = engine.evaluate(Arrays.asList(
                new FusionEngine.Evidence("WIFI", "w1", 9000, .8, true, true),
                new FusionEngine.Evidence("CELL", "c1", 1000, .9, false, true),
                new FusionEngine.Evidence("SENSOR", "s1", 0, .7, true, false)), 10000, 5000);
        assertEquals(1, result.evidenceCount);
        assertEquals("SINGLE_OR_INSUFFICIENT_SOURCE", result.status);
        assertEquals(.8 * .8, result.evidenceQuality, .000001);
        assertTrue(result.warnings.size() >= 3);
    }

    @Test public void emptyInputIsInsufficient() {
        FusionEngine.Result result = new FusionEngine().evaluate(null, 1000, 5000);
        assertEquals("INSUFFICIENT_EVIDENCE", result.status);
        assertEquals(0, result.evidenceCount);
    }
}
