import { useEffect, useMemo, useState } from 'react'
import { useParams } from 'react-router-dom'
import { Boxes, FilePlus2, Plus, Save, Sparkles, Trash2, Users } from 'lucide-react'
import { get, post, put, del } from '../api/client'
import { Badge, Empty, ErrorBox, Field, Modal, Panel, fmtDate } from '../components/ui'

const TABS = ['documents', 'characters', 'worlds', 'narrative', 'quests'] as const
type Tab = typeof TABS[number]

export function DesignPage() {
  const { projectId } = useParams()
  const [tab, setTab] = useState<Tab>('documents')
  return <div>
    <div className="page-head">
      <div><div className="eyebrow">Living design bible</div><h1>Design</h1>
        <p className="sub">Documents, characters, worlds, narrative and quests â€” versioned and linked to the production.</p></div>
    </div>
    <div className="tabs" style={{ marginBottom: 18 }}>{TABS.map(name =>
      <button key={name} className={`tab ${tab === name ? 'active' : ''}`} onClick={() => setTab(name)}>{name.toUpperCase()}</button>)}</div>
    {tab === 'documents' && <Documents projectId={projectId!} />}
    {tab === 'characters' && <Characters projectId={projectId!} />}
    {tab === 'worlds' && <Worlds projectId={projectId!} />}
    {tab === 'narrative' && <Narratives projectId={projectId!} />}
    {tab === 'quests' && <Quests projectId={projectId!} />}
  </div>
}

function useList<T>(path: string) {
  const [data, setData] = useState<T[]>([])
  const [error, setError] = useState('')
  const [loading, setLoading] = useState(true)
  const load = () => { setLoading(true); get<T[]>(path).then(setData).catch(err => setError(err.message)).finally(() => setLoading(false)) }
  useEffect(load, [path])
  return { data, error, loading, reload: load, setError }
}

