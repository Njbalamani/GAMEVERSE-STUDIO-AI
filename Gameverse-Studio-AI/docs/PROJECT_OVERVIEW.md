# Project Overview

GAMEVERSE STUDIO AI is an AI-assisted game production workspace. It manages the lifecycle of a game project from concept documents and worlds to 3D scenes, versioned assets, QA evidence, builds and releases, while a deterministic FastAPI engine provides advisory AI features.

## Problem

Small teams lose context between design, art, QA and release work. Spreadsheets and chat do not connect a level to its assets, test evidence or release risk. Existing generative tools produce plausible text but cannot verify project state.

## Vision

One workspace where every creative artifact is connected and every AI claim is traceable to stored evidence.

## Scope (implemented)

- Project/member/milestone governance and audit log.
- Design documents, characters, worlds, quests and AI narrative drafts.
- Browser 3D scene editor with versioning and GLB import/export.
- Asset Vault with checksums, versions and review workflow.
- Levels with objectives/spawn/checkpoint JSON and approvals.
- Test cases, executions, bugs, crashes and readiness gate.
- Builds, releases, transition rules and rollback notes.
- Telemetry ingestion with explicit SYNTHETIC flag.
- Retrieval-grounded assistant and advisory AI analyses.

## Out of scope / planned

Native game runtime, gameplay scripting VM, physics/collision runtime, procedural terrain generation, authoritative real-time multiplayer, AI-generated 3D meshes/textures, automated build execution. These are labelled planned; no such claim is made in the implementation.

## Author

Copyright (c) 2026 N J Bala Manikantan.