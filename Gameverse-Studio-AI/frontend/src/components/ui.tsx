import { useEffect, useState } from 'react'
import { X } from 'lucide-react'

export function toneFor(value?: string) {
  const v = (value || '').toUpperCase()
  if (['APPROVED', 'READY', 'PASSED', 'HEALTHY', 'PUBLISHED', 'CLOSED', 'RESOLVED', 'PRODUCTION', 'RELEASED', 'LOW'].includes(v)) return 'green'
  if (['DRAFT', 'QUEUED', 'BUILDING', 'IN_REVIEW', 'TRIAGED', 'STAGING', 'SYNTHETIC'].includes(v)) return 'cyan'
  if (['AI_GENERATED', 'IN_PROGRESS', 'QA', 'POLISH', 'HIGH', 'DEGRADED'].includes(v)) return 'violet'
  if (['CRITICAL', 'FAILED', 'DOWN', 'BLOCKER', 'OPEN', 'REJECTED', 'ROLLED_BACK'].includes(v)) return 'red'
  if (['MEDIUM', 'WARNING', 'PROTOTYPE', 'ARCHIVED', 'CONCEPT'].includes(v)) return 'amber'
  return ''
}

export function Badge({ value, label }: { value?: string; label?: string }) {
  return <span className={`badge ${toneFor(value)}`}>{label ?? (value || 'N/A').replaceAll('_', ' ')}</span>
}

export function Panel({ title, eyebrow, action, children, className = '', style }: {
  title?: string; eyebrow?: string; action?: React.ReactNode; children: React.ReactNode; className?: string; style?: React.CSSProperties
}) {
  return <section className={`panel ${className}`} style={style}>
    {(title || action) && <div className="panel-head">
      <div>{eyebrow && <div className="eyebrow">{eyebrow}</div>}{title && <h2>{title}</h2>}</div>
      {action}
    </div>}
    <div className="panel-body">{children}</div>
  </section>
}

export function StatCard({ label, value, foot }: { label: string; value: React.ReactNode; foot?: string }) {
  return <div className="panel stat"><div className="stat-label">{label}</div><div className="stat-value">{value}</div>{foot && <div className="stat-foot">{foot}</div>}</div>
}

export function Empty({ text = 'Nothing here yet.' }: { text?: string }) {
  return <div className="empty"><div className="empty-icon">◇</div><div>{text}</div></div>
}

export function ErrorBox({ error }: { error?: string }) {
  return error ? <div className="error">{error}</div> : null
}

export function Modal({ title, onClose, children, footer }: {
  title: string; onClose: () => void; children: React.ReactNode; footer?: React.ReactNode
}) {
  useEffect(() => {
    const handler = (event: KeyboardEvent) => { if (event.key === 'Escape') onClose() }
    window.addEventListener('keydown', handler)
    return () => window.removeEventListener('keydown', handler)
  }, [onClose])
  return <div className="modal-backdrop" onMouseDown={event => { if (event.target === event.currentTarget) onClose() }}>
    <div className="modal">
      <div className="modal-head"><h2>{title}</h2><button className="btn btn-ghost btn-xs" onClick={onClose}><X /></button></div>
      <div className="modal-body">{children}</div>
      {footer && <div className="modal-foot">{footer}</div>}
    </div>
  </div>
}

export function Field({ label, children }: { label: string; children: React.ReactNode }) {
  return <div className="field"><label>{label}</label>{children}</div>
}

export function useAsync<T>(loader: () => Promise<T>, deps: any[] = []) {
  const [data, setData] = useState<T | null>(null)
  const [error, setError] = useState('')
  const [loading, setLoading] = useState(true)
  const [tick, setTick] = useState(0)
  useEffect(() => {
    let alive = true
    setLoading(true); setError('')
    loader().then(result => { if (alive) setData(result) })
      .catch(err => { if (alive) setError(err?.message || String(err)) })
      .finally(() => { if (alive) setLoading(false) })
    return () => { alive = false }
  }, [...deps, tick])
  return { data, error, loading, reload: () => setTick(value => value + 1), setData }
}

export function fmtDate(value?: string) {
  if (!value) return '—'
  return new Date(value).toLocaleString(undefined, { month: 'short', day: 'numeric', hour: '2-digit', minute: '2-digit' })
}

export function fmtBytes(value?: number | null) {
  if (value == null) return '—'
  if (value < 1024) return `${value} B`
  if (value < 1024 * 1024) return `${(value / 1024).toFixed(1)} KB`
  return `${(value / 1024 / 1024).toFixed(1)} MB`
}

export function Sparkline({ values, color = '#a78bfa' }: { values: number[]; color?: string }) {
  if (!values.length) return <Empty text="No samples" />
  const min = Math.min(...values), max = Math.max(...values), range = max - min || 1
  const points = values.map((value, index) =>
    `${(index / Math.max(values.length - 1, 1)) * 100},${38 - ((value - min) / range) * 34}`).join(' ')
  return <svg className="spark" viewBox="0 0 100 40" preserveAspectRatio="none">
    <defs><linearGradient id="sparkfill" x1="0" y1="0" x2="0" y2="1">
      <stop offset="0%" stopColor={color} stopOpacity=".3" /><stop offset="100%" stopColor={color} stopOpacity="0" />
    </linearGradient></defs>
    <polygon points={`0,40 ${points} 100,40`} fill="url(#sparkfill)" />
    <polyline points={points} stroke={color} />
  </svg>
}

export function Ring({ value, label, color }: { value: number; label: string; color?: string }) {
  const radius = 42, circumference = 2 * Math.PI * radius
  return <div style={{ position: 'relative', width: 120, height: 120, margin: '0 auto' }}>
    <svg className="ring" viewBox="0 0 100 100" width="120" height="120">
      <circle className="track" cx="50" cy="50" r={radius} />
      <circle className="value" cx="50" cy="50" r={radius} style={color ? { stroke: color } : undefined}
        strokeDasharray={circumference} strokeDashoffset={circumference * (1 - Math.max(0, Math.min(1, value)))} />
    </svg>
    <div style={{ position: 'absolute', inset: 0, display: 'grid', placeItems: 'center', textAlign: 'center' }}>
      <div><div style={{ fontSize: 21, fontWeight: 700 }}>{Math.round(value * 100)}%</div><div className="eyebrow">{label}</div></div>
    </div>
  </div>
}
