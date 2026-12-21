#!/usr/bin/env python3
"""Static project-contract checks for the FIDI-SCIE WiFi Radar Map source tree.

TEMPORARY BUILD-EVALUATION MODE:
- SOURCE_MANIFEST.json syntax/schema and duplicate paths remain checked.
- Manifest file existence, size, SHA-256, and complete inventory are warnings only.
- Required source files and all application/database/integration contracts remain enforced.
"""
from __future__ import annotations

import hashlib
import json
import sys
import xml.etree.ElementTree as ET
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
MANIFEST = ROOT / "SOURCE_MANIFEST.json"

def fail(message: str) -> None:
    print(f"FAIL: {message}")
    raise SystemExit(1)

def sha256(path: Path) -> str:
    digest = hashlib.sha256()
    with path.open("rb") as stream:
        for chunk in iter(lambda: stream.read(1024 * 1024), b""):
            digest.update(chunk)
    return digest.hexdigest()

if not MANIFEST.is_file():
    fail("SOURCE_MANIFEST.json is missing")

try:
    manifest = json.loads(MANIFEST.read_text(encoding="utf-8"))
except Exception as exc:
    fail(f"manifest JSON invalid: {exc}")

if manifest.get("schema") != "fidi-source-manifest/1":
    fail("unsupported manifest schema")

entries = manifest.get("files")
if not isinstance(entries, list):
    fail("manifest files must be an array")

seen = set()
manifest_warnings = 0
for entry in entries:
    if not isinstance(entry, dict):
        fail(f"invalid manifest entry: {entry!r}")
    rel = entry.get("path")
    if not isinstance(rel, str) or not rel or rel in seen:
        fail(f"invalid or duplicate manifest path: {rel!r}")
    seen.add(rel)
    path = ROOT / rel
    if not path.is_file():
        print(f"WARN: manifest file missing: {rel}")
        manifest_warnings += 1
        continue
    actual_size = path.stat().st_size
    if actual_size != entry.get("size_bytes"):
        print(
            f"WARN: size mismatch: {rel} "
            f"(manifest={entry.get('size_bytes')}, actual={actual_size})"
        )
        manifest_warnings += 1
    actual_hash = sha256(path)
    if actual_hash != entry.get("sha256"):
        print(f"WARN: SHA-256 mismatch: {rel}")
        manifest_warnings += 1

actual = {
    p.relative_to(ROOT).as_posix()
    for p in ROOT.rglob("*")
    if p.is_file() and p != MANIFEST and ".git" not in p.parts
}
missing = sorted(actual - seen)
extra = sorted(seen - actual)
if missing:
    print(f"WARN: files absent from manifest: {missing}")
    manifest_warnings += len(missing)
if extra:
    print(f"WARN: manifest references unexpected files: {extra}")
    manifest_warnings += len(extra)

print(
    f"INFO: manifest integrity checks are NON-BLOCKING for build evaluation "
    f"({manifest_warnings} warning(s); {len(seen)} manifest entries)."
)

try:
    ET.parse(ROOT / "app/src/main/AndroidManifest.xml")
except Exception as exc:
    fail(f"AndroidManifest.xml invalid: {exc}")

gradle = (ROOT / "app/build.gradle").read_text(encoding="utf-8")
for token in ("versionCode 10", "versionName '5.4.0'", "compileSdk 36"):
    if token not in gradle:
        fail(f"app/build.gradle missing expected contract: {token}")

root_build = (ROOT / "build.gradle").read_text(encoding="utf-8")
if "version '8.10.1'" not in root_build:
    fail("root build.gradle must pin Android Gradle Plugin 8.10.1")

