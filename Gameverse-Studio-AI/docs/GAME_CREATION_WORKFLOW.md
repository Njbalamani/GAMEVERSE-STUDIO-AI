# Game Creation Workflow

1. Create a project (name, slug, genre, engine, platforms).
2. Add design documents, characters and worlds; optionally generate an AI narrative draft and save it as a versioned record.
3. Define levels linked to worlds with objectives, spawn points and checkpoints; submit for review.
4. Build 3D scenes in the editor, save versions, restore if needed, import GLB or export GLB/JSON.
5. Upload assets with tags/description; approve after review; use semantic search to rediscover them.
6. Write test cases, record executions, file bugs and register crash traces; AI triage assists but does not replace evidence.
7. Log builds, create releases; the readiness gate blocks approval while executions are absent or blockers open.
8. Import multiplayer telemetry; synthetic samples are explicitly flagged and excluded from confidence claims.

Each step is enforced by backend services and recorded in the project audit/activity trail.