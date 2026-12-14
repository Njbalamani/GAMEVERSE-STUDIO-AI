# Multiplayer Architecture

Implemented: telemetry ingestion service with metric records (capturedAt, source, concurrent players, active sessions, avg/p95 latency, server health, matchmaking latency, error rate, incidents). Summary endpoint returns latest/peak concurrency, averages, health distribution and series. `POST .../simulate?count=24` creates clearly-labelled SYNTHETIC samples for demos.

```mermaid
sequenceDiagram
  participant Game as Game client / importer
  participant API as Spring API
  participant DB as Telemetry table
  participant UI as Dashboard
  Game->>API: POST /multiplayer/metrics (LIVE_IMPORT)
  API->>DB: persist validated metric
  UI->>API: GET /multiplayer/summary
  API-->>UI: aggregate + source flag
```

A STOMP/WebSocket endpoint is configured for event transport. Authoritative matchmaking, state replication and disconnect reconciliation are planned, not implemented.