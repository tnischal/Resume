import { useCallback, useEffect, useState, type FormEvent } from 'react'
import { p3 } from './api'
import ArtifactPanel from './ArtifactPanel'
import QuestionsCard from './QuestionsCard'
import RunTrace from './RunTrace'
import TaskRunner from './TaskRunner'
import type { Catalog, Clarification, Initiative, InitiativeDetail, Profile, RunRequest, RunResult, RunUsage, TraceStep } from './types'

type Props = {
  catalog: Catalog; profile: Profile; initiatives: Initiative[]; activeId: number | null
  onSelect: (id: number | null) => void; onInitiativesChange: (list: Initiative[], activeId: number | null) => void
}

/** One initiative at a time: run tasks on the left, watch the trace on the right, review artifacts below. */
export default function WorkTab({ catalog, profile, initiatives, activeId, onSelect, onInitiativesChange }: Props) {
  const [detail, setDetail] = useState<InitiativeDetail | null>(null)
  const [steps, setSteps] = useState<TraceStep[]>([])
  const [usage, setUsage] = useState<RunUsage | null>(null)
  const [running, setRunning] = useState(false)
  const [error, setError] = useState<string | null>(null)
  const [pending, setPending] = useState<{ runId: number; questions: Clarification[]; assumptions: string[] } | null>(null)
  const [artifactId, setArtifactId] = useState<number | null>(null)
  const [artifactVersion, setArtifactVersion] = useState(0)

  const refresh = useCallback(async () => {
    if (activeId == null) { setDetail(null); return }
    try { setDetail(await p3.initiative(activeId)) } catch (e) { setError((e as Error).message) }
  }, [activeId])

  useEffect(() => { refresh(); setPending(null); setSteps([]); setUsage(null); setArtifactId(null) }, [refresh])

  const finish = async (result: RunResult) => {
    setUsage(result.usage)
    if (result.status === 'NEEDS_INPUT') {
      setPending({ runId: result.runId, questions: result.questions, assumptions: result.assumptions })
    } else {
      setPending(null)
      if (result.artifact) { setArtifactId(result.artifact.summary.id); setArtifactVersion((v) => v + 1) }
    }
    await refresh()
  }

  const stream = async (work: (onStep: (s: TraceStep) => void) => Promise<RunResult>, keepSteps = false) => {
    setRunning(true); setError(null)
    if (!keepSteps) { setSteps([]); setUsage(null) }
    try {
      await finish(await work((s) => setSteps((prev) => [...prev, s])))
    } catch (e) { setError((e as Error).message) } finally { setRunning(false) }
  }

  const generate = (request: RunRequest) => activeId != null && stream((onStep) => p3.generate(activeId, request, onStep))
  const answer = (answers: Record<number, string>) => pending && stream((onStep) => p3.answer(pending.runId, answers, onStep), true)

  return (
    <div className="ba-work">
      <InitiativeBar initiatives={initiatives} activeId={activeId} onSelect={onSelect} onChange={onInitiativesChange} />
      {activeId == null || !detail ? (
        <p className="muted">{activeId == null ? 'Create an initiative to start. Everything you add and generate is saved under it.' : 'Loading…'}</p>
      ) : (
        <>
          <Memory detail={detail} selected={artifactId} onOpen={setArtifactId} />
          <div className="ba-grid-run">
            <div className="ba-left">
              {pending
                ? <QuestionsCard questions={pending.questions} assumptions={pending.assumptions} running={running} onSubmit={answer} />
                : <TaskRunner catalog={catalog} profile={profile} detail={detail} running={running} onGenerate={generate} onInputsChanged={refresh} />}
              {error && <p className="ba-error">{error}</p>}
            </div>
            <section className="card ba-right"><RunTrace steps={steps} running={running} usage={usage} /></section>
          </div>
          {artifactId != null && (
            <ArtifactPanel key={`${artifactId}-${artifactVersion}`} artifactId={artifactId} detail={detail} running={running}
              onChanged={refresh} onRegenerate={generate} onShowTrace={(s) => { setSteps(s); setUsage(null) }} />
          )}
        </>
      )}
    </div>
  )
}

function InitiativeBar({ initiatives, activeId, onSelect, onChange }: {
  initiatives: Initiative[]; activeId: number | null; onSelect: (id: number | null) => void
  onChange: (list: Initiative[], activeId: number | null) => void
}) {
  const [creating, setCreating] = useState(initiatives.length === 0)
  const [name, setName] = useState('')
  const [description, setDescription] = useState('')
  const [error, setError] = useState<string | null>(null)

  const create = async (e: FormEvent) => {
    e.preventDefault()
    try {
      const i = await p3.createInitiative(name, description)
      onChange([i, ...initiatives], i.id); setCreating(false); setName(''); setDescription('')
    } catch (err) { setError((err as Error).message) }
  }

  const remove = async () => {
    if (activeId == null) return
    await p3.deleteInitiative(activeId)
    const rest = initiatives.filter((i) => i.id !== activeId)
    onChange(rest, rest[0]?.id ?? null)
  }

  return (
    <div className="card ba-initiatives">
      <div className="ba-row ba-row-center">
        <label className="ba-grow">Initiative
          <select value={activeId ?? ''} onChange={(e) => onSelect(e.target.value ? Number(e.target.value) : null)} disabled={!initiatives.length}>
            {!initiatives.length && <option value="">No initiatives yet</option>}
            {initiatives.map((i) => <option key={i.id} value={i.id}>{i.name}</option>)}
          </select>
        </label>
        <button className="btn sm" onClick={() => setCreating((c) => !c)}>{creating ? 'Cancel' : '+ New initiative'}</button>
        {activeId != null && <button className="btn sm ghost" onClick={remove}>Delete</button>}
      </div>
      {creating && (
        <form className="ba-form ba-new" onSubmit={create}>
          <div className="ba-row">
            <label>Name *<input required maxLength={160} value={name} onChange={(e) => setName(e.target.value)} placeholder="Loan onboarding revamp" /></label>
            <label>Short description<input maxLength={2000} value={description} onChange={(e) => setDescription(e.target.value)} placeholder="What and why, in one line" /></label>
          </div>
          <div className="ba-actions"><button className="btn primary sm">Create</button>{error && <span className="ba-error">{error}</span>}</div>
        </form>
      )}
    </div>
  )
}

/** The initiative's memory: every artifact, with status, so the BA sees what exists and what is stale. */
function Memory({ detail, selected, onOpen }: { detail: InitiativeDetail; selected: number | null; onOpen: (id: number) => void }) {
  const answered = detail.clarifications.filter((c) => c.status === 'ANSWERED').length
  const inputs = detail.inputs.filter((i) => i.kind !== 'FIELD').length
  return (
    <div className="ba-memory">
      <span className="muted small">Saved in this initiative: {detail.artifacts.length} artifact(s) · {inputs} input(s) · {answered} answer(s)</span>
      <div className="ba-memory-items">
        {detail.artifacts.map((a) => (
          <button key={a.id} className={`ba-art-chip s-${a.status.toLowerCase()} ${selected === a.id ? 'active' : ''}`} onClick={() => onOpen(a.id)}
            title={a.staleReason ?? a.title}>
            <span>{a.taskName.replace(/\s*\(.*\)$/, '')}</span><small>v{a.version} · {a.status === 'STALE' ? 'needs refresh' : a.status.toLowerCase()}</small>
          </button>
        ))}
      </div>
    </div>
  )
}
