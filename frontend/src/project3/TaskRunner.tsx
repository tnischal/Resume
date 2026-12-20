import { useEffect, useMemo, useState } from 'react'
import { p3 } from './api'
import EvidencePanel from './EvidencePanel'
import type { Catalog, InitiativeDetail, Profile, RunRequest, TaskContext, TaskDefinition } from './types'

type Props = {
  catalog: Catalog; profile: Profile; detail: InitiativeDetail; running: boolean
  onGenerate: (r: RunRequest) => void; onInputsChanged: () => Promise<void>
}

/** Pick a task from the catalog; the form, the "builds on" list and the evidence inputs all come from its config. */
export default function TaskRunner({ catalog, profile, detail, running, onGenerate, onInputsChanged }: Props) {
  const tasks = useMemo(() => catalog.phases.flatMap((p) => p.tasks), [catalog])
  const [taskKey, setTaskKey] = useState('brd')
  const task = tasks.find((t) => t.key === taskKey) as TaskDefinition
  const [ctx, setCtx] = useState<TaskContext | null>(null)
  const [fields, setFields] = useState<Record<string, string>>({})
  const [artifactIds, setArtifactIds] = useState<number[]>([])
  const [inputIds, setInputIds] = useState<number[]>([])
  const [includeAnswers, setIncludeAnswers] = useState(true)
  const [skipQuestions, setSkipQuestions] = useState(false)
  const [instructions, setInstructions] = useState('')
  const initiativeId = detail.initiative.id

  // New task or new initiative: reload what it would build on and pre-fill fields from earlier answers.
  useEffect(() => {
    let stale = false
    p3.context(initiativeId, taskKey).then((c) => {
      if (stale) return
      setCtx(c)
      setArtifactIds(c.suggestedArtifactIds)
      setInputIds(c.inputs.map((i) => i.id))
      setFields(Object.fromEntries(task.fields.map((f) => [f.key, c.previousFields[f.key] ?? (f.type === 'select' ? f.options[0] ?? '' : '')])))
    })
    return () => { stale = true }
  }, [initiativeId, taskKey]) // eslint-disable-line react-hooks/exhaustive-deps

  // New evidence added: refresh the list and tick the new items, keeping the rest of the form.
  const onEvidence = async (newId?: number) => {
    await onInputsChanged()
    const c = await p3.context(initiativeId, taskKey)
    setCtx(c)
    if (newId) setInputIds((ids) => [...ids, newId])
    else setInputIds((ids) => ids.filter((id) => c.inputs.some((i) => i.id === id)))
  }

  const toggle = (list: number[], set: (v: number[]) => void, id: number) => set(list.includes(id) ? list.filter((x) => x !== id) : [...list, id])
  const missing = task.fields.filter((f) => f.required && !fields[f.key]?.trim())

  const submit = () => onGenerate({
    taskKey, fields, artifactIds, inputIds, includeAnswers, regenerateArtifactId: null, skipQuestions, instructions,
  })

  return (
    <section className="card ba-form ba-runner">
      <label className="ba-task-pick">What do you need?
        <select value={taskKey} onChange={(e) => setTaskKey(e.target.value)}>
          {catalog.phases.map((p) => (
            <optgroup key={p.name} label={p.name}>
              {p.tasks.map((t) => <option key={t.key} value={t.key}>{t.core ? '★ ' : ''}{t.name}</option>)}
            </optgroup>
          ))}
        </select>
      </label>
      <div className="ba-task-info">
        <p>{task.summary}</p>
        <div className="chips">
          {task.core && <span className="chip accent">Core task</span>}
          {task.webResearch && <span className="chip">Web research</span>}
          {task.idPrefix && <span className="chip">IDs {task.idPrefix}n</span>}
          {task.rules.filter((r) => r !== 'ids').map((r) => <span className="chip" key={r}>{r.replace('trace:', 'traces to ')}</span>)}
        </div>
        <details><summary className="small">{task.sections.length} sections in the output</summary><p className="small muted">{task.sections.join(' · ')}</p></details>
      </div>

      {task.fields.map((f) => (
        <label key={f.key}>{f.label}{f.required ? ' *' : ''}
          {f.type === 'select'
            ? <select value={fields[f.key] ?? ''} onChange={(e) => setFields({ ...fields, [f.key]: e.target.value })}>{f.options.map((o) => <option key={o}>{o}</option>)}</select>
            : f.type === 'text'
              ? <input value={fields[f.key] ?? ''} placeholder={f.placeholder} onChange={(e) => setFields({ ...fields, [f.key]: e.target.value })} />
              : <textarea rows={2} value={fields[f.key] ?? ''} placeholder={f.placeholder} onChange={(e) => setFields({ ...fields, [f.key]: e.target.value })} />}
          {ctx?.previousFields[f.key] && ctx.previousFields[f.key] === fields[f.key] && <span className="ba-reused">reused from an earlier task</span>}
        </label>
      ))}

      <fieldset className="ba-builds">
        <legend>Builds on <span className="muted small">(saved in this initiative, nothing to copy)</span></legend>
        {ctx && ctx.artifacts.length === 0 && ctx.inputs.length === 0 && ctx.answeredQuestions === 0 && <p className="muted small">Nothing yet. Add evidence below.</p>}
        {ctx?.artifacts.map((a) => (
          <label key={a.id} className="ba-check">
            <input type="checkbox" checked={artifactIds.includes(a.id)} onChange={() => toggle(artifactIds, setArtifactIds, a.id)} />
            <span>{a.title} <span className="muted small">v{a.version} · {a.status.toLowerCase()}{ctx.suggestedArtifactIds.includes(a.id) ? ' · suggested' : ''}</span></span>
          </label>
        ))}
        {ctx?.inputs.map((i) => (
          <label key={i.id} className="ba-check">
            <input type="checkbox" checked={inputIds.includes(i.id)} onChange={() => toggle(inputIds, setInputIds, i.id)} />
            <span>{i.label} <span className="muted small">{i.kind.toLowerCase().replace('_', ' ')} · {i.chars.toLocaleString()} chars</span></span>
            <button className="ba-x" title="Delete this input" aria-label={`Delete ${i.label}`} onClick={async (e) => { e.preventDefault(); await p3.deleteInput(i.id); onEvidence() }}>×</button>
          </label>
        ))}
        {ctx && ctx.answeredQuestions > 0 && (
          <label className="ba-check"><input type="checkbox" checked={includeAnswers} onChange={(e) => setIncludeAnswers(e.target.checked)} />
            <span>Your {ctx.answeredQuestions} earlier answer(s) to the agent's questions</span></label>
        )}
      </fieldset>

      <EvidencePanel initiativeId={initiativeId} taskKey={taskKey} caps={catalog.capabilities} onAdded={onEvidence} />

      <details>
        <summary className="small">More options</summary>
        <label>One-off instructions<textarea rows={2} maxLength={2000} value={instructions} onChange={(e) => setInstructions(e.target.value)} placeholder="Keep it to two pages; focus on the mobile journey" /></label>
        <label className="ba-check"><input type="checkbox" checked={skipQuestions} onChange={(e) => setSkipQuestions(e.target.checked)} />
          <span>Don't ask me questions first; list unknowns as open questions</span></label>
      </details>

      <div className="ba-actions">
        <button className="btn primary" disabled={running || missing.length > 0} onClick={submit}
          title={missing.length ? `Fill in: ${missing.map((m) => m.label).join(', ')}` : undefined}>
          {running ? 'Working…' : `Make ${task.name.replace(/\s*\(.*\)$/, '')}`}
        </button>
        <span className="muted small">As {profile.name} · {profile.roleLevel.toLowerCase()} BA at {profile.company}</span>
      </div>
    </section>
  )
}
