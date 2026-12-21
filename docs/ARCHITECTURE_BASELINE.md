# Architecture baseline — v5.4.0

## Implemented in this reconstruction
- Android native host with WebView map asset.
- Existing WiFi scan and Android GNSS observation flow reconstructed from v5.2.0 APK evidence.
- Existing `fidi_wifi_survey.db` database name and `observations` table contract retained.
- B02 `SensorBridge` discovers and acquires supported Android internal sensors; samples are persisted to additive `sensor_readings` table in the same database, with a one-second per-sensor persistence throttle.
- B03 `AnchorRegistry` maintains an app-installation observer anchor and WiFi AP identities; each fresh AP observation stores observer context separately and does not claim AP physical coordinates.
- B04 `CellularIntelligence` performs user-triggered Android cell-information acquisition for supported radio technologies and records cell identities as parent anchors without BTS coordinate inference.
- WiFi observations can be exported as UTF-8 CSV using Android Storage Access Framework.
- Database schema version advanced additively from 3 to 5; legacy observations and GeoAtlas tables are retained.
- Additive GeoAtlas tables `spatial_objects` and `processing_runs` in the same app database; legacy observations are not dropped.
- Leaflet basemap options: OSM, Esri imagery, OpenTopoMap terrain, Esri hybrid labels.
- CI debug build and audit-manifest packaging.

## Planned interfaces / not yet complete
- MO-CAIE cellular adapter and validation against the real v5.3.0 source/database.
- Unified sensor repository, sensor calibration/provenance model and expanded sensor visualization.
- Environmental product ingestion (thermal anomalies, fire perimeters, vegetation and land-cover change).
- DEM/slope/aspect/hillshade/contour and InSAR product ingestion.
- AOI and temporal comparison tools.
- Full responsive left/map/right GeoAtlas workspace, layer ordering/opacity and object inspection.
- Deterministic fusion/AI model adapter and human validation workflow.

Do not describe planned interfaces as operational features. Implement in gated increments with fixtures, tests and device evidence.
