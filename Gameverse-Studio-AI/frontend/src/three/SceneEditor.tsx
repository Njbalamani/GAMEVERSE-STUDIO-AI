import { useMemo, useRef, useState } from 'react'
import { Canvas, useThree } from '@react-three/fiber'
import { OrbitControls, Stars } from '@react-three/drei'
import * as THREE from 'three'
import { GLTFExporter } from 'three/examples/jsm/exporters/GLTFExporter.js'
import { GLTFLoader } from 'three/examples/jsm/loaders/GLTFLoader.js'
import { Download, Plus, Trash2, Upload } from 'lucide-react'

export type SceneObject = {
  id: number; name: string; type: string; color: string; visible?: boolean
  position: number[]; rotation: number[]; scale: number[]
}

type SceneDoc = { schema?: string; meta?: any; environment?: any; lighting?: any; camera?: any; objects: SceneObject[] }

function Mesh({ object, selected, onSelect }: { object: SceneObject; selected: boolean; onSelect: () => void }) {
  const geometry = useMemo(() => {
    if (object.type === 'torus') return new THREE.TorusGeometry(1, 0.32, 20, 60)
    if (object.type === 'sphere') return new THREE.SphereGeometry(1, 32, 24)
    if (object.type === 'cylinder') return new THREE.CylinderGeometry(0.8, 0.8, 2, 24)
    if (object.type === 'cone') return new THREE.ConeGeometry(0.9, 2, 24)
    return new THREE.BoxGeometry(1, 1, 1)
  }, [object.type])
  return <mesh
    geometry={geometry}
    position={object.position as [number, number, number]}
    rotation={object.rotation as [number, number, number]}
    scale={object.scale as [number, number, number]}
    visible={object.visible !== false}
    onClick={(event) => { event.stopPropagation(); onSelect() }}>
    <meshStandardMaterial color={object.color || '#7c5cff'} emissive={object.color || '#7c5cff'}
      emissiveIntensity={selected ? 0.55 : 0.18} metalness={0.45} roughness={0.3}
      transparent opacity={selected ? 1 : 0.94} />
  </mesh>
}

function Capture({ onReady }: { onReady: (scene: THREE.Scene) => void }) {
  const { scene } = useThree()
  useMemo(() => onReady(scene), [scene])
  return null
}

export function SceneViewport({ objects, selectedId, onSelect, sceneRef }: {
  objects: SceneObject[]; selectedId: number | null; onSelect: (id: number | null) => void
  sceneRef: React.MutableRefObject<THREE.Scene | null>
}) {
  return <div className="editor-viewport">
    <Canvas camera={{ position: [10, 8, 14], fov: 50 }} dpr={[1, 1.6]} shadows onClick={() => onSelect(null)}>
      <color attach="background" args={['#060814']} />
      <fog attach="fog" args={['#070b1a', 24, 90]} />
      <ambientLight intensity={0.7} />
      <directionalLight position={[12, 18, 8]} intensity={1.7} color="#cfe4ff" />
      <pointLight position={[-8, 4, -6]} intensity={28} color="#22d3ee" />
      <Stars radius={70} depth={30} count={1200} factor={3} fade speed={0.4} />
      <gridHelper args={[60, 60, '#20304a', '#101827']} position={[0, -0.01, 0]} />
      {objects.map(object => <Mesh key={object.id} object={object}
        selected={selectedId === object.id} onSelect={() => onSelect(object.id)} />)}
      <mesh rotation={[-Math.PI / 2, 0, 0]} position={[0, -0.02, 0]} receiveShadow>
        <planeGeometry args={[80, 80]} />
        <meshStandardMaterial color="#0b1222" roughness={0.95} metalness={0.1} />
      </mesh>
      <OrbitControls makeDefault enableDamping dampingFactor={0.08} minDistance={3} maxDistance={55} />
      <Capture onReady={scene => { sceneRef.current = scene }} />
    </Canvas>
    <div className="editor-tools">
      {['box', 'sphere', 'torus', 'cylinder', 'cone'].map(type =>
        <span key={type} className="badge">{type.toUpperCase()}</span>)}
    </div>
    <div className="editor-hud">LMB select · drag orbit · scroll zoom · {objects.length} objects</div>
  </div>
}

