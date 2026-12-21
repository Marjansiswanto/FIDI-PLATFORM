# B04 — MO-CAIE Cellular Intelligence

## Status
Android cell-information acquisition adapter and B03 anchor persistence implemented at source level. Device permission and network compatibility tests pending.

## Source
- `app/src/main/java/id/fidi/wifiscanner/CellularIntelligence.java`
- `app/src/main/java/id/fidi/wifiscanner/AnchorRegistry.java`
- `app/src/main/java/id/fidi/wifiscanner/MainActivity.java`
- `app/src/main/java/id/fidi/wifiscanner/AndroidBridge.java`

## Implemented
- Explicit user-triggered cell scan action.
- Android `TelephonyManager.getAllCellInfo()` adapter.
- Supports GSM, WCDMA, TD-SCDMA, LTE, CDMA and NR cell identity fields when Android/device exposes them.
- Records technology, MCC/MNC where available, area/cell identifiers, radio channel number where available, registered state, dBm and radio observation age.
- Requires fine-location permission; permission denial is reported.
- Persists observed cell identity as `CELL_SECTOR / PARENT / FIXED` and stores observer context separately through B03.
- Does not request IMEI, IMSI, phone number or subscriber identifiers.
- Does not infer physical BTS coordinates from Cell ID or cell identity.

## Data constraints
- EARFCN/UARFCN/ARFCN/NRARFCN are radio channel identifiers, not MHz values; they are retained in metadata rather than stored in the WiFi frequency column.
- Cell identity availability and precision vary by radio technology, Android release, carrier and device.
- On Android Q and later, `getAllCellInfo()` returns cached information and does not force a fresh radio scan; radio age must be checked and the UI must not label it live.
- `NOT_ESTABLISHED` physical position is recorded in provenance.

## Verification pending
- Android build and API compatibility check.
- Runtime permission grant/denial tests on target handset.
- Validate LTE/NR/GSM/WCDMA availability on actual SIM/network.
- Verify repeated observations update the same identity and append observation history.
- Validate timestamps, radio age and signal values against Android diagnostics.
- Verify no subscriber/device identifiers are collected.
