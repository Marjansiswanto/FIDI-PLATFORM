# B07 Evidence Ingress — Increment 06

`EvidenceFactory` is the normalized ingress boundary between source adapters and `FusionEngine`.

## Contract
- Accepted source classes: `SENSOR`, `WIFI`, `CELLULAR`, `ORBITAL`, `ONLINE`.
- Each observation must carry a non-empty source reference and provenance reference.
- Timestamp must be positive; reliability must be explicitly supplied within `[0,1]`.
- Acquisition must be confirmed and age must be within the caller-supplied freshness window for `fresh=true`.
- Future timestamps are treated as not fresh.
- Unknown source classes and missing provenance are rejected.
- Factory does not derive physical coordinates, object identity, RF angle, or probability from RSSI/cell IDs/catalog metadata.

## Reliability policy
Reliability is supplied by the adapter/policy layer. Values are not calibrated scientific probabilities and must not be hard-coded as universal truth. Each deployment should maintain a versioned source policy and evaluate it against ground-truth datasets before operational use.

## Integration status
This increment supplies and tests the ingress contract. Concrete Android acquisition callbacks are not yet all routed through this factory; that wiring remains a separate integration task. Android runtime and JUnit Gradle execution remain pending.

## Increment 07 coordinator integration
`FusionCoordinator.evaluateObservations(...)` now provides the preferred ingress route: it converts the supplied observations with `EvidenceFactory.createBatch(...)`, then evaluates and persists them using the existing `fusion_evaluations` table. Source adapters must still supply documented reliability and acquisition confirmation. This does not claim all Android callbacks are wired automatically.
