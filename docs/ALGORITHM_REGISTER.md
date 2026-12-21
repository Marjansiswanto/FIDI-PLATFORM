# Algorithm register — v5.4.0 foundation

| ID | Algorithm | Version | Status | Evidence |
|---|---|---:|---|---|
| GEO-OBS-01 | Observer coordinate display with GNSS accuracy | 1.0 | Implemented in map asset | Source review; device validation pending |
| GEO-SPATIAL-STORE-01 | Spatial object persistence contract | 1.0 | Schema foundation only | SQLite schema; migration test pending |
| SENSOR-CAPTURE-01 | Android internal sensor discovery and acquisition | 1.0 | Implemented in SensorBridge; device validation pending | Source review; handset sensor availability and persistence test pending |
| SENSOR-TIME-01 | Sensor event timestamp normalization to epoch milliseconds | 1.0 | Implemented using Android elapsed realtime correlation | Source review; device clock validation pending |
| ANCHOR-ID-01 | App-installation observer identity and WiFi BSSID anchor keying | 1.0 | Implemented in AnchorRegistry | Source review; device/database verification pending |
| ANCHOR-OBS-01 | Time-stamped WiFi anchor observation association | 1.0 | Implemented with observer coordinates kept separate | Source review; migration and field validation pending |
| WIFI-CH-01 | WiFi frequency-to-channel mapping | 1.1 | Implemented in `WifiIntelligence` | Unit test source added; Gradle execution pending |
| WIFI-FRESH-01 | Scan broadcast and radio-age freshness classification | 1.0 | Implemented in `WifiIntelligence` | Unit test source added; device validation pending |
| CELL-OBS-01 | Android cellular identity and signal observation acquisition | 1.0 | Implemented in `CellularIntelligence` for exposed GSM/WCDMA/TD-SCDMA/LTE/CDMA/NR records | Source review; Android build/device validation pending |

No RF angle-of-arrival, physical AP triangulation, fire confirmation, or terrain-change inference is implemented or claimed.
