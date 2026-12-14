import { useEffect, useRef, useState } from 'react'
import { useParams, useSearchParams } from 'react-router-dom'
import * as THREE from 'three'
import { get, post, put } from '../api/client'
import { Badge, Empty, ErrorBox, Field, Panel, fmtDate } from '../components/ui'
import { SceneObject, SceneViewport, Toolbar, Triplet, exportGlb, exportSceneJson, importGlb } from '../three/SceneEditor'

const COLORS = ['#7c5cff', '#22d3ee', '#f472b6', '#34d399', '#fbbf24', '#fb7185', '#e2e8f0']

export function ScenesPage() {
  const { projectId } = useParams()
  const [params, setParams] = useSearchParams()
  const [worlds, setWorlds] = useState<any[]>([])
  const [worldId, setWorldId] = useState<string>(params.get('world') || '')
  const [doc, setDoc] = useState<any>(null)
  const [objects, setObjects] = useState<SceneObject[]>([])
  const [selectedId, setSelectedId] = useState<number | null>(null)
  const [versions, setVersions] = useState<any[]>([])
  const [label, setLabel] = useState('')
  const [error, setError] = useState('')
  const [notice, setNotice] = useState('')
  const [busy, setBusy] = useState(false)
  const sceneRef = useRef<THREE.Scene | null>(null)

  useEffect(() => {
    get<any[]>(`/api/projects/${projectId}/worlds`).then(list => {
      setWorlds(list)
      if (!worldId && list[0]) setWorldId(String(list[0].id))
    }).catch(err => setError(err.message))
  }, [projectId])

  useEffect(() => {
    if (!worldId) return
    setParams({ world: worldId })
    setError(''); setDoc(null); setObjects([]); setSelectedId(null)
    get<any>(`/api/projects/${projectId}/worlds/${worldId}/scene`).then(snapshot => {
      const parsed = JSON.parse(snapshot.sceneJson)
      setDoc(parsed)
      setObjects(parsed.objects || [])
      setLabel(`Edit ${new Date().toLocaleTimeString()}`)
    }).catch(err => setError(err.message))
    get<any[]>(`/api/projects/${projectId}/worlds/${worldId}/scene/versions`).then(setVersions).catch(() => setVersions([]))
  }, [projectId, worldId])

  const world = worlds.find(item => String(item.id) === worldId)
  const selected = objects.find(object => object.id === selectedId) || null

  const updateSelected = (patch: Partial<SceneObject>) => {
    if (!selected) return
    setObjects(list => list.map(object => object.id === selected.id ? { ...object, ...patch } : object))
  }

  const addObject = (type = 'box') => {
    const id = Math.max(0, ...objects.map(object => object.id)) + 1
    const object: SceneObject = {
      id, name: `${type[0].toUpperCase()}${type.slice(1)} ${id}`, type,
      color: COLORS[id % COLORS.length],
      position: [Math.round((Math.random() - 0.5) * 8), 1, Math.round((Math.random() - 0.5) * 8)],
      rotation: [0, 0, 0], scale: [1, 1, 1], visible: true,
    }
    setObjects(list => [...list, object]); setSelectedId(id)
  }

  const removeSelected = () => {
    if (!selected) return
    setObjects(list => list.filter(object => object.id !== selected.id)); setSelectedId(null)
  }

  const buildDoc = () => ({ ...(doc || { schema: 'gameverse.scene.v1' }), objects })

  const save = async () => {
    if (!worldId) return
    setBusy(true); setError(''); setNotice('')
    try {
      const result = await put<any>(`/api/projects/${projectId}/worlds/${worldId}/scene`, {
        sceneJson: JSON.stringify(buildDoc()), label: label || undefined,
      })
      setNotice(`Saved version ${result.version} · ${result.label}`)
      setVersions(await get<any[]>(`/api/projects/${projectId}/worlds/${worldId}/scene/versions`))
    } catch (err: any) { setError(err.message) } finally { setBusy(false) }
  }

  const restore = async (version: number) => {
    if (!confirm(`Restore scene version ${version}? A new version will be created.`)) return
    setBusy(true); setError('')
    try {
      const result = await post<any>(`/api/projects/${projectId}/worlds/${worldId}/scene/versions/${version}/restore`)
      const parsed = JSON.parse(result.sceneJson)
      setDoc(parsed); setObjects(parsed.objects || []); setSelectedId(null)
      setVersions(await get<any[]>(`/api/projects/${projectId}/worlds/${worldId}/scene/versions`))
      setNotice(`Restored v${version} as v${result.version}`)
    } catch (err: any) { setError(err.message) } finally { setBusy(false) }
  }

  const importFile = async (file: File) => {
    try {
      const nextId = Math.max(0, ...objects.map(object => object.id)) + 1
      const imported = await importGlb(file, nextId)
      setObjects(list => [...list, ...imported])
      setNotice(`Imported ${imported.length} mesh node(s) from ${file.name}. Positions and bounds are approximated.`)
    } catch (err: any) { setError(err.message) }
  }

  return <div>
    <div className="page-head">
      <div><div className="eyebrow">Portable scene graph</div><h1>Scene Studio</h1>
        <p className="sub">Browser-native 3D composition with version history, JSON portability and GLB export. This is not a Unity/Unreal replacement — it is the production-facing scene canvas.</p></div>
      <div style={{ display: 'flex', gap: 8 }}>
        <select value={worldId} onChange={e => setWorldId(e.target.value)} style={{ minWidth: 200 }}>
          <option value="">Select world</option>
          {worlds.map(item => <option key={item.id} value={item.id}>{item.name}</option>)}
        </select>
        <button className="btn btn-primary" disabled={!worldId || busy} onClick={save}>{busy ? 'Saving…' : 'Save version'}</button>
      </div>
    </div>
    <ErrorBox error={error} />
    {notice && <div className="toast" onClick={() => setNotice('')}>{notice}</div>}
    {worlds.length === 0 ? <Panel><Empty text="Create a world in the Design tab first." /></Panel> : !worldId ? <Panel><Empty text="Select a world." /></Panel> :
      <div className="editor">
        <div>
          <div style={{ display: 'flex', justifyContent: 'space-between', gap: 10, marginBottom: 10, flexWrap: 'wrap' }}>
            <Toolbar onAdd={addObject} canDelete={!!selected} onDelete={removeSelected}
              onExportGlb={() => sceneRef.current && exportGlb(sceneRef.current, world?.name)}
              onImport={importFile} />
            <div style={{ display: 'flex', gap: 6 }}>
              <button className="btn btn-xs" onClick={() => exportSceneJson(buildDoc(), world?.name)}>Portable JSON</button>
              <Badge value={doc?.meta?.biome || world?.biome || 'WORLD'} />
            </div>
          </div>
          <SceneViewport objects={objects} selectedId={selectedId} onSelect={setSelectedId} sceneRef={sceneRef} />
        </div>
        <div style={{ display: 'flex', flexDirection: 'column', gap: 14 }}>
          <Panel title="Scene objects" eyebrow={`${objects.length} nodes`}>
            <div style={{ maxHeight: 190, overflow: 'auto', margin: '0 -8px' }}>
              {objects.map(object => <div key={object.id} className={`object-row ${selectedId === object.id ? 'active' : ''}`} onClick={() => setSelectedId(object.id)}>
                <span className="swatch" style={{ background: object.color, color: object.color }} />
                <div style={{ flex: 1, minWidth: 0 }}><div className="row-title" style={{ fontSize: 11.5 }}>{object.name}</div><div className="row-sub mono" style={{ fontSize: 9 }}>{object.type}</div></div>
              </div>)}
              {objects.length === 0 && <Empty text="Add an object to begin." />}
            </div>
          </Panel>
          {selected ? <Panel title="Inspector" eyebrow={selected.type.toUpperCase()} action={<Badge value="SELECTED" />}>
            <Field label="Name"><input value={selected.name} onChange={e => updateSelected({ name: e.target.value })} /></Field>
            <Triplet label="Position" value={selected.position} onChange={position => updateSelected({ position })} />
            <Triplet label="Rotation" value={selected.rotation} onChange={rotation => updateSelected({ rotation })} step={0.05} />
            <Triplet label="Scale" value={selected.scale} onChange={scale => updateSelected({ scale })} />
            <div className="field"><label>Color</label><div style={{ display: 'flex', gap: 6 }}>
              <input type="color" value={selected.color} onChange={e => updateSelected({ color: e.target.value })} style={{ width: 48, height: 36, padding: 3 }} />
              {COLORS.slice(0, 5).map(color => <button key={color} style={{ width: 24, height: 24, borderRadius: 7, border: '1px solid var(--line)', background: color }} onClick={() => updateSelected({ color })} />)}
            </div></div>
            <Field label="Save label"><input value={label} onChange={e => setLabel(e.target.value)} /></Field>
          </Panel> : <Panel title="Inspector" eyebrow="NO SELECTION"><p className="sub" style={{ fontSize: 11 }}>Select an object in the viewport or list to edit transforms, color and naming.</p></Panel>}
          <Panel title="Version history" eyebrow={`${versions.length} saves`}>
            <div style={{ maxHeight: 220, overflow: 'auto' }}>
              {versions.map(version => <div key={version.id} style={{ display: 'flex', alignItems: 'center', gap: 8, padding: '7px 0', borderBottom: '1px solid var(--line)' }}>
                <span className="code">v{version.versionNumber}</span>
                <div style={{ flex: 1, minWidth: 0 }}><div style={{ fontSize: 11 }}>{version.label}</div><div className="mono" style={{ fontSize: 9, color: 'var(--dim)' }}>{version.createdBy} · {fmtDate(version.createdAt)}</div></div>
                <button className="btn btn-xs" onClick={() => restore(version.versionNumber)}>Restore</button>
              </div>)}
              {versions.length === 0 && <Empty text="No versions yet." />}
            </div>
          </Panel>
        </div>
      </div>}
  </div>
}
