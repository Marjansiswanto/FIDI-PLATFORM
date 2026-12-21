# Reconstruction status — FIDI-SCIE WiFi Radar Map v5.4.0

- Application ID: `id.fidi.wifiscanner`
- Version name: `5.4.0`
- Version code: `10` (provisional until v5.3.0 lineage is confirmed)
- Minimum SDK: 26; compile/target SDK: 36
- Java: 17; Android Gradle Plugin: 8.10.1; Gradle: 8.11.1

## Provenance

This is a reconstructed project, not recovered original source. The supplied
v5.2.0 APK archive contained an APK and assets rather than its complete source
project. Native classes here are reconstructed from available APK evidence;
runtime equivalence to the historical application has not been established.

## Included

- Native Android host: `MainActivity`, `AndroidBridge`, `ScanDb`
- B02 `SensorBridge`: runtime discovery/acquisition of supported internal Android sensors, throttled persistence to `sensor_readings`
- B03 `AnchorRegistry`: installation-scoped observer identity, WiFi BSSID identity, and fresh-scan observation records
- B04 `CellularIntelligence`: user-triggered Android cell information acquisition and B03 parent-anchor observation persistence
- Additive SQLite schema version 5; existing `fidi_wifi_survey.db` retained
- `tools/validate_project.py` verifies source manifest hashes and core project contracts
- Leaflet map asset and WiFi observation display
- Android manifest and string resources
- Gradle Android application project
- GitHub Actions debug build and ZIP artifact workflow
- Reconstruction and audit documentation

## Not yet claimed

- No successful CI build until GitHub Actions is green.
- No handset installation/runtime test.
- No verified migration against an actual v5.3.0 database; only a SQLite contract simulation has passed.
- B02/B03/B04 have not been built or exercised on the target handset.
- Full GeoAtlas environmental/terrain ingestion and AI analytics are not yet
  implemented; these remain staged modules under the v5.4.0 specification.
- No release signing or Play Store publishing.

## Next verification

1. CI SDK setup and Gradle build pass.
2. Unit tests pass.
3. Download ZIP and verify APK SHA-256.
4. Install debug APK on a test device without replacing the known-good baseline.
5. Test WiFi scan, GNSS observer marker, internal sensor acquisition, anchor persistence, CSV export, and database persistence.
6. Proceed to GeoAtlas modules and database migration only after baseline tests.

## Development increment 02 — B06/B07 foundation
- Added B06 orbital catalog ingestion contract and provenance persistence; status is catalog-only, not live tracking.
- Added B07 deterministic evidence-quality scoring with stale/provenance exclusions and human-review status.
- Advanced the existing application database schema additively from version 5 to version 6; no table drop or database replacement.
- Device migration and Android build remain unverified in this environment.