export function exportGlb(scene: THREE.Scene, name: string) {
  const exporter = new GLTFExporter()
  const clone = scene.clone(true)
  clone.traverse(child => {
    if ((child as any).isGridHelper || (child as any).isPoints) child.visible = false
  })
  exporter.parse(clone, (result) => {
    const blob = new Blob([result as ArrayBuffer], { type: 'model/gltf-binary' })
    download(blob, `${slug(name)}.glb`)
  }, (error) => console.error('GLB export failed', error), { binary: true, onlyVisible: true })
}

export function exportSceneJson(doc: SceneDoc, name: string) {
  download(new Blob([JSON.stringify(doc, null, 2)], { type: 'application/json' }), `${slug(name)}.scene.json`)
}

export function importGlb(file: File, nextId: number): Promise<SceneObject[]> {
  return new Promise((resolve, reject) => {
    const reader = new FileReader()
    reader.onload = () => {
      const loader = new GLTFLoader()
      loader.parse(reader.result as ArrayBuffer, '', (gltf) => {
        const objects: SceneObject[] = []
        let index = 0
        gltf.scene.updateMatrixWorld(true)
        gltf.scene.traverse(child => {
          if (!(child as THREE.Mesh).isMesh) return
          const mesh = child as THREE.Mesh
          const box = new THREE.Box3().setFromObject(mesh)
          const center = box.getCenter(new THREE.Vector3())
          const size = box.getSize(new THREE.Vector3())
          const color = (mesh.material as THREE.MeshStandardMaterial)?.color?.getHexString?.() || '7c5cff'
          objects.push({
            id: nextId + index++,
            name: mesh.name || `Imported mesh ${index}`,
            type: 'box',
            color: `#${color}`,
            position: [round(center.x), round(Math.max(center.y, size.y / 2)), round(center.z)],
            rotation: [0, 0, 0],
            scale: [round(Math.max(size.x, 0.2)), round(Math.max(size.y, 0.2)), round(Math.max(size.z, 0.2))],
            visible: true,
          })
        })
        if (!objects.length) reject(new Error('No mesh nodes found in the GLB file.'))
        else resolve(objects)
      }, () => reject(new Error('Unable to parse the GLB file.')))
    }
    reader.onerror = () => reject(new Error('Unable to read the file.'))
    reader.readAsArrayBuffer(file)
  })
}

export function slug(value: string) {
  return (value || 'scene').toLowerCase().replace(/[^a-z0-9]+/g, '-').replace(/^-|-$/g, '')
}

function round(value: number) { return Math.round(value * 100) / 100 }

function download(blob: Blob, filename: string) {
  const url = URL.createObjectURL(blob)
  const anchor = document.createElement('a')
  anchor.href = url
  anchor.download = filename
  anchor.click()
  setTimeout(() => URL.revokeObjectURL(url), 1000)
}

export function Toolbar({ onAdd, onExportGlb, onImport, onDelete, canDelete }: {
  onAdd: (type: string) => void; onExportGlb: () => void; onImport: (file: File) => void
  onDelete: () => void; canDelete: boolean
}) {
  const input = useRef<HTMLInputElement>(null)
  return <div style={{ display: 'flex', gap: 6, flexWrap: 'wrap' }}>
    <button className="btn btn-xs btn-primary" onClick={() => onAdd('box')}><Plus />Add object</button>
    <button className="btn btn-xs" onClick={onExportGlb}><Download />Export GLB</button>
    <button className="btn btn-xs" onClick={() => input.current?.click()}><Upload />Import GLB</button>
    <button className="btn btn-xs btn-danger" disabled={!canDelete} onClick={onDelete}><Trash2 />Delete</button>
    <input ref={input} type="file" accept=".glb,.gltf" hidden onChange={e => {
      const file = e.target.files?.[0]; if (file) onImport(file); e.target.value = ''
    }} />
  </div>
}

export function Triplet({ label, value, onChange, step = 0.1 }: {
  label: string; value: number[]; onChange: (value: number[]) => void; step?: number
}) {
  return <div className="field">
    <label>{label}</label>
    <div style={{ display: 'grid', gridTemplateColumns: '1fr 1fr 1fr', gap: 6 }}>
      {[0, 1, 2].map(index => <input key={index} type="number" step={step} value={Number(value?.[index] ?? 0)}
        onChange={e => {
          const next = [...(value || [0, 0, 0])]
          next[index] = Number(e.target.value)
          onChange(next)
        }} />)}
    </div>
  </div>
}
