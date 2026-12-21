# FIDI-SCIE Repository Security Baseline (FRSB) v1.0

## Mandatory controls
1. `.gitignore` excludes local secrets, signing files, build outputs, IDE state, and local databases.
2. `.env.example` documents configuration keys without real values.
3. `SECURITY.md` describes reporting and repository handling rules.
4. `README.md` states build prerequisites, provenance, and known limitations.
5. GitHub Actions validates the debug build and unit tests.
6. Enable GitHub secret scanning / push protection where available.
7. Protect `main`: require pull request review and passing CI; restrict force pushes and deletion.
8. Keep release keystores outside Git and source archives. Release signing is a separately approved workflow.

## WebView bridge hardening gate
The current map asset loads Leaflet JavaScript from an external CDN while `MainActivity` exposes a JavaScript interface to the WebView. Before production release, vendor and pin the Leaflet assets locally or replace the interface with an origin-scoped messaging mechanism. Do not treat the current external-script/Java-bridge arrangement as production-hardened.

## Important distinction
`.gitignore` prevents accidental tracking by normal Git operations. It does not encrypt files, prevent local access, or remove a secret already committed. If a secret is committed, revoke/rotate it and remove it from repository history using a controlled procedure.

## Current status
Repository files provide the baseline documentation and ignore rules. GitHub repository settings (branch protection, secret scanning, and push protection) must be enabled and verified in GitHub; they cannot be asserted from this source archive.
