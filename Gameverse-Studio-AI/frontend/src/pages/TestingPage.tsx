import { useState } from 'react'
import { useParams } from 'react-router-dom'
import { Plus, Sparkles } from 'lucide-react'
import { get, post, put } from '../api/client'
import { Badge, Empty, ErrorBox, Field, Modal, Panel, Ring, StatCard, fmtDate, useAsync } from '../components/ui'

const TABS = ['cases', 'executions', 'bugs', 'crashes'] as const
type Tab = typeof TABS[number]

export function TestingPage() {
  const { projectId } = useParams()
  const [tab, setTab] = useState<Tab>('cases')
  const readiness = useAsync(() => get<any>(`/api/projects/${projectId}/readiness`), [projectId])
  const overview = useAsync(() => get<any>(`/api/projects/${projectId}/testing/overview`), [projectId])
  const passRate = readiness.data?.executions ? readiness.data.passed / readiness.data.executions : 0

  return <div>
    <div className="page-head">
      <div><div className="eyebrow">Quality engineering</div><h1>QA & Crash Lab</h1>
        <p className="sub">Record real executions, classify defects, and let the readiness gate refuse to approve a release without evidence.</p></div>
      <Badge value={readiness.data?.status} />
    </div>
    <div className="grid grid-4" style={{ marginBottom: 16 }}>
      <StatCard label="Executions" value={readiness.data?.executions ?? 0} foot={`${readiness.data?.passed ?? 0} passed · ${readiness.data?.failed ?? 0} failed`} />
      <StatCard label="Open bugs" value={readiness.data?.openBugs ?? 0} foot={`${readiness.data?.criticalOpenBugs ?? 0} critical`} />
      <StatCard label="Crashes 7d" value={readiness.data?.recentCrashes7d ?? 0} foot={`${readiness.data?.crashReports ?? 0} total reports`} />
      <div className="panel panel-pad" style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center' }}>
        <div><div className="eyebrow">PASS RATE</div><div className="stat-value">{Math.round(passRate * 100)}%</div></div>
        <Ring value={passRate} label="GATE" />
      </div>
    </div>
    <ErrorBox error={readiness.error} />
    <div className="tabs" style={{ marginBottom: 16 }}>{TABS.map(name =>
      <button key={name} className={`tab ${tab === name ? 'active' : ''}`} onClick={() => setTab(name)}>{name.toUpperCase()}</button>)}</div>
    {overview.data && <p className="sub mono" style={{ fontSize: 10, marginBottom: 12 }}>{JSON.stringify(overview.data)}</p>}
    {tab === 'cases' && <Cases projectId={projectId!} />}
    {tab === 'executions' && <Executions projectId={projectId!} onChanged={readiness.reload} />}
    {tab === 'bugs' && <Bugs projectId={projectId!} onChanged={readiness.reload} />}
    {tab === 'crashes' && <Crashes projectId={projectId!} onChanged={readiness.reload} />}
  </div>
}

