import { useEffect, useState } from 'react'
import type { AgentResult, DbChange, DiffSource, Status, TraceEvent } from './types'
import { JsonView, statusColor } from './ui'

const NODES: { id: string; label: string; icon: string }[] = [
  { id: 'input', label: 'Input + PII', icon: '✉' },
  { id: 'guardrails', label: 'Guardrails', icon: '⛨' },
  { id: 'nlu', label: 'Intent', icon: '◎' },
  { id: 'tools', label: 'Tool calls', icon: '⚙' },
  { id: 'policy', label: 'Policy RAG', icon: '❡' },
  { id: 'trust', label: 'Trust score', icon: '★' },
  { id: 'diagnosis', label: 'Root cause', icon: '⌕' },
  { id: 'risk', label: 'Risk engine', icon: '⚖' },
  { id: 'decision', label: 'Decision', icon: '⑂' },
  { id: 'actions', label: 'Actions + DB', icon: '⛁' },
  { id: 'reply', label: 'Reply', icon: '➤' },
]

const worst = (a: Status | undefined, b: Status): Status => {
  const rank = { ok: 0, info: 1, warn: 2, error: 3 }
  return !a || rank[b] > rank[a] ? b : a
}

type Props = { trace: TraceEvent[]; running: boolean; result: AgentResult | null; diff: DiffSource | null }

export default function TracePanel({ trace, running, result, diff }: Props) {
  const [view, setView] = useState<'timeline' | 'diff'>('timeline')
  const [open, setOpen] = useState<number | null>(null)

  useEffect(() => {
    if (diff && !diff.label.startsWith('Chat')) setView('diff')
  }, [diff])
  useEffect(() => {
    if (running) { setView('timeline'); setOpen(null) }
  }, [running])

  const stageStatus: Record<string, Status> = {}
  const stageCount: Record<string, number> = {}
  trace.forEach((e) => {
    stageStatus[e.stage] = worst(stageStatus[e.stage], e.status)
    stageCount[e.stage] = (stageCount[e.stage] ?? 0) + 1
  })
  const current = running ? trace[trace.length - 1]?.stage : undefined
  const totalMs = trace.reduce((s, e) => s + e.durationMs, 0)

  return (
    <div className="trace">
      <div className="trace-head">
        <div>
          <span className="eyebrow" style={{ marginBottom: 0 }}>Behind the scenes</span>
          <div className="trace-sub">{running ? 'Streaming live from Spring Boot (SSE)…' : trace.length ? `${trace.length} steps · ${totalMs} ms processing` : 'Send a message to see the pipeline run'}</div>
        </div>
        {running && <span className="live"><span className="pulse" /> LIVE</span>}
      </div>

      <div className="flow">
        {NODES.map((n, i) => {
          const st = stageStatus[n.id]
          const skipped = !running && trace.length > 0 && !st
          return (
            <div key={n.id} className="flow-cell">
              <div className={'flow-node' + (st ? ' done' : '') + (current === n.id ? ' active' : '') + (skipped ? ' skipped' : '')}
                style={st ? { borderColor: statusColor(st), color: statusColor(st) } : undefined}
                title={skipped ? 'Not used for this request' : n.label}>
                <span className="fi">{n.icon}</span>
                <span className="fl">{n.label}</span>
                {stageCount[n.id] > 1 && <span className="fc">×{stageCount[n.id]}</span>}
              </div>
              {i < NODES.length - 1 && <span className={'flow-arrow' + (st ? ' lit' : '')}>›</span>}
            </div>
          )
        })}
      </div>

      <div className="trace-tabs">
        <button className={view === 'timeline' ? 'active' : ''} onClick={() => setView('timeline')}>Step timeline ({trace.length})</button>
        <button className={view === 'diff' ? 'active' : ''} onClick={() => setView('diff')}>DB diff ({diff?.changes.length ?? 0})</button>
      </div>

      {view === 'timeline' && (
        <div className="timeline-list">
          {trace.length === 0 && <div className="empty">Each step will appear here with its input, output, timing and the reason for the decision. Click a step for the raw data.</div>}
          {trace.map((e) => (
            <div key={e.seq} className={'tstep' + (open === e.seq ? ' open' : '')}>
              <button className="tstep-head" onClick={() => setOpen(open === e.seq ? null : e.seq)}>
                <span className="tdot" style={{ background: statusColor(e.status) }} />
                <span className="tseq">{String(e.seq).padStart(2, '0')}</span>
                <span className="tbody">
                  <span className="ttitle">{e.title}</span>
                  <span className="tsum">{e.summary}</span>
                </span>
                <span className="tstage">{e.stage}</span>
                <span className="tms">{e.durationMs}ms</span>
              </button>
              {open === e.seq && (
                <div className="inspector">
                  <Inspector event={e} />
                </div>
              )}
            </div>
          ))}
          {result && !running && (
            <div className="result-box">
              <div><b>Final reply</b> ({result.replySource})</div>
              <p>{result.reply}</p>
              <div className="stats-row">
                {Object.entries(result.stats).map(([k, v]) => <span key={k}><i>{k}</i> {String(v)}</span>)}
              </div>
            </div>
          )}
        </div>
      )}

      {view === 'diff' && <DiffView diff={diff} />}
    </div>
  )
}

