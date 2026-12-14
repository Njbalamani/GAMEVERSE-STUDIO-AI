# Game Logic

No gameplay scripting VM or runtime physics engine is present. Implemented logic is production logic in the backend:

- Project states: CONCEPT, PROTOTYPE, PRODUCTION, POLISH, RELEASED, ARCHIVED.
- Level data: difficulty, objectives/spawn points/checkpoints as JSON, approval state.
- QA gate: readiness computed from executions, failures, open/critical bugs and recent crashes; absent executions => INSUFFICIENT_DATA.
- Release gate: transition rules can refuse APPROVED/PUBLISHED when evidence is insufficient or blockers remain open.
- Asset/level review states and AI analysis audit.

Planned (not implemented): gameplay scripts, triggering, collision, pathfinding, terrain generation, behavior trees.