# Game AI Systems

Advisory AI features are available where creative and QA work happens:

- Narrative drafts/checks grounded in supplied lore context; saved with model metadata.
- Asset classification and semantic retrieval to reduce tagging/search effort.
- Bug triage and crash signature analysis to speed reproduction.
- Release risk assessment combining readiness, bugs, crashes and telemetry flags.
- Workspace assistant with citations from stored documents/worlds/characters.

All outputs are deterministic baseline results, stored in `ai_analysis` with user/project linkage. They are advisory: no AI output can approve a release, change permissions or execute uploaded code. Missing evidence produces explicit refusal/no-answer behavior.