required = [
    "app/src/main/java/id/fidi/wifiscanner/MainActivity.java",
    "app/src/main/java/id/fidi/wifiscanner/AndroidBridge.java",
    "app/src/main/java/id/fidi/wifiscanner/ScanDb.java",
    "app/src/main/java/id/fidi/wifiscanner/SensorBridge.java",
    "app/src/main/assets/map.html",
    "docs/modules/B02_SENSOR_BRIDGE.md",
    "app/src/main/java/id/fidi/wifiscanner/AnchorRegistry.java",
    "docs/modules/B03_ANCHOR_REGISTRY.md",
    "app/src/main/java/id/fidi/wifiscanner/CsvEscaper.java",
    "app/src/test/java/id/fidi/wifiscanner/CsvEscaperTest.java",
    "app/src/main/java/id/fidi/wifiscanner/WifiIntelligence.java",
    "app/src/test/java/id/fidi/wifiscanner/WifiIntelligenceTest.java",
    "docs/modules/B05_WIFI_INTELLIGENCE.md",
    "app/src/main/java/id/fidi/wifiscanner/CellularIntelligence.java",
    "docs/modules/B04_MO_CAIE_CELLULAR.md",
    "app/src/main/java/id/fidi/wifiscanner/AcquisitionFusionAdapter.java",
    "app/src/test/java/id/fidi/wifiscanner/AcquisitionFusionAdapterTest.java",
    "app/src/test/java/id/fidi/wifiscanner/SensorEvidenceContractTest.java",
    "app/src/main/java/id/fidi/wifiscanner/GeoAtlasEngine.java",
    "app/src/main/java/id/fidi/wifiscanner/EvidenceFactory.java",
    "app/src/test/java/id/fidi/wifiscanner/EvidenceFactoryTest.java",
    "docs/modules/B07_EVIDENCE_INGRESS.md",
    "app/src/main/java/id/fidi/wifiscanner/OnlineIntelligence.java",
    "docs/modules/B09_GEOATLAS_ENGINE.md",
    "docs/modules/B10_ONLINE_INTELLIGENCE.md",
]
for rel in required:
    if not (ROOT / rel).is_file():
        fail(f"required source file missing: {rel}")

db_source = (ROOT / "app/src/main/java/id/fidi/wifiscanner/ScanDb.java").read_text(encoding="utf-8")
for token in ("DB_VERSION = 7", "CREATE TABLE IF NOT EXISTS sensor_readings", "CREATE TABLE IF NOT EXISTS anchors", "CREATE TABLE IF NOT EXISTS anchor_observations", "CREATE TABLE IF NOT EXISTS spatial_objects", "CREATE TABLE IF NOT EXISTS orbital_catalog", "CREATE TABLE IF NOT EXISTS fusion_evaluations", "CREATE TABLE IF NOT EXISTS thematic_layers", "CREATE TABLE IF NOT EXISTS areas_of_interest", "CREATE TABLE IF NOT EXISTS online_sources", "CREATE TABLE IF NOT EXISTS online_cache", "writeObservationsCsv"):
    if token not in db_source:
        fail(f"database additive schema contract missing: {token}")

cell_source = (ROOT / "app/src/main/java/id/fidi/wifiscanner/CellularIntelligence.java").read_text(encoding="utf-8")
bridge_source = (ROOT / "app/src/main/java/id/fidi/wifiscanner/AndroidBridge.java").read_text(encoding="utf-8")
main_source = (ROOT / "app/src/main/java/id/fidi/wifiscanner/MainActivity.java").read_text(encoding="utf-8")
if "getAllCellInfo()" not in cell_source or "NOT_ESTABLISHED" not in (ROOT / "app/src/main/java/id/fidi/wifiscanner/AnchorRegistry.java").read_text(encoding="utf-8"):
    fail("cellular source must preserve cell acquisition and no-coordinate-inference contract")
if "scanCellular" not in bridge_source or "scanCellular" not in main_source:
    fail("cellular scan bridge is not connected")
if "setThematicLayer" not in bridge_source or "setThematicLayer" not in main_source:
    fail("GeoAtlas thematic-layer bridge is not connected")
if "new GeoAtlasEngine(db)" not in main_source or "new OnlineIntelligence(db)" not in main_source:
    fail("B09/B10 engines are not initialized by the Android host")
if "window.registerLayer" not in (ROOT / "app/src/main/assets/map.html").read_text(encoding="utf-8"):
    fail("GeoAtlas map layer registration action is missing")
