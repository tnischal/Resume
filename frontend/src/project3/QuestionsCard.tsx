import { useState } from 'react'
import type { Clarification } from './types'

/** Human in the loop: the agent paused because essential facts were missing. */
export default function QuestionsCard({ questions, assumptions, running, onSubmit }: {
  questions: Clarification[]; assumptions: string[]; running: boolean; onSubmit: (answers: Record<number, string>) => void
}) {
  const [answers, setAnswers] = useState<Record<number, string>>({})
  const submit = (skip: boolean) =>
    onSubmit(Object.fromEntries(questions.map((q) => [q.id, skip ? '' : (answers[q.id] ?? '')])))

  return (
    <section className="card ba-form ba-questions">
      <span className="ba-step-kind k-hitl">Human in the loop</span>
      <h3>The agent has {questions.length} question{questions.length === 1 ? '' : 's'} before it writes</h3>
      <p className="muted small">Answers are saved under the initiative and reused by every later task. Leave one blank to skip it: it becomes an open question in the document.</p>
      {questions.map((q, i) => (
        <label key={q.id}>
          <span><b>{i + 1}. {q.question}</b>{q.reason && <span className="muted small"> · {q.reason}</span>}</span>
          <textarea rows={2} value={answers[q.id] ?? ''} onChange={(e) => setAnswers((a) => ({ ...a, [q.id]: e.target.value }))} />
        </label>
      ))}
      {assumptions.length > 0 && (
        <details><summary className="small">Assumptions the agent will make ({assumptions.length})</summary>
          <ul className="small">{assumptions.map((a) => <li key={a}>{a}</li>)}</ul>
        </details>
      )}
      <div className="ba-actions">
        <button className="btn primary" disabled={running} onClick={() => submit(false)}>{running ? 'Writing…' : 'Answer and generate'}</button>
        <button className="btn ghost" disabled={running} onClick={() => submit(true)}>Skip all, draft with open questions</button>
      </div>
    </section>
  )
}
