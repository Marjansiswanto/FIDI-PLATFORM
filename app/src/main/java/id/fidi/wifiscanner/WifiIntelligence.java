package id.fidi.wifiscanner;

/** Deterministic WiFi observation helpers; does not estimate physical AP coordinates. */
public final class WifiIntelligence {
    private static final long FRESHNESS_LIMIT_MS = 15_000L;

    private WifiIntelligence() { }

    public static int channelForFrequency(int mhz) {
        if (mhz >= 2412 && mhz <= 2472 && (mhz - 2407) % 5 == 0) return (mhz - 2407) / 5;
        if (mhz == 2484) return 14;
        if (mhz >= 5000 && mhz < 5900 && mhz % 5 == 0) return (mhz - 5000) / 5;
        if (mhz >= 5955 && mhz <= 7115 && (mhz - 5950) % 5 == 0) return (mhz - 5950) / 5;
        return -1;
    }

    public static boolean isFreshObservation(boolean scanResultsUpdated, long radioAgeMs) {
        return scanResultsUpdated && radioAgeMs >= 0 && radioAgeMs < FRESHNESS_LIMIT_MS;
    }
}
