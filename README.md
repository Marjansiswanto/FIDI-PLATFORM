# FIDI-SCIE WiFi Radar Map v5.4.0 — GeoAtlas Foundation

- Android application ID: `id.fidi.wifiscanner`
- Version name: `5.4.0`
- Version code: `10` (provisional; verify the actual v5.3.0 release lineage before publishing)
- Minimum Android: API 26
- Compile/target SDK: 36
- Java: 17
- Gradle: 8.11.1; Android Gradle Plugin: 8.10.1

## Build

GitHub Actions runs `.github/workflows/build.yml` on pushes to `main` affecting project files or via manual dispatch. It builds a **debug APK** and packages it with SHA-256 and build/source manifests into a ZIP artifact.

## Reconstruction and evidence status

This is a reconstructed source project based on the supplied v5.2.0 debug APK evidence and the v5.4.0 GeoAtlas specification. It is not the recovered original v5.3.0 source. The native WiFi/GNSS host and legacy WiFi observations schema are reconstructed from inspected APK artefacts. B02 now includes an Android internal-sensor discovery/acquisition bridge for the sensor types available on the handset, with one-second persistence throttling into the same app-local database. B03 maintains an installation-scoped observer anchor and WiFi BSSID identity/observation records without inferring physical AP coordinates. CSV export uses Android's Storage Access Framework to export the WiFi observations table. MO-CAIE/cellular integration, environmental product ingestion, terrain analysis, full spatial-object provenance workflow, and device-level acceptance are not claimed as complete in this build foundation.

The `fidi_wifi_survey.db` database is the existing app-local database name. The v5.4.0 work must extend it additively and must not delete old observations. Actual migration against a real v5.3.0 database remains a required verification gate.

## Repository readiness

See `docs/REPOSITORY_READINESS.md`, `docs/security/FRSB-v1.0.md`, and `audit/RELEASE_CHECKLIST.md`. The current UI includes a mobile navigation shell; it does not yet constitute the complete GeoAtlas workspace.

## Security

Never commit release keystores, signing passwords, API tokens, private credentials, or live `.env` files. Release signing must use protected GitHub Actions secrets after explicit approval. Debug builds use the standard Android debug key.


### Increment 08
Fresh WiFi and successful cellular acquisition batches now enter the evidence/fusion path. The provisional 0.50 source-reliability baseline is an engineering placeholder, not an empirically calibrated probability. See `docs/modules/B07_AI_FUSION_ENGINE.md`.


### Increment 09
Sensor readings now enter B07 only after successful persistence. Evidence references the durable `sensor_readings` row and preserves native units/Android-reported accuracy. Orbital ingestion remains unavailable until a real, licensed source is configured.


### Increment 10
GeoAtlas now exposes a read-only Evidence Inspector for recent persisted fusion evaluations. Evidence quality is presented separately from object identity confidence; no detection or physical-object claim is created by this panel.

### Increment 11 — evidence traceability
Fusion evidence for WiFi and cellular batches includes durable SQLite `anchor_observations` row references. Sensor evidence retains its `sensor_readings` reference. The Evidence Inspector can filter by source type and evaluation-time window. These links support provenance review only; observer coordinates are not AP/BTS coordinates and evidence quality is not object identity confidence.

### Increment 12 evidence detail
The Evidence Inspector resolves existing SQLite source rows for sensor, WiFi, and cellular evidence. Observer coordinates are shown only as observer coordinates and are not interpreted as transmitter/tower locations. No schema migration is required.
