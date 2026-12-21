# Rebuild notes

This repository package is a clean rebuild of the v5.4.0 project scaffold. It retains the product name/version/application ID and reconstructed v5.2.0 WiFi/GNSS baseline contract, and replaces the broken Android SDK workflow with setup-android v4. No release keystore, credentials, database dumps, APKs or other private user data are included.

The v5.4.0 GeoAtlas specification defines a broader product than this initial compile foundation. The remaining modules are explicitly recorded as pending in `KNOWN_LIMITATIONS.md` and `ARCHITECTURE_BASELINE.md`.

## CI SDK setup correction (21 Dec 2026)

Previous GitHub Actions runs failed in Android SDK setup with `Failed to find
package 'tools'` and `sdkmanager` exit code 1. The workflow now uses Android
command-line tools preinstalled on the GitHub-hosted `ubuntu-latest` runner and
installs only `platform-tools`, `platforms;android-36`, and
`build-tools;36.0.0`. It does not request the obsolete SDK package `tools`.

This is a workflow correction, not proof of a successful build. The next CI run
is the verification gate. If it fails, inspect the first failing step and its
complete error text.
