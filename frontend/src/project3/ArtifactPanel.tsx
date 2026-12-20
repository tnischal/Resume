import { useEffect, useState } from 'react'
import { p3 } from './api'
import { exporters } from './exporters'
import Markdown from './Markdown'
import type { Artifact, ArtifactVersion, InitiativeDetail, RunRequest, TraceStep } from './types'

type View = 'doc' | 'edit' | 'checks' | 'questions' | 'versions'

/** One artifact: read, edit, check, answer its open questions, compare versions, approve and export. */
export default function ArtifactPanel({ artifactId, detail, running, onChanged, onRegenerate, onShowTrace }: {
  artifactId: number; detail: InitiativeDetail; running: boolean; onChanged: () => Promise<void>
  onRegenerate: (r: RunRequest) => void; onShowTrace: (steps: TraceStep[]) => void
}) {
  const [a, setA] = useState<Artifact | null>(null)
  const [view, setView] = useState<View>('doc')
  const [draft, setDraft] = useState('')
  const [answers, setAnswers] = useState<Record<number, string>>({})
  const [versions, setVersions] = useState<ArtifactVersion[] | null>(null)
  const [shown, setShown] = useState<ArtifactVersion | null>(null)
  const [msg, setMsg] = useState<string | null>(null)

  useEffect(() => {
    p3.artifact(artifactId).then((x) => { setA(x); setDraft(x.content) }).catch((e) => setMsg((e as Error).message))
  }, [artifactId])

  if (!a) return <section className="card ba-artifact"><p className="muted">{msg ?? 'Loading…'}</p></section>
  const s = a.summary
  const errors = a.validation.issues.filter((i) => i.severity === 'ERROR').length
  const warnings = a.validation.issues.filter((i) => i.severity === 'WARNING').length

  const act = async (work: () => Promise<Artifact>, done: string) => {
    setMsg(null)
    try { const x = await work(); setA(x); setDraft(x.content); setVersions(null); setMsg(done); await onChanged() } catch (e) { setMsg((e as Error).message) }
  }

  /** Regenerates this artifact as a new version, with the same sources, every input and all answers so far. */
  const regenerate = (instructions = '') => onRegenerate({
    taskKey: s.taskKey, fields: {}, artifactIds: s.sourceArtifactIds,
    inputIds: detail.inputs.filter((i) => i.kind !== 'FIELD').map((i) => i.id), includeAnswers: true,
    regenerateArtifactId: s.id, skipQuestions: true, instructions,
  })

  const saveAnswersAndRegenerate = async () => {
    await act(() => p3.answerOpen(s.id, answers), 'Answers saved.')
    regenerate('Use the BA\'s new answers to fill the gaps and remove questions that are now answered.')
  }

  const openVersions = async () => { setView('versions'); setVersions(await p3.versions(s.id)) }
  const showTrace = async () => { if (a.lastRunId) onShowTrace((await p3.run(a.lastRunId)).steps) }

  return (
    <section className="card ba-artifact">
      <header className="ba-art-head">
        <div>
          <span className="eyebrow" style={{ marginBottom: 4 }}>{s.taskName}</span>
          <h3>{s.title}</h3>
          <div className="chips">
            <span className={`chip ba-status s-${s.status.toLowerCase()}`}>{s.status === 'STALE' ? 'Needs refresh' : s.status.toLowerCase()} · v{s.version}</span>
            <span className={`chip ${a.validation.passed ? 'accent' : ''}`}>Checks {a.validation.score}/100{errors ? ` · ${errors} error(s)` : ''}{warnings ? ` · ${warnings} warning(s)` : ''}</span>
            {s.sourceArtifactIds.length > 0 && <span className="chip">Built on {s.sourceArtifactIds.map((id) => detail.artifacts.find((x) => x.id === id)?.taskName.replace(/\s*\(.*\)$/, '') ?? `#${id}`).join(', ')}</span>}
          </div>
        </div>
        <div className="ba-art-actions">
          <button className="btn sm" disabled={s.status === 'APPROVED' || !a.validation.passed} title={a.validation.passed ? 'Sign off this version' : 'Fix the errors first'}
            onClick={() => act(() => p3.approve(s.id), 'Approved.')}>{s.status === 'APPROVED' ? '✓ Approved' : 'Approve'}</button>
          <button className="btn sm" disabled={running} onClick={() => regenerate()}>Regenerate</button>
          {a.lastRunId && <button className="btn sm ghost" onClick={showTrace}>How it was made</button>}
          <ExportMenu title={s.title} markdown={a.content} />
        </div>
      </header>
      {s.status === 'STALE' && (
        <p className="ba-banner">⚠ {s.staleReason} <button className="btn sm" disabled={running} onClick={() => regenerate('An artifact this one is built from has changed. Update this document to match it.')}>Refresh it</button></p>
      )}

      <nav className="ba-seg ba-art-tabs">
        {(['doc', 'edit', 'checks', 'questions'] as View[]).map((v) => (
          <button key={v} className={view === v ? 'active' : ''} onClick={() => setView(v)}>
            {{ doc: 'Document', edit: 'Edit', checks: `Checks (${a.validation.issues.length})`, questions: `Open questions (${a.openQuestions.length})`, versions: '' }[v]}
          </button>
        ))}
        <button className={view === 'versions' ? 'active' : ''} onClick={openVersions}>Versions</button>
      </nav>
      {msg && <p className="muted small" aria-live="polite">{msg}</p>}

      {view === 'doc' && <Markdown text={a.content} className="ba-doc" />}
      {view === 'edit' && (
        <div className="ba-form">
          <textarea className="ba-code" rows={26} value={draft} onChange={(e) => setDraft(e.target.value)} />
          <div className="ba-actions">
            <button className="btn primary sm" disabled={draft === a.content} onClick={() => act(() => p3.editArtifact(s.id, draft, ''), 'Saved as a new version. Artifacts built from this one are marked for refresh.')}>Save as new version</button>
            <button className="btn sm ghost" onClick={() => setDraft(a.content)}>Discard changes</button>
          </div>
        </div>
      )}
      {view === 'checks' && (
        <div>
          <p className="muted small">Ran: {a.validation.checks.join(' · ')}</p>
          {a.validation.issues.length === 0 && <p>All checks passed.</p>}
          <ul className="ba-issues">
            {a.validation.issues.map((i, n) => (
              <li key={n} className={`sev-${i.severity.toLowerCase()}`}>
                <span className="ba-sev">{i.severity}</span><span className="chip">{i.source === 'AI_REVIEW' ? 'AI reviewer' : i.rule}</span> {i.message}
              </li>
            ))}
          </ul>
        </div>
      )}
      {view === 'questions' && (
        <div className="ba-form">
          {a.openQuestions.length === 0 ? <p className="muted">No open questions.</p> : (
            <>
              <p className="muted small">Answer what you can, then update the document. Answers are kept for later tasks too.</p>
              {a.openQuestions.map((q) => (
                <label key={q.id}><b>{q.question}</b>
                  <textarea rows={2} value={answers[q.id] ?? ''} onChange={(e) => setAnswers({ ...answers, [q.id]: e.target.value })} />
                </label>
              ))}
              <button className="btn primary sm" disabled={running || !Object.values(answers).some((v) => v.trim())} onClick={saveAnswersAndRegenerate}>Save answers and update the document</button>
            </>
          )}
        </div>
      )}
      {view === 'versions' && (
        <div className="ba-versions">
          <ul className="ba-list">
            {versions?.map((v) => (
              <li key={v.version} className="ba-list-head">
                <b>v{v.version}</b><span className="muted small">{v.note} · {new Date(v.createdAt).toLocaleString()}</span>
                <span className="ba-list-actions">
                  <button className="btn sm ghost" onClick={() => setShown(shown?.version === v.version ? null : v)}>{shown?.version === v.version ? 'Hide' : 'View'}</button>
                  {v.version !== s.version && <button className="btn sm ghost" onClick={() => act(() => p3.restore(s.id, v.version), `Restored v${v.version} as a new version.`)}>Restore</button>}
                </span>
              </li>
            ))}
          </ul>
          {shown && <Markdown text={shown.content} className="ba-doc ba-old" />}
        </div>
      )}
    </section>
  )
}

function ExportMenu({ title, markdown }: { title: string; markdown: string }) {
  const [note, setNote] = useState<string | null>(null)
  return (
    <details className="ba-export">
      <summary className="btn sm">Export ▾</summary>
      <div className="ba-export-menu card">
        <button onClick={() => exporters.word(title, markdown)}>Word (.doc)</button>
        <button onClick={() => exporters.pdf(title, markdown)}>PDF (print)</button>
        <button onClick={() => exporters.markdown(title, markdown)}>Markdown (Confluence)</button>
        <button onClick={() => setNote(exporters.csv(title, markdown) ? null : 'No tables in this document.')}>Tables as CSV (Excel / Jira)</button>
        {note && <span className="muted small">{note}</span>}
      </div>
    </details>
  )
}
