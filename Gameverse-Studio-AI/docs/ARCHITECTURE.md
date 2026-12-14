# Architecture

## Services

```
Browser (React SPA, Three.js)
   |  /api  (JWT bearer)
   v
nginx / Vite dev proxy
   v
Spring Boot API (:8080)  ---> FastAPI AI service (:8000)
   |        |
   |        +--> file storage (assets, SHA-256 per version)
   +--> PostgreSQL (Flyway V1 schema in postgres profile)
   +--> Redis (rate limiting / cache)
```

## Backend layers

- `web/` controllers (auth, projects, design, scenes, assets, levels, testing, releases, multiplayer, AI, webhooks, public).
- `service/` domain logic, permission checks, readiness computation, AI orchestration.
- `domain/` JPA entities and enums (single source of truth for states).
- `repository/` Spring Data repositories.
- `config/` security (JWT filter, rate limit), CORS, WebSocket, seeder.
- `web/dto/Dtos.java` consolidated request/response records.

Readiness is computed from real rows only: executions, failed executions, open/critical bugs, crash reports, build/release state. With no executions it returns `INSUFFICIENT_DATA` and release approval is blocked.

## AI service

Deterministic baseline:
- `evaluate`/`models` expose model metadata and evaluation info.
- `classify/asset`, `classify/bug`, `analyze/crash` return label + confidence + missing-information hints.
- `narrative/check`, `narrative/generate` validate and draft narrative with templates.
- `search/assets` uses TF-IDF cosine similarity over workspace asset metadata.
- `release/risk` scores supplied readiness context, capped at `INSUFFICIENT_DATA` when executions are absent.
- `assistant` retrieves from documents/worlds/characters and cites sources; no match => explicit no-answer.

The backend always passes `notes: ""` style defaults because the AI service rejects nulls for string fields.

## Scene Studio

React Three Fiber viewport with primitive objects. Scenes are persisted as JSON (objects, lighting, camera) with version history and restore. GLB import uses `GLTFLoader`; export uses `GLTFExporter` and downloads entirely in the browser. No arbitrary server-side file execution.

## Security

- JWT bearer tokens (HS256), 12h TTL, secret via env.
- Method-level project role checks; public endpoints limited to status/auth.
- Upload limits 64MB/file, 80MB/request; checksums stored per version.
- Filenames never trusted for storage paths; generated storage keys.
- Rate limiting filter with configurable capacity/window.
- CORS restricted to configured origins.

## Known environment limitations

- Docker daemon could not be started in the build environment, so container startup was not executed; compose is validated syntactically.
- Local PostgreSQL/Redis were unavailable; the PostgreSQL/Flyway path is reviewed statically against `V1__init.sql` but not executed locally.
- Assistant/risk answers are deterministic and intentionally conservative, not generative predictions.
