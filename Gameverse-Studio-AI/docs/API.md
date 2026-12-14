# API Overview

Base: `http://localhost:8080` (dev: 8081). All routes below require `Authorization: Bearer <token>` unless marked public.

## Auth
- `POST /api/auth/login` public — body `{ "usernameOrEmail", "password" }` → `{ token, user }`.
- `GET /api/auth/me` — current identity.
- `POST /api/auth/change-password`.

## Projects
- `GET /api/projects`, `POST /api/projects`, `GET /api/projects/{id}`.
- `GET /api/projects/{id}/dashboard` — counts, readiness, telemetry, milestones.
- `GET /api/projects/{id}/audit`, members, milestones.

## Design
- `GET|POST /api/projects/{id}/documents`, `/characters`, `/worlds`, `/quests`.
- `PUT /api/projects/{id}/documents/{docId}` etc.
- `POST /api/projects/{id}/ai/narrative-draft` — generates and saves a narrative record.

## Scenes
- `GET|POST /api/projects/{id}/scenes`, `GET|PUT /api/projects/{id}/scenes/{sceneId}`.
- `GET /api/projects/{id}/scenes/{sceneId}/versions`, `POST .../versions/{version}/restore`.

## Assets
- `GET /api/projects/{id}/assets?q=&type=`, `GET .../assets/stats`.
- `POST /api/projects/{id}/assets` multipart: `file,name,type,description,tags,notes`.
- `GET /api/projects/{id}/assets/{assetId}/content?download=true`.
- `POST /api/projects/{id}/assets/{assetId}/review` body `{status,notes}`.
- `POST /api/projects/{id}/assets/{assetId}/versions` multipart.

## Levels
- `GET|POST /api/projects/{id}/levels`, `PUT|DELETE .../levels/{levelId}`.
- `POST .../levels/{levelId}/review`, `GET .../levels/{levelId}/explorer`.

## Testing
- `GET /api/projects/{id}/readiness` — gate status + metrics.
- `GET /api/projects/{id}/testing/overview`.
- `GET|POST /api/projects/{id}/test-cases`, `PUT .../{caseId}`.
- `GET|POST /api/projects/{id}/test-executions`.
- `GET|POST /api/projects/{id}/bugs`, `PUT .../bugs/{bugId}`.
- `GET|POST /api/projects/{id}/crashes`.

## Builds & Releases
- `GET|POST /api/projects/{id}/builds`.
- `PATCH /api/projects/{id}/builds/{buildId}/status?status=READY`.
- `GET|POST /api/projects/{id}/releases`.
- `PATCH /api/projects/{id}/releases/{releaseId}` body `{status,releaseNotes,rollbackNotes,approvedBy}`.
- `POST /api/webhooks/builds` — build adapter ingestion (configured secret).

## Multiplayer
- `GET /api/projects/{id}/multiplayer/summary`.
- `POST /api/projects/{id}/multiplayer/metrics` body `MetricRequest` (`errorRate` is a 0–1 fraction, source `LIVE_IMPORT`).
- `POST /api/projects/{id}/multiplayer/simulate?count=24` — SYNTHETIC demo samples.

## AI
All POST routes take project context from the path.
- `GET /api/ai/health`, `GET /api/ai/models`, `GET /api/ai/evaluation`.
- `GET /api/projects/{id}/ai/analyses`.
- `POST /api/projects/{id}/ai/summarize` `{text}`.
- `POST /api/projects/{id}/ai/classify-asset` `{name,description,mimeType,tags}`.
- `POST /api/projects/{id}/ai/semantic-assets` `{query}`.
- `POST /api/projects/{id}/ai/classify-bug` `{title,description}`.
- `POST /api/projects/{id}/ai/analyze-crash` `{stackTrace,platform}`.
- `POST /api/projects/{id}/ai/narrative-check` `{kind,title,text}`.
- `POST /api/projects/{id}/ai/narrative-draft` `{kind,title,prompt,loreContext,characterId}`.
- `POST /api/projects/{id}/ai/release-risk` `{notes}` (send `notes: ""`; null is rejected downstream).
- `POST /api/projects/{id}/ai/assistant` `{message}` → `{answer,suggestions,citations,modelName,modelVersion,confidence,analysisId}`.

## Public
- `GET /api/public/status`.

## Errors
JSON `{ "message": "...", "status": 400 }` style from `GlobalExceptionHandler`. Validation errors are 400; auth failures 401/403; missing resources 404.
