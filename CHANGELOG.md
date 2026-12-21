# Changelog

## 5.4.0 — Reconstructed GeoAtlas foundation (pre-validation)
- Preserve application identity `id.fidi.wifiscanner` and provisional versionCode 10.
- Add a mobile bottom navigation shell for Map, WiFi, Layer, GNSS, and Status panels.
- Retain explicit distinction between observer position and physical access-point location.
- Retain WiFi freshness/age labeling and basemap choices.
- Add repository security baseline documentation and CI build artifact manifests.
- Mark cellular/MO-CAIE, environmental/terrain ingestion, advanced spatial estimation, and device acceptance as pending until implemented and tested.

## 5.4.0 — B02/B03 implementation increment (not yet device-verified)
- Add Android internal sensor discovery/acquisition for supported handset sensors.
- Persist throttled sensor samples in additive `sensor_readings` table in the existing app database.
- Add runtime ACTIVITY_RECOGNITION permission handling and guard sensor registration failures.
- Add app-installation-scoped observer anchor identity.
- Register WiFi BSSID identities and append fresh-scan observations separately from observer coordinates.
- Advance SQLite schema additively to version 5; retain existing tables and observations.
- Add B02/B03 module notes and source manifest validator.
- Implement WiFi observations CSV export through Android Storage Access Framework, with CSV field escaping unit tests.
- Add B04 Android TelephonyManager adapter for exposed cell identities and signal observations; preserve cache age and do not infer BTS coordinates.

This entry describes source changes, not a successful build or release acceptance.

## Development increment 02
- Added B06 orbital catalog ingestion with explicit catalog-only status and source provenance.
- Added B07 deterministic evidence-quality evaluation and persisted evaluation schema.
- Advanced SQLite schema additively to version 6; existing observations and database identity are retained.


## Development Increment 03 — B08/B09/B10
- Advanced local SQLite schema to v7 using additive tables for thematic layers, AOIs, registered online sources and bounded online cache.
- Added GeoAtlas layer/AOI/spatial metadata engine and native map-layer registration controls.
- Added HTTPS source adapter contract with attribution/licensing metadata, timeouts, redirect blocking, response-size cap, cache expiry and explicit unavailable states.
- Full Android build and handset acceptance remain pending.

## Development Increment 06
- Added B07 `EvidenceFactory` as a normalized evidence ingress boundary for SENSOR/WIFI/CELLULAR/ORBITAL/ONLINE.
- Requires explicit source and provenance references, positive timestamps, and caller-supplied reliability policy.
- Enforces freshness and future-timestamp handling; rejects unknown source classes and missing provenance.
- Added EvidenceFactory JUnit contract tests and B07 ingress documentation.
- No database schema change; no database reset; no GitHub changes.

## Development Increment 07
- Added preferred FusionCoordinator ingress method that normalizes raw observations through EvidenceFactory before evaluation and persistence.
- Added contract tests for unknown-source rejection, provenance retention, and future-dated observation freshness.
- No database schema change; existing schema v7 and legacy records are preserved.


## Development Increment 08
- Added `AcquisitionFusionAdapter` for confirmed WiFi and cellular acquisition batches.
- Connected fresh persisted WiFi scans and successful cellular scans to `FusionCoordinator`.
- Added adapter contract tests.
- Reliability baseline explicitly labelled provisional; no location or identity inference is introduced.
- Database schema remains v7; no destructive migration.


## Development Increment 09
- SensorBridge now emits provenance-bearing evidence only after a sensor reading has been persisted and assigned a SQLite row ID.
- MainActivity routes sensor evidence to FusionCoordinator.
- Added sensor evidence contract tests.
- Orbital adapter remains pending real source acquisition and licensing metadata; no synthetic orbital observations are generated.
- Database schema remains v7; no destructive migration.


## Development Increment 10
- Added read-only recent fusion evaluation query to ScanDb (limit capped at 100).
- Added AndroidBridge requestEvidenceInspector callback and MainActivity JSON response.
- Added GeoAtlas Evidence tab showing evaluation metadata, evidence references, observation timestamps and warnings.
- UI explicitly distinguishes evidence quality from object identity confidence.
- No database schema change; schema remains v7.

## v5.4.0 — Development Increment 11
- Linked WiFi and cellular fusion evidence to durable `anchor_observations` row IDs.
- Cellular acquisition now contributes evidence only when supported observations were persisted and linked.
- Added Evidence Inspector filters for source type and evaluation time window.
- Preserved DB schema v7 and all existing records; no new database or destructive migration.
- No BTS/AP physical coordinates inferred from observer coordinates.

## [5.4.0-dev-increment-12] - Evidence source detail inspector
- Resolve persisted sensor and anchor observation record IDs from fusion evidence references.
- Display source metadata, timestamps, radio freshness/age, native sensor values, and observer-coordinate semantics.
- Expand navigation layout to seven tabs without changing existing map or acquisition behavior.
- Keep SQLite schema v7 and preserve existing survey data.


## v5.4.0 — Development Increment 13: geospatial object markers
- Add separate Leaflet layers for BTS/telecom sites, georeferenced AP catalog entries, and mapped Wi-Fi access locations.
- Query OpenStreetMap Overpass around the live GNSS fix; include node and way-center coordinates.
- Add marker identity popups with source ID, coordinates, Haversine distance, and bearing.
- Add bundled `wifi_targets.json` schema seed for AP records with real coordinates.
- Remove any dependency on generated/simulated target positions; invalid or absent coordinates do not create markers.
- Keep Android scan BSSID records distinct from physical AP locations. No database schema changes.
- Static JavaScript syntax and source-integrity checks are run for this increment; device runtime acceptance remains pending.
