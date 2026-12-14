import { Link } from 'react-router-dom'
import { ArrowUpRight, Boxes, FolderKanban, Package, Rocket, Sparkles } from 'lucide-react'
import { get } from '../api/client'
import { Badge, Empty, ErrorBox, Panel, Sparkline, StatCard, useAsync } from '../components/ui'
import { HeroCanvas } from '../three/HeroCanvas'

export function DashboardPage() {
  const { data, error, loading } = useAsync(() => get<any>('/api/dashboard'), [])
  const projects = data?.projects || []
  const metrics = data?.metrics || {}

  return <div>
    <div className="page-head">
      <div><div className="eyebrow">Global command center</div><h1>Studio pulse</h1>
        <p className="sub">A single view across every production: scope, asset flow, release posture and AI activity.</p></div>
      <Link to="/projects" className="btn btn-primary"><FolderKanban />All productions <ArrowUpRight /></Link>
    </div>

    <div className="hero" style={{ marginBottom: 18 }}>
      <HeroCanvas />
      <div className="hero-copy"><div className="kicker">GAMEVERSE // STUDIO INTELLIGENCE</div>
        <h2>From concept to live ops,<br /><span className="gradient-text">without losing the thread.</span></h2>
        <p>Every decision is connected to a document, a scene, a build, a test, or a player signal.</p></div>
      <div className="hero-stat"><strong>{metrics.projects ?? projects.length}</strong><span className="eyebrow">ACTIVE PRODUCTIONS</span></div>
    </div>

    <ErrorBox error={error} />
    {loading ? <div className="spinner" /> : <>
      <div className="grid grid-4" style={{ marginBottom: 18 }}>
        <StatCard label="Projects" value={metrics.projects ?? projects.length} foot="tracked workspaces" />
        <StatCard label="Assets" value={metrics.assets ?? 0} foot="versioned source files" />
        <StatCard label="Builds" value={metrics.builds ?? 0} foot="external pipeline records" />
        <StatCard label="AI analyses" value={metrics.analyses ?? 0} foot="recorded model outputs" />
      </div>
      <div className="split">
        <Panel title="Productions" eyebrow="Portfolio" action={<span className="badge violet">{projects.length} TOTAL</span>}>
          {projects.length === 0 ? <Empty text="No productions yet. Create one to begin." /> : <div className="list">
            {projects.map((project: any) => <Link className="list-row" to={`/projects/${project.id}`} key={project.id}>
              <div className="row-icon" style={{ background: `${project.accentColor || '#7c5cff'}22`, color: project.accentColor || '#a78bfa' }}>
                {(project.name || '?')[0]}
              </div>
              <div className="row-main"><div className="row-title">{project.name}</div>
                <div className="row-sub mono">{project.genre || 'Unspecified'} · {project.targetEngine || 'Engine TBD'}</div></div>
              <Badge value={project.status} />
              <span className="mono" style={{ fontSize: 10, color: 'var(--dim)' }}>{project.openBugs} open bugs</span>
              <ArrowUpRight size={15} color="var(--dim)" />
            </Link>)}
          </div>}
        </Panel>
        <div className="grid" style={{ gap: 18 }}>
          <Panel title="Signal quality" eyebrow="Data integrity">
            <div className="kpi-inline">
              <div><span className="k">Sample telemetry</span><span className="v">LABELLED</span></div>
              <div><span className="k">Live imports</span><span className="v">0</span></div>
            </div>
            <Sparkline values={[12, 19, 15, 24, 22, 31, 28, 35, 30, 42]} />
            <p className="sub" style={{ fontSize: 11 }}>Synthetic points are flagged in the API and UI so readiness checks cannot be fooled by demo numbers.</p>
          </Panel>
          <Panel title="Quick launch" eyebrow="Capabilities">
            <div className="grid" style={{ gap: 8 }}>
              <Link className="btn" to="/ai"><Sparkles />Model registry & evaluation</Link>
              <Link className="btn" to="/projects"><Boxes />Create or open a production</Link>
              <Link className="btn" to="/projects/1/scenes"><Package />Open Scene Studio</Link>
              <Link className="btn" to="/projects/1/releases"><Rocket />Release control</Link>
            </div>
          </Panel>
        </div>
      </div>
    </>}
  </div>
}
