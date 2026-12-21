# B08 — Data Infrastructure

## Increment 03 — schema v7
- Database identity remains `fidi_wifi_survey.db`.
- Schema advances additively from v6 to v7. No table is dropped or rebuilt.
- Adds `thematic_layers` and `areas_of_interest` for GeoAtlas configuration.
- Adds `online_sources` and `online_cache` for registered connector metadata and bounded response caching.
- Existing observations, sensors, anchors, spatial objects, orbital catalog and fusion evaluations remain intact.

## Remaining acceptance work
- Test migration against a backed-up real v5.3/v5.4 database on handset.
- Add backup/restore and integrity-check workflow.
- Add repository export/import, sync queue integration, retention and corruption recovery.

## Increment 04 — online cache resilience
- Expired cache entries are retained for controlled stale fallback when the remote source is unavailable or returns invalid content.
- The fetch result status distinguishes fresh live data, valid cache, and stale fallback states.
- No cache purge or destructive migration was introduced.
