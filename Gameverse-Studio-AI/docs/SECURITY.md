# Security

- JWT HS256 bearer authentication with configurable secret/TTL; protected project routes with role checks.
- Public endpoints: login, public status.
- Validation: Jakarta Bean Validation on records; `GlobalExceptionHandler` returns safe JSON errors.
- CORS allowlist via `CORS_ORIGINS`; rate limiting via configurable capacity/window.
- Passwords hashed; seed credentials are demo-only and must be changed.
- Uploads: type/size limits, generated storage keys, JWT-protected content access, no path traversal from filenames.
- Assets: no script execution; GLB parsed locally in browser; review workflow before approval.
- Secrets: environment/example files only; no credentials committed.
- Remaining: Redis rate limiting and PostgreSQL path are configured but not runtime-verified in this environment; see `TESTING.md`.