<div align="center">

![GAMEVERSE STUDIO AI cinematic hero](Gameverse-Studio-AI/assets/branding/hero-banner.svg)

<img src="Gameverse-Studio-AI/assets/branding/logo.svg" width="130" alt="GAMEVERSE STUDIO AI logo" />

# GAMEVERSE STUDIO AI

### **Design · Build · Test · Ship — With Intelligence**

[![Java 21](https://img.shields.io/badge/Java-21-007396?logo=openjdk&logoColor=white)](https://openjdk.org/)
[![Spring Boot](https://img.shields.io/badge/Spring%20Boot-3.3-6DB33F?logo=springboot&logoColor=white)](https://spring.io/)
[![React](https://img.shields.io/badge/React-18-61DAFB?logo=react&logoColor=black)](https://react.dev/)
[![Three.js](https://img.shields.io/badge/Three.js-0.169-050505?logo=three.js&logoColor=white)](https://threejs.org/)
[![FastAPI](https://img.shields.io/badge/FastAPI-1.3.0-009485?logo=fastapi&logoColor=white)](https://fastapi.tiangolo.com/)
[![PostgreSQL](https://img.shields.io/badge/PostgreSQL-16-4169E1?logo=postgresql&logoColor=white)](https://postgresql.org/)
[![License: MIT](https://img.shields.io/badge/License-MIT-gold.svg)](Gameverse-Studio-AI/LICENSE)
[![Author](https://img.shields.io/badge/author-N%20J%20Bala%20Manikantan-8B5CF6)](https://github.com/Njbalamani)

**[Open the technical handbook →](./Gameverse-Studio-AI/README.md)**

</div>

---

## What this repository is

A premium, AI-assisted **game production studio** in a browser: a place to manage game projects, write design lore, compose 3D scenes, version art assets, run QA, gate releases, and inspect multiplayer telemetry. A built-in FastAPI "AI engine" gives advisory answers grounded in the project data instead of inventing facts.

The runnable application is **not** in the repository root. It lives in [`Gameverse-Studio-AI/`](./Gameverse-Studio-AI/README.md) so this landing page stays clean and the product remains self-contained.

## The problem

Game teams fragment work across documents, drives, chat threads and build tools. Design decisions drift away from levels, assets and test evidence. Generative tools can produce convincing text but cannot say what is actually true about *this* project. GAMEVERSE STUDIO AI connects the artifacts and keeps AI claims tied to stored evidence.

## Vision and objectives

| Objective | How it is implemented |
|---|---|
| One connected workspace | Projects own documents, worlds, levels, scenes, assets, QA, builds and telemetry |
| Traceable AI | Every AI call is recorded with model, version, confidence and user; no-match answers are explicit |
| Governed creativity | Review states for assets/levels, audit log, role-based project access |
| Real 3D authoring | React Three Fiber scene editor with versioning and GLB import/export |
| Evidence-based releases | Readiness gate refuses approval when test executions are absent |
| Honest telemetry | Synthetic samples are labelled and never presented as live data |

## Key features

- **Dashboard** — readiness, counts, activity and telemetry at a glance.
- **Design Studio** — documents, characters, worlds, quests and AI narrative drafts.
- **Scene Studio** — interactive 3D viewport, object inspector, lighting/camera, GLB workflows.
- **Asset Vault** — uploads, SHA-256 versions, review states, semantic search.
- **Levels** — world-linked level design with objectives, spawns and checkpoints.
- **QA & Crash Lab** — cases, executions, bugs, crash signatures and readiness computation.
- **Builds & Releases** — build channels, transition rules, rollback notes, AI risk assessment.
- **Multiplayer Ops** — LIVE_IMPORT vs SYNTHETIC telemetry, latency/concurrency/error views.
- **AI Assistant** — retrieval-grounded answers with citations and model metadata.

![Original anime-inspired AI world designer](Gameverse-Studio-AI/assets/illustrations/ai-world-designer.svg)

> Original artwork created for this project. No copyrighted characters or unlicensed media are used.

## How it works

```mermaid
flowchart LR
  Browser[React + Three.js studio] -->|JWT /api| API[Spring Boot API]
  API --> DB[(PostgreSQL / H2)]
  API --> FS[(Versioned asset storage)]
  API --> AI[FastAPI AI engine]
  AI -->|advisory JSON| API
  API -->|audit + DTOs| Browser
```

### Game creation workflow

```mermaid
flowchart LR
  Concept[Project + documents] --> World[Worlds + levels]
  World --> Scene[3D scenes + GLB]
  Scene --> Assets[Versioned assets]
  Assets --> QA[Tests + bugs + crashes]
  QA --> Gate{Readiness}
  Gate -->|evidence present| Build[Build + release]
  Gate -->|no executions| Hold[INSUFFICIENT_DATA — blocked]
```

### AI-assisted creation

```mermaid
sequenceDiagram
  participant User
  participant Studio as Studio UI
  participant API as Spring API
  participant AI as FastAPI engine
  User->>Studio: request draft / triage / risk / ask
  Studio->>API: scoped POST with project context
  API->>AI: contextual JSON
  AI-->>API: result + confidence + model metadata
  API->>API: persist analysis audit
  API-->>Studio: reviewed result
```

### 3D rendering architecture

```mermaid
flowchart LR
  SceneJSON[Scene JSON + versions] --> State[React scene state]
  State --> Canvas[R3F Canvas]
  Canvas --> WebGL[Three.js WebGL]
  Inspector[Object/light inspector] --> State
  GLB[GLTFLoader / Exporter] --> State
  State --> API[Backend scene save]
```

## Actual application screenshot

![Login screen captured from the running app](Gameverse-Studio-AI/assets/screenshots/login-screen.png)

*Captured from the live dev server at `/login`. Other views require authentication; no mocked UI images are presented as screenshots.*

## Technology stack

| Layer | Technology | Responsibility |
|---|---|---|
| Frontend | React 18, TypeScript, Vite 5 | Studio UI, routing, state |
| 3D rendering | Three.js 0.169, R3F 8, drei 9 | Scene viewport, GLB import/export |
| Backend | Java 21, Spring Boot 3.3, Security/JWT | APIs, governance, rules, audit |
| Database | H2 (dev), PostgreSQL 16, Flyway | Persistence and migrations |
| Cache/ops | Redis 7 | Rate limiting/cache configuration |
| AI/ML | Python 3.12, FastAPI, rule/TF-IDF engines | Advisory intelligence |
| Storage | Local filesystem + SHA-256 versions | Asset binaries |
| Deployment | Docker Compose, Kubernetes, nginx | Containers and SPA gateway |
| Testing | JUnit/MockMvc, pytest, Vite build | Verification |

## Repository structure

```text
GAMEVERSE-STUDIO-AI/
├── README.md                       <- this landing page
└── Gameverse-Studio-AI/            <- complete application
    ├── README.md                   <- developer handbook
    ├── LICENSE, SECURITY.md, CONTRIBUTING.md, CHANGELOG.md
    ├── frontend/                   React + Three.js studio
    ├── backend/                    Spring Boot API + Flyway schema
    ├── ai-engine/                  FastAPI advisory engine
    ├── game-engine/, world-builder/, asset-engine/,
    │   3d-rendering/, game-logic/, multiplayer/   capability indexes
    ├── database/, integrations/, data/, scripts/
    ├── docs/                       18 technical documents
    ├── assets/                     original SVG art + captured screenshot
    ├── tests/                      cross-cutting test index + runner
    └── infra/k8s/                  Kubernetes manifests
```

## Install and run

Prerequisites: Java 21, Maven 3.9+, Node 20+, Python 3.12+. See the [full installation guide](./Gameverse-Studio-AI/docs/DEPLOYMENT.md).

```powershell
# from Gameverse-Studio-AI/ai-engine
python -m venv .venv
.\.venv\Scripts\Activate.ps1
pip install -r requirements.txt
uvicorn app.main:app --host 127.0.0.1 --port 8001
```

```powershell
# from Gameverse-Studio-AI/backend
mvn -B -ntp spring-boot:run "-Dspring-boot.run.arguments=--server.port=8081 --app.ai.base-url=http://127.0.0.1:8001"
```

```powershell
# from Gameverse-Studio-AI/frontend
npm install
npm run dev
```

Open `http://127.0.0.1:5173`, sign in with `admin@gameverse.studio` / `Admin@12345`.

Docker (standard ports):

```powershell
cd Gameverse-Studio-AI
copy .env.example .env
docker compose build
docker compose up -d
docker compose logs -f
```

## API overview

- Auth: `POST /api/auth/login`, `GET /api/auth/me`.
- Domain: `/api/projects/**` for design, scenes, assets, levels, testing, builds, releases, telemetry and AI.
- Public: `GET /api/public/status`.
- Full endpoint reference: [API_DOCUMENTATION.md](./Gameverse-Studio-AI/docs/API_DOCUMENTATION.md).

## Testing

```powershell
# backend
mvn -B -ntp -f backend/pom.xml test          # 5 passed
# ai engine
.\ai-engine\.venv\Scripts\python.exe -m pytest -q ai-engine/tests   # 7 passed
# frontend
cd frontend; npm run build                    # success
```

Results and limitations: [TESTING.md](./Gameverse-Studio-AI/docs/TESTING.md).

## Security

JWT authentication, role checks, validation, CORS allowlist, rate limiting, upload limits, generated storage keys, checksums and no script execution on uploaded assets. Change demo credentials and `JWT_SECRET` before deployment. Details: [SECURITY.md](./Gameverse-Studio-AI/docs/SECURITY.md).

## Documentation navigation

| Document | Purpose |
|---|---|
| [Inner README](./Gameverse-Studio-AI/README.md) | Complete developer handbook |
| [Project overview](./Gameverse-Studio-AI/docs/PROJECT_OVERVIEW.md) | Vision and scope |
| [System architecture](./Gameverse-Studio-AI/docs/SYSTEM_ARCHITECTURE.md) | Boundaries and flows |
| [Technical architecture](./Gameverse-Studio-AI/docs/TECHNICAL_ARCHITECTURE.md) | Implementation detail |
| [Database design](./Gameverse-Studio-AI/docs/DATABASE_DESIGN.md) | Entities and constraints |
| [API documentation](./Gameverse-Studio-AI/docs/API_DOCUMENTATION.md) | Endpoints and errors |
| [AI/ML architecture](./Gameverse-Studio-AI/docs/AI_ML_ARCHITECTURE.md) | Deterministic engine |
| [Game engine](./Gameverse-Studio-AI/docs/GAME_ENGINE_ARCHITECTURE.md) | Browser runtime |
| [World builder](./Gameverse-Studio-AI/docs/WORLD_BUILDER.md) | Worlds and levels |
| [3D rendering](./Gameverse-Studio-AI/docs/THREE_D_RENDERING.md) | Rendering pipeline |
| [Assets](./Gameverse-Studio-AI/docs/ASSET_MANAGEMENT.md) | Versioning and review |
| [Deployment](./Gameverse-Studio-AI/docs/DEPLOYMENT.md) | Install and production |
| [Troubleshooting](./Gameverse-Studio-AI/docs/TROUBLESHOOTING.md) | Common fixes |

## Roadmap

- Authoritative real-time multiplayer sessions and reconciliation.
- Procedural terrain/biome generation and gameplay scripting runtime.
- Physics/collision, animation clips and behavior trees.
- AI-assisted asset generation with human approval.
- Automated build adapters and publishing pipeline.

## Contributing and license

See [CONTRIBUTING.md](./Gameverse-Studio-AI/CONTRIBUTING.md). Released under the [MIT License](./Gameverse-Studio-AI/LICENSE).

**Author:** N J Bala Manikantan — https://github.com/Njbalamani — Copyright (c) 2026 N J Bala Manikantan.
