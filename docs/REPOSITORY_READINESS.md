# Repository Readiness — v5.4.0

## Identity
- Project: FIDI-SCIE WiFi Radar Map / GeoAtlas Foundation
- Application ID: `id.fidi.wifiscanner`
- Version: `5.4.0`
- Version code: `10` (provisional; confirm v5.3.0 lineage before publishing)
- Java: 17; AGP: 8.10.1; Gradle: 8.11.1; compile/target SDK: 36; min SDK: 26

## Included
- Reconstructed native Android host and SQLite layer.
- Leaflet map with bottom navigation panels for Map, WiFi, Layer, GNSS, and Status.
- Debug CI workflow, source/build/test manifest generation, and repository security documentation.

## Not represented as complete
- Full left/map/right/bottom GeoAtlas workspace and all thematic layer workflows.
- MO-CAIE cellular adapter validation on the target handset.
- Environmental and terrain product ingestion and temporal analysis.
- AP physical-position estimation from multi-position observations.
- Migration verification against an actual v5.3.0 application database.
- Runtime acceptance on the target Android device.

## Upload recommendation
Upload this source package as a development baseline. Do not label it release-ready or fully implemented GeoAtlas until GitHub Actions passes, the APK is installed, and the remaining device/data gates have evidence.
