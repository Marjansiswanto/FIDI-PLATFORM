# B02 — Android Internal Sensor Bridge

## Status
Source implementation added in this increment. Device verification is pending.

## Source
- `app/src/main/java/id/fidi/wifiscanner/SensorBridge.java`
- `app/src/main/java/id/fidi/wifiscanner/ScanDb.java`
- `app/src/main/java/id/fidi/wifiscanner/MainActivity.java`
- `app/src/main/assets/map.html`

## Behavior
- Discovers supported Android default sensors at runtime.
- Registers available sensors while the Activity is resumed and unregisters on pause.
- Requests Android `ACTIVITY_RECOGNITION` permission on API 29+ for activity-related sensor access; registration failures are caught so other sensors can continue.
- Supports accelerometer, gyroscope, magnetometer, uncalibrated gyro/accelerometer/magnetometer, light, proximity, gravity, linear acceleration, rotation vector, game rotation vector, significant motion and step detector when exposed by the handset.
- Persists no more than one sample per sensor per second to control database growth.
- Stores sensor type/name/vendor, event epoch timestamp, elapsed-realtime timestamp, Android accuracy and raw values JSON.
- Does not convert native sensor values into calibrated or fused measurements.
- Reports actual availability to the map's Status panel.

## Database
- Uses the existing `fidi_wifi_survey.db`.
- Schema version increases from 3 to 4.
- Adds `sensor_readings` and its `(sensor_type, observed_at)` index using `CREATE TABLE IF NOT EXISTS`.
- Does not drop or replace existing tables.

## Verification still required
- Build with Android SDK/Gradle.
- Test sensor discovery on the target handset.
- Confirm `sensor_readings` rows are written and timestamps are sensible.
- Verify Activity pause/resume and database close behavior.
- Measure battery/thermal impact during an extended capture.
- Test migration against a backup copy of the real v5.3.0 database.

## Interpretation constraints
Sensor availability differs by handset. Raw values retain Android sensor units and calibration characteristics. Magnetometer/rotation data are not RF AoA measurements and do not establish WiFi AP or BTS coordinates.
