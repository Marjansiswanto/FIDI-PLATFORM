package id.fidi.wifiscanner;

import org.junit.Test;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class WifiIntelligenceTest {
    @Test public void mapsCommonWifiChannels() {
        assertEquals(1, WifiIntelligence.channelForFrequency(2412));
        assertEquals(14, WifiIntelligence.channelForFrequency(2484));
        assertEquals(36, WifiIntelligence.channelForFrequency(5180));
        assertEquals(1, WifiIntelligence.channelForFrequency(5955));
        assertEquals(-1, WifiIntelligence.channelForFrequency(2400));
    }

    @Test public void freshnessRequiresUpdatedBroadcastAndRecentRadioTimestamp() {
        assertTrue(WifiIntelligence.isFreshObservation(true, 1000));
        assertFalse(WifiIntelligence.isFreshObservation(false, 1000));
        assertFalse(WifiIntelligence.isFreshObservation(true, 15000));
        assertFalse(WifiIntelligence.isFreshObservation(true, -1));
    }
}
