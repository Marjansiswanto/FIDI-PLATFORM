# B10 — Online Intelligence

## Increment 03 implementation
- `OnlineIntelligence` accepts only explicitly registered sources with HTTPS endpoints, source identity, license/terms reference, schema version, attribution, freshness threshold and cache TTL.
- Requests have connect/read timeouts, redirects disabled, JSON Accept header and 2 MiB response cap.
- Cache records retain source ID, payload, content type, retrieval time, expiry, HTTP status and endpoint reference.
- Results distinguish `LIVE_RETRIEVED`, `CACHED`, `SOURCE_NOT_REGISTERED`, `HTTP_UNAVAILABLE_*`, `RESPONSE_TOO_LARGE` and `NETWORK_UNAVAILABLE`.
- No source is preconfigured or represented as live by default. Operators must register an authoritative endpoint and licensing terms.

## Pending
- Source-specific parsers and schema validation.
- Background scheduling, retry/backoff and offline cache UI.
- Per-source domain allowlist and certificate/pinning policy for production.
- Attribution display and legal review of each data source.

## Increment 04 hardening
- Cache keys are required and limited to 256 characters.
- Successful responses must declare a JSON content type and contain a valid JSON object/array before persistence.
- Expiry arithmetic is overflow-checked.
- Expired cache is retained as an explicitly labelled stale fallback on HTTP, content-type, JSON, or network failure; stale data is never returned with a `CACHED` status.
- Redirects remain disabled; HTTPS is mandatory; connect/read timeouts and a 2 MiB response ceiling remain enforced.
- Stale fallback is not equivalent to fresh intelligence. Consumers must inspect the returned status and `retrievedAt`.
