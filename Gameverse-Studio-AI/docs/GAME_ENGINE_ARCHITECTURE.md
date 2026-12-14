# Game Engine Architecture

GAMEVERSE STUDIO AI uses a browser-based scene runtime, not a native engine binary.

```mermaid
flowchart LR
  Editor[Scene UI] --> State[React scene state]
  State --> R3F[React Three Fiber]
  R3F --> Three[Three.js WebGL renderer]
  State --> JSON[Scene JSON]
  JSON --> API[Backend scene versions]
```

Implemented: scene graph of primitive objects, transforms, camera/light settings, persistence, version restore, GLB import and export. Game rules, gameplay script execution, physics and collision are not implemented in the runtime; the backend stores objective/spawn/checkpoint metadata for levels. See `GAME_LOGIC.md` and `THREE_D_RENDERING.md`.