function Cases({ projectId }: { projectId: string }) {
  const cases = useAsync(() => get<any[]>(`/api/projects/${projectId}/test-cases`), [projectId])
  const [editing, setEditing] = useState<any>(null)
  const [error, setError] = useState('')
  const [busy, setBusy] = useState(false)
  const save = async () => {
    setBusy(true); setError('')
    try {
      if (editing.id) await put(`/api/projects/${projectId}/test-cases/${editing.id}`, editing)
      else await post(`/api/projects/${projectId}/test-cases`, editing)
      setEditing(null); cases.reload()
    } catch (err: any) { setError(err.message) } finally { setBusy(false) }
  }
  const blank = { name: '', description: '', category: 'FUNCTIONAL', stepsJson: '[]', expectedResult: '', priority: 'MEDIUM', automated: false }
  return <div>
    <ErrorBox error={error || cases.error} />
    <div style={{ display: 'flex', justifyContent: 'flex-end', marginBottom: 10 }}>
      <button className="btn btn-primary btn-xs" onClick={() => setEditing(blank)}><Plus />Test case</button>
    </div>
    <Panel>{cases.loading ? <div className="spinner" /> : <table className="table">
      <thead><tr><th>Case</th><th>Category</th><th>Priority</th><th>Automated</th><th>Updated</th><th /></tr></thead>
      <tbody>{cases.data?.map(item => <tr key={item.id}>
        <td><strong>{item.name}</strong><div className="row-sub">{item.expectedResult || item.description}</div></td>
        <td><Badge value={item.category} /></td><td><Badge value={item.priority} /></td>
        <td className="mono">{item.automated ? 'YES' : 'NO'}</td>
        <td className="mono" style={{ fontSize: 10, color: 'var(--dim)' }}>{fmtDate(item.updatedAt)}</td>
        <td><button className="btn btn-xs" onClick={() => setEditing(item)}>Edit</button></td>
      </tr>)}</tbody>
    </table>}{!cases.loading && !cases.data?.length && <Empty text="No test cases yet." />}</Panel>
    {editing && <Modal title={editing.id ? 'Edit test case' : 'New test case'} onClose={() => setEditing(null)} footer={<>
      <button className="btn" onClick={() => setEditing(null)}>Cancel</button>
      <button className="btn btn-primary" disabled={busy || !editing.name?.trim()} onClick={save}>{busy ? 'Saving…' : 'Save case'}</button>
    </>}>
      <Field label="Name"><input value={editing.name} onChange={e => setEditing({ ...editing, name: e.target.value })} /></Field>
      <div className="form-row"><Field label="Category"><select value={editing.category} onChange={e => setEditing({ ...editing, category: e.target.value })}>
        {['FUNCTIONAL', 'PERFORMANCE', 'REGRESSION', 'MULTIPLAYER', 'UI', 'SECURITY'].map(value => <option key={value}>{value}</option>)}
      </select></Field><Field label="Priority"><select value={editing.priority} onChange={e => setEditing({ ...editing, priority: e.target.value })}>
        {['LOW', 'MEDIUM', 'HIGH', 'CRITICAL'].map(value => <option key={value}>{value}</option>)}
      </select></Field></div>
      <Field label="Expected result"><textarea value={editing.expectedResult || ''} onChange={e => setEditing({ ...editing, expectedResult: e.target.value })} rows={2} /></Field>
      <Field label="Steps (JSON)"><textarea value={editing.stepsJson || '[]'} onChange={e => setEditing({ ...editing, stepsJson: e.target.value })} rows={3} style={{ fontFamily: 'JetBrains Mono, monospace', fontSize: 11 }} /></Field>
      <label style={{ display: 'flex', gap: 8, alignItems: 'center', fontSize: 12 }}><input type="checkbox" checked={!!editing.automated} onChange={e => setEditing({ ...editing, automated: e.target.checked })} style={{ width: 'auto' }} />Automated</label>
    </Modal>}
  </div>
}

