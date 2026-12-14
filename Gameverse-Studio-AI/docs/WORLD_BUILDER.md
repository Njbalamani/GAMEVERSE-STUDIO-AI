# World Builder

`World` entities hold lore, description and environment notes. `Level` entities link to a world and carry difficulty, environment description, objectives/spawn/checkpoint JSON, dependencies and review state. UI: `DesignPage.tsx` (worlds) and `LevelsPage.tsx` (levels + explorer view).

Scene-level world composition is done in `SceneEditor.tsx` with primitive objects, camera and lighting. Procedural terrain generation and biome authoring are planned, not implemented; do not claim them as active features.