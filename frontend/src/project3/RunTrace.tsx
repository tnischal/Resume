import { useState } from 'react'
import { JsonView } from '../playground/ui'
import type { RunUsage, TraceStep } from './types'

const KIND_LABEL: Record<TraceStep['kind'], string> = {
  system: 'System', retrieval: 'Retrieval', llm: 'LLM', validation: 'Validation', hitl: 'Human in the loop', db: 'Memory / DB',
}

/** The "Behind the scenes" timeline: every step with its timing and raw data (prompts, passages, JSON, issues). */
export default function RunTrace({ steps, running, usage, compact = false }: {
  steps: TraceStep[]; running: boolean; usage?: RunUsage | null; compact?: boolean
}) {
  const [open, setOpen] = useState<number | null>(null)
  return (
    <div className={`ba-trace ${compact ? 'compact' : ''}`}>
      {!compact && (
        <div className="ba-trace-head">
          <div>
            <span className="eyebrow" style={{ marginBottom: 0 }}>Behind the scenes</span>
            <div className="muted small">{running ? 'Streaming live from Spring Boot (SSE)…' : steps.length ? `${steps.length} steps` : 'Generate something to see every step.'}</div>
          </div>
          {running && <span className="ba-live"><span className="pulse" /> LIVE</span>}
        </div>
      )}
      <ol>
        {steps.map((s, i) => (
          <li key={`${s.id}-${i}`} className={`ba-step k-${s.kind}`}>
            <button className="ba-step-head" onClick={() => setOpen(open === i ? null : i)} aria-expanded={open === i}>
              <span className="ba-step-kind">{KIND_LABEL[s.kind]}</span>
              <b>{s.title}</b>
              <code>{s.ms} ms</code>
            </button>
            <p>{s.detail}</p>
            {open === i && s.data != null && <JsonView value={s.data} />}
          </li>
        ))}
        {running && <li className="ba-step pending"><span className="pulse" /> working…</li>}
      </ol>
      {usage && !running && (
        <p className="muted small ba-usage">
          {usage.model} · {usage.llmCalls} LLM call{usage.llmCalls === 1 ? '' : 's'} · {(usage.inputTokens + usage.outputTokens).toLocaleString()} tokens · ${usage.costUsd.toFixed(4)} · {(usage.totalMs / 1000).toFixed(1)} s
        </p>
      )}
    </div>
  )
}
