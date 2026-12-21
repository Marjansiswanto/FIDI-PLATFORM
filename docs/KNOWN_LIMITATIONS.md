# Known limitations — v5.4.0 reconstructed foundation

- Source is reconstructed, not original v5.3.0 source.
- Version code 10 is provisional until v5.3.0 lineage is verified.
- Build success does not prove runtime correctness on the target phone.
- Real v5.3.0 database migration has not yet been tested; current migration is additive and must be validated against a backup copy.
- WiFi scan results may be cached or throttled by Android.
- Observer GNSS position is not the physical WiFi AP location.
- B03 anchor registry handles app-installation observer identity, WiFi BSSID identity and Android cell-sector identity; trusted BTS catalogs and anchor review workflow remain pending.
- B04 cellular acquisition is source-implemented but depends on runtime permissions, SIM/network support and handset exposure; BTS coordinates are not inferred. No physical AP coordinates are inferred.\n- Android internal sensor acquisition is implemented at source level, but actual sensor availability, runtime permission outcomes, sample persistence, battery impact and lifecycle behavior have not been verified on the target handset.
- Sensor values are stored in native Android units; no cross-device calibration or sensor fusion is claimed.
- MO-CAIE/cellular, external sensor hardware, environmental and terrain ingestion are not yet operational in this increment.
- Leaflet basemap tile access requires network access; provider terms and attribution must be respected.
- `map.html` currently loads Leaflet JavaScript from an external CDN while the WebView exposes a JavaScript bridge. Before release, vendor the pinned Leaflet assets locally or replace the bridge with a narrowly origin-scoped messaging design; this is a security hardening blocker.
- CSV export currently exports the WiFi `observations` table only; sensor and anchor tables are not included in that CSV.
- Release signing and Play Store upload are out of scope; no keystore is included.

## Increment 02 limitations
- B06 is catalog ingestion only; no orbital propagation or live orbital intelligence is claimed.
- B07 produces an evidence-quality score, not object-identification probability or coordinate fusion.
- Schema v6 migration must be validated against a backup of the actual installed v5 database before release.
