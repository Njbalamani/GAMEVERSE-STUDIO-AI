import { Link, useParams } from 'react-router-dom'
import { Activity, ArrowUpRight, Boxes, FlaskConical, Package, Rocket } from 'lucide-react'
import { get } from '../api/client'
import { Badge, ErrorBox, Panel, Ring, Sparkline, StatCard, useAsync, fmtDate } from '../components/ui'
import { HeroCanvas } from '../three/HeroCanvas'

export function ProjectOverviewPage() {
  const { projectId } = useParams()
  const { data, error, loading, reload } = useAsync(() => get<any>(`/api/projects/${projectId}/dashboard`), [projectId])
  const audit = useAsync(() => get<any[]>(`/api/projects/${projectId}/audit`), [projectId])

  if (loading) return <div className="spinner" />
  if (error) return <ErrorBox error={error} />
  const project = data.project
  const counts = data.counts
  const readiness = data.readiness
  const telemetry = data.telemetry
  const series = (telemetry?.series || []).map((point: any) => point.concurrentPlayers)
  const passRate = readiness.executions ? readiness.passed / readiness.executions : 0
  const quick = [
    ['design', 'Design Bible', Boxes], ['scenes', 'Scene Studio', Boxes], ['assets', 'Asset Vault', Package],
    ['levels', 'Levels', Boxes], ['testing', 'QA & Crash Lab', FlaskConical], ['releases', 'Releases', Rocket],
  ]

  return <div>
    <div className="hero" style={{ marginBottom: 18, background: `linear-gradient(120deg,#0a0b16,${project.accentColor}22 55%,#07131d)` }}>
      <HeroCanvas accent={project.accentColor} />
      <div className="hero-copy">
        <div className="kicker">{project.genre} · {project.targetEngine}</div>
        <h2>{project.name}</h2>
        <p>{project.summary}</p>
        <div className="pill-group" style={{ marginTop: 14 }}>
          <Badge value={project.status} /><span className="badge cyan">{project.platforms}</span>
          <span className="badge">{project.memberCount} MEMBERS</span><span className="badge violet">{project.slug}</span>
        </div>
      </div>
      <div className="hero-stat"><strong>{telemetry?.latestConcurrent ?? 0}</strong><span className="eyebrow">LATEST CONCURRENT {telemetry?.synthetic ? '· SYNTHETIC' : ''}</span></div>
    </div>

    <div className="grid grid-4" style={{ marginBottom: 18 }}>
      <StatCard label="Documents" value={counts.documents} foot={`${counts.characters} characters · ${counts.worlds} worlds`} />
      <StatCard label="Assets" value={counts.assets} foot={`${counts.assetsApproved} approved`} />
      <StatCard label="Levels" value={counts.levels} foot="production levels" />
      <StatCard label="Open bugs" value={counts.openBugs} foot={`${counts.openBugs} total`} />
    </div>

    <div className="split" style={{ marginBottom: 18 }}>
      <Panel title="Release readiness" eyebrow="QA gate" action={<Badge value={readiness.status} />}>
        <div style={{ display: 'grid', gridTemplateColumns: '130px 1fr', gap: 22, alignItems: 'center' }}>
          <Ring value={passRate} label="PASS RATE" />
          <div>
            <div className="kpi-inline">
              <div><span className="k">Executions</span><span className="v">{readiness.executions}</span></div>
              <div><span className="k">Passed</span><span className="v">{readiness.passed}</span></div>
              <div><span className="k">Failed</span><span className="v">{readiness.failed}</span></div>
              <div><span className="k">Crashes 7d</span><span className="v">{readiness.recentCrashes7d}</span></div>
            </div>
            <p className="sub" style={{ fontSize: 11, marginTop: 12 }}>{readiness.note}</p>
            {readiness.latestBuild && <div className="mono" style={{ fontSize: 10, color: 'var(--dim)', marginTop: 10 }}>
              LATEST BUILD {readiness.latestBuild.version} · {readiness.latestBuild.status}
            </div>}
          </div>
        </div>
      </Panel>
      <Panel title="Live telemetry" eyebrow={telemetry?.synthetic ? 'Synthetic · demonstration only' : 'Live import'} action={<span className="badge cyan">{telemetry?.samples ?? 0} SAMPLES</span>}>
        <Sparkline values={series} color={telemetry?.synthetic ? '#fbbf24' : '#22d3ee'} />
        <div className="kpi-inline" style={{ marginTop: 10 }}>
          <div><span className="k">Peak</span><span className="v">{telemetry?.peakConcurrent ?? 0}</span></div>
          <div><span className="k">Avg latency</span><span className="v">{telemetry?.avgLatencyMs ?? 0} ms</span></div>
          <div><span className="k">Error rate</span><span className="v">{telemetry?.avgErrorRate ?? 0}%</span></div>
        </div>
        <Link to={`/projects/${projectId}/multiplayer`} className="btn btn-xs" style={{ marginTop: 12 }}>Open telemetry lab <ArrowUpRight /></Link>
      </Panel>
    </div>

    <div className="split">
      <Panel title="Production surfaces" eyebrow="Jump back in">
        <div className="grid grid-3" style={{ gap: 10 }}>
          {quick.map(([slug, label, Icon]: any) => <Link key={slug} to={`/projects/${projectId}/${slug}`} className="panel panel-pad" style={{ boxShadow: 'none', background: 'rgba(255,255,255,.025)' }}>
            <Icon size={18} color="var(--violet-2)" />
            <div style={{ marginTop: 12, fontWeight: 600, fontSize: 12 }}>{label}</div>
            <div className="eyebrow" style={{ marginTop: 4 }}>OPEN →</div>
          </Link>)}
        </div>
        <div className="panel-head" style={{ padding: '22px 0 12px', borderBottom: '1px solid var(--line)', background: 'none' }}>
          <h3 style={{ margin: 0 }}>Build & release lane</h3><span className="eyebrow">AUDITABLE</span>
        </div>
        <div className="list" style={{ margin: '0 -20px -20px' }}>
          {(data.builds || []).map((build: any) => <div className="list-row" key={`b-${build.id}`}>
            <div className="row-icon" style={{ background: 'rgba(34,211,238,.1)', color: 'var(--cyan)' }}>{build.channel?.[0]}</div>
            <div className="row-main"><div className="row-title">Build {build.version}</div><div className="row-sub mono">{fmtDate(build.createdAt)}</div></div>
            <Badge value={build.status} />
          </div>)}
          {(data.releases || []).map((release: any) => <div className="list-row" key={`r-${release.id}`}>
            <div className="row-icon" style={{ background: 'rgba(244,114,182,.1)', color: 'var(--pink)' }}>{release.channel?.[0]}</div>
            <div className="row-main"><div className="row-title">Release {release.version}</div><div className="row-sub mono">{fmtDate(release.createdAt)}</div></div>
            <Badge value={release.status} />
          </div>)}
        </div>
      </Panel>
      <Panel title="Audit trail" eyebrow="Who changed what" action={<button className="btn btn-xs" onClick={reload}>Refresh</button>}>
        <ErrorBox error={audit.error} />
        {audit.loading ? <div className="spinner" /> : !audit.data?.length ? <div className="empty">No audit records yet.</div> :
          <div style={{ display: 'flex', flexDirection: 'column', gap: 12 }}>
            {audit.data.slice(0, 8).map((entry: any) => <div key={entry.id} style={{ display: 'flex', gap: 10 }}>
              <Activity size={13} color="var(--violet-2)" style={{ marginTop: 3, flex: '0 0 13px' }} />
              <div style={{ minWidth: 0 }}>
                <div style={{ fontSize: 11.5 }}>{entry.action} <span className="code">{entry.entityType}</span></div>
                <div className="mono" style={{ fontSize: 9, color: 'var(--dim)', marginTop: 2 }}>{entry.actor} · {fmtDate(entry.createdAt)}</div>
              </div>
            </div>)}
          </div>}
      </Panel>
    </div>
  </div>
}
