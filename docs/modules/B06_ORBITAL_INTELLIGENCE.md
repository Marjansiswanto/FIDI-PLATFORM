# B06 — Orbital Intelligence (catalog ingestion baseline)

## Implemented in this increment
- `OrbitalIntelligence.CatalogRecord` validates required source identity, source URI, retrieval timestamp and epoch.
- Optional TLE payload is accepted only as a complete two-line pair with structural line prefixes (`1 ` and `2 `).
- Catalog records are stored in the existing application database table `orbital_catalog` with source, retrieval time, license and provenance JSON.
- Records are explicitly marked `CATALOG_ONLY`.

## Deliberate boundaries
- No orbital propagation, pass prediction, live satellite tracking, sensor tasking or RF attribution is implemented here.
- A TLE being present does not mean it is current or validated by an authoritative orbital service.
- No orbital object is mapped as a current observed RF emitter based solely on catalog presence.
- External ingestion transport, source-specific parsers, license review, freshness policy and orbital-element validation remain pending.

## Acceptance work still required
1. Add source-specific import adapters with documented schema and license.
2. Validate TLE checksum, epoch age and NORAD identity against authoritative source metadata.
3. Add import/export tests and device-side persistence tests.