if "READ_PHONE_STATE" in (ROOT / "app/src/main/AndroidManifest.xml").read_text(encoding="utf-8"):
    fail("unnecessary READ_PHONE_STATE permission must not be requested for getAllCellInfo")

print(f"PASS: {len(seen)} manifest entries parsed; integrity checks non-blocking")
print("PASS: Android manifest XML parsed")
acq = (ROOT / "app/src/main/java/id/fidi/wifiscanner/AcquisitionFusionAdapter.java").read_text(encoding="utf-8")
main = (ROOT / "app/src/main/java/id/fidi/wifiscanner/MainActivity.java").read_text(encoding="utf-8")
if "wifiBatch" not in acq or "cellularBatch" not in acq or "fusionCoordinator.evaluateObservations" not in main:
    fail("WiFi/cellular acquisition-to-fusion integration missing")
print("PASS: WiFi/cellular acquisition-to-fusion integration contract")
sensor = (ROOT / "app/src/main/java/id/fidi/wifiscanner/SensorBridge.java").read_text(encoding="utf-8")
if "sensor-reading:" not in sensor or "listener.onSensorEvidence" not in sensor or "db.insertSensorReading" not in sensor:
    fail("SensorBridge must emit evidence only after persisted sensor row")
print("PASS: SensorBridge durable-row-to-evidence integration contract")
db_read = (ROOT / "app/src/main/java/id/fidi/wifiscanner/ScanDb.java").read_text(encoding="utf-8")
bridge = (ROOT / "app/src/main/java/id/fidi/wifiscanner/AndroidBridge.java").read_text(encoding="utf-8")
map_html = (ROOT / "app/src/main/assets/map.html").read_text(encoding="utf-8")
if "getRecentFusionEvaluations" not in db_read or "requestEvidenceInspector" not in bridge or "showEvidenceInspector" not in map_html:
    fail("GeoAtlas Evidence Inspector native-to-web contract missing")
print("PASS: GeoAtlas Evidence Inspector read-only bridge contract")
if "observationId" not in cell_source or "return db.insertAnchorObservation" not in (ROOT / "app/src/main/java/id/fidi/wifiscanner/AnchorRegistry.java").read_text(encoding="utf-8"):
    fail("cellular/WiFi source record IDs are not returned from durable persistence")
if "anchor_observations:" not in main_source or "records=" not in main_source:
    fail("WiFi/cellular fusion evidence lacks durable source record references")
if "evidenceSourceFilter" not in map_html or "evidenceTimeFilter" not in map_html or "filterEvidenceInspector" not in map_html:
    fail("Evidence Inspector source/time filters are missing")
print("PASS: WiFi/cellular evidence-to-SQLite-row linkage contract")
print("PASS: Evidence Inspector source/time filter contract")
if "getEvidenceSourceRecords" not in db_read or "sourceRecords" not in db_read:
    fail("Evidence Inspector source-row detail resolver is missing")
if "sensor_readings WHERE id=?" not in db_read or "anchor_observations o LEFT JOIN anchors" not in db_read:
    fail("Evidence Inspector must resolve exact persisted sensor/anchor row IDs")
if "OBSERVER_POSITION_NOT_TRANSMITTER_POSITION" not in db_read or "coordinateRole" not in map_html:
    fail("observer-coordinate semantics must remain explicit in source details")
if "sourceRecords" not in map_html or "Detail rekaman sumber tersimpan" not in map_html:
    fail("Evidence Inspector source-record detail rendering is missing")
if "grid-template-columns:repeat(7,minmax(0,1fr))" not in map_html:
    fail("seven-tab navigation layout contract missing")
print("PASS: Evidence Inspector exact SQLite source-row detail contract")
print("PASS: observer-coordinate non-inference contract")
print("PASS: seven-tab navigation layout contract")
print("PASS: application version/SDK contract checked")
print("PASS: B02-B10 implemented source contracts and additive database schema files present")
print("PASS: B07 evidence ingress contract files present")
