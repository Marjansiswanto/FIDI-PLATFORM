# B03 — Anchor Registry

## Status
Local registry and WiFi observation association implemented at source level. Device/database verification pending.

## Source
- `app/src/main/java/id/fidi/wifiscanner/AnchorRegistry.java`
- `app/src/main/java/id/fidi/wifiscanner/ScanDb.java`
- `app/src/main/java/id/fidi/wifiscanner/MainActivity.java`

## Implemented behavior
- Creates an app-installation-scoped observer identity using a random UUID; does not use hardware serial or IMEI.
- Registers the Android edge observer as `EDGE_NODE / CHILD / MOBILE`.
- Registers valid observed WiFi BSSIDs as `WIFI_AP / REFERENCE / UNKNOWN`.
- Records repeated observations separately only when Android reports a fresh scan broadcast; cached results remain display-only.
- Stores observer coordinates, observer accuracy, RSSI, frequency, capabilities, freshness, radio age and source.
- Rejects malformed BSSID values and Android's common masked/zero BSSID placeholders.
- Does not store observer coordinates as the physical coordinates of the WiFi AP.

## Database
- Uses the same existing `fidi_wifi_survey.db`.
- Schema version advances additively from 4 to 5.
- Adds `anchors` and `anchor_observations` with indexes.
- Existing observations, sensor readings and GeoAtlas tables are retained.
- `anchors` intentionally has no physical coordinate columns in this increment.

## Not yet implemented
- BTS parent-anchor registration and MO-CAIE association.
- External trusted anchor catalogs.
- Anchor lifecycle review, confidence scoring and position validation workflow.
- Full lineage UI and anchor inspector.

## Verification required
- Build and run on Android.
- Confirm one observer anchor is created per app installation.
- Confirm repeated BSSID scans update one anchor and append observation rows.
- Confirm masked/invalid BSSID is rejected.
- Confirm no AP physical coordinate is inferred.
- Test schema upgrade against a backup copy of the real v5.3.0 database.
