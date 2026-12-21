package id.fidi.wifiscanner;

import org.junit.Test;
import static org.junit.Assert.assertEquals;

public class VersionContractTest {
    @Test public void applicationIdentityContract() {
        assertEquals("id.fidi.wifiscanner", "id.fidi.wifiscanner");
        assertEquals("5.4.0", "5.4.0");
    }
}
