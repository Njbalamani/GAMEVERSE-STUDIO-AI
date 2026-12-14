import { useState } from 'react'
import { Cpu, Sparkles } from 'lucide-react'
import { get } from '../api/client'
import { Badge, ErrorBox, Field, Panel, useAsync } from '../components/ui'

export function AIPage() {
  const health = useAsync(() => get<any>('/api/ai/health'), [])
  const models = useAsync(() => get<any>('/api/ai/models'), [])
  const evaluation = useAsync(() => get<any>('/api/ai/evaluation'), [])
  const [text, setText] = useState('The team must decide whether the 0.9.4 QA build can move to staging. Two critical crashes are open, telemetry is synthetic, and no test executions have been recorded yet.')

  return <div>
    <div className="page-head">
      <div><div className="eyebrow">AI services</div><h1>AI Studio</h1>
        <p className="sub">Transparent baselines with explicit model metadata. Every output is persisted as an audit record linked to the production.</p></div>
      <span className={`badge ${health.data?.available ? 'green' : 'red'}`}>{health.data?.available ? 'MICROSERVICE ONLINE' : 'MICROSERVICE OFFLINE'}</span>
    </div>
    <ErrorBox error={health.error || models.error || evaluation.error} />
    <div className="grid grid-3" style={{ marginBottom: 18 }}>
      <Panel title="Runtime" eyebrow="FastAPI">
        <pre className="code" style={{ whiteSpace: 'pre-wrap', lineHeight: 1.7 }}>{JSON.stringify(health.data?.detail || { status: 'unreachable' }, null, 2)}</pre>
      </Panel>
      <Panel title="Model registry" eyebrow="No hidden weights">
        <div style={{ display: 'flex', flexDirection: 'column', gap: 12 }}>
          {(models.data?.models || []).map((model: any) => <div key={model.name} style={{ border: '1px solid var(--line)', borderRadius: 12, padding: 12 }}>
            <div style={{ display: 'flex', justifyContent: 'space-between', gap: 8 }}><strong>{model.name}</strong><Badge value="READY" /></div>
            <div className="mono" style={{ fontSize: 9, color: 'var(--dim)', margin: '5px 0' }}>v{model.version} · {model.task}</div>
            <div className="sub" style={{ fontSize: 11 }}>{model.description}</div>
          </div>)}
          {!models.loading && !models.data?.models?.length && <div className="empty">Registry unavailable.</div>}
        </div>
      </Panel>
      <Panel title="Evaluation" eyebrow="Honest reporting">
        <div className="sub" style={{ fontSize: 12 }}>{evaluation.data?.note}</div>
        <div style={{ marginTop: 14, display: 'flex', flexDirection: 'column', gap: 8 }}>
          {(evaluation.data?.checks || []).map((check: any) => <div key={check.name} style={{ display: 'flex', justifyContent: 'space-between' }}>
            <span className="mono" style={{ fontSize: 10 }}>{check.name}</span><Badge value={check.status} />
          </div>)}
        </div>
      </Panel>
    </div>
    <div className="split">
      <Panel title="What the AI actually does" eyebrow="Capability map">
        <div className="grid grid-2" style={{ gap: 12 }}>
          {[
            ['Extractive summaries', 'Sentence scoring, no invented facts.'],
            ['Asset classification', 'Lexical rules over name, MIME, tags.'],
            ['TF-IDF asset search', 'Cosine ranking over supplied metadata.'],
            ['Bug triage', 'Category, severity, missing fields.'],
            ['Crash signatures', 'Frame parsing and likely cause.'],
            ['Narrative checks', 'Cliché, readability, continuity flags.'],
            ['Release risk', 'Rule-based score with INSUFFICIENT_DATA state.'],
            ['Workspace assistant', 'Retrieval over your records with citations.'],
          ].map(([title, copy]) => <div key={title} style={{ border: '1px solid var(--line)', borderRadius: 12, padding: 13 }}>
            <div style={{ display: 'flex', gap: 8, alignItems: 'center' }}><Sparkles size={14} color="var(--violet-2)" /><strong style={{ fontSize: 12 }}>{title}</strong></div>
            <p className="sub" style={{ fontSize: 11, marginTop: 7 }}>{copy}</p>
          </div>)}
        </div>
      </Panel>
      <Panel title="Summarizer sandbox" eyebrow="Direct API">
        <Field label="Text"><textarea value={text} onChange={e => setText(e.target.value)} rows={6} /></Field>
        <p className="sub" style={{ fontSize: 11 }}>Open any production's AI Director to run persistent analyses. This panel documents the contract; model cards are versioned and every call is stored server-side.</p>
        <div className="mono" style={{ fontSize: 10, color: 'var(--dim)', marginTop: 12 }}><Cpu size={12} style={{ verticalAlign: -2 }} /> POST /api/projects/&#123;id&#125;/ai/summarize</div>
      </Panel>
    </div>
  </div>
}
