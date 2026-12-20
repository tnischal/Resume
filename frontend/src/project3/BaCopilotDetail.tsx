import { Link } from 'react-router-dom'
import type { Project } from '../data/projects'
import BaCopilot from './BaCopilot'

const SETUP = [
  { name: 'Your profile', text: 'Name, years of experience, company, industry, region, methodology and tools. Years set the role level (junior, mid, senior, lead), which changes the depth and tone of every output.' },
  { name: 'Company standards', text: 'The agent researches the regulations, frameworks and documentation conventions a BA at that company should follow, using the model\'s web search with citations. You review and edit it before it is used.' },
  { name: 'Company documents', text: 'Upload guardrails, policies, templates and glossaries. Guardrails are always sent in full; the rest is split into passages, embedded and retrieved when relevant (RAG).' },
]

const PIPELINE = [
  { name: 'Task config', text: 'Every BA task is a JSON config: the fields to ask, the output sections, ID prefix, validation rules and which earlier tasks it builds on. 49 tasks across 11 phases; adding one needs no code.' },
  { name: 'Role context', text: 'Profile, seniority guidance, company standards and guardrails become the system prompt.' },
  { name: 'Initiative memory', text: 'Earlier artifacts, evidence and your past answers are added in full while they fit a size budget. Anything larger is retrieved passage by passage, so the next task never needs copy and paste.' },
  { name: 'Retrieval', text: 'Hybrid search over company documents and the initiative: embedding similarity (70%) plus keyword overlap (30%), so exact terms like "KYC" or "FR-12" still match.' },
  { name: 'Questions first', text: 'An LLM checks whether the facts the task needs are in the context. If not, the run pauses and asks you (human in the loop). Skipped questions become open questions in the document.' },
  { name: 'Draft', text: 'The model writes the deliverable with the exact template headings and IDs, marking every unknown as [TBD] instead of inventing it.' },
  { name: 'Validate', text: 'Deterministic Java rules check required sections, IDs, tables, Mermaid diagrams, user story form, Given/When/Then, traceability to upstream IDs and sensitive data.' },
  { name: 'AI review and revise', text: 'A second LLM call reviews the draft against guardrails and policies, looking for invented facts. Errors from either check trigger one revision, which is validated again.' },
  { name: 'Save and version', text: 'Saved as a new version with its validation report and full trace. Artifacts built from an older version are flagged "needs refresh". Approve to sign off; export to Word, PDF, Markdown or CSV.' },
]

const DECISIONS = [
  { title: 'Configuration, not code, for each task', text: 'A BRD and a RACI matrix differ in sections, rules and inputs, not in pipeline. One generic, well-tested pipeline reads the task config (open/closed principle). The five core tasks have hand-tuned guidance and stricter rules.' },
  { title: 'Ask, don\'t guess', text: 'Requirements built on invented facts are worse than gaps. The agent asks before drafting, marks unknowns as [TBD], and turns its own open questions into a form you can answer to produce the next version.' },
  { title: 'Rules and an AI reviewer', text: 'Pattern rules are exact and free (missing Given/When/Then, a story with no trace to an FR). An LLM reviewer catches what rules cannot see (a rate that is not in the rate sheet). Together they gate approval.' },
  { title: 'Every visitor gets a private workspace', text: 'No accounts on a demo: the browser keeps a random workspace id and every query is scoped by it. Idle workspaces are deleted after a week. In production this is the signed-in user from the identity provider.' },
  { title: 'Multimodal without new pipelines', text: 'Audio goes through a speech-to-text model and images through a vision model; both are stored as text evidence, so every task can use them the same way and they are retrievable later.' },
  { title: 'Works without a key', text: 'Without an API key the catalog, memory, validation and export still work, and drafts are structured templates from the task config. The same cost controls as the other projects apply: per-visitor rate limit and a daily cap.' },
]

