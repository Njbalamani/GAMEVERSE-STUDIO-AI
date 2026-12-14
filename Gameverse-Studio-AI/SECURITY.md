# Security

- Authentication: JWT bearer tokens; protected API routes; public `/api/public/status` and auth login only.
- Secrets: configure via environment variables; never commit real credentials.
- Uploads: 64MB/file, 80MB/request, SHA-256 checksums, trusted filename ignored for storage path.
- Validation: request DTO validation, global exception handling, CORS allowlist, rate limiting.
- Assets: validate type/size; do not execute uploaded scripts; review before use in builds.
- Reporting: contact repository owner (https://github.com/Njbalamani) for security issues.
