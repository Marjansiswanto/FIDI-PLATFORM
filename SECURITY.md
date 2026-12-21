# Security Policy — FIDI-SCIE WiFi Radar Map

## Scope
This repository contains a reconstructed Android source baseline for FIDI-SCIE WiFi Radar Map v5.4.0. It is not a claim that every planned GeoAtlas subsystem is implemented or production-ready.

## Reporting
Do not publish credentials, private device data, precise personal location histories, or exploitable details in public issues. Report security concerns privately to the repository owner through a channel they designate.

## Repository rules
- Never commit Android signing keystores, passwords, access tokens, API keys, private certificates, `.env` files, personal database files, or device exports.
- Keep release signing material outside the repository. If CI signing is later approved, use protected GitHub Actions secrets and restricted environments.
- Treat imported GeoJSON, sensor payloads, model output, and external service responses as untrusted input.
- Minimize collection of identifiers and precise location. Obtain clear user consent before any data is uploaded or used for model training.
- Do not log secrets or unnecessary personal data.
- Review third-party map, tile, and library terms before deployment or caching.

## Known limitations
- The app currently uses a local WebView asset with Leaflet loaded from a remote CDN; the map requires network access for CDN and tile resources.
- The Android JavaScript bridge is intended for the bundled local map only. Do not load arbitrary remote pages in this WebView.
- This reconstruction has not yet passed device-level security or runtime testing.
