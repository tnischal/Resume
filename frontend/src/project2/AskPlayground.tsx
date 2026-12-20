import { useCallback, useEffect, useRef, useState, type FormEvent } from 'react'
import { api, streamEvents } from '../lib/http'
import { JsonView } from '../playground/ui'
import type { AskAnswer, IndexStatus, RagStep, SourceVerse } from './types'
import './project2.css'

const READER = '/projects/tartam-sagar/reader'
const MAX_LENGTH = 500
const EXAMPLES = [
  'What do the chaupais say about love for the Lord?',
  'How can the soul wake up from the dream of this world?',
  'सच्चे साथी की पहचान क्या है?',
  'माया भनेको के हो?',
]
const PENDING = ['Turning the question into a vector', 'Comparing with every chaupai', 'Loading the best chaupais', 'Reading them and writing the answer']
const LANGS = [
  { key: 'englishMeaning', label: 'English' },
  { key: 'hindiMeaning', label: 'हिन्दी' },
  { key: 'nepaliMeaning', label: 'नेपाली' },
] as const
type MeaningKey = (typeof LANGS)[number]['key']

export default function AskPlayground() {
  const [question, setQuestion] = useState('')
  const [asked, setAsked] = useState('')
  const [steps, setSteps] = useState<RagStep[]>([])
  const [result, setResult] = useState<AskAnswer | null>(null)
  const [running, setRunning] = useState(false)
  const [error, setError] = useState<string | null>(null)
  const [meaning, setMeaning] = useState<MeaningKey>('englishMeaning')
  const status = useIndexStatus()
  const sourceRefs = useRef<Record<number, HTMLElement | null>>({})

  const ask = async (text: string) => {
    const q = text.trim()
    if (running || q.length < 3) return
    setQuestion(q)
    setAsked(q)
    setRunning(true)
    setSteps([])
    setResult(null)
    setError(null)
    try {
      setResult(await streamEvents<AskAnswer>('/api/p2/rag/ask/stream', { question: q }, (event, payload) => {
        if (event === 'step') setSteps((prev) => [...prev, payload as RagStep])
      }))
    } catch (e) {
      setError((e as Error).message)
    } finally {
      setRunning(false)
    }
  }

  const submit = (e: FormEvent) => { e.preventDefault(); ask(question) }
  const showSource = useCallback((n: number) => {
    const el = sourceRefs.current[n]
    el?.scrollIntoView({ block: 'center', behavior: 'smooth' })
    el?.focus({ preventScroll: true })
  }, [])

  return (
    <div className="p2">
      <StatusLine status={status} />
      <div className="p2-grid">
        <section className="card p2-ask">
          <form onSubmit={submit}>
            <label htmlFor="p2-question"><b>Your question</b> <span className="muted">in English, Hindi or Nepali</span></label>
            <textarea id="p2-question" rows={3} maxLength={MAX_LENGTH} value={question} placeholder="Ask anything about the scripture"
              onChange={(e) => setQuestion(e.target.value)}
              onKeyDown={(e) => { if (e.key === 'Enter' && !e.shiftKey && !e.nativeEvent.isComposing) { e.preventDefault(); ask(question) } }} />
            <button className="btn primary" disabled={running || question.trim().length < 3}>{running ? 'Working…' : 'Ask'}</button>
          </form>
          <div className="p2-examples">
            {EXAMPLES.map((q) => <button type="button" key={q} className="chip" disabled={running} onClick={() => ask(q)}>{q}</button>)}
          </div>

          <div aria-live="polite">
            {error && <p className="p2-error">{error}</p>}
            {running && <p className="muted">{PENDING[Math.min(steps.length, PENDING.length - 1)]}…</p>}
            {result && (
              <article className="p2-answer">
                <h3>{asked}</h3>
                {result.answer
                  ? <p><Cited text={result.answer} count={result.sources.length} onCite={showSource} /></p>
                  : <p className="muted">The AI could not write an answer just now. These are the most closely related chaupais.</p>}
                <small className="muted">
                  {result.model} · {result.tokens.toLocaleString()} tokens · ${result.costUsd.toFixed(5)} · {(result.totalMs / 1000).toFixed(1)} s
                </small>
              </article>
            )}
          </div>
        </section>

        <section className="card p2-trace">
          <h3>Behind the scenes</h3>
          {steps.length === 0 && <p className="muted">{running ? 'Starting…' : 'Ask a question to see each step, with its data and timing.'}</p>}
          <ol>
            {steps.map((s) => (
              <li key={s.id}>
                <div className="p2-step-head"><b>{s.title}</b><code>{s.ms} ms</code></div>
                <p>{s.detail}</p>
                <details><summary>Show the data</summary><JsonView value={s.data} /></details>
              </li>
            ))}
          </ol>
        </section>
      </div>

      {result && result.sources.length > 0 && (
        <section>
          <div className="p2-sources-head">
            <h3>The {result.sources.length} chaupais the AI read</h3>
            <div role="group" aria-label="Meaning language" className="chips">
              {LANGS.map((l) => (
                <button type="button" key={l.key} className={'chip' + (meaning === l.key ? ' accent' : '')} aria-pressed={meaning === l.key}
                  onClick={() => setMeaning(l.key)}>{l.label}</button>
              ))}
            </div>
          </div>
          <div className="p2-sources">
            {result.sources.map((v) => (
              <Source key={v.number} verse={v} meaning={v[meaning]} cited={result.cited.includes(v.number)}
                refTo={(el) => { sourceRefs.current[v.number] = el }} />
            ))}
          </div>
        </section>
      )}
    </div>
  )
}

