# B07 — AI Fusion Engine (deterministic evidence-quality baseline)

## Implemented in this increment
- `FusionEngine` computes a deterministic evidence-quality score from source reliability, age, freshness and provenance presence.
- Missing provenance and stale/unconfirmed evidence are excluded and reported as warnings.
- Result status distinguishes insufficient/single-source evidence from multi-source evidence requiring human review.
- Scores are persisted in `fusion_evaluations` with algorithm ID/version, evidence references and warnings.

## Scientific boundary
The score is **not** a probability that an object identity, location or event is correct. It does not fuse coordinates, infer RF direction, identify emitters, or create a physical location. Different evidence types must not be treated as independent unless the source model explicitly establishes independence.

## Pending
- Source-specific reliability calibration using validation datasets.
- Correlation/dependence handling to avoid double counting.
- Uncertainty propagation and temporal association policies.
- Reviewer workflow, explainability UI and reproducible benchmark suite.

## Increment 05 — orchestration boundary

`FusionCoordinator` now provides the persistence boundary between caller-supplied evidence and `FusionEngine`. It records algorithm ID/version, evaluation timestamp, accepted evidence count/quality, status, evidence references, and warnings in `fusion_evaluations`. The coordinator does not discover evidence autonomously and does not infer object identity, coordinates, or probability of detection. Callers must supply timestamps, freshness, reliability, and provenance flags from their own source adapters. Missing provenance and stale evidence remain excluded by the engine.

Verification status: source-level implementation added; JUnit contract tests added; Android/Gradle execution and device integration remain pending.


## Increment 08 — acquisition adapters

`AcquisitionFusionAdapter` now converts confirmed, non-empty WiFi and cellular acquisition batches into provenance-bearing B07 observations. `MainActivity` invokes the adapter only after fresh WiFi observations are persisted, and after a successful non-empty cellular result. Android `getAllCellInfo()` cache semantics remain explicitly represented in provenance.

The baseline reliability value (0.50) is a provisional engineering policy constant, not a calibrated probability or measured sensor accuracy. It must be recalibrated with labelled validation data before scientific interpretation. A fusion evaluation with one source remains `SINGLE_OR_INSUFFICIENT_SOURCE`; it is not a detection or identity claim.


## Increment 09 — SensorBridge evidence callback

SensorBridge now emits a B07 observation only after `insertSensorReading` returns a durable SQLite row ID. The evidence source reference is `sensor-reading:<rowId>` and provenance records Android SensorManager, sensor type, reported accuracy, native units, and the provisional acquisition policy. MainActivity forwards this observation to FusionCoordinator.

The callback is invoked on SensorBridge's serialized writer thread after persistence, not directly from the high-frequency sensor callback. This preserves the ordering invariant: persist first, then create evidence. The provisional reliability value remains an engineering placeholder and must not be interpreted as calibrated probability or object confidence.

Orbital acquisition is not fabricated: an orbital evidence adapter remains pending until a real source connector and source licensing/provenance metadata are configured.

### Increment 11 — source-record linkage
WiFi and cellular batch evidence now carries the exact `anchor_observations` row IDs returned by SQLite (`records=anchor_observations:<id>`). This is a durable source-record link, not a physical AP/BTS coordinate or identity-confidence claim. Sensor evidence continues to reference `sensor_readings` row IDs. No schema version change is required.