function Documents({ projectId }: { projectId: string }) {
  const { data, error, loading, reload, setError } = useList<any>(`/api/projects/${projectId}/documents`)
  const [selected, setSelected] = useState<any>(null)
  const [editing, setEditing] = useState<any>(null)
  const [busy, setBusy] = useState(false)
  const [revisions, setRevisions] = useState<any[]>([])

  useEffect(() => { if (data.length && !selected) setSelected(data[0]) }, [data])
  useEffect(() => {
    if (!selected) { setRevisions([]); return }
    get<any[]>(`/api/projects/${projectId}/documents/${selected.id}/revisions`).then(setRevisions).catch(() => setRevisions([]))
  }, [selected?.id, projectId])

  const save = async () => {
    setBusy(true); setError('')
    try {
      if (editing.id) await put(`/api/projects/${projectId}/documents/${editing.id}`, editing)
      else await post(`/api/projects/${projectId}/documents`, editing)
      setEditing(null); reload()
    } catch (err: any) { setError(err.message) } finally { setBusy(false) }
  }

  const remove = async (id: number) => {
    if (!confirm('Delete this document? Revisions remain in audit records.')) return
    await del(`/api/projects/${projectId}/documents/${id}`).catch(err => setError(err.message))
    setSelected(null); reload()
  }

  return <div>
    <ErrorBox error={error} />
    <div className="doc-layout">
      <Panel title="Documents" eyebrow={`${data.length} entries`} action={<button className="btn btn-xs btn-primary" onClick={() => setEditing({ type: 'DESIGN_DOC', title: '', content: '', summary: '' })}><Plus /></button>}>
        <div style={{ margin: '0 -20px' }}>
          {loading ? <div className="spinner" /> : data.length === 0 ? <Empty text="No documents yet." /> : data.map(doc =>
            <div key={doc.id} className={`doc-item ${selected?.id === doc.id ? 'active' : ''}`} onClick={() => setSelected(doc)}>
              <div style={{ display: 'flex', justifyContent: 'space-between', gap: 8 }}><strong style={{ fontSize: 12 }}>{doc.title}</strong><Badge value={doc.type} /></div>
              <div className="mono" style={{ fontSize: 9, color: 'var(--dim)', marginTop: 5 }}>REV {doc.revision} Â· {doc.createdBy}</div>
            </div>)}
        </div>
      </Panel>
      <Panel title={selected?.title || 'Select a document'} eyebrow={selected ? `${selected.type} Â· revision ${selected.revision}` : 'Design bible'}
        action={selected && <div style={{ display: 'flex', gap: 6 }}>
          <button className="btn btn-xs" onClick={() => setEditing(selected)}>Edit</button>
          <button className="btn btn-xs btn-danger" onClick={() => remove(selected.id)}><Trash2 /></button>
        </div>}>
        {!selected ? <Empty text="Pick a document on the left." /> : <>
          <p className="sub">{selected.summary || 'No summary recorded.'}</p>
          <div className="markdown" style={{ marginTop: 16 }}>{selected.content || 'No content yet.'}</div>
          <div className="panel-head" style={{ padding: '20px 0 10px', background: 'none', borderBottom: '1px solid var(--line)' }}><h3 style={{ margin: 0 }}>Revision history</h3><span className="eyebrow">{revisions.length}</span></div>
          {revisions.map(revision => <div className="list-row" key={revision.id} style={{ padding: '10px 0' }}>
            <div className="row-icon" style={{ width: 30, height: 30, flexBasis: 30, background: 'rgba(124,92,255,.14)', color: 'var(--violet-2)', fontSize: 11 }}>r{revision.revision}</div>
            <div className="row-main"><div className="row-title" style={{ fontSize: 11.5 }}>{revision.title}</div><div className="row-sub mono">{revision.editedBy} Â· {fmtDate(revision.createdAt)}</div></div>
          </div>)}
        </>}
      </Panel>
    </div>
    {editing && <Modal title={editing.id ? 'Edit document' : 'New document'} onClose={() => setEditing(null)} footer={<>
      <button className="btn" onClick={() => setEditing(null)}>Cancel</button>
      <button className="btn btn-primary" disabled={busy || !editing.title?.trim()} onClick={save}>{busy ? 'Savingâ€¦' : 'Save revision'}</button>
    </>}>
      <div className="form-row">
        <Field label="Type"><select value={editing.type} onChange={e => setEditing({ ...editing, type: e.target.value })}>
          {['DESIGN_DOC', 'LORE', 'SPEC', 'MEETING_NOTES', 'TECH_DOC'].map(type => <option key={type}>{type}</option>)}
        </select></Field>
        <Field label="Title"><input value={editing.title} onChange={e => setEditing({ ...editing, title: e.target.value })} /></Field>
      </div>
      <Field label="Summary"><textarea value={editing.summary || ''} onChange={e => setEditing({ ...editing, summary: e.target.value })} rows={2} /></Field>
      <Field label="Content"><textarea value={editing.content || ''} onChange={e => setEditing({ ...editing, content: e.target.value })} rows={12} style={{ fontFamily: 'JetBrains Mono, monospace', fontSize: 12 }} /></Field>
    </Modal>}
  </div>
}

