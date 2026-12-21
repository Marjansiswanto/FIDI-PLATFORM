# B07 Evidence Integration — Increment 07

## Implemented
- `FusionCoordinator.evaluateObservations(...)` is the preferred ingress path.
- Observations are normalized by `EvidenceFactory.createBatch(...)` before evaluation.
- Normalized evidence is persisted through the existing `fusion_evaluations` table.
- Source type is allow-listed: SENSOR, WIFI, CELLULAR, ORBITAL, ONLINE.
- Source reference and provenance reference are retained together for audit.
- Future-dated observations are marked not fresh; they are not silently treated as current.

## Adapter contract
Each acquisition adapter must provide an explicit source type, source reference, provenance reference, observed timestamp, source reliability from a documented source policy, and acquisition-confirmed flag. The integration layer does not invent reliability, physical coordinates, AP/BTS identity, or confidence.

## Verification boundary
This increment adds the orchestration entry point and contract tests. It does not claim that every Android acquisition callback is already wired to this method. Device acquisition-to-fusion wiring remains an integration acceptance task.