/** Polls while the verses are being prepared, then stops. */
function useIndexStatus() {
  const [status, setStatus] = useState<IndexStatus | null>(null)
  useEffect(() => {
    let timer = 0
    let stopped = false
    const load = async () => {
      let next: IndexStatus | null = null
      try { next = await api.get<IndexStatus>('/api/p2/rag/status') } catch { /* backend starting or down: try again */ }
      if (stopped) return
      setStatus(next)
      if (!next || next.state === 'INDEXING') timer = window.setTimeout(load, 4000)
    }
    load()
    return () => { stopped = true; clearTimeout(timer) }
  }, [])
  return status
}

function StatusLine({ status }: { status: IndexStatus | null }) {
  if (!status) return <p className="p2-status muted">Connecting to the server…</p>
  const color = { READY: 'var(--ok)', INDEXING: 'var(--info)', OFFLINE: 'var(--warn)', FAILED: 'var(--error)' }[status.state]
  const text = {
    READY: `${status.indexed.toLocaleString()} chaupais ready to search`,
    INDEXING: `Preparing the verses: ${status.processed.toLocaleString()} read, ${status.indexed.toLocaleString()} searchable so far`,
    OFFLINE: 'Not connected yet',
    FAILED: 'Preparing the verses was interrupted',
  }[status.state]
  return (
    <p className="p2-status">
      <span className="dot" style={{ background: color }} /><b>{text}</b>
      {status.message && <span className="muted"> {status.message}</span>}
    </p>
  )
}

/** Turns [3] in the answer into a button that jumps to chaupai 3. */
function Cited({ text, count, onCite }: { text: string; count: number; onCite: (n: number) => void }) {
  return (
    <>
      {text.split(/(\[\d{1,3}\])/).map((part, i) => {
        const n = Number(part.match(/^\[(\d+)\]$/)?.[1])
        return n >= 1 && n <= count
          ? <button type="button" key={i} className="p2-cite" onClick={() => onCite(n)} aria-label={`Go to chaupai ${n}`}>{n}</button>
          : part
      })}
    </>
  )
}

function Source({ verse: v, meaning, cited, refTo }: {
  verse: SourceVerse; meaning: string | null; cited: boolean; refTo: (el: HTMLElement | null) => void
}) {
  return (
    <article className={'card p2-source' + (cited ? ' cited' : '')} tabIndex={-1} ref={refTo}>
      <header>
        <span className="p2-num">{v.number}</span>
        <span>{v.bookName} · प्रकरण {v.prakaranId} · चौपाई {v.chaupaiId}</span>
        <span className="muted">{Math.round(v.score * 100)}% match{cited && ' · cited'}</span>
      </header>
      <p className="p2-verse" lang="hi">{v.verse}</p>
      {v.transliteration && <p className="p2-roman">{v.transliteration}</p>}
      <p>{meaning ?? <span className="muted">No meaning in this language yet.</span>}</p>
      <a href={`${READER}/read/${v.bookId}/${v.prakaranId}`}>Open the chapter</a>
    </article>
  )
}