function Characters({ projectId }: { projectId: string }) {
  const { data, error, loading, reload, setError } = useList<any>(`/api/projects/${projectId}/characters`)
  const [editing, setEditing] = useState<any>(null)
  const [busy, setBusy] = useState(false)
  const blank = { name: '', role: '', archetype: '', biography: '', personality: '', dialogueStyle: '', tags: '', affinity: 50, accentColor: '#7c5cff' }
  const save = async () => {
    setBusy(true); setError('')
    try {
      if (editing.id) await put(`/api/projects/${projectId}/characters/${editing.id}`, editing)
      else await post(`/api/projects/${projectId}/characters`, editing)
      setEditing(null); reload()
    } catch (err: any) { setError(err.message) } finally { setBusy(false) }
  }
  return <div>
    <ErrorBox error={error} />
    <div className="page-head" style={{ marginBottom: 14 }}><p className="sub">Character sheets feed the narrative assistant and dialogue generation context.</p>
      <button className="btn btn-primary btn-xs" onClick={() => setEditing(blank)}><Plus />Character</button></div>
    {loading ? <div className="spinner" /> : <div className="grid grid-3">
      {data.map(character => <Panel key={character.id}>
        <div style={{ display: 'flex', gap: 12, alignItems: 'center' }}>
          <div className="row-icon" style={{ background: `${character.accentColor}22`, color: character.accentColor }}>{character.name?.[0]}</div>
          <div><h2 style={{ fontSize: 15 }}>{character.name}</h2><div className="eyebrow">{character.role} Â· {character.archetype}</div></div>
        </div>
        <p className="sub" style={{ fontSize: 11, marginTop: 12, minHeight: 48, display: '-webkit-box', WebkitLineClamp: 3, WebkitBoxOrient: 'vertical', overflow: 'hidden' }}>{character.biography || 'No biography.'}</p>
        <div className="pill-group" style={{ marginTop: 10 }}><Badge value="AFFINITY" label={`AFFINITY ${character.affinity ?? 0}`} /><span className="badge">{character.tags || 'NO TAGS'}</span></div>
        <button className="btn btn-xs" style={{ marginTop: 12 }} onClick={() => setEditing(character)}>Open sheet</button>
      </Panel>)}
      {data.length === 0 && <Panel><Empty text="No characters yet." /></Panel>}
    </div>}
    {editing && <Modal title={editing.id ? 'Character sheet' : 'New character'} onClose={() => setEditing(null)} footer={<>
      <button className="btn" onClick={() => setEditing(null)}>Cancel</button>
      <button className="btn btn-primary" disabled={busy || !editing.name?.trim()} onClick={save}>{busy ? 'Savingâ€¦' : 'Save'}</button>
    </>}>
      <div className="form-row"><Field label="Name"><input value={editing.name} onChange={e => setEditing({ ...editing, name: e.target.value })} /></Field>
        <Field label="Role"><input value={editing.role || ''} onChange={e => setEditing({ ...editing, role: e.target.value })} /></Field></div>
      <div className="form-row"><Field label="Archetype"><input value={editing.archetype || ''} onChange={e => setEditing({ ...editing, archetype: e.target.value })} /></Field>
        <Field label="Affinity"><input type="number" min={0} max={100} value={editing.affinity ?? 50} onChange={e => setEditing({ ...editing, affinity: Number(e.target.value) })} /></Field></div>
      <Field label="Tags"><input value={editing.tags || ''} onChange={e => setEditing({ ...editing, tags: e.target.value })} placeholder="ranger, exiled, loyal" /></Field>
      <Field label="Biography"><textarea value={editing.biography || ''} onChange={e => setEditing({ ...editing, biography: e.target.value })} /></Field>
      <Field label="Personality"><textarea value={editing.personality || ''} onChange={e => setEditing({ ...editing, personality: e.target.value })} rows={3} /></Field>
      <Field label="Dialogue style"><textarea value={editing.dialogueStyle || ''} onChange={e => setEditing({ ...editing, dialogueStyle: e.target.value })} rows={2} /></Field>
    </Modal>}
  </div>
}

function Worlds({ projectId }: { projectId: string }) {
  const { data, error, loading, reload, setError } = useList<any>(`/api/projects/${projectId}/worlds`)
  const [editing, setEditing] = useState<any>(null)
  const [busy, setBusy] = useState(false)
  const save = async () => {
    setBusy(true); setError('')
    try {
      if (editing.id) await put(`/api/projects/${projectId}/worlds/${editing.id}`, editing)
      else await post(`/api/projects/${projectId}/worlds`, editing)
      setEditing(null); reload()
    } catch (err: any) { setError(err.message) } finally { setBusy(false) }
  }
  return <div>
    <ErrorBox error={error} />
    <div className="page-head" style={{ marginBottom: 14 }}><p className="sub">Worlds own the portable scene graph used by the Scene Studio.</p>
      <button className="btn btn-primary btn-xs" onClick={() => setEditing({ name: '', biome: '', description: '', lore: '', gravity: 1, daylightCycle: true, thumbnailColor: '#7c5cff' })}><Plus />World</button></div>
    {loading ? <div className="spinner" /> : <div className="grid grid-3">{data.map(world =>
      <Panel key={world.id}>
        <div style={{ display: 'flex', justifyContent: 'space-between' }}>
          <div className="row-icon" style={{ background: `${world.thumbnailColor}22`, color: world.thumbnailColor }}><Boxes size={17} /></div>
          <Badge value={world.currentSceneVersion ? `SCENE V${world.currentSceneVersion}` : 'EMPTY'} />
        </div>
        <h2 style={{ fontSize: 15, marginTop: 14 }}>{world.name}</h2>
        <div className="eyebrow">{world.biome} Â· GRAVITY {world.gravity}</div>
        <p className="sub" style={{ fontSize: 11, marginTop: 10, minHeight: 42 }}>{world.description || 'No description.'}</p>
        <div style={{ display: 'flex', gap: 6, marginTop: 12 }}>
          <a className="btn btn-xs" href={`/projects/${projectId}/scenes?world=${world.id}`}>Open scene</a>
          <button className="btn btn-xs" onClick={() => setEditing(world)}>Edit</button>
        </div>
      </Panel>)}
      {data.length === 0 && <Panel><Empty text="No worlds yet." /></Panel>}</div>}
    {editing && <Modal title={editing.id ? 'Edit world' : 'New world'} onClose={() => setEditing(null)} footer={<>
      <button className="btn" onClick={() => setEditing(null)}>Cancel</button>
      <button className="btn btn-primary" disabled={busy || !editing.name?.trim()} onClick={save}>{busy ? 'Savingâ€¦' : 'Save world'}</button>
    </>}>
      <div className="form-row"><Field label="Name"><input value={editing.name} onChange={e => setEditing({ ...editing, name: e.target.value })} /></Field>
        <Field label="Biome"><input value={editing.biome || ''} onChange={e => setEditing({ ...editing, biome: e.target.value })} /></Field></div>
      <Field label="Description"><textarea value={editing.description || ''} onChange={e => setEditing({ ...editing, description: e.target.value })} /></Field>
      <Field label="Lore"><textarea value={editing.lore || ''} onChange={e => setEditing({ ...editing, lore: e.target.value })} rows={4} /></Field>
      <div className="form-row"><Field label="Gravity"><input type="number" step="0.1" value={editing.gravity ?? 1} onChange={e => setEditing({ ...editing, gravity: Number(e.target.value) })} /></Field>
        <Field label="Accent"><input type="color" value={editing.thumbnailColor || '#7c5cff'} onChange={e => setEditing({ ...editing, thumbnailColor: e.target.value })} style={{ padding: 4, height: 40 }} /></Field></div>
    </Modal>}
  </div>
}

