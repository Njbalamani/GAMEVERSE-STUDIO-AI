# System Architecture

```mermaid
flowchart LR
  UI[React SPA :5173/80] -->|JWT /api| API[Spring Boot API :8081/8080]
  API -->|JPA| PG[(PostgreSQL or H2)]
  API -->|cache/rate limit| RDIS[(Redis)]
  API -->|HTTP JSON| AI[FastAPI AI engine :8001/8000]
  API --> FS[(storage/assets)]
  API --> WS[STOMP WebSocket]
```

## Boundaries

- Browser SPA: presentation and Three.js viewport. No business rules.
- Spring API: authentication, authorization, validation, persistence, readiness/release rules, audit.
- AI engine: stateless deterministic analysis; never writes to project data.
- Storage: local filesystem with generated keys and SHA-256 per version.
- Database: JPA entities; Flyway `V1__init.sql` for PostgreSQL profile.

## Request workflow

```mermaid
sequenceDiagram
  participant U as User
  participant F as Frontend
  participant B as Backend
  participant A as AI engine
  participant D as Database
  U->>F: action
  F->>B: /api/... + Bearer JWT
  B->>D: authorized read/write
  B-->>F: DTO JSON
  F->>B: POST /projects/{id}/ai/...
  B->>A: contextual JSON
  A-->>B: result + confidence + model meta
  B->>D: persist analysis audit
  B-->>F: AI DTO
```

See `TECHNICAL_ARCHITECTURE.md` for detail and `TESTING.md` for verified paths.