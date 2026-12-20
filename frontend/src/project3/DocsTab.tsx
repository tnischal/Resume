import { useState, type FormEvent } from 'react'
import { p3 } from './api'
import type { DocKind, KnowledgeDoc } from './types'

const KINDS: { kind: DocKind; label: string; hint: string }[] = [
  { kind: 'GUARDRAIL', label: 'Guardrails', hint: 'Rules every output must follow. Always sent in full.' },
  { kind: 'POLICY', label: 'Policy', hint: 'Business or regulatory policy, retrieved when relevant.' },
  { kind: 'TEMPLATE', label: 'Template / standard', hint: 'How documents must be structured.' },
  { kind: 'STANDARD', label: 'Methodology', hint: 'Delivery process, definitions of ready and done.' },
  { kind: 'GLOSSARY', label: 'Glossary', hint: 'Company terms and acronyms.' },
  { kind: 'REFERENCE', label: 'Reference', hint: 'Anything else: past BRDs, system docs.' },
]
const TEXT_FILES = '.txt,.md,.csv,.json,.xml,.html,.htm,.vtt,.srt,.yaml,.yml,.sql'

export default function DocsTab({ docs, onChange, onNext, canContinue }: {
  docs: KnowledgeDoc[]; onChange: (d: KnowledgeDoc[]) => void; onNext: () => void; canContinue: boolean
}) {
  const [title, setTitle] = useState('')
  const [kind, setKind] = useState<DocKind>('GUARDRAIL')
  const [content, setContent] = useState('')
  const [busy, setBusy] = useState(false)
  const [msg, setMsg] = useState<string | null>(null)
  const [open, setOpen] = useState<{ id: number; content: string } | null>(null)

  const add = async (e: FormEvent) => {
    e.preventDefault()
    setBusy(true); setMsg(null)
    try {
      const doc = await p3.addDoc(title, kind, content)
      onChange([...docs, doc]); setTitle(''); setContent('')
      setMsg(`Added and split into ${doc.chunkCount} searchable passage(s).`)
    } catch (err) { setMsg((err as Error).message) } finally { setBusy(false) }
  }

  const readFile = async (file: File | undefined) => {
    if (!file) return
    setContent(await file.text())
    if (!title) setTitle(file.name.replace(/\.[^.]+$/, ''))
  }

  const remove = async (id: number) => {
    await p3.deleteDoc(id)
    onChange(docs.filter((d) => d.id !== id))
  }

  const view = async (id: number) => {
    if (open?.id === id) { setOpen(null); return }
    setOpen({ id, content: (await p3.docContent(id)).content })
  }

  return (
    <div className="ba-grid-2">
      <form className="card ba-form" onSubmit={add}>
        <h3>Add a company document</h3>
        <p className="muted small">Policies, guardrails, templates, glossaries. They are split into passages and searched for every task (RAG).</p>
        <div className="ba-row">
          <label>Title *<input required maxLength={160} value={title} onChange={(e) => setTitle(e.target.value)} /></label>
          <label>Type
            <select value={kind} onChange={(e) => setKind(e.target.value as DocKind)}>
              {KINDS.map((k) => <option key={k.kind} value={k.kind}>{k.label}</option>)}
            </select>
          </label>
        </div>
        <p className="muted small">{KINDS.find((k) => k.kind === kind)?.hint}</p>
        <label>Content *<textarea required rows={10} value={content} onChange={(e) => setContent(e.target.value)} placeholder="Paste the text, or load a text file below" /></label>
        <div className="ba-actions">
          <label className="btn sm ba-file">Load a text file<input type="file" accept={TEXT_FILES} onChange={(e) => readFile(e.target.files?.[0])} /></label>
          <button className="btn primary" disabled={busy}>{busy ? 'Adding…' : 'Add document'}</button>
          {msg && <span className="muted small" aria-live="polite">{msg}</span>}
        </div>
        <p className="muted small">PDF or Word? Paste the text, or photograph the pages and add them as images when you work on a task.</p>
      </form>

      <section className="card ba-form">
        <h3>Your documents</h3>
        {docs.length === 0 && <p className="muted small">None yet. Documents are optional, but guardrails and templates make the output fit your company.</p>}
        <ul className="ba-list">
          {docs.map((d) => (
            <li key={d.id}>
              <div className="ba-list-head">
                <span className={`chip ba-kind-${d.kind.toLowerCase()}`}>{KINDS.find((k) => k.kind === d.kind)?.label}</span>
                <b>{d.title}</b>
                <span className="muted small">D{d.id} · {d.chars.toLocaleString()} chars · {d.chunkCount} passages</span>
                <span className="ba-list-actions">
                  <button className="btn sm ghost" onClick={() => view(d.id)}>{open?.id === d.id ? 'Hide' : 'View'}</button>
                  <button className="btn sm ghost" onClick={() => remove(d.id)} aria-label={`Delete ${d.title}`}>Delete</button>
                </span>
              </div>
              {open?.id === d.id ? <pre className="ba-pre">{open.content}</pre> : <p className="muted small">{d.preview}</p>}
            </li>
          ))}
        </ul>
        {canContinue && <button className="btn" onClick={onNext}>Next: work on tasks →</button>}
      </section>
    </div>
  )
}