function Narratives({ projectId }: { projectId: string }) {
  const { data, error, loading, reload, setError } = useList<any>(`/api/projects/${projectId}/narrative`)
  const characters = useList<any>(`/api/projects/${projectId}/characters`)
  const [editing, setEditing] = useState<any>(null)
  const [aiResult, setAiResult] = useState<any>(null)
  const [busy, setBusy] = useState(false)
  const generate = async () => {
    setBusy(true); setError('')
    try {
      const result = await post<any>(`/api/projects/${projectId}/ai/narrative-draft`, {
        kind: editing.kind, title: editing.title, prompt: editing.prompt,
        characterId: editing.characterId ? Number(editing.characterId) : null, loreContext: editing.loreContext || '',
      })
      setAiResult(result); reload()
    } catch (err: any) { setError(err.message) } finally { setBusy(false) }
  }
  return <div>
    <ErrorBox error={error} />
    <div className="page-head" style={{ marginBottom: 14 }}><p className="sub">AI drafts are labelled and stored as analyses; editors must review continuity before approval.</p>
      <button className="btn btn-primary btn-xs" onClick={() => setEditing({ kind: 'DIALOGUE', title: '', prompt: '', loreContext: '', characterId: '' })}><Sparkles />AI draft</button></div>
    {loading ? <div className="spinner" /> : <div className="grid grid-2">{data.map(item =>
      <Panel key={item.id} title={item.title} eyebrow={`${item.kind} Â· ${item.status}`} action={<Badge value={item.status} />}>
        <div className="markdown" style={{ fontSize: 12, maxHeight: 180, overflow: 'auto' }}>{item.content || 'Empty record.'}</div>
        <div className="mono" style={{ fontSize: 9, color: 'var(--dim)', marginTop: 10 }}>{item.createdBy} Â· {fmtDate(item.createdAt)}</div>
      </Panel>)}
      {data.length === 0 && <Panel><Empty text="No narrative records yet." /></Panel>}</div>}
    {editing && <Modal title="AI narrative draft" onClose={() => { setEditing(null); setAiResult(null) }} footer={<>
      <button className="btn" onClick={() => { setEditing(null); setAiResult(null) }}>Close</button>
      <button className="btn btn-primary" disabled={busy || !editing.title?.trim() || !editing.prompt?.trim()} onClick={generate}>{busy ? 'Generatingâ€¦' : 'Generate draft'}</button>
    </>}>
      <div className="form-row"><Field label="Kind"><select value={editing.kind} onChange={e => setEditing({ ...editing, kind: e.target.value })}>
        {['STORYLINE', 'DIALOGUE', 'QUEST_DESCRIPTION', 'LORE_NOTE', 'CUTSCENE'].map(kind => <option key={kind}>{kind}</option>)}
      </select></Field><Field label="Title"><input value={editing.title} onChange={e => setEditing({ ...editing, title: e.target.value })} /></Field></div>
      <Field label="Character (optional)"><select value={editing.characterId} onChange={e => setEditing({ ...editing, characterId: e.target.value })}>
        <option value="">None</option>{characters.data.map(character => <option key={character.id} value={character.id}>{character.name}</option>)}
      </select></Field>
      <Field label="Prompt / intent"><textarea value={editing.prompt} onChange={e => setEditing({ ...editing, prompt: e.target.value })} placeholder="A tense negotiation that reveals the cost of the crown." /></Field>
      <Field label="Extra lore context"><textarea value={editing.loreContext} onChange={e => setEditing({ ...editing, loreContext: e.target.value })} rows={3} /></Field>
      {aiResult && <div style={{ border: '1px solid rgba(124,92,255,.35)', borderRadius: 12, padding: 14, background: 'rgba(124,92,255,.07)' }}>
        <div className="eyebrow">Generated Â· {aiResult.analysis?.modelName} v{aiResult.analysis?.modelVersion}</div>
        <div className="markdown" style={{ marginTop: 8, fontSize: 12 }}>{aiResult.narrative?.content}</div>
      </div>}
    </Modal>}
  </div>
}