function Inspector({ event }: { event: TraceEvent }) {
  const data = event.data as Record<string, unknown> | null
  const llm = data && typeof data === 'object' ? (data.llm as Record<string, unknown> | string | undefined) : undefined
  const sql = data && typeof data === 'object' ? (data.sql as string | undefined) : undefined
  return (
    <>
      {sql && <div className="insp-block"><div className="insp-label">SQL</div><pre className="sql">{sql}</pre></div>}
      {llm && typeof llm === 'object' && (
        <div className="insp-block llm">
          <div className="insp-label">LLM call · {String(llm.model)} · {String(llm.inputTokens)} in / {String(llm.outputTokens)} out · {String(llm.latencyMs)} ms</div>
          <div className="insp-label sub">System prompt</div><pre className="prompt">{String(llm.system)}</pre>
          <div className="insp-label sub">User prompt</div><pre className="prompt">{String(llm.prompt)}</pre>
          <div className="insp-label sub">Response</div><pre className="prompt">{String(llm.response)}</pre>
        </div>
      )}
      {llm && typeof llm === 'string' && <div className="insp-note">LLM: {llm}</div>}
      <div className="insp-block"><div className="insp-label">Raw step data</div><JsonView value={event.data} /></div>
    </>
  )
}

function DiffView({ diff }: { diff: DiffSource | null }) {
  if (!diff || diff.changes.length === 0) {
    return <div className="empty">{diff ? 'No rows changed.' : 'Row-level changes from the last action (chat, data admin or help desk) appear here.'}</div>
  }
  const byTable: Record<string, DbChange[]> = {}
  diff.changes.forEach((c) => { (byTable[c.table] ??= []).push(c) })
  return (
    <div className="diff">
      <div className="diff-src">Source: <b>{diff.label}</b></div>
      {diff.actions && diff.actions.length > 0 && (
        <ul className="diff-actions">{diff.actions.map((a) => <li key={a}>{a}</li>)}</ul>
      )}
      <div className="diff-summary">
        {Object.entries(byTable).map(([t, cs]) => (
          <span key={t} className="chip">{t} <b>+{cs.filter((c) => c.op === 'INSERT').length}</b> <i>~{cs.filter((c) => c.op === 'UPDATE').length}</i></span>
        ))}
      </div>
      {Object.entries(byTable).map(([table, cs]) => (
        <div key={table} className="diff-table">
          <div className="diff-tname">{table}</div>
          {cs.map((c, i) => (
            <div key={i} className={'diff-row ' + c.op.toLowerCase()}>
              <span className="op">{c.op === 'INSERT' ? '+ INSERT' : '~ UPDATE'}</span>
              <span className="rid">id={String(c.id)}</span>
              <div className="cols">
                {c.op === 'UPDATE'
                  ? Object.keys(c.after ?? {}).map((k) => (
                    <div key={k} className="col"><i>{k}</i> <s>{fmt(c.before?.[k])}</s> → <b>{fmt(c.after?.[k])}</b></div>
                  ))
                  : Object.entries(c.after ?? {}).filter(([, v]) => v !== null && v !== '').map(([k, v]) => (
                    <div key={k} className="col"><i>{k}</i> <b>{fmt(v)}</b></div>
                  ))}
              </div>
            </div>
          ))}
        </div>
      ))}
    </div>
  )
}

function fmt(v: unknown) {
  if (v === null || v === undefined) return 'null'
  const s = typeof v === 'object' ? JSON.stringify(v) : String(v)
  return s.length > 90 ? s.slice(0, 89) + '…' : s
}
