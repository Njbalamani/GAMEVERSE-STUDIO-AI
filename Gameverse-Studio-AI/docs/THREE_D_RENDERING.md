# 3D Rendering

Runtime: Three.js 0.169 via @react-three/fiber 8 and @react-three/drei 9 in `frontend/src/three/SceneEditor.tsx`.

## Pipeline

```mermaid
flowchart LR
  SceneJSON[Persisted scene JSON] --> ReactState[React state]
  ReactState --> R3F[Canvas + primitives]
  R3F --> WebGL[WebGL frame]
  User[Inspector edits] --> ReactState
  GLBIn[GLTFLoader import] --> ReactState
  ReactState --> GLTF[GLTFExporter download]
  ReactState --> Save[Backend scene version]
```

- Camera: PerspectiveCamera with configurable position/target; OrbitControls for navigation.
- Lighting: ambient and directional lights with inspector controls.
- Materials: MeshStandardMaterial properties per primitive; textures are managed as assets, not procedurally generated.
- Environment: grid helper and background colour.
- Export: GLB via GLTFExporter in browser; scene JSON via API.
- Import: GLB via GLTFLoader from local file (no untrusted remote URLs).

No shader authoring, PBR texture baking, animation clips, or physics renderer is implemented.