# API Documentation

Base: `http://localhost:8081` in dev, `http://localhost:8080` in Compose. Unless marked public, send `Authorization: Bearer <token>`.

## Auth

`POST /api/auth/login` (public) body `{usernameOrEmail,password}` -> `{token,user}`. `GET /api/auth/me`, `POST /api/auth/change-password`.

## Core routes

| Area | Endpoints |
|---|---|
| Projects | `GET|POST /api/projects`, `GET /api/projects/{id}`, `GET /api/projects/{id}/dashboard`, audit, members, milestones |
| Design | `GET|POST /api/projects/{id}/documents|characters|worlds|quests` and item updates |
| Scenes | `GET|POST /api/projects/{id}/scenes`, `GET|PUT .../scenes/{sceneId}`, versions and restore |
| Assets | `GET|POST /api/projects/{id}/assets`, `GET .../stats`, multipart versions, review, content download |
| Levels | `GET|POST /api/projects/{id}/levels`, `PUT|DELETE .../{levelId}`, review, explorer |
| Testing | `GET .../readiness`, `.../testing/overview`, test-cases, test-executions, bugs, crashes |
| Releases | `GET|POST .../builds|releases`, `PATCH .../builds/{id}/status?status=`, `PATCH .../releases/{id}` |
| Multiplayer | `GET .../multiplayer/summary`, `POST .../metrics`, `POST .../simulate?count=` |
| AI | `GET /api/ai/health|models|evaluation`; project-scoped `POST .../ai/summarize|classify-asset|semantic-assets|classify-bug|analyze-crash|narrative-check|narrative-draft|release-risk|assistant` |
| Public | `GET /api/public/status` |

## Notes

- `MetricRequest.errorRate` is a 0-1 fraction; `source` is `LIVE_IMPORT` or `SYNTHETIC`.
- `ai/release-risk` requires a JSON body; send `{"notes":""}` (null strings are rejected).
- `NarrativeKind` values: STORYLINE, DIALOGUE, QUEST_DESCRIPTION, LORE_NOTE, CUTSCENE.
- Errors are JSON with `message`/`status`: 400 validation, 401 auth, 403 permission, 404 missing.
- Full request/response record definitions live in `backend/src/main/java/com/gameverse/studio/web/dto/Dtos.java`.