const BROKE = [
  { title: 'Bean name clash', text: 'Project 2 already had a CatalogController, and Spring refused to start with two beans of the same name. Renamed it to TaskCatalogController, since bean names come from simple class names across all packages.' },
  { title: 'BLOB in Postgres mode', text: 'Storing embeddings as @Lob byte[] failed on H2 in PostgreSQL mode ("Unknown data type: BLOB"), and @Lob String maps to Postgres large objects. Switched to VARBINARY and LONG32VARCHAR, which map to bytea and text.' },
  { title: 'Long documents timed out', text: 'A full BRD with 16 sections can take over a minute, past both the 45 s HTTP read timeout and the 60 s SSE timeout. Made the LLM timeout configurable and gave generation streams five minutes.' },
  { title: 'Regenerate failed on required fields', text: '"Update the document with my answers" sent no task fields, so validation rejected it. Task fields are now saved as evidence and a regeneration reuses the latest values.' },
]

export default function BaCopilotDetail({ project }: { project: Project }) {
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
            <a href="#playground" className="btn primary">Try it ↓</a>
            <a href="#how" className="btn">How it works</a>
          </div>
        </div>
      </section>

      <section className="section">
        <div className="container">
          <span className="eyebrow">Overview</span>
          <h2 className="section-title">One assistant for the whole BA job, configured to you</h2>
          <p className="lead">
            Business analysts write the same kinds of documents again and again, each time copying context from the last one:
            the BRD feeds the FRD, the FRD feeds the stories, the stories feed UAT. BA Copilot is set up once with who you are and how
            your company works, then does any task from the BA catalog. It asks when something is missing, checks its own work,
            and remembers everything per initiative so the next task builds on the last.
          </p>
          <div className="overview-grid">
            <div className="card ov"><span className="ov-num">01</span><h3>Set up once</h3><p>Profile, researched company standards, and your guardrails, policies and templates.</p></div>
            <div className="card ov"><span className="ov-num">02</span><h3>Pick a task</h3><p>49 tasks in 11 phases, from business case to benefits realisation. The form is generated from the task's config.</p></div>
            <div className="card ov"><span className="ov-num">03</span><h3>Give input any way</h3><p>Type, paste a transcript, record a meeting, or upload a whiteboard photo or screenshot.</p></div>
            <div className="card ov"><span className="ov-num">04</span><h3>Review and continue</h3><p>Answer its questions, check the validation, edit, approve, export, and move to the next task.</p></div>
          </div>
        </div>
      </section>

      <section className="section" id="playground">
        <div className="container wide">
          <span className="eyebrow">Playground</span>
          <h2 className="section-title">Try BA Copilot</h2>
          <p className="lead" style={{ marginBottom: 24 }}>
            Quickest start: <b>Load sample workspace</b> (a fictional bank, its policies and a kick-off transcript), then make a BRD,
            then an FRD and user stories that build on it. Your workspace is private to this browser.
          </p>
          <BaCopilot />
          <p className="note">Everything in the sample is fictional. Generated documents are drafts for a BA to review, not final deliverables or legal advice.</p>
        </div>
      </section>

      <section className="section" id="how">
        <div className="container">
          <span className="eyebrow">How it works</span>
          <h2 className="section-title">Setup, then a generate pipeline per task</h2>
          <Steps title="Once per BA" steps={SETUP} />
          <Steps title="Every time you press Make" steps={PIPELINE} />
          <h3 className="sub-title">Built with</h3>
          <p className="muted">
            Spring Boot 4 (Java 21) package <code>project3</code> with api, dto, service (interfaces + impl), dao, repo, entity and config layers;
            JPA on H2 or Postgres; OpenAI Responses API (text, vision, web search), speech-to-text and embeddings behind provider-neutral
            interfaces in <code>common.llm</code>; Server-Sent Events for the live trace; React 19 + TypeScript with marked, DOMPurify and Mermaid.
          </p>
        </div>
      </section>

      <section className="section">
        <div className="container">
          <span className="eyebrow">Engineering notes</span>
          <h2 className="section-title">Design decisions</h2>
          <div className="two-col">
            {DECISIONS.map((d) => <div className="card story" key={d.title}><h4>{d.title}</h4><p>{d.text}</p></div>)}
          </div>
          <h3 className="sub-title">What broke and how I fixed it</h3>
          <div className="two-col">
            {BROKE.map((d) => <div className="card story" key={d.title}><h4>{d.title}</h4><p>{d.text}</p></div>)}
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
