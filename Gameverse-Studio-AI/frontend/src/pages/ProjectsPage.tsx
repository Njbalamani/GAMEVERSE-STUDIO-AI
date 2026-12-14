import { useState } from 'react'
import { Link } from 'react-router-dom'
import { ArrowUpRight, Plus } from 'lucide-react'
import { get, post } from '../api/client'
import { Badge, Empty, ErrorBox, Field, Modal, Panel, useAsync } from '../components/ui'
import { useAuth } from '../state/AuthContext'

const STATUSES = ['CONCEPT', 'PROTOTYPE', 'PRODUCTION', 'POLISH', 'RELEASED']

export function ProjectsPage() {
  const { data, error, loading, reload } = useAsync(() => get<any>('/api/projects'), [])
  const { user } = useAuth()
  const [open, setOpen] = useState(false)
  const [form, setForm] = useState({ name: '', genre: '', platforms: '', summary: '', status: 'CONCEPT', targetEngine: 'Unreal Engine 5', accentColor: '#7c5cff' })
  const [busy, setBusy] = useState(false)
  const [saveError, setSaveError] = useState('')

  const create = async () => {
    setBusy(true); setSaveError('')
    try {
      await post('/api/projects', form)
      setOpen(false); setForm({ name: '', genre: '', platforms: '', summary: '', status: 'CONCEPT', targetEngine: 'Unreal Engine 5', accentColor: '#7c5cff' })
      reload()
    } catch (err: any) { setSaveError(err.message) } finally { setBusy(false) }
  }

  return <div>
    <div className="page-head">
      <div><div className="eyebrow">Production registry</div><h1>Productions</h1><p className="sub">Each production owns its design bible, worlds, scenes, asset vault, QA records and release history.</p></div>
      {['ROLE_ADMIN', 'ROLE_MANAGER', 'ROLE_DESIGNER'].some(role => user?.roles?.includes(role)) &&
        <button className="btn btn-primary" onClick={() => setOpen(true)}><Plus />New production</button>}
    </div>
    <ErrorBox error={error} />
    {loading ? <div className="spinner" /> : !data?.length ? <Panel><Empty text="No productions available to your account." /></Panel> :
      <div className="grid grid-3">
        {data.map((project: any) => <Link key={project.id} to={`/projects/${project.id}`} className="panel panel-pad" style={{ display: 'block', transition: 'transform .18s' }}>
          <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'start' }}>
            <div className="row-icon" style={{ width: 46, height: 46, flexBasis: 46, background: `${project.accentColor || '#7c5cff'}22`, color: project.accentColor || '#a78bfa', fontSize: 18 }}>
              {(project.name || '?')[0]}
            </div>
            <Badge value={project.status} />
          </div>
          <h2 style={{ marginTop: 18, fontSize: 18 }}>{project.name}</h2>
          <div className="eyebrow" style={{ margin: '6px 0 12px' }}>{project.genre || 'Genre TBD'}</div>
          <p className="sub" style={{ fontSize: 11, minHeight: 50, display: '-webkit-box', WebkitLineClamp: 3, WebkitBoxOrient: 'vertical', overflow: 'hidden' }}>{project.summary || 'No summary yet.'}</p>
          <div className="mono" style={{ color: 'var(--dim)', fontSize: 10, margin: '14px 0' }}>{project.targetEngine || 'Engine TBD'} · {project.memberCount} members</div>
          <div className="grid grid-3" style={{ gap: 8, textAlign: 'center' }}>
            {[['DOCS', project.documentCount], ['LEVELS', project.levelCount], ['ASSETS', project.assetCount]].map(([label, value]) =>
              <div key={label as string} style={{ background: 'rgba(255,255,255,.03)', padding: '8px 4px', borderRadius: 9 }}>
                <div style={{ fontSize: 17, fontWeight: 700 }}>{value as number}</div><div className="eyebrow" style={{ fontSize: 8 }}>{label as string}</div>
              </div>)}
          </div>
          <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginTop: 16, color: 'var(--violet-2)', fontSize: 11, fontWeight: 600 }}>
            Open workspace <ArrowUpRight size={14} />
          </div>
        </Link>)}
      </div>}

    {open && <Modal title="Create production" onClose={() => setOpen(false)} footer={<>
      <button className="btn" onClick={() => setOpen(false)}>Cancel</button>
      <button className="btn btn-primary" disabled={busy || !form.name.trim()} onClick={create}>{busy ? 'Creating…' : 'Create workspace'}</button>
    </>}>
      <ErrorBox error={saveError} />
      <Field label="Name"><input value={form.name} onChange={e => setForm({ ...form, name: e.target.value })} placeholder="Project Nova" /></Field>
      <div className="form-row">
        <Field label="Genre"><input value={form.genre} onChange={e => setForm({ ...form, genre: e.target.value })} placeholder="Action RPG" /></Field>
        <Field label="Target engine"><input value={form.targetEngine} onChange={e => setForm({ ...form, targetEngine: e.target.value })} /></Field>
      </div>
      <Field label="Platforms"><input value={form.platforms} onChange={e => setForm({ ...form, platforms: e.target.value })} placeholder="PC, PS5" /></Field>
      <div className="form-row">
        <Field label="Status"><select value={form.status} onChange={e => setForm({ ...form, status: e.target.value })}>{STATUSES.map(status => <option key={status}>{status}</option>)}</select></Field>
        <Field label="Accent color"><input type="color" value={form.accentColor} onChange={e => setForm({ ...form, accentColor: e.target.value })} style={{ padding: 4, height: 40 }} /></Field>
      </div>
      <Field label="Summary"><textarea value={form.summary} onChange={e => setForm({ ...form, summary: e.target.value })} placeholder="What is this game about?" /></Field>
    </Modal>}
  </div>
}