function Quests({ projectId }: { projectId: string }) {
  const { data, error, loading, reload, setError } = useList<any>(`/api/projects/${projectId}/quests`)
  const [editing, setEditing] = useState<any>(null)
  const [busy, setBusy] = useState(false)
  const save = async () => {
    setBusy(true); setError('')
    try {
      if (editing.id) await put(`/api/projects/${projectId}/quests/${editing.id}`, editing)
      else await post(`/api/projects/${projectId}/quests`, editing)
      setEditing(null); reload()
    } catch (err: any) { setError(err.message) } finally { setBusy(false) }
  }
  return <div>
    <ErrorBox error={error} />
    <div className="page-head" style={{ marginBottom: 14 }}><p className="sub">Quests are production objects with objectives, rewards and review state.</p>
      <button className="btn btn-primary btn-xs" onClick={() => setEditing({ title: '', description: '', rewards: '', status: 'DRAFT', objectivesJson: '' })}><FilePlus2 />Quest</button></div>
    {loading ? <div className="spinner" /> : <Panel><table className="table">
      <thead><tr><th>Quest</th><th>Status</th><th>Rewards</th><th>Updated</th><th /></tr></thead>
      <tbody>{data.map(quest => <tr key={quest.id}>
        <td><strong>{quest.title}</strong><div className="row-sub">{quest.description || 'â€”'}</div></td>
        <td><Badge value={quest.status} /></td><td className="mono" style={{ fontSize: 10 }}>{quest.rewards || 'â€”'}</td>
        <td className="mono" style={{ fontSize: 10, color: 'var(--dim)' }}>{fmtDate(quest.updatedAt)}</td>
        <td><button className="btn btn-xs" onClick={() => setEditing(quest)}>Edit</button></td>
      </tr>)}</tbody>
    </table>{data.length === 0 && <Empty text="No quests yet." />}</Panel>}
    {editing && <Modal title={editing.id ? 'Edit quest' : 'New quest'} onClose={() => setEditing(null)} footer={<>
      <button className="btn" onClick={() => setEditing(null)}>Cancel</button>
      <button className="btn btn-primary" disabled={busy || !editing.title?.trim()} onClick={save}>{busy ? 'Savingâ€¦' : 'Save quest'}</button>
    </>}>
      <Field label="Title"><input value={editing.title} onChange={e => setEditing({ ...editing, title: e.target.value })} /></Field>
      <Field label="Description"><textarea value={editing.description || ''} onChange={e => setEditing({ ...editing, description: e.target.value })} /></Field>
      <Field label="Objectives (JSON)"><textarea value={editing.objectivesJson || ''} onChange={e => setEditing({ ...editing, objectivesJson: e.target.value })} placeholder='["Investigate the crater","Recover the shard"]' rows={3} /></Field>
      <div className="form-row"><Field label="Rewards"><input value={editing.rewards || ''} onChange={e => setEditing({ ...editing, rewards: e.target.value })} /></Field>
        <Field label="Status"><select value={editing.status} onChange={e => setEditing({ ...editing, status: e.target.value })}>
          {['DRAFT', 'IN_REVIEW', 'APPROVED', 'ARCHIVED'].map(status => <option key={status}>{status}</option>)}</select></Field></div>
    </Modal>}
  </div>
}

