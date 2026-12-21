# B09 — GeoAtlas Engine

## Increment 03 implementation
- `GeoAtlasEngine` persists thematic layer configuration, visibility/enabled state, time bounds, style metadata and provenance.
- AOI bounds are validated for WGS84 latitude/longitude ranges and persisted separately.
- Spatial object persistence requires source reference and provenance; confidence is constrained to 0..1.
- Map Layer panel can register WiFi and cellular observation layers through the native bridge. This is a registry action; it does not claim that a new spatial geometry renderer is complete.
- Existing street, satellite, terrain and hybrid basemaps remain separate from thematic layers.

## Scientific constraints
- Observer coordinates are not AP/BTS coordinates.
- A registered layer is not a validated observation.
- Geometry CRS, source, method, acquisition time, uncertainty and review status must be retained.

## Pending
- AOI drawing/edit UI and spatial intersection query.
- Time slider connected to persisted time ranges.
- Geometry renderer, object inspector and review workflow.
- Locally bundled Leaflet assets and hardened WebView bridge remain release blockers.


## Increment 10 — Evidence Inspector

The GeoAtlas UI adds an Evidence tab backed by a read-only native query of the 50 most recent `fusion_evaluations`. It displays evaluation status, evaluation time, algorithm/version, evidence count, evidence-quality score, source type/reference, observation time and warnings.

The inspector deliberately labels evidence quality separately from object identity confidence. It does not render a detection marker or claim that an observed source is a verified physical object. Source references remain traceable to the persisted sensor/WiFi/cellular acquisition evidence recorded by the fusion coordinator.

### Evidence Inspector filters (Increment 11)
The Evidence Inspector filters persisted evaluations by source type (SENSOR, WIFI, CELLULAR, ORBITAL, ONLINE) and evaluation-time window (all, 1 hour, 24 hours, 7 days). Source references display the persisted record linkage carried by each evidence item. Filters operate on the returned read-only evaluation feed; they do not mutate stored records.

## Increment 12 — Source Record Detail Inspector

Evidence Inspector now resolves durable record identifiers already stored in `fusion_evaluations.evidence_refs_json`:

- `sensor-reading:<id>` resolves to `sensor_readings` metadata, timestamp, Android accuracy flag, and native values.
- `anchor_observations:<id>` resolves to `anchor_observations` joined with the anchor registry for source identity, display name, RSSI/frequency, freshness, radio age, and observer coordinate metadata.
- Coordinates are explicitly labeled as observer positions; they are never promoted to WiFi AP or cellular tower coordinates.
- Missing/deleted/unresolvable source rows are reported as unavailable; no synthetic records are created.

This increment is read-only against existing records. Database schema remains v7; no new database or destructive migration is introduced.


## Development Increment 13 — live map object layers
- GNSS observer fix triggers a 15 km Overpass lookup for mapped communication towers/masts and Wi-Fi access locations.
- BTS/tower, georeferenced AP records, and mapped Wi-Fi hotspot locations render as separate Leaflet layers with selectable markers.
- Each marker popup shows source identity/tags, source record ID, coordinates, Haversine range, and initial bearing from the observer.
- `app/src/main/assets/wifi_targets.json` is the optional georeferenced AP catalog contract: an array of records with `lat`/`lon` (or `latitude`/`longitude`), and optional `ssid`/`name`, `bssid`/`mac`, `operator`, `technology`. Invalid/missing coordinates are ignored.
- Android Wi-Fi scan records remain observations at the observer location; their BSSID identity is not misrepresented as a physical AP coordinate.
- OSM mapped Wi-Fi access locations are not asserted to be individual radio hardware or detected BSSIDs.
- No synthetic BTS/AP coordinates are generated.
- Network data needs internet access; Overpass is queried with a 15 km radius and a 5-minute refresh interval.
