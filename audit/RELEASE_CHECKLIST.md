# v5.4.0 Release Checklist

- [ ] Confirm v5.3.0 versionCode and signing lineage.
- [ ] GitHub Actions debug build passes.
- [ ] Unit tests pass.
- [ ] Review source manifest and APK SHA-256.
- [ ] Install debug APK on target Android device.
- [ ] Verify WiFi scan freshness/cache status and local persistence.
- [ ] Verify B02 sensor availability, runtime permission handling, sample persistence, and lifecycle pause/resume.
- [ ] Verify B03 observer anchor identity, WiFi BSSID registration, and separate observer-position observations.
- [ ] Verify B04 cellular permission handling, cell cache age, supported radio identity fields and no BTS coordinate inference.
- [ ] Run `python3 tools/validate_project.py` and verify all source manifest hashes.
- [ ] Verify GNSS permission denial, unavailable, stale, and valid-fix behavior.
- [ ] Verify map navigation and basemap switching on phone resolution.
- [ ] Verify no legacy observations are lost in migration.
- [ ] Verify CSV export implementation or explicitly retain as deferred.
- [ ] No unresolved critical/high defects.
- [ ] User approves any release signing or Play Store upload.

A checkbox may be marked complete only with evidence.
