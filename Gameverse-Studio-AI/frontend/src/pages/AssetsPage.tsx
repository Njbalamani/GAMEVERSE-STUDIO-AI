import { useEffect, useState } from 'react'
import { useParams } from 'react-router-dom'
import { Download, Search, Sparkles, Upload } from 'lucide-react'
import { apiBase, get, getToken, post } from '../api/client'
import { Badge, Empty, ErrorBox, Field, Modal, Panel, fmtBytes, fmtDate, useAsync } from '../components/ui'

const TYPES = ['', 'MODEL_3D', 'TEXTURE', 'ANIMATION', 'AUDIO', 'MUSIC', 'VIDEO', 'OTHER']

export function AssetsPage() {
  const { projectId } = useParams()
  const [type, setType] = useState('')
  const [query, setQuery] = useState('')
  const [search, setSearch] = useState('')
  const assets = useAsync(() => get<any[]>(`/api/projects/${projectId}/assets${query ? `?q=${encodeURIComponent(query)}` : type ? `?type=${type}` : ''}`), [projectId, query, type])
  const stats = useAsync(() => get<any>(`/api/projects/${projectId}/assets/stats`), [projectId])
  const [upload, setUpload] = useState(false)
  const [semantic, setSemantic] = useState<any>(null)
  const [semanticBusy, setSemanticBusy] = useState(false)
  const [error, setError] = useState('')
  const [notice, setNotice] = useState('')

  const runSemantic = async () => {
    if (!search.trim()) return
    setSemanticBusy(true); setError('')
    try { setSemantic(await post(`/api/projects/${projectId}/ai/semantic-assets`, { query: search })) }
    catch (err: any) { setError(err.message) } finally { setSemanticBusy(false) }
  }

  const review = async (asset: any, status: string) => {
    setError('')
    try { await post(`/api/projects/${projectId}/assets/${asset.id}/review`, { status, notes: `Reviewed from Asset Vault` }); assets.reload() }
    catch (err: any) { setError(err.message) }
  }

  const download = async (asset: any) => {
    const response = await fetch(`${apiBase}/api/projects/${projectId}/assets/${asset.id}/content?download=true`, {
      headers: { Authorization: `Bearer ${getToken()}` },
    })
    if (!response.ok) { setError('Download failed'); return }
    const blob = await response.blob()
    const url = URL.createObjectURL(blob)
    const anchor = document.createElement('a')
    anchor.href = url; anchor.download = asset.name; anchor.click()
    setTimeout(() => URL.revokeObjectURL(url), 1000)
  }

  return <div>
    <div className="page-head">
      <div><div className="eyebrow">Versioned source files</div><h1>Asset Vault</h1>
        <p className="sub">Secure uploads with checksums, versions, review state and AI-assisted classification. Original file names are never trusted.</p></div>
      <button className="btn btn-primary" onClick={() => setUpload(true)}><Upload />Upload asset</button>
    </div>
    <ErrorBox error={error || assets.error} />
    {notice && <div className="toast" onClick={() => setNotice('')}>{notice}</div>}
    <div className="grid grid-4" style={{ marginBottom: 16 }}>
      {Object.entries(stats.data || {}).map(([key, value]) => <div className="panel stat" key={key}>
        <div className="stat-label">{key.replaceAll('_', ' ')}</div><div className="stat-value">{value as number}</div>
      </div>)}
      {!stats.data && <div className="panel stat"><div className="stat-label">TOTAL</div><div className="stat-value">—</div></div>}
    </div>
    <div className="split">
      <Panel title="Library" eyebrow="Searchable inventory" action={<span className="badge violet">{assets.data?.length ?? 0} ITEMS</span>}>
        <div style={{ display: 'flex', gap: 8, marginBottom: 14, flexWrap: 'wrap' }}>
          <div style={{ position: 'relative', flex: 1, minWidth: 180 }}>
            <Search size={14} style={{ position: 'absolute', left: 11, top: 12, color: 'var(--dim)' }} />
            <input placeholder="Filter by name or tag" value={query} onChange={e => setQuery(e.target.value)} style={{ paddingLeft: 34 }} />
          </div>
          <select value={type} onChange={e => setType(e.target.value)} style={{ width: 150 }}>
            {TYPES.map(value => <option key={value} value={value}>{value || 'ALL TYPES'}</option>)}
          </select>
        </div>
        {assets.loading ? <div className="spinner" /> : !assets.data?.length ? <Empty text="No assets match this filter." /> :
          <div className="grid grid-2" style={{ gap: 10 }}>
            {assets.data.map(asset => <div key={asset.id} style={{ border: '1px solid var(--line)', borderRadius: 13, padding: 13, background: 'rgba(255,255,255,.02)' }}>
              <div style={{ display: 'flex', justifyContent: 'space-between', gap: 8 }}>
                <div className="row-icon" style={{ background: 'rgba(34,211,238,.1)', color: 'var(--cyan)' }}>{asset.type?.[0]}</div>
                <Badge value={asset.status} />
              </div>
              <div style={{ fontWeight: 600, fontSize: 12, marginTop: 10 }}>{asset.name}</div>
              <div className="mono" style={{ fontSize: 9, color: 'var(--dim)', marginTop: 4 }}>{asset.type} · v{asset.currentVersion} · {fmtBytes(asset.fileSize)}</div>
              <p className="sub" style={{ fontSize: 10.5, marginTop: 8, minHeight: 32, display: '-webkit-box', WebkitLineClamp: 2, WebkitBoxOrient: 'vertical', overflow: 'hidden' }}>{asset.description || asset.tags || 'No description.'}</p>
              <div style={{ display: 'flex', gap: 5, marginTop: 10, flexWrap: 'wrap' }}>
                <button className="btn btn-xs" onClick={() => download(asset)}><Download />Download</button>
                <button className="btn btn-xs" onClick={() => review(asset, 'APPROVED')}>Approve</button>
                <button className="btn btn-xs" onClick={() => review(asset, 'IN_REVIEW')}>Review</button>
              </div>
              <div className="mono" style={{ fontSize: 8.5, color: 'var(--dim)', marginTop: 8 }}>UPDATED {fmtDate(asset.updatedAt)}</div>
            </div>)}
          </div>}
      </Panel>
      <div className="grid" style={{ gap: 16 }}>
        <Panel title="Semantic asset search" eyebrow="TF-IDF · AI service">
          <Field label="Describe what you need"><input value={search} onChange={e => setSearch(e.target.value)} placeholder="weathered stone texture for cliffs" /></Field>
          <button className="btn btn-primary btn-xs" disabled={semanticBusy || !search.trim()} onClick={runSemantic}><Sparkles />{semanticBusy ? 'Ranking…' : 'Rank assets'}</button>
          {semantic && <div style={{ marginTop: 14 }}>
            <div className="mono" style={{ fontSize: 9, color: 'var(--dim)' }}>{semantic.modelName} v{semantic.modelVersion} · {semantic.mode}</div>
            {semantic.matches?.length ? semantic.matches.map((match: any) => <div key={match.assetId} style={{ display: 'flex', justifyContent: 'space-between', padding: '8px 0', borderBottom: '1px solid var(--line)' }}>
              <div><div style={{ fontSize: 11.5 }}>{match.name}</div><div className="mono" style={{ fontSize: 9, color: 'var(--dim)' }}>{match.type}</div></div>
              <span className="code">{Math.round(match.score * 100)}%</span>
            </div>) : <Empty text="No semantic matches." />}
          </div>}
        </Panel>
        <Panel title="Review discipline" eyebrow="Governance">
          <p className="sub" style={{ fontSize: 11.5 }}>Assets enter as drafts. Approvals are recorded with the reviewer identity and notes. File checksums are stored per version so a silent replacement is detectable.</p>
        </Panel>
      </div>
    </div>
    {upload && <UploadModal projectId={projectId!} onClose={() => setUpload(false)} onDone={(message) => { setUpload(false); setNotice(message); assets.reload(); stats.reload() }} />}
  </div>
}