function Executions({ projectId, onChanged }: { projectId: string; onChanged: () => void }) {
  const executions = useAsync(() => get<any[]>(`/api/projects/${projectId}/test-executions`), [projectId])
  const cases = useAsync(() => get<any[]>(`/api/projects/${projectId}/test-cases`), [projectId])
  const builds = useAsync(() => get<any[]>(`/api/projects/${projectId}/builds`), [projectId])
  const [editing, setEditing] = useState<any>(null)
  const [error, setError] = useState('')
  const [busy, setBusy] = useState(false)
  const save = async () => {
    setBusy(true); setError('')
    try {
      await post(`/api/projects/${projectId}/test-executions`, { ...editing, testCaseId: Number(editing.testCaseId), buildId: editing.buildId ? Number(editing.buildId) : null, durationMs: editing.durationMs ? Number(editing.durationMs) : null })
      setEditing(null); executions.reload(); onChanged()
    } catch (err: any) { setError(err.message) } finally { setBusy(false) }
  }
  return <div>
    <ErrorBox error={error || executions.error} />
    <div style={{ display: 'flex', justifyContent: 'flex-end', marginBottom: 10 }}>
      <button className="btn btn-primary btn-xs" disabled={!cases.data?.length} onClick={() => setEditing({ testCaseId: cases.data?.[0]?.id || '', buildId: builds.data?.[0]?.id || '', status: 'PASSED', durationMs: 1000, notes: '', environment: 'PC / QA', executedBy: '' })}><Plus />Record execution</button>
    </div>
    <Panel>{executions.loading ? <div className="spinner" /> : <table className="table">
      <thead><tr><th>Case</th><th>Build</th><th>Status</th><th>Duration</th><th>Environment</th><th>Executed</th></tr></thead>
      <tbody>{executions.data?.map(item => <tr key={item.id}>
        <td><strong>{item.testCaseName}</strong><div className="row-sub">{item.notes || '—'}</div></td>
        <td className="mono">{item.buildVersion || '—'}</td><td><Badge value={item.status} /></td>
        <td className="mono">{item.durationMs ?? 0} ms</td><td className="mono" style={{ fontSize: 10 }}>{item.environment || '—'}</td>
        <td className="mono" style={{ fontSize: 10, color: 'var(--dim)' }}>{fmtDate(item.executedAt)} · {item.executedBy}</td>
      </tr>)}</tbody>
    </table>}{!executions.loading && !executions.data?.length && <Empty text="No executions recorded. Readiness stays INSUFFICIENT_DATA until you add real runs." />}</Panel>
    {editing && <Modal title="Record execution" onClose={() => setEditing(null)} footer={<>
      <button className="btn" onClick={() => setEditing(null)}>Cancel</button>
      <button className="btn btn-primary" disabled={busy} onClick={save}>{busy ? 'Recording…' : 'Record run'}</button>
    </>}>
      <div className="form-row"><Field label="Test case"><select value={editing.testCaseId} onChange={e => setEditing({ ...editing, testCaseId: e.target.value })}>
        {cases.data?.map(item => <option key={item.id} value={item.id}>{item.name}</option>)}
      </select></Field><Field label="Build"><select value={editing.buildId} onChange={e => setEditing({ ...editing, buildId: e.target.value })}>
        <option value="">None</option>{builds.data?.map(build => <option key={build.id} value={build.id}>{build.version} ({build.channel})</option>)}
      </select></Field></div>
      <div className="form-row"><Field label="Status"><select value={editing.status} onChange={e => setEditing({ ...editing, status: e.target.value })}>
        {['PASSED', 'FAILED', 'BLOCKED', 'SKIPPED'].map(value => <option key={value}>{value}</option>)}
      </select></Field><Field label="Duration (ms)"><input type="number" value={editing.durationMs} onChange={e => setEditing({ ...editing, durationMs: e.target.value })} /></Field></div>
      <Field label="Environment"><input value={editing.environment} onChange={e => setEditing({ ...editing, environment: e.target.value })} /></Field>
      <Field label="Notes"><textarea value={editing.notes} onChange={e => setEditing({ ...editing, notes: e.target.value })} /></Field>
    </Modal>}
  </div>
}

