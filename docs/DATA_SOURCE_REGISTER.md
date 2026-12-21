# Data source register — v5.4.0 foundation

| Source | Current status | Interpretation rule |
|---|---|---|
| Android WiFi scan | Reconstructed adapter; valid BSSID identities are registered by B03 and fresh observations are appended separately | RSSI/range estimates and observer coordinates do not establish physical AP coordinates |
| Android GNSS | Reconstructed adapter | Preserve fix accuracy and timestamp; no marker without valid coordinates |
| Android TelephonyManager cell information | Source adapter implemented for exposed GSM/WCDMA/LTE/CDMA/NR records; handset/network and permissions determine availability | Android cell information may be cached on Android Q+; cell identifiers alone do not establish BTS coordinates |
| Android internal sensors | Acquisition bridge implemented for available accelerometer, gyroscope, magnetometer, light, proximity, gravity, linear acceleration, rotation-vector, significant-motion and step-detector types; handset availability varies | Preserve native units, sensor identity, event timestamp and Android accuracy; phone heading is not RF angle-of-arrival |
| Thermal/satellite products | Import module pending | Thermal anomaly is not confirmed fire |
| DEM/InSAR | Import module pending | Preserve datum, resolution, acquisition time and viewing geometry |

Every external product adapter must preserve source, product ID, acquisition time, resolution, processing level, attribution and terms.
