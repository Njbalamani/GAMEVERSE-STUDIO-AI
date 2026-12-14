# AI Service

Deterministic FastAPI service (version 1.3.0). No external model or API key required. It is designed for governance: it can refuse to answer when evidence is missing.

## Endpoints

| Method | Path | Purpose |
|---|---|---|
| GET | `/health` | status, version, uptime, mode |
| GET | `/models` | model registry + metadata |
| POST | `/evaluate` | small deterministic evaluation report |
| POST | `/summarize` | extractive summary of supplied text |
| POST | `/classify/asset` | asset type/tags suggestion |
| POST | `/search/assets` | TF-IDF similarity ranking |
| POST | `/classify/bug` | category/severity + repro suggestions |
| POST | `/analyze/crash` | stack signature, likely cause, severity |
| POST | `/narrative/check` | narrative lint + continuity notes |
| POST | `/narrative/generate` | template-based draft |
| POST | `/release/risk` | rule-based release risk from readiness context |
| POST | `/assistant` | retrieval-grounded answer with citations |

## Response meta

Most analysis endpoints embed `model`, `model_name`, `model_version`, `confidence`, `generated_at`. The backend records each call in the AI analysis audit table with user and project.

## Honesty rules

- Release risk returns `risk_level: INSUFFICIENT_DATA` with a low baseline score when executions are zero.
- Synthetic telemetry adds an explicit risk factor and never raises confidence.
- Assistant answers include citations only for workspace records actually retrieved; otherwise it returns a no-match answer.
- Bug/crash output includes `missing_information` so testers know what to add.

## Run & test

```powershell
cd ai-engine
python -m venv .venv
.\.venv\Scripts\Activate.ps1
pip install -r requirements.txt
uvicorn app.main:app --host 127.0.0.1 --port 8001
python -m pytest -q
```