function Bugs({ projectId, onChanged }: { projectId: string; onChanged: () => void }) {
  const bugs = useAsync(() => get<any[]>(`/api/projects/${projectId}/bugs`), [projectId])
  const builds = useAsync(() => get<any[]>(`/api/projects/${projectId}/builds`), [projectId])
  const [editing, setEditing] = useState<any>(null)
  const [ai, setAi] = useState<any>(null)
  const [error, setError] = useState('')
  const [busy, setBusy] = useState(false)
  const classify = async () => {
    setError('')
    try { setAi(await post(`/api/projects/${projectId}/ai/classify-bug`, { title: editing.title, description: editing.description })) }
    catch (err: any) { setError(err.message) }
  }
  const save = async () => {
    setBusy(true); setError('')
    try { await post(`/api/projects/${projectId}/bugs`, { ...editing, buildId: editing.buildId ? Number(editing.buildId) : null }); setEditing(null); setAi(null); bugs.reload(); onChanged() }
    catch (err: any) { setError(err.message) } finally { setBusy(false) }
  }
  const updateStatus = async (bug: any, status: string) => {
    try { await put(`/api/projects/${projectId}/bugs/${bug.id}`, { ...bug, status }); bugs.reload(); onChanged() }
    catch (err: any) { setError(err.message) }
  }
  return <div>
    <ErrorBox error={error || bugs.error} />
    <div style={{ display: 'flex', justifyContent: 'flex-end', marginBottom: 10 }}>
      <button className="btn btn-primary btn-xs" onClick={() => setEditing({ title: '', description: '', severity: 'MEDIUM', status: 'OPEN', category: '', assignee: '', buildId: '' })}><Plus />Bug</button>
    </div>
    <Panel>{bugs.loading ? <div className="spinner" /> : <table className="table">
      <thead><tr><th>Bug</th><th>Severity</th><th>Status</th><th>AI category</th><th>Created</th><th>Move to</th></tr></thead>
      <tbody>{bugs.data?.map(bug => <tr key={bug.id}>
        <td><strong>{bug.title}</strong><div className="row-sub">{bug.description || '—'}</div></td>
        <td><Badge value={bug.severity} /></td><td><Badge value={bug.status} /></td>
        <td className="mono" style={{ fontSize: 10 }}>{bug.aiCategory || bug.category || '—'} {bug.aiConfidence ? `· ${Math.round(bug.aiConfidence * 100)}%` : ''}</td>
        <td className="mono" style={{ fontSize: 10, color: 'var(--dim)' }}>{fmtDate(bug.createdAt)}</td>
        <td><select value={bug.status} onChange={e => updateStatus(bug, e.target.value)} style={{ padding: '5px 8px', fontSize: 10 }}>
          {['OPEN', 'TRIAGED', 'IN_PROGRESS', 'RESOLVED', 'CLOSED', 'WONT_FIX'].map(value => <option key={value}>{value}</option>)}
        </select></td>
      </tr>)}</tbody>
    </table>}{!bugs.loading && !bugs.data?.length && <Empty text="No bugs. That is only good news if testing actually happened." />}</Panel>
    {editing && <Modal title="New bug" onClose={() => { setEditing(null); setAi(null) }} footer={<>
      <button className="btn" onClick={() => { setEditing(null); setAi(null) }}>Cancel</button>
      <button className="btn btn-primary" disabled={busy || !editing.title?.trim()} onClick={save}>{busy ? 'Saving…' : 'File bug'}</button>
    </>}>
      <Field label="Title"><input value={editing.title} onChange={e => setEditing({ ...editing, title: e.target.value })} /></Field>
      <Field label="Description"><textarea value={editing.description} onChange={e => setEditing({ ...editing, description: e.target.value })} placeholder="Expected vs actual, reproduction, platform." /></Field>
      <div className="form-row"><Field label="Severity"><select value={editing.severity} onChange={e => setEditing({ ...editing, severity: e.target.value })}>
        {['LOW', 'MEDIUM', 'HIGH', 'CRITICAL', 'BLOCKER'].map(value => <option key={value}>{value}</option>)}
      </select></Field><Field label="Build"><select value={editing.buildId} onChange={e => setEditing({ ...editing, buildId: e.target.value })}>
        <option value="">None</option>{builds.data?.map(build => <option key={build.id} value={build.id}>{build.version}</option>)}
      </select></Field></div>
      <Field label="Assignee"><input value={editing.assignee} onChange={e => setEditing({ ...editing, assignee: e.target.value })} /></Field>
      <div style={{ display: 'flex', gap: 8, alignItems: 'center', marginBottom: 10 }}>
        <button className="btn btn-xs" disabled={!editing.title?.trim()} onClick={classify}><Sparkles />AI triage</button>
        {ai && <span className="mono" style={{ fontSize: 10, color: 'var(--violet-2)' }}>{ai.output?.category} · {ai.output?.severity} · {Math.round((ai.confidence || 0) * 100)}%</span>}
      </div>
      {ai && <div style={{ border: '1px solid var(--line)', borderRadius: 10, padding: 12, fontSize: 11 }}>
        <div className="eyebrow">Suggested repro</div>
        <ol style={{ margin: '8px 0 0 16px', color: 'var(--muted)', lineHeight: 1.7 }}>{ai.output?.reproduction_steps?.map((step: string) => <li key={step}>{step}</li>)}</ol>
        {ai.output?.missing_information?.length > 0 && <div className="mono" style={{ marginTop: 8, color: 'var(--amber)', fontSize: 9 }}>MISSING: {ai.output.missing_information.join(', ')}</div>}
      </div>}
    </Modal>}
  </div>
}

