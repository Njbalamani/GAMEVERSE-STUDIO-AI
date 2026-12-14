# AI/ML Architecture

The engine is deterministic and offline: no network model downloads, API keys or training jobs. It is a baseline advisory layer designed for traceability.

## Components

| Capability | Technique | Output |
|---|---|---|
| Asset classification | keyword rules over name/description/MIME | type, tags, confidence, missing info |
| Bug triage | keyword rules over title/description | category, severity, repro steps |
| Crash analysis | stack-frame/signature parsing | signature, likely cause, severity |
| Narrative draft/check | templates + lint rules | draft, issues, continuity notes |
| Semantic asset search | TF-IDF cosine similarity | ranked asset ids + scores |
| Release risk | readiness/bug/crash/telemetry rule score | risk_level, score, factors, recommendations |
| Assistant | retrieval over documents/worlds/characters + template answer | answer, citations, suggestions |

## Inference flow

```mermaid
flowchart LR
  C[Backend context] --> V[FastAPI validation]
  V --> E[Rule/TF-IDF engine]
  E --> M[Model metadata + confidence]
  M --> J[JSON response]
  J --> A[ai_analysis audit row]
```

## Training/data

No trained weights. Preprocessing is lowercasing/tokenization/TF-IDF over supplied metadata. Inputs come only from the current project context. Dataset setup and model downloads are not applicable.

## Limitations

Advisory only; can refuse with `INSUFFICIENT_DATA` or no-match. Synthetic telemetry never increases confidence. Suggestions must be reviewed by humans; no automatic release approval or code execution.