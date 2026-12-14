# Testing

## Commands (from `Gameverse-Studio-AI/`)

| Suite | Command | Result 2026-12-14 |
|---|---|---|
| Backend | `mvn -B -ntp -f backend/pom.xml test` | 5 tests, 0 failures (23.87s) |
| AI engine | `.venv\Scripts\python.exe -m pytest -q ai-engine/tests` | 7 passed (1 warning) |
| Frontend | `cd frontend; npm run build` | build success (chunk-size warning only) |
| Compose | `docker compose config --quiet` | exit 0 |

## Coverage

- Backend JUnit/MockMvc: login, bad password, protected routes, project list with JWT, public status.
- AI pytest: health, classification, search, narrative, release risk, assistant, invalid input handling.
- Frontend: TypeScript type-check and production bundle; dev server responded 200 and `/api` proxy reached backend.
- Manual smoke: auth, projects, dashboard, AI health, semantic asset search, release risk, assistant no-match.

## Limitations

No Docker daemon, no local PostgreSQL/Redis, no headless browser E2E; those paths are documented as unverified rather than claimed passing.