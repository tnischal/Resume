import { useEffect } from 'react'
import { Link } from 'react-router-dom'
import type { Project } from '../data/projects'
import AskPlayground from './AskPlayground'

const READER = '/projects/tartam-sagar/reader'

const PREPARE = [
  { name: 'Read the verses', text: 'Every chaupai is read from MongoDB with its book, chapter, transliteration, meanings and explanation.' },
  { name: 'Chunk', text: 'The verse, its English meaning, its Hindi meaning and each passage of its explanation are embedded on their own, so one vector stands for one kind of text. Every chunk id starts with the verse id.' },
  { name: 'Embed', text: 'text-embedding-3-small turns each chunk into 512 numbers. Texts with similar meaning get similar numbers, in any language.' },
  { name: 'Store', text: 'Vectors go to their own MongoDB collection as BSON int8 vectors (scalar-quantized, about 600 bytes a chunk), with a hash of the text. Atlas indexes them for Vector Search; on the next start only new or edited chunks are embedded again.' },
]

const ANSWER = [
  { name: 'Embed the question', text: 'The same model turns the question into 512 numbers.' },
  { name: 'Find the best 10', text: 'Atlas Vector Search ($vectorSearch) finds the nearest chunks. They are grouped by verse, each verse counts once by its closest part, and the 10 best verses are kept.' },
  { name: 'Build the prompt', text: 'The question and those 10 chaupais, numbered and with their meanings and explanations, are sent to the LLM. Nothing else is.' },
  { name: 'Answer with citations', text: 'The LLM reads all 10, writes one answer in the language of the question, and cites the chaupais it used.' },
]

const DECISIONS = [
  { title: 'Atlas Vector Search, with a fallback', text: 'The vectors live next to the verses in MongoDB, and Atlas searches them with an HNSW index, so the server keeps nothing in memory. The app creates the index itself. A database without Atlas Search, such as a local MongoDB, gets an exact in-memory search behind the same VectorIndex interface.' },
  { title: 'Only the retrieved verses count', text: 'With scripture, an invented quotation is worse than no answer. The prompt forbids outside facts, every point needs a citation, and the model is told to say so when the 10 chaupais do not answer the question.' },
  { title: 'Show the evidence', text: 'All 10 chaupais are listed with their location and a link to the chapter, so a reader can check the answer against the text. If the LLM is down or the daily limit is reached, the verses are still returned.' },
  { title: 'Pay once', text: 'Embedding the whole scripture costs well under a dollar, and stored vectors are reused. A question costs a fraction of a cent, with a per-visitor rate limit and a daily cap.' },
]

export default function TartamSagarDetail({ project }: { project: Project }) {
  // Links from the reader arrive as /projects/tartam-sagar#ask, before this section exists.
  useEffect(() => {
    if (window.location.hash === '#ask') document.getElementById('ask')?.scrollIntoView()
  }, [])

  return (
    <>
      <section className="detail-hero">
        <div className="container">
          <div className="breadcrumb"><Link to="/projects">AI Projects</Link> / Project {String(project.number).padStart(2, '0')}</div>
          <span className="status">● {project.status}</span>
          <h1 style={{ marginTop: 14 }}>{project.title}</h1>
          <p className="lead">{project.tagline}</p>
          <div className="chips" style={{ marginTop: 18 }}>{project.tags.map((t) => <span className="chip" key={t}>{t}</span>)}</div>
          <div style={{ display: 'flex', gap: 12, marginTop: 28, flexWrap: 'wrap' }}>
            <a href="#ask" className="btn primary">Ask a question</a>
            <a href={READER} className="btn">Open the reader</a>
          </div>
        </div>
      </section>

      <section className="section">
        <div className="container">
          <span className="eyebrow">Overview</span>
          <h2 className="section-title">From finding a word to getting an answer</h2>
          <p className="lead">
            Shri Tartam Sagar is the scripture of the Shree Nijananda Sampradaya. I first built a reader for it: every book and chapter,
            three scripts, meanings in several languages, keyword search and read-aloud. Keyword search only helps if you already
            know the word. This project adds the missing part: ask a question and get an answer that comes from the verses themselves.
          </p>
        </div>
      </section>

      <section className="section" id="ask">
        <div className="container wide">
          <span className="eyebrow">Playground</span>
          <h2 className="section-title">Ask the scripture</h2>
          <p className="lead" style={{ marginBottom: 24 }}>The answer uses only the 10 chaupais found for your question. Select a number in the answer to see the verse behind it.</p>
          <AskPlayground />
          <p className="note">Verse meanings are AI-generated, and so are the answers. Treat them as a starting point for reading, not as religious authority.</p>
        </div>
      </section>

      <section className="section" id="flow">
        <div className="container">
          <span className="eyebrow">How it works</span>
          <h2 className="section-title">Retrieval-augmented generation, step by step</h2>
          <Steps title="Once, when the app starts" steps={PREPARE} />
          <Steps title="For every question" steps={ANSWER} />
        </div>
      </section>

      <section className="section">
        <div className="container">
          <span className="eyebrow">Engineering notes</span>
          <h2 className="section-title">Design decisions</h2>
          <div className="two-col">
            {DECISIONS.map((d) => <div className="card story" key={d.title}><h4>{d.title}</h4><p>{d.text}</p></div>)}
          </div>
        </div>
      </section>
    </>
  )
}

function Steps({ title, steps }: { title: string; steps: { name: string; text: string }[] }) {
  return (
    <>
      <h3 className="sub-title">{title}</h3>
      <div className="flow-explain">
        {steps.map((s, i) => (
          <div className="card" key={s.name}>
            <h4><span className="idx">{String(i + 1).padStart(2, '0')}</span>{s.name}</h4>
            <p>{s.text}</p>
          </div>
        ))}
      </div>
    </>
  )
}
