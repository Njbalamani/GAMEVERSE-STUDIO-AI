# Database Design

Schema is generated from JPA entities and mirrored by `backend/src/main/resources/db/migration/V1__init.sql` for PostgreSQL. Dev uses H2 in PostgreSQL mode.

## Core entities

| Table | Purpose | Key relations |
|---|---|---|
| `app_user` | identity, password hash, role | -> memberships, audit |
| `project_member` | project-user role | -> project, user |
| `game_project` | project metadata, engine, platforms | -> all domain tables |
| `milestone` / `activity_event` | planning and audit | -> project |
| `design_document`, `character`, `world`, `quest` | design artifacts | -> project, revisions |
| `scene`, `scene_version` | 3D scene JSON and history | -> project |
| `asset`, `asset_version` | metadata + immutable file versions | -> project, dependencies |
| `level` | world-linked level with objective/spawn JSON | -> project, world |
| `test_case`, `test_execution`, `bug`, `crash_report` | QA evidence | -> project, build |
| `build`, `release` | artifact + release lifecycle | -> project |
| `telemetry_metric` | session metrics with source | -> project |
| `ai_analysis` | AI output audit | -> project, user |
| `audit_log` | actor/action trail | -> project |

## Constraints and conventions

- Slugs unique; state fields use enum checks generated in DDL.
- `target_engine` is varchar(160); created/updated timestamps are timezone-aware.
- Error rates are stored as fractions (0-1); UI multiplies by 100.
- Asset binary content is outside the DB; versions store path, size, checksum.
- Flyway runs only in the `postgres` profile; H2 uses Hibernate update.

## ER overview

```mermaid
erDiagram
  APP_USER ||--o{ PROJECT_MEMBER : has
  GAME_PROJECT ||--o{ PROJECT_MEMBER : contains
  GAME_PROJECT ||--o{ SCENE : has
  GAME_PROJECT ||--o{ ASSET : has
  GAME_PROJECT ||--o{ LEVEL : has
  GAME_PROJECT ||--o{ TEST_EXECUTION : records
  GAME_PROJECT ||--o{ BUILD : produces
  BUILD ||--o{ RELEASE : ships
  GAME_PROJECT ||--o{ TELEMETRY_METRIC : measures
```