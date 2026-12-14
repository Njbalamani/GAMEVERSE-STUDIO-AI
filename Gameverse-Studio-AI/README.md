<div align="center">

<img src="assets/branding/logo.svg" width="110" alt="GAMEVERSE STUDIO AI logo" />

# GAMEVERSE STUDIO AI — Technical Handbook

**Application root:** `Gameverse-Studio-AI/` · **Version:** 1.0.0 · **Copyright (c) 2026 N J Bala Manikantan** · [Author](https://github.com/Njbalamani)

[← Repository landing page](../README.md)

</div>

![Studio hero](assets/branding/hero-banner.svg)

---

## 1. Project overview

GAMEVERSE STUDIO AI is a full-stack, browser-based game production workspace. It combines project governance, design authoring, a 3D scene editor, asset versioning, QA evidence, release gates, telemetry and an advisory AI engine. This document is the developer handbook: it explains what is actually implemented, how to run it, where code lives, and what is intentionally not present.

## 2. Problem statement

Creative work is scattered. Design notes do not follow the level they describe; art files lose version context; QA evidence is disconnected from release approvals; generative tools cannot answer "what is true in this project?" The platform keeps each artifact connected to a project, a user and an audit trail, and makes AI answer only from stored context.

## 3. Technical objectives and scope

| Objective | Status | Where |
|---|---|---|
| JWT auth, roles, audited project operations | Implemented | `backend/.../config`, `web`, `service` |
| Design documents, characters, worlds, quests | Implemented | `DesignController`, `DesignService` |
| 3D scene editor with versions + GLB | Implemented | `frontend/src/three/SceneEditor.tsx` |
| Versioned asset vault + semantic search | Implemented | `AssetController`, AI engine |
| Level design + review | Implemented | `LevelController` |
| QA/readiness/release gates | Implemented | `TestingService`, `ReleaseService` |
| Telemetry with SYNTHETIC flag | Implemented | `MultiplayerService` |
| Deterministic AI advisory engine | Implemented | `ai-engine/app/main.py` |
| Native runtime, scripting VM, physics, terrain gen, authoritative multiplayer, AI mesh generation | Planned | Not in source |

## 4. Complete system architecture

```mermaid
flowchart LR
  UI[React SPA] -->|Bearer JWT| API[Spring Boot API]
  API --> DB[(H2 / PostgreSQL)]
  API --> CACHE[(Redis config)]
  API --> FILES[(storage/assets)]
  API --> AI[FastAPI AI engine]
  UI --> WS[STOMP endpoint]
```

Boundaries: the SPA owns only presentation; the API owns authorization and all state transitions; the AI engine is stateless/advisory and never writes project data; storage holds generated asset keys and checksums; the database holds relational metadata and audit records. See [SYSTEM_ARCHITECTURE.md](docs/SYSTEM_ARCHITECTURE.md).

## 5. Frontend architecture

`frontend/src/main.tsx` mounts the app; `App.tsx` declares routes; `state/AuthContext.tsx` stores the JWT in `localStorage` under `gameverse.token`; `api/client.ts` adds the bearer header and normalizes errors; `components/ui.tsx` provides the shared design system (Panel, Badge, Modal, Field, StatCard, Ring, useAsync); `styles/global.css` defines the obsidian/neon visual identity. Pages: `DashboardPage`, `ProjectsPage`, `ProjectOverviewPage`, `DesignPage`, `ScenesPage`, `AssetsPage`, `LevelsPage`, `TestingPage`, `ReleasesPage`, `MultiplayerPage`, `AIPage`, `AssistantPage`, `LoginPage`.

## 6. Backend architecture

Spring Boot 3.3 / Java 21. Layer map:

| Package | Responsibility |
|---|---|
| `web/` | REST controllers, DTO validation, error mapping |
| `service/` | Domain rules, permissions, readiness, AI orchestration |
| `domain/` | JPA entities and enums (single source of truth for states) |
| `repository/` | Spring Data queries |
| `config/` | Security/JWT, CORS, rate limit, WebSocket, seeder |
| `web/dto/Dtos.java` | Consolidated records for all API contracts |

## 7. AI/ML architecture

`ai-engine/app/main.py` exposes health, models, evaluation, summarization, asset/bug classification, crash analysis, narrative check/generation, TF-IDF asset search, release risk and assistant. All engines are deterministic rules or TF-IDF; there are no downloaded weights, API keys or training jobs. Backend wraps calls with project context and writes an `ai_analysis` row. See [AI_ML_ARCHITECTURE.md](docs/AI_ML_ARCHITECTURE.md) and [GAME_AI_SYSTEMS.md](docs/GAME_AI_SYSTEMS.md).

## 8. Game engine architecture

A browser runtime built with React Three Fiber. There is no standalone engine executable. Scene data is JSON (objects, transforms, camera, lighting) persisted by the backend with versions; the runtime renders it through Three.js/WebGL. See [GAME_ENGINE_ARCHITECTURE.md](docs/GAME_ENGINE_ARCHITECTURE.md).

## 9. 2D/3D rendering architecture

3D: `Canvas`, primitive meshes, `OrbitControls`, ambient/directional lights, grid, object inspector. GLB import uses `GLTFLoader`; export uses `GLTFExporter` in the browser. 2D presentation is CSS/SVG-based; there is no separate 2D game canvas renderer. See [THREE_D_RENDERING.md](docs/THREE_D_RENDERING.md).

## 10. World-building architecture

`World` holds lore/description; `Level` links to a world and stores difficulty, environment, objectives, spawn points, checkpoints and approval state as JSON fields. Scene composition lives in the scene editor. Terrain generation is planned. See [WORLD_BUILDER.md](docs/WORLD_BUILDER.md).

## 11. Asset management architecture

Multipart upload → validation → SHA-256 → generated storage key → immutable `asset_version` → review transition. Download is authenticated. Semantic search sends metadata to the AI engine and returns ranked matches. See [ASSET_MANAGEMENT.md](docs/ASSET_MANAGEMENT.md).

## 12. Database architecture

Dev: H2 in PostgreSQL mode with `ddl-auto=update`. Container/production: PostgreSQL 16 with `ddl-auto=validate` and Flyway `backend/src/main/resources/db/migration/V1__init.sql`. Redis is configured for rate limiting/cache. Entities and relations are documented in [DATABASE_DESIGN.md](docs/DATABASE_DESIGN.md).

## 13. API documentation

All endpoints except login and public status require `Authorization: Bearer <token>`. Full reference: [API_DOCUMENTATION.md](docs/API_DOCUMENTATION.md). Contracts are Java records in `backend/src/main/java/com/gameverse/studio/web/dto/Dtos.java`.

## 14. Authentication and authorization

`POST /api/auth/login` uses `{usernameOrEmail,password}` and returns `{token,user}`. JWT HS256 with configurable secret and TTL. Project-scoped operations check membership/role. Errors: 401 unauthenticated, 403 insufficient role. Demo seed: `admin@gameverse.studio` / `Admin@12345` (OWNER).

## 15. Game creation workflows

Project → documents/characters/worlds → levels → scenes/assets → QA evidence → readiness gate → builds/releases. Each step is described in [GAME_CREATION_WORKFLOW.md](docs/GAME_CREATION_WORKFLOW.md).

## 16. Scene management

Scenes are saved as versioned JSON; the UI lists scenes, opens the editor, saves a new version and restores a prior version. Version rows record author and timestamp.

## 17. Game object management

Primitive objects (mesh, position, rotation, scale, material colour) are edited in the inspector and serialized into scene JSON. Object creation from GLB is supported via local file import. No arbitrary code is attached to objects.

## 18. Character management

`Character` records (name, role, biography, traits, links) are managed in Design Studio and used as retrieval context for the assistant and narrative drafts.

## 19. Animation workflows

Animation assets can be uploaded and categorized, but no animation playback/clip editor is implemented. Runtime animation is planned.

## 20. Physics and collision

Not implemented in the runtime. Level spawn/checkpoint JSON is metadata only. Planned: rigid bodies, colliders, triggers.

## 21. Environment generation

Manual environment description and primitive composition are implemented. Procedural generation is planned.

## 22. Terrain generation

Not implemented. Planned.

## 23. AI-powered game logic

Advisory only: narrative drafts, classification, triage, crash signatures, risk and retrieval answers. AI cannot change game state or approve releases. See [GAME_AI_SYSTEMS.md](docs/GAME_AI_SYSTEMS.md).

## 24. Multiplayer architecture

Telemetry ingestion/summary, LIVE_IMPORT vs SYNTHETIC source, STOMP endpoint configured. Authoritative sessions/synchronization are planned. See [MULTIPLAYER_ARCHITECTURE.md](docs/MULTIPLAYER_ARCHITECTURE.md).

## 25. Game publishing and export

Scene GLB/JSON export and release records are implemented. Actual artifact distribution is delegated to an external build adapter through the build webhook; the studio does not execute builds itself.

## 26. Asset importing and processing

See [ASSET_MANAGEMENT.md](docs/ASSET_MANAGEMENT.md). Accepted: MODEL_3D, TEXTURE, ANIMATION, AUDIO, MUSIC, VIDEO, OTHER. No untrusted remote fetching or script execution.

## 27. Rendering pipelines

Scene state → R3F → Three.js WebGL; GLB in/out through glTF loaders. No custom shader or post-processing pipeline.

## 28. User project management

Projects carry slug, genre, engine, platforms, status, members, milestones and activity events; the dashboard aggregates counts and readiness.

## 29. Notifications and collaboration

Audit/activity feed and role-based membership are implemented. STOMP WebSocket transport is configured. Email/push notifications are not implemented.

## 30. Data validation

Bean Validation on records (e.g. target engine max 160, error rate 0-1), multipart limits, enum-typed fields, global exception handler.

## 31. Error handling

`GlobalExceptionHandler` returns safe JSON with `message`/`status`; frontend `api/client.ts` extracts it into a consistent error. AI no-answer and insufficient-data states are domain results, not crashes.

## 32. Logging and monitoring

Spring logging (`INFO` default), Actuator `health,info,metrics`; AI health/version/uptime; audit_log and ai_analysis tables; Docker healthchecks.

## 33. Complete installation guide

Prerequisites: JDK 21, Maven 3.9+, Node 20+, Python 3.12+; Docker optional.

```powershell
# 1. AI engine (from Gameverse-Studio-AI/ai-engine)
python -m venv .venv
.\.venv\Scripts\Activate.ps1
pip install -r requirements.txt
uvicorn app.main:app --host 127.0.0.1 --port 8001
```

```powershell
# 2. Backend (from Gameverse-Studio-AI/backend)
mvn -B -ntp spring-boot:run "-Dspring-boot.run.arguments=--server.port=8081 --app.ai.base-url=http://127.0.0.1:8001"
```

```powershell
# 3. Frontend (from Gameverse-Studio-AI/frontend)
npm install
npm run dev
```

Docker: `docker compose build`, `docker compose up -d`, `docker compose logs -f`, `docker compose down` from the application root.

## 34. Environment configuration

`.env.example` holds placeholders for POSTGRES_DB/USER/PASSWORD, JWT_SECRET, SEED_* and CORS_ORIGINS. Backend vars: `SERVER_PORT`, `DB_URL`, `DB_DRIVER`, `SPRING_PROFILES_ACTIVE`, `REDIS_HOST`, `AI_BASE_URL`, `STORAGE_DIR`, `RATE_LIMIT_*`, `BUILD_WEBHOOK_SECRET`. Frontend: `VITE_API_BASE_URL` (empty = same-origin proxy). Never commit real secrets.

## 35. Development commands

| Command | Purpose |
|---|---|
| `npm run dev` | Vite dev server on 5173 with `/api` proxy |
| `npm run build` | TypeScript check + production bundle |
| `mvn -B -ntp spring-boot:run ...` | Backend dev server |
| `uvicorn app.main:app --port 8001` | AI engine |
| `docker compose config` | Validate compose without daemon |

## 36. Production commands

`docker compose build && docker compose up -d` (standard ports 8080/8000/3000); Kubernetes manifest `infra/k8s/gameverse.yaml`. Set a real `JWT_SECRET`, database password, seed credentials and CORS allowlist first.

## 37. Database initialization

PostgreSQL profile enables Flyway and `V1__init.sql`; H2 dev uses Hibernate `update`. Seeding is controlled by `SEED_ENABLED=true` (default in dev) and creates the demo workspace and users.

## 38. AI model setup

No model downloads or training. Install `requirements.txt`; start uvicorn; set backend `AI_BASE_URL`. Verify with `GET /api/ai/health`.

## 39. Game engine installation

No native engine. Browser requires WebGL; GLB import from local files only. Three.js/R3F come from `npm install`.

## 40. Testing commands

```powershell
mvn -B -ntp -f backend/pom.xml test
.\ai-engine\.venv\Scripts\python.exe -m pytest -q ai-engine/tests
cd frontend; npm run build
```

Cross-cutting runner: `tests/run-all.ps1`. Results: [TESTING.md](docs/TESTING.md).

## 41. Deployment instructions

See [DEPLOYMENT.md](docs/DEPLOYMENT.md) for Compose, Kubernetes, ports and prerequisites.

## 42. Complete directory structure

```text
Gameverse-Studio-AI/
├── README.md, LICENSE, CONTRIBUTING.md, CHANGELOG.md, SECURITY.md
├── frontend/        React/TS/Vite app, src/{pages,three,components,api,state,styles}
├── backend/         Spring Boot app, src/main/java/... + resources + tests
├── ai-engine/       FastAPI app, tests, requirements.txt, Dockerfile
├── game-engine/     capability index -> scene runtime
├── world-builder/   capability index -> worlds/levels
├── asset-engine/    capability index -> vault
├── 3d-rendering/    capability index -> R3F/Three
├── game-logic/      capability index -> production rules
├── multiplayer/     capability index -> telemetry/WebSocket
├── database/        DB bootstrap mount
├── integrations/    integration index
├── data/            data policy
├── docs/            18 technical documents
├── assets/          original SVG art + captured screenshot
├── tests/           test index + runner
├── scripts/         command notes
└── infra/k8s/       Kubernetes manifests
```

Capability folders document where a capability actually lives; they intentionally do not duplicate source code.

## 43. Troubleshooting

See [TROUBLESHOOTING.md](docs/TROUBLESHOOTING.md) (BOM, ports, CORS, AI base URL, WebGL, GLB, Flyway, npm policy).

## 44. Future roadmap

Authoritative multiplayer, gameplay scripting, physics/collision, procedural terrain, AI-generated assets, automated builds/publishing, notifications.

## 45. Contribution guidelines

See [CONTRIBUTING.md](CONTRIBUTING.md). Keep code inside this folder, preserve working behavior, avoid secrets, run affected suites, document limitations honestly.

## 46. License and author

MIT License, Copyright (c) 2026 N J Bala Manikantan — [LICENSE](LICENSE). Author profile: https://github.com/Njbalamani.
