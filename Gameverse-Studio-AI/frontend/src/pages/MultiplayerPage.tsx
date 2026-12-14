import { useState } from 'react'
import { useParams } from 'react-router-dom'
import { Activity, RefreshCw } from 'lucide-react'
import { get, post } from '../api/client'
import { Badge, Empty, ErrorBox, Field, Modal, Panel, StatCard, fmtDate, useAsync } from '../components/ui'

export function MultiplayerPage() {
  const { projectId } = useParams()
  const summary = useAsync(() => get<any>(`/api/projects/${projectId}/multiplayer/summary`), [projectId])
  const [ingest, setIngest] = useState<any>(null)
  const [error, setError] = useState('')
  const [busy, setBusy] = useState(false)
  const data = summary.data
  const series: any[] = data?.series || []

  const simulate = async () => {
    setError('')
    try { await post(`/api/projects/${projectId}/multiplayer/simulate?count=24`, null); summary.reload() }
    catch (err: any) { setError(err.message) }
  }
  const submit = async () => {
    setBusy(true); setError('')
    try {
      await post(`/api/projects/${projectId}/multiplayer/metrics`, {
        capturedAt: null,
        source: 'LIVE_IMPORT',
        concurrentPlayers: Number(ingest.concurrentPlayers),
        activeSessions: Number(ingest.activeSessions),
        avgLatencyMs: Number(ingest.avgLatencyMs),
        p95LatencyMs: Number(ingest.p95LatencyMs),
        serverHealth: ingest.serverHealth,
        matchmakingAvgMs: Number(ingest.matchmakingAvgMs),
        errorRate: Number(ingest.errorRatePercent) / 100,
        incidents: Number(ingest.incidents),
      })
      setIngest(null); summary.reload()
    } catch (err: any) { setError(err.message) } finally { setBusy(false) }
  }

  return <div>
    <div className="page-head">
      <div><div className="eyebrow">Live operations</div><h1>Multiplayer Telemetry</h1>
        <p className="sub">Import real session telemetry or generate clearly-labelled synthetic samples for demos. The two sources are never mixed silently.</p></div>
      <div style={{ display: 'flex', gap: 8 }}>
        <button className="btn" onClick={() => setIngest({ concurrentPlayers: 0, activeSessions: 0, avgLatencyMs: 40, p95LatencyMs: 80, serverHealth: 'HEALTHY', matchmakingAvgMs: 1200, errorRatePercent: 0.5, incidents: 0 })}><Activity />Import metric</button>
        <button className="btn" onClick={simulate}><RefreshCw />Simulate (synthetic)</button>
      </div>
    </div>
    <ErrorBox error={error || summary.error} />
    {data?.synthetic && <div className="toast" style={{ position: 'static', marginBottom: 14 }}>SYNTHETIC DATASET — generated demo samples, not live production telemetry.</div>}
    <div className="grid grid-4" style={{ marginBottom: 16 }}>
      <StatCard label="Samples" value={data?.samples ?? 0} foot={data?.synthetic ? 'synthetic' : 'imported'} />
      <StatCard label="Peak concurrent" value={data?.peakConcurrent ?? 0} foot={`latest ${data?.latestConcurrent ?? 0}`} />
      <StatCard label="Avg latency" value={`${Math.round(data?.avgLatencyMs ?? 0)} ms`} foot={`error ${(Number(data?.avgErrorRate ?? 0) * 100).toFixed(2)}%`} />
      <StatCard label="Latest health" value={data?.latestHealth ?? '—'} foot={`${Object.keys(data?.healthDistribution || {}).length} states seen`} />
    </div>
    <div className="split">
      <Panel title="Concurrency & latency" eyebrow="Recent window">
        {!series.length ? <Empty text="No telemetry samples. Import or simulate." /> : <div>
          <Spark data={series} field="concurrentPlayers" color="#22d3ee" label="CONCURRENT PLAYERS" />
          <Spark data={series} field="avgLatencyMs" color="#8b5cf6" label="AVG LATENCY (MS)" />
          <Spark data={series} field="matchmakingAvgMs" color="#fbbf24" label="MATCHMAKING (MS)" />
        </div>}
      </Panel>
      <Panel title="Health distribution" eyebrow="Sample mix">
        {data?.healthDistribution ? <div className="list">{Object.entries(data.healthDistribution).map(([key, value]) => <div className="list-row" key={key}>
          <div className="row-main"><div className="row-title"><Badge value={key} /></div>
            <div className="row-sub">{value as number} samples</div></div>
          <div style={{ width: 120, height: 6, borderRadius: 4, background: 'var(--line)', overflow: 'hidden' }}>
            <div style={{ width: `${Math.round(((value as number) / Math.max(1, data.samples)) * 100)}%`, height: '100%', background: key === 'HEALTHY' ? 'var(--green)' : key === 'DEGRADED' ? 'var(--amber)' : 'var(--red)' }} />
          </div>
        </div>)}</div> : <Empty text="No samples." />}
        <div className="eyebrow" style={{ marginTop: 16 }}>LATEST SAMPLES</div>
        <div className="list" style={{ marginTop: 6 }}>{series.slice(-4).reverse().map(sample => <div className="list-row" key={sample.id}>
          <div className="row-main"><div className="row-title" style={{ fontSize: 11 }}>{sample.concurrentPlayers} CCU · {Math.round(sample.avgLatencyMs)} ms</div>
            <div className="row-sub mono">{fmtDate(sample.capturedAt)} · {sample.source}</div></div>
          <Badge value={sample.serverHealth} />
        </div>)}</div>
      </Panel>
    </div>
    {ingest && <Modal title="Import telemetry sample" onClose={() => setIngest(null)} footer={<>
      <button className="btn" onClick={() => setIngest(null)}>Cancel</button>
      <button className="btn btn-primary" disabled={busy} onClick={submit}>{busy ? 'Importing…' : 'Import as LIVE_IMPORT'}</button>
    </>}>
      <div className="form-row"><Field label="Concurrent players"><input type="number" value={ingest.concurrentPlayers} onChange={e => setIngest({ ...ingest, concurrentPlayers: e.target.value })} /></Field>
        <Field label="Active sessions"><input type="number" value={ingest.activeSessions} onChange={e => setIngest({ ...ingest, activeSessions: e.target.value })} /></Field></div>
      <div className="form-row"><Field label="Avg latency (ms)"><input type="number" value={ingest.avgLatencyMs} onChange={e => setIngest({ ...ingest, avgLatencyMs: e.target.value })} /></Field>
        <Field label="P95 latency (ms)"><input type="number" value={ingest.p95LatencyMs} onChange={e => setIngest({ ...ingest, p95LatencyMs: e.target.value })} /></Field></div>
      <div className="form-row"><Field label="Server health"><select value={ingest.serverHealth} onChange={e => setIngest({ ...ingest, serverHealth: e.target.value })}>
        {['HEALTHY', 'DEGRADED', 'DOWN'].map(value => <option key={value}>{value}</option>)}</select></Field>
        <Field label="Matchmaking avg (ms)"><input type="number" value={ingest.matchmakingAvgMs} onChange={e => setIngest({ ...ingest, matchmakingAvgMs: e.target.value })} /></Field></div>
      <div className="form-row"><Field label="Error rate (%)"><input type="number" step="0.01" value={ingest.errorRatePercent} onChange={e => setIngest({ ...ingest, errorRatePercent: e.target.value })} /></Field>
        <Field label="Incidents"><input type="number" value={ingest.incidents} onChange={e => setIngest({ ...ingest, incidents: e.target.value })} /></Field></div>
      <p className="sub" style={{ fontSize: 10.5 }}>Error rate is entered as a percentage here and stored as a fraction (0–1) to match backend validation.</p>
    </Modal>}
  </div>
}

function Spark({ data, field, color, label }: { data: any[]; field: string; color: string; label: string }) {
  const values = data.map(item => Number(item[field]) || 0)
  const max = Math.max(1, ...values)
  const points = values.map((value, index) => `${(index / Math.max(1, values.length - 1)) * 100},${34 - (value / max) * 30}`).join(' ')
  return <div style={{ marginBottom: 18 }}>
    <div className="eyebrow">{label}</div>
    <svg viewBox="0 0 100 36" preserveAspectRatio="none" style={{ width: '100%', height: 52, marginTop: 6 }}>
      <polyline points={points} fill="none" stroke={color} strokeWidth="1.2" vectorEffect="non-scaling-stroke" />
      <polyline points={`0,36 ${points} 100,36`} fill={color} opacity="0.08" stroke="none" />
    </svg>
  </div>
}