function Crashes({ projectId, onChanged }: { projectId: string; onChanged: () => void }) {
  const crashes = useAsync(() => get<any[]>(`/api/projects/${projectId}/crashes`), [projectId])
  const builds = useAsync(() => get<any[]>(`/api/projects/${projectId}/builds`), [projectId])
  const [editing, setEditing] = useState<any>(null)
  const [ai, setAi] = useState<any>(null)
  const [error, setError] = useState('')
  const [busy, setBusy] = useState(false)
  const analyze = async () => {
    setError('')
    try { setAi(await post(`/api/projects/${projectId}/ai/analyze-crash`, { stackTrace: editing.stackTrace, platform: editing.platform })) }
    catch (err: any) { setError(err.message) }
  }
  const save = async () => {
    setBusy(true); setError('')
    try { await post(`/api/projects/${projectId}/crashes`, { ...editing, buildId: editing.buildId ? Number(editing.buildId) : null }); setEditing(null); setAi(null); crashes.reload(); onChanged() }
    catch (err: any) { setError(err.message) } finally { setBusy(false) }
  }
  return <div>
    <ErrorBox error={error || crashes.error} />
    <div style={{ display: 'flex', justifyContent: 'flex-end', marginBottom: 10 }}>
      <button className="btn btn-primary btn-xs" onClick={() => setEditing({ buildId: '', platform: 'PC', signal: '', stackTrace: '', ingestedFrom: 'MANUAL' })}><Plus />Crash report</button>
    </div>
    <Panel>{crashes.loading ? <div className="spinner" /> : !crashes.data?.length ? <Empty text="No crash reports. Add only real traces — do not fabricate telemetry." /> :
      <div className="list">{crashes.data.map(crash => <div className="list-row" key={crash.id}>
        <div className="row-icon" style={{ background: 'rgba(251,113,133,.1)', color: 'var(--red)' }}>!</div>
        <div className="row-main"><div className="row-title">{crash.signal || 'Crash'} · {crash.platform}</div>
          <div className="row-sub mono">{crash.aiSummary || crash.stackTrace?.slice(0, 110)}</div></div>
        <span className="mono" style={{ fontSize: 9, color: 'var(--dim)' }}>{fmtDate(crash.createdAt)}</span>
      </div>)}</div>}</Panel>
    {editing && <Modal title="Register crash" onClose={() => { setEditing(null); setAi(null) }} footer={<>
      <button className="btn" onClick={() => { setEditing(null); setAi(null) }}>Cancel</button>
      <button className="btn btn-primary" disabled={busy || !editing.stackTrace?.trim()} onClick={save}>{busy ? 'Saving…' : 'Register crash'}</button>
    </>}>
      <div className="form-row"><Field label="Platform"><input value={editing.platform} onChange={e => setEditing({ ...editing, platform: e.target.value })} /></Field>
        <Field label="Build"><select value={editing.buildId} onChange={e => setEditing({ ...editing, buildId: e.target.value })}>
          <option value="">None</option>{builds.data?.map(build => <option key={build.id} value={build.id}>{build.version}</option>)}
        </select></Field></div>
      <Field label="Signal"><input value={editing.signal} onChange={e => setEditing({ ...editing, signal: e.target.value })} placeholder="SIGSEGV" /></Field>
      <Field label="Stack trace"><textarea value={editing.stackTrace} onChange={e => setEditing({ ...editing, stackTrace: e.target.value })} rows={8} style={{ fontFamily: 'JetBrains Mono, monospace', fontSize: 11 }} /></Field>
      <div style={{ display: 'flex', gap: 8, alignItems: 'center' }}>
        <button className="btn btn-xs" disabled={!editing.stackTrace?.trim()} onClick={analyze}><Sparkles />AI analyze</button>
        {ai && <span className="mono" style={{ fontSize: 10, color: 'var(--violet-2)' }}>{ai.output?.severity} · {Math.round((ai.confidence || 0) * 100)}%</span>}
      </div>
      {ai && <div style={{ marginTop: 10, border: '1px solid var(--line)', borderRadius: 10, padding: 12, fontSize: 11 }}>
        <div className="eyebrow">Signature</div><div className="code" style={{ marginTop: 5 }}>{ai.output?.signature}</div>
        <div className="eyebrow" style={{ marginTop: 10 }}>Likely cause</div><p className="sub" style={{ fontSize: 11 }}>{ai.output?.likely_cause}</p>
      </div>}
    </Modal>}
  </div>
}
