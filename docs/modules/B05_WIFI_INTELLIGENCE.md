# B05 — WiFi Intelligence

## Status
Native WiFi observation processing and identity association implemented at source level; device and RF field validation pending.

## Source
- `app/src/main/java/id/fidi/wifiscanner/WifiIntelligence.java`
- `app/src/main/java/id/fidi/wifiscanner/MainActivity.java`
- `app/src/main/java/id/fidi/wifiscanner/AnchorRegistry.java`
- `app/src/main/java/id/fidi/wifiscanner/ScanDb.java`

## Implemented
- Android WiFi scan result acquisition through `WifiManager`.
- BSSID/SSID, RSSI, frequency, channel, capabilities, radio age and scan freshness fields.
- Deterministic frequency-to-channel mapping for common 2.4 GHz, 5 GHz and 6 GHz channels.
- Freshness requires an updated Android scan broadcast and a radio timestamp younger than 15 seconds.
- Cached scan results can be displayed but are not persisted as new observations.
- Fresh scan results are stored in the existing WiFi observations table and associated with B03 anchor identities.
- AP observation records keep observer coordinates separate from AP identity; no physical AP coordinates are inferred.

## Tests added
- Common frequency/channel mapping.
- Invalid frequency handling.
- Freshness behavior for updated, cached, old and invalid-age results.

## Verification pending
- Android build and unit-test execution in a real Android/Gradle toolchain.
- Device tests for scan throttling, permission changes, hidden SSID and randomized/masked BSSID behavior.
- Field validation across multiple observation locations.

## Scientific limits
RSSI is a received signal strength observation, not a direct distance measurement. Frequency/channel and BSSID do not establish the AP's physical coordinates. No RF AoA, triangulation or AP position solution is claimed.