function UploadModal({ projectId, onClose, onDone }: { projectId: string; onClose: () => void; onDone: (message: string) => void }) {
  const [file, setFile] = useState<File | null>(null)
  const [form, setForm] = useState({ name: '', type: 'OTHER', description: '', tags: '', notes: '' })
  const [busy, setBusy] = useState(false)
  const [error, setError] = useState('')
  const [classified, setClassified] = useState<any>(null)

  useEffect(() => {
    if (!file) return
    if (!form.name) setForm(current => ({ ...current, name: file.name }))
  }, [file])

  const classify = async () => {
    try { setClassified(await post(`/api/projects/${projectId}/ai/classify-asset`, {
      name: form.name || file?.name || 'asset', description: form.description, mimeType: file?.type || '', tags: form.tags,
    })) } catch (err: any) { setError(err.message) }
  }

  const submit = async () => {
    if (!file) { setError('Choose a file first.'); return }
    setBusy(true); setError('')
    try {
      const data = new FormData()
      data.append('file', file)
      data.append('name', form.name || file.name)
      data.append('type', form.type)
      if (form.description) data.append('description', form.description)
      if (form.tags) data.append('tags', form.tags)
      if (form.notes) data.append('notes', form.notes)
      await post(`/api/projects/${projectId}/assets`, data)
      onDone(`Uploaded ${form.name || file.name}`)
    } catch (err: any) { setError(err.message) } finally { setBusy(false) }
  }

  return <Modal title="Upload asset" onClose={onClose} footer={<>
    <button className="btn" onClick={onClose}>Cancel</button>
    <button className="btn btn-primary" disabled={busy || !file} onClick={submit}>{busy ? 'Uploading…' : 'Upload & checksum'}</button>
  </>}>
    <ErrorBox error={error} />
    <Field label="Source file"><input type="file" onChange={e => setFile(e.target.files?.[0] || null)} /></Field>
    <div className="form-row">
      <Field label="Display name"><input value={form.name} onChange={e => setForm({ ...form, name: e.target.value })} /></Field>
      <Field label="Type"><select value={form.type} onChange={e => setForm({ ...form, type: e.target.value })}>{TYPES.filter(Boolean).map(value => <option key={value}>{value}</option>)}</select></Field>
    </div>
    <Field label="Description"><textarea value={form.description} onChange={e => setForm({ ...form, description: e.target.value })} rows={3} /></Field>
    <Field label="Tags"><input value={form.tags} onChange={e => setForm({ ...form, tags: e.target.value })} placeholder="environment, rock, pbr" /></Field>
    <Field label="Version notes"><input value={form.notes} onChange={e => setForm({ ...form, notes: e.target.value })} /></Field>
    <div style={{ display: 'flex', gap: 8, alignItems: 'center' }}>
      <button className="btn btn-xs" onClick={classify}><Sparkles />AI classify</button>
      {classified && <span className="mono" style={{ fontSize: 10, color: 'var(--violet-2)' }}>
        {classified.output?.asset_type} · {Math.round((classified.confidence || 0) * 100)}%
      </span>}
      {classified?.output?.tags?.length > 0 && <button className="btn btn-xs" onClick={() => setForm({ ...form, tags: classified.output.tags.join(', ') })}>Use suggested tags</button>}
    </div>
  </Modal>
}
