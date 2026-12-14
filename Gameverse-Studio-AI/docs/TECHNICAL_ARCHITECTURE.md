# Technical Architecture

## Frontend

React 18 + TypeScript + Vite 5. Router in `src/App.tsx`; auth state in `src/state/AuthContext.tsx`; API client in `src/api/client.ts`; reusable UI in `src/components/ui.tsx`; Three.js in `src/three/SceneEditor.tsx`. Vite proxies `/api` to the backend in dev; nginx proxies it in containers.

## Backend

Spring Boot 3.3 on Java 21. Controllers in `web/`, services in `service/`, entities/enums in `domain/`, repositories in `repository/`, security/config in `config/`. DTOs are Java records in `web/dto/Dtos.java`. JWT filter, CORS allowlist, rate limiting, global error handler and seeder are configured centrally.

## AI engine

FastAPI app in `ai-engine/app/main.py`; pytest suite in `ai-engine/tests`. Rule/TF-IDF engines with explicit model metadata. Backend wraps calls with project context and records analyses.

## Database

H2 (PostgreSQL mode) for dev; PostgreSQL 16 for container/production via `application-postgres.yml` and Flyway migration. JPA `ddl-auto=update` in dev, `validate` in postgres profile.

## Rendering

React Three Fiber scene graph with PerspectiveCamera, ambient/directional lights, grid, primitive meshes and inspector transforms. GLTFLoader/GLTFExporter provide import/export.

## Deployment

Docker Compose: postgres, redis, ai-engine, backend, frontend/nginx. Kubernetes manifests in `infra/k8s/gameverse.yaml` (namespace, config, secret, StatefulSet/Deployments, Services, PVC, Ingress).