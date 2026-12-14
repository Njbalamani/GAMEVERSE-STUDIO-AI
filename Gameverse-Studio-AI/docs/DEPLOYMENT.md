# Deployment

## Local development

- AI engine: Python 3.12, `pip install -r requirements.txt`, `uvicorn app.main:app --host 127.0.0.1 --port 8001`.
- Backend: Java 21 + Maven, `mvn -B -ntp spring-boot:run "-Dspring-boot.run.arguments=--server.port=8081 --app.ai.base-url=http://127.0.0.1:8001"`.
- Frontend: Node 20+, `npm install`, `npm run dev` (port 5173, proxy to 8081).

## Docker Compose

From the application root (`Gameverse-Studio-AI/`): `docker compose build`, `docker compose up -d`, `docker compose logs -f`, `docker compose down`. Services: postgres, redis, ai-engine, backend (postgres profile + Flyway), frontend/nginx. First boot seeds demo data when SEED_ENABLED=true.

## Kubernetes

`infra/k8s/gameverse.yaml`: namespace, config/secret, PostgreSQL StatefulSet + PVC, Redis, AI engine, backend (2 replicas), frontend (2 replicas), Services and Ingress. Replace example passwords/secrets and image references before applying.

## Notes

Docker daemon was unavailable during verification: compose was validated with `docker compose config`, not started. PostgreSQL/Flyway runtime was not executed locally.