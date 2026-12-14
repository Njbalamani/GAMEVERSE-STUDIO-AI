import { useState } from 'react'
import { useParams } from 'react-router-dom'
import { Plus } from 'lucide-react'
import { del, get, post, put } from '../api/client'
import { Badge, Empty, ErrorBox, Field, Modal, Panel, fmtDate, useAsync } from '../components/ui'

const DIFFICULTIES = ['EASY', 'NORMAL', 'HARD', 'NIGHTMARE', 'CUSTOM']

export function LevelsPage() {
  const { projectId } = useParams()
  const levels = useAsync(() => get<any[]>(`/api/projects/${projectId}/levels`), [projectId])
  const worlds = useAsync(() => get<any[]>(`/api/projects/${projectId}/worlds`), [projectId])
  const [editing, setEditing] = useState<any>(null)
  const [review, setReview] = useState<any>(null)
  const [explorer, setExplorer] = useState<any>(null)
  const [error, setError] = useState('')
  const [busy, setBusy] = useState(false)

  const save = async () => {
    setBusy(true); setError('')
    try {
      if (editing.id) await put(`/api/projects/${projectId}/levels/${editing.id}`, editing)
      else await post(`/api/projects/${projectId}/levels`, editing)
      setEditing(null); levels.reload()
    } catch (err: any) { setError(err.message) } finally { setBusy(false) }
  }

  const submitReview = async () => {
    setBusy(true); setError('')
    try { await post(`/api/projects/${projectId}/levels/${review.id}/review`, review); setReview(null); levels.reload() }
    catch (err: any) { setError(err.message) } finally { setBusy(false) }
  }

  const remove = async (level: any) => {
    if (!confirm(`Delete level ${level.code}?`)) return
    await del(`/api/projects/${projectId}/levels/${level.id}`).catch(err => setError(err.message))
    levels.reload()
  }

  const blank = { name: '', code: '', worldId: '', environment: '', difficulty: 'NORMAL', objectivesJson: '[]', spawnPointsJson: '[]', checkpointsJson: '[]', dependencies: '', playtestSummary: '' }

  return <div>
    <div className="page-head">
      <div><div className="eyebrow">Spatial production</div><h1>Levels</h1>
        <p className="sub">Each level links to a world, carries objectives and spawn data, and moves through a review gate.</p></div>
      <button className="btn btn-primary" onClick={() => setEditing(blank)}><Plus />New level</button>
    </div>
    <ErrorBox error={error || levels.error} />
    {levels.loading ? <div className="spinner" /> : !levels.data?.length ? <Panel><Empty text="No levels yet." /></Panel> :
      <Panel>
        <table className="table">
          <thead><tr><th>Level</th><th>World</th><th>Difficulty</th><th>Approval</th><th>Version</th><th>Updated</th><th /></tr></thead>
          <tbody>{levels.data.map(level => <tr key={level.id}>
            <td><strong>{level.name}</strong><div className="mono" style={{ fontSize: 9, color: 'var(--cyan)' }}>{level.code}</div></td>
            <td style={{ color: 'var(--muted)' }}>{level.worldName || '—'}</td>
            <td><Badge value={level.difficulty} /></td>
            <td><Badge value={level.approvalStatus} /></td>
            <td className="mono">v{level.version}</td>
            <td className="mono" style={{ fontSize: 10, color: 'var(--dim)' }}>{fmtDate(level.updatedAt)}</td>
            <td><div style={{ display: 'flex', gap: 5 }}>
              <button className="btn btn-xs" onClick={() => setReview({ id: level.id, status: level.approvalStatus, notes: '', playtestSummary: level.playtestSummary || '' })}>Review</button>
              <button className="btn btn-xs" onClick={() => get(`/api/projects/${projectId}/levels/${level.id}/explorer`).then(setExplorer).catch(err => setError(err.message))}>Explore</button>
              <button className="btn btn-xs" onClick={() => setEditing(level)}>Edit</button>
              <button className="btn btn-xs btn-danger" onClick={() => remove(level)}>×</button>
            </div></td>
          </tr>)}</tbody>
        </table>
      </Panel>}

    {editing && <Modal title={editing.id ? 'Edit level' : 'New level'} onClose={() => setEditing(null)} footer={<>
      <button className="btn" onClick={() => setEditing(null)}>Cancel</button>
      <button className="btn btn-primary" disabled={busy || !editing.name?.trim() || !editing.code?.trim()} onClick={save}>{busy ? 'Saving…' : 'Save level'}</button>
    </>}>
      <div className="form-row">
        <Field label="Name"><input value={editing.name} onChange={e => setEditing({ ...editing, name: e.target.value })} /></Field>
        <Field label="Code"><input value={editing.code} onChange={e => setEditing({ ...editing, code: e.target.value.toUpperCase() })} placeholder="L-001" /></Field>
      </div>
      <div className="form-row">
        <Field label="World"><select value={editing.worldId || ''} onChange={e => setEditing({ ...editing, worldId: e.target.value ? Number(e.target.value) : null })}>
          <option value="">None</option>{worlds.data?.map(world => <option key={world.id} value={world.id}>{world.name}</option>)}
        </select></Field>
        <Field label="Difficulty"><select value={editing.difficulty} onChange={e => setEditing({ ...editing, difficulty: e.target.value })}>
          {DIFFICULTIES.map(value => <option key={value}>{value}</option>)}</select></Field>
      </div>
      <Field label="Environment"><textarea value={editing.environment || ''} onChange={e => setEditing({ ...editing, environment: e.target.value })} rows={3} /></Field>
      <Field label="Objectives (JSON)"><textarea value={editing.objectivesJson || '[]'} onChange={e => setEditing({ ...editing, objectivesJson: e.target.value })} rows={3} style={{ fontFamily: 'JetBrains Mono, monospace', fontSize: 11 }} /></Field>
      <div className="form-row">
        <Field label="Spawn points (JSON)"><textarea value={editing.spawnPointsJson || '[]'} onChange={e => setEditing({ ...editing, spawnPointsJson: e.target.value })} rows={2} style={{ fontFamily: 'JetBrains Mono, monospace', fontSize: 11 }} /></Field>
        <Field label="Checkpoints (JSON)"><textarea value={editing.checkpointsJson || '[]'} onChange={e => setEditing({ ...editing, checkpointsJson: e.target.value })} rows={2} style={{ fontFamily: 'JetBrains Mono, monospace', fontSize: 11 }} /></Field>
      </div>
      <Field label="Dependencies"><input value={editing.dependencies || ''} onChange={e => setEditing({ ...editing, dependencies: e.target.value })} /></Field>
      <Field label="Playtest summary"><textarea value={editing.playtestSummary || ''} onChange={e => setEditing({ ...editing, playtestSummary: e.target.value })} rows={3} /></Field>
    </Modal>}

    {review && <Modal title="Level review" onClose={() => setReview(null)} footer={<>
      <button className="btn" onClick={() => setReview(null)}>Cancel</button>
      <button className="btn btn-primary" disabled={busy} onClick={submitReview}>{busy ? 'Submitting…' : 'Record review'}</button>
    </>}>
      <Field label="Decision"><select value={review.status} onChange={e => setReview({ ...review, status: e.target.value })}>
        {['DRAFT', 'IN_REVIEW', 'APPROVED', 'REJECTED'].map(value => <option key={value}>{value}</option>)}
      </select></Field>
      <Field label="Notes"><textarea value={review.notes} onChange={e => setReview({ ...review, notes: e.target.value })} /></Field>
      <Field label="Playtest summary"><textarea value={review.playtestSummary} onChange={e => setReview({ ...review, playtestSummary: e.target.value })} rows={3} /></Field>
    </Modal>}

    {explorer && <Modal title="Level explorer" onClose={() => setExplorer(null)}>
      <pre className="code" style={{ whiteSpace: 'pre-wrap', maxHeight: 420, overflow: 'auto', lineHeight: 1.6 }}>{JSON.stringify(explorer, null, 2)}</pre>
    </Modal>}
  </div>
}
