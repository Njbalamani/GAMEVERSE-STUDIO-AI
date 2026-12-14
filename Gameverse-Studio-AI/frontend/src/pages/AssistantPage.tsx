import { useEffect, useRef, useState } from 'react'
import { useParams } from 'react-router-dom'
import { Bot, Send, Sparkles } from 'lucide-react'
import { get, post } from '../api/client'
import { Badge, Empty, ErrorBox, Panel, fmtDate, useAsync } from '../components/ui'

const PROMPTS = [
  'What decisions are documented for this project?',
  'Summarize the current release risk and supporting evidence.',
  'Which character has the most developed lore?',
  'What should the team do before the next milestone?',
]

export function AssistantPage() {
  const { projectId } = useParams()
  const health = useAsync(() => get<any>('/api/ai/health'), [])
  const analyses = useAsync(() => get<any[]>(`/api/projects/${projectId}/ai/analyses`), [projectId])
  const [messages, setMessages] = useState<any[]>([])
  const [message, setMessage] = useState('')
  const [busy, setBusy] = useState(false)
  const [error, setError] = useState('')
  const scroll = useRef<HTMLDivElement>(null)

  useEffect(() => { scroll.current?.scrollTo({ top: scroll.current.scrollHeight, behavior: 'smooth' }) }, [messages])

  const send = async (text?: string) => {
    const content = (text ?? message).trim()
    if (!content || busy) return
    setMessage(''); setError('')
    setMessages(current => [...current, { role: 'user', text: content }])
    setBusy(true)
    try {
      const reply = await post<any>(`/api/projects/${projectId}/ai/assistant`, { message: content })
      setMessages(current => [...current, { role: 'assistant', ...reply }])
      analyses.reload()
    } catch (err: any) {
      setError(err.message)
      setMessages(current => [...current, { role: 'assistant', text: 'The assistant could not answer that. ' + err.message }])
    } finally { setBusy(false) }
  }

  return <div>
    <div className="page-head">
      <div><div className="eyebrow">Workspace intelligence</div><h1>AI Assistant</h1>
        <p className="sub">Retrieval-grounded answers over this project's documents, worlds and characters. Every answer carries citations and model metadata.</p></div>
      <Badge value={health.data?.available ? 'HEALTHY' : 'DOWN'} />
    </div>
    <ErrorBox error={error || health.error} />
    <div className="grid" style={{ gridTemplateColumns: '1fr 300px', alignItems: 'start' }}>
      <Panel style={{ display: 'flex', flexDirection: 'column', height: 'calc(100vh - 250px)', minHeight: 480 }}>
        <div ref={scroll} style={{ flex: 1, overflowY: 'auto', paddingRight: 6 }}>
          {!messages.length && <div style={{ textAlign: 'center', padding: '40px 20px' }}>
            <div className="row-icon" style={{ margin: '0 auto 14px', width: 46, height: 46, background: 'rgba(139,92,246,.14)', color: 'var(--violet-2)' }}><Bot size={22} /></div>
            <h3 style={{ marginBottom: 6 }}>Ask about Aetherion Chronicles</h3>
            <p className="sub" style={{ maxWidth: 420, margin: '0 auto 18px', fontSize: 12 }}>The assistant only cites material stored in this workspace. If retrieval finds nothing, it says so instead of inventing an answer.</p>
            <div style={{ display: 'flex', flexDirection: 'column', gap: 8, maxWidth: 460, margin: '0 auto' }}>
              {PROMPTS.map(prompt => <button key={prompt} className="btn btn-xs" style={{ justifyContent: 'flex-start' }} onClick={() => send(prompt)}><Sparkles />{prompt}</button>)}
            </div>
          </div>}
          {messages.map((entry, index) => entry.role === 'user'
            ? <div key={index} style={{ display: 'flex', justifyContent: 'flex-end', margin: '10px 0' }}>
                <div style={{ maxWidth: '80%', background: 'rgba(34,211,238,.1)', border: '1px solid rgba(34,211,238,.25)', borderRadius: '14px 14px 4px 14px', padding: '10px 14px', fontSize: 12.5 }}>{entry.text}</div>
              </div>
            : <div key={index} style={{ margin: '10px 0', maxWidth: '90%' }}>
                <div style={{ display: 'flex', gap: 8, alignItems: 'center', marginBottom: 6 }}>
                  <div className="row-icon" style={{ width: 22, height: 22, background: 'rgba(139,92,246,.12)', color: 'var(--violet-2)' }}><Bot size={12} /></div>
                  <span className="mono" style={{ fontSize: 9, color: 'var(--dim)' }}>{entry.modelName || 'gameverse-ops-lite'} {entry.modelVersion || ''} · {Math.round((entry.confidence || 0) * 100)}%</span>
                </div>
                <div style={{ background: 'rgba(255,255,255,.03)', border: '1px solid var(--line)', borderRadius: '14px 14px 14px 4px', padding: '12px 14px', fontSize: 12.5, lineHeight: 1.7, whiteSpace: 'pre-wrap' }}>{entry.answer || entry.text}</div>
                {entry.citations?.length > 0 && <div style={{ marginTop: 8 }}>
                  <div className="eyebrow">CITATIONS</div>
                  {entry.citations.map((citation: any, citationIndex: number) => <div key={citationIndex} style={{ fontSize: 10.5, color: 'var(--muted)', marginTop: 4, paddingLeft: 10, borderLeft: '2px solid var(--violet)' }}>
                    {citation.title || citation.id || `Source ${citationIndex + 1}`}{citation.type ? ` · ${citation.type}` : ''}
                  </div>)}
                </div>}
                {entry.suggestions?.length > 0 && <div style={{ display: 'flex', flexWrap: 'wrap', gap: 6, marginTop: 8 }}>
                  {entry.suggestions.map((suggestion: string) => <button key={suggestion} className="btn btn-xs" onClick={() => send(suggestion)}>{suggestion}</button>)}
                </div>}
              </div>)}
          {busy && <div className="mono" style={{ fontSize: 10, color: 'var(--dim)', margin: '12px 0' }}>retrieving workspace context…</div>}
        </div>
        <div style={{ display: 'flex', gap: 8, borderTop: '1px solid var(--line)', paddingTop: 12, marginTop: 10 }}>
          <input value={message} onChange={e => setMessage(e.target.value)} onKeyDown={e => { if (e.key === 'Enter') send() }} placeholder="Ask about lore, characters, bugs, releases…" />
          <button className="btn btn-primary" disabled={busy || !message.trim()} onClick={() => send()}><Send /></button>
        </div>
      </Panel>
      <div className="grid" style={{ gap: 14 }}>
        <Panel title="AI service" eyebrow="Runtime">
          <div className="list" style={{ gap: 8 }}>
            <div style={{ display: 'flex', justifyContent: 'space-between', fontSize: 11 }}><span style={{ color: 'var(--muted)' }}>Status</span><Badge value={health.data?.available ? 'AVAILABLE' : 'OFFLINE'} /></div>
            <div style={{ display: 'flex', justifyContent: 'space-between', fontSize: 11 }}><span style={{ color: 'var(--muted)' }}>Version</span><span className="code">{health.data?.detail?.version || '—'}</span></div>
            <div style={{ display: 'flex', justifyContent: 'space-between', fontSize: 11 }}><span style={{ color: 'var(--muted)' }}>Mode</span><span className="code">{health.data?.detail?.mode || '—'}</span></div>
            <div style={{ display: 'flex', justifyContent: 'space-between', fontSize: 11 }}><span style={{ color: 'var(--muted)' }}>Uptime</span><span className="code">{formatUptime(health.data?.detail?.uptime_seconds)}</span></div>
          </div>
        </Panel>
        <Panel title="Recent analyses" eyebrow="Audit trail">
          {analyses.loading ? <div className="spinner" /> : !analyses.data?.length ? <Empty text="No AI runs yet." /> :
            <div className="list" style={{ gap: 6 }}>{analyses.data.slice(0, 8).map(item => <div key={item.id} style={{ padding: '6px 0', borderBottom: '1px solid var(--line)' }}>
              <div style={{ display: 'flex', justifyContent: 'space-between', gap: 6 }}><span className="mono" style={{ fontSize: 9.5, color: 'var(--cyan)' }}>{item.type}</span>
                <span className="mono" style={{ fontSize: 9, color: 'var(--dim)' }}>{item.confidence ? `${Math.round(item.confidence * 100)}%` : ''}</span></div>
              <div className="mono" style={{ fontSize: 8.5, color: 'var(--dim)', marginTop: 3 }}>{fmtDate(item.createdAt)} · {item.createdBy}</div>
            </div>)}</div>}
        </Panel>
      </div>
    </div>
  </div>
}

function formatUptime(seconds?: number) {
  if (!seconds) return '—'
  if (seconds > 3600) return `${(seconds / 3600).toFixed(1)} h`
  if (seconds > 60) return `${Math.round(seconds / 60)} min`
  return `${Math.round(seconds)} s`
}
