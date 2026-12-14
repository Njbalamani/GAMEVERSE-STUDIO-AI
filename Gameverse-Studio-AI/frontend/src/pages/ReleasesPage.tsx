import { useState } from 'react'
import { useParams } from 'react-router-dom'
import { PackageCheck, Rocket, ShieldAlert } from 'lucide-react'
import { get, patch, post } from '../api/client'
import { Badge, Empty, ErrorBox, Field, Modal, Panel, Ring, StatCard, fmtDate, useAsync } from '../components/ui'

const CHANNELS = ['DEV', 'QA', 'STAGING', 'PRODUCTION', 'HOTFIX']

export function ReleasesPage() {
  const { projectId } = useParams()
  const builds = useAsync(() => get<any[]>(`/api/projects/${projectId}/builds`), [projectId])
  const releases = useAsync(() => get<any[]>(`/api/projects/${projectId}/releases`), [projectId])
  const [build, setBuild] = useState<any>(null)
  const [release, setRelease] = useState<any>(null)
  const [transition, setTransition] = useState<any>(null)
  const [risk, setRisk] = useState<any>(null)
  const [riskBusy, setRiskBusy] = useState(false)
  const [error, setError] = useState('')
  const [busy, setBusy] = useState(false)

  const createBuild = async () => {
    setBusy(true); setError('')
    try { await post(`/api/projects/${projectId}/builds`, build); setBuild(null); builds.reload() }
    catch (err: any) { setError(err.message) } finally { setBusy(false) }
  }
  const setBuildStatus = async (item: any, status: string) => {
    try { await patch(`/api/projects/${projectId}/builds/${item.id}/status?status=${status}`, null); builds.reload() }
    catch (err: any) { setError(err.message) }
  }
  const createRelease = async () => {
    setBusy(true); setError('')
    try {
      await post(`/api/projects/${projectId}/releases`, { ...release, buildId: release.buildId ? Number(release.buildId) : null })
      setRelease(null); releases.reload()
    } catch (err: any) { setError(err.message) } finally { setBusy(false) }
  }
  const submitTransition = async () => {
    setBusy(true); setError('')
    try {
      await patch(`/api/projects/${projectId}/releases/${transition.id}`, { status: transition.status, releaseNotes: transition.releaseNotes, rollbackNotes: transition.rollbackNotes, approvedBy: transition.approvedBy })
      setTransition(null); releases.reload(); builds.reload()
    } catch (err: any) { setError(err.message) } finally { setBusy(false) }
  }
  const assessRisk = async () => {
    setRiskBusy(true); setError('')
    try { setRisk(await post(`/api/projects/${projectId}/ai/release-risk`, { notes: '' })) }
    catch (err: any) { setError(err.message) } finally { setRiskBusy(false) }
  }

  const ready = builds.data?.filter(item => item.status === 'READY').length || 0
  const published = releases.data?.filter(item => item.status === 'PUBLISHED').length || 0

  return <div>
    <div className="page-head">
      <div><div className="eyebrow">Ship control</div><h1>Builds & Releases</h1>
        <p className="sub">Promotions are gated. Approvals require recorded QA evidence and a risk assessment that is not blocked.</p></div>
      <button className="btn btn-primary" onClick={() => setRelease({ buildId: builds.data?.[0]?.id || '', version: '', channel: 'STAGING', releaseNotes: '', rollbackNotes: '' })}><Rocket />New release</button>
    </div>
    <ErrorBox error={error || builds.error || releases.error} />
    <div className="grid grid-3" style={{ marginBottom: 16 }}>
      <StatCard label="Ready builds" value={ready} foot={`${builds.data?.length ?? 0} total build records`} />
      <StatCard label="Published releases" value={published} foot={`${releases.data?.length ?? 0} release records`} />
      <div className="panel panel-pad" style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', cursor: 'pointer' }} onClick={assessRisk}>
        <div><div className="eyebrow">GATE CHECK</div><div style={{ fontSize: 14, fontWeight: 600, marginTop: 3 }}>Run AI release risk</div>
          <div className="sub" style={{ fontSize: 10.5, marginTop: 3 }}>{riskBusy ? 'Assessing…' : risk?.output?.risk_level || 'Readiness + bugs + crashes'}</div></div>
        <Ring value={risk ? (risk.output?.risk_score || 0) / 100 : 0} label="RISK" color={(risk?.output?.risk_score || 0) > 60 ? 'var(--red)' : 'var(--amber)'} />
      </div>
    </div>
    {risk && <Panel title="Release risk assessment" eyebrow={`${risk.modelName} v${risk.modelVersion}`} style={{ marginBottom: 16 }}>
      <div style={{ display: 'flex', gap: 12, alignItems: 'center', marginBottom: 10 }}>
        <Badge value={risk.output?.risk_level} /><span className="mono">score {risk.output?.risk_score} / 100</span>
        <span className="mono" style={{ fontSize: 9, color: 'var(--dim)' }}>confidence {Math.round((risk.confidence || 0) * 100)}%</span>
      </div>
      {(risk.output?.factors || []).map((factor: string) => <div key={factor} style={{ display: 'flex', gap: 8, padding: '6px 0', borderBottom: '1px solid var(--line)', fontSize: 11.5, color: 'var(--muted)' }}><ShieldAlert size={13} style={{ color: 'var(--amber)', flexShrink: 0, marginTop: 2 }} />{factor}</div>)}
      {(risk.output?.recommendations || []).map((item: string) => <div key={item} style={{ fontSize: 11, color: 'var(--violet-2)', marginTop: 8 }}>→ {item}</div>)}
    </Panel>}
    <div className="split">
      <Panel title="Builds" eyebrow="Artifacts" action={<button className="btn btn-xs" onClick={() => setBuild({ version: '', channel: 'QA', platform: 'PC', status: 'QUEUED', artifactUrl: '', commitHash: '', buildSystem: 'Unreal', notes: '' })}><PackageCheck />New build</button>}>
        {builds.loading ? <div className="spinner" /> : !builds.data?.length ? <Empty text="No builds logged." /> :
          <div className="list">{builds.data.map(item => <div className="list-row" key={item.id}>
            <div className="row-icon" style={{ background: 'rgba(34,211,238,.1)', color: 'var(--cyan)' }}>B</div>
            <div className="row-main"><div className="row-title">{item.version} · {item.channel}</div>
              <div className="row-sub mono">{item.platform || '—'} · {item.commitHash || 'no commit'} · {fmtDate(item.createdAt)}</div></div>
            <div style={{ display: 'flex', gap: 6, alignItems: 'center' }}>
              <Badge value={item.status} />
              <select value={item.status} onChange={e => setBuildStatus(item, e.target.value)} style={{ padding: '4px 6px', fontSize: 9, width: 100 }}>
                {['QUEUED', 'BUILDING', 'READY', 'FAILED', 'DEPRECATED'].map(value => <option key={value}>{value}</option>)}
              </select>
            </div>
          </div>)}</div>}
      </Panel>
      <Panel title="Release train" eyebrow="Promotion & rollback">
        {releases.loading ? <div className="spinner" /> : !releases.data?.length ? <Empty text="No releases yet." /> :
          <div className="list">{releases.data.map(item => <div className="list-row" key={item.id}>
            <div className="row-icon" style={{ background: 'rgba(139,92,246,.12)', color: 'var(--violet-2)' }}>R</div>
            <div className="row-main"><div className="row-title">{item.version} · {item.channel}</div>
              <div className="row-sub">{item.buildVersion ? `build ${item.buildVersion} · ` : ''}{item.approvedBy ? `approved by ${item.approvedBy}` : 'unapproved'}</div></div>
            <div style={{ display: 'flex', gap: 6, alignItems: 'center' }}>
              <Badge value={item.status} />
              <button className="btn btn-xs" onClick={() => setTransition({ ...item, status: item.status, releaseNotes: item.releaseNotes || '', rollbackNotes: item.rollbackNotes || '', approvedBy: item.approvedBy || '' })}>Manage</button>
            </div>
          </div>)}</div>}
      </Panel>
    </div>

    {build && <Modal title="New build" onClose={() => setBuild(null)} footer={<>
      <button className="btn" onClick={() => setBuild(null)}>Cancel</button>
      <button className="btn btn-primary" disabled={busy || !build.version?.trim()} onClick={createBuild}>{busy ? 'Saving…' : 'Log build'}</button>
    </>}>
      <div className="form-row"><Field label="Version"><input value={build.version} onChange={e => setBuild({ ...build, version: e.target.value })} placeholder="0.9.0-b12" /></Field>
        <Field label="Channel"><select value={build.channel} onChange={e => setBuild({ ...build, channel: e.target.value })}>{CHANNELS.map(value => <option key={value}>{value}</option>)}</select></Field></div>
      <div className="form-row"><Field label="Platform"><input value={build.platform} onChange={e => setBuild({ ...build, platform: e.target.value })} /></Field>
        <Field label="Status"><select value={build.status} onChange={e => setBuild({ ...build, status: e.target.value })}>
          {['QUEUED', 'BUILDING', 'READY', 'FAILED', 'DEPRECATED'].map(value => <option key={value}>{value}</option>)}</select></Field></div>
      <Field label="Commit hash"><input value={build.commitHash} onChange={e => setBuild({ ...build, commitHash: e.target.value })} /></Field>
      <Field label="Artifact URL"><input value={build.artifactUrl} onChange={e => setBuild({ ...build, artifactUrl: e.target.value })} /></Field>
      <Field label="Build system"><input value={build.buildSystem} onChange={e => setBuild({ ...build, buildSystem: e.target.value })} /></Field>
      <Field label="Notes"><textarea value={build.notes} onChange={e => setBuild({ ...build, notes: e.target.value })} rows={3} /></Field>
    </Modal>}

    {release && <Modal title="New release" onClose={() => setRelease(null)} footer={<>
      <button className="btn" onClick={() => setRelease(null)}>Cancel</button>
      <button className="btn btn-primary" disabled={busy || !release.version?.trim()} onClick={createRelease}>{busy ? 'Creating…' : 'Create draft'}</button>
    </>}>
      <div className="form-row"><Field label="Version"><input value={release.version} onChange={e => setRelease({ ...release, version: e.target.value })} /></Field>
        <Field label="Channel"><select value={release.channel} onChange={e => setRelease({ ...release, channel: e.target.value })}>{CHANNELS.map(value => <option key={value}>{value}</option>)}</select></Field></div>
      <Field label="Build"><select value={release.buildId} onChange={e => setRelease({ ...release, buildId: e.target.value })}>
        <option value="">None</option>{builds.data?.map(item => <option key={item.id} value={item.id}>{item.version} ({item.status})</option>)}</select></Field>
      <Field label="Release notes"><textarea value={release.releaseNotes} onChange={e => setRelease({ ...release, releaseNotes: e.target.value })} rows={5} /></Field>
      <Field label="Rollback notes"><textarea value={release.rollbackNotes} onChange={e => setRelease({ ...release, rollbackNotes: e.target.value })} rows={2} /></Field>
    </Modal>}

    {transition && <Modal title={`Manage ${transition.version}`} onClose={() => setTransition(null)} footer={<>
      <button className="btn" onClick={() => setTransition(null)}>Cancel</button>
      <button className="btn btn-primary" disabled={busy} onClick={submitTransition}>{busy ? 'Applying…' : 'Apply transition'}</button>
    </>}>
      <Field label="Status"><select value={transition.status} onChange={e => setTransition({ ...transition, status: e.target.value })}>
        {['DRAFT', 'IN_REVIEW', 'APPROVED', 'PUBLISHED', 'ROLLED_BACK'].map(value => <option key={value}>{value}</option>)}</select></Field>
      <Field label="Approved by"><input value={transition.approvedBy} onChange={e => setTransition({ ...transition, approvedBy: e.target.value })} placeholder="Required when approving" /></Field>
      <Field label="Release notes"><textarea value={transition.releaseNotes} onChange={e => setTransition({ ...transition, releaseNotes: e.target.value })} rows={5} /></Field>
      <Field label="Rollback notes"><textarea value={transition.rollbackNotes} onChange={e => setTransition({ ...transition, rollbackNotes: e.target.value })} rows={2} /></Field>
      <p className="sub" style={{ fontSize: 10.5 }}>Backend rules may reject APPROVED/PUBLISHED when QA evidence is insufficient or open blockers exist. That rejection is intentional.</p>
    </Modal>}
  </div>
}
