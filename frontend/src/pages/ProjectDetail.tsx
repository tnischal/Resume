import { Link, useParams } from 'react-router-dom'
import { projects } from '../data/projects'
import Playground from '../playground/Playground'

const FLOW = [
  { id: 'input', name: 'Input & PII masking', text: 'The message is saved and emails, phone and card numbers are masked before anything is logged or sent to an LLM.' },
  { id: 'guardrails', name: 'Guardrails', text: 'Detects prompt injection and fake authority ("my manager approved this"). The instruction is ignored, trust drops by 10 and it becomes a risk signal.' },
  { id: 'nlu', name: 'Intent & entities', text: 'Classifies intent (refund status, refund request, not received, damaged, double charge, order status) and extracts order number, amount and photo. Claude when a key is set, rules otherwise.' },
  { id: 'tools', name: 'Tool calls', text: 'getCustomer, listOrders, getOrder, getPayments, getShipment, getRefunds. Each call shows its SQL and JSON result. Ownership is verified: you can\'t ask about someone else\'s order.' },
  { id: 'policy', name: 'Policy retrieval', text: 'Retrieves the policies that apply (refund timing, return window, lost packages, duplicate charges) so decisions are grounded and cited.' },
  { id: 'trust', name: 'Trust score', text: 'A persistent 0–100 score per customer built from 12 months of history. ≥80 trusted, 50–79 standard, <50 low trust with templated replies.' },
  { id: 'diagnosis', name: 'Root cause / Risk', text: 'Support questions get a root-cause analysis from the data. Money claims go to the deterministic RiskEngine: hard checks, then explainable risk signals, then a decision tier.' },
  { id: 'decision', name: 'Decision & routing', text: 'Resolve automatically, ask for evidence, or route to Help Desk, Warehouse, Engineering (software bugs) or Fraud, with a priority (angry tone and VIP bump it).' },
  { id: 'actions', name: 'Actions', text: 'Creates refunds, tickets and notifications, flags accounts and writes the audit log. Every row change is captured and shown as a DB diff.' },
  { id: 'reply', name: 'Reply', text: 'Template drafted from facts, optionally rephrased by Claude with strict rules. Low-trust and high-risk cases skip the LLM and get a fixed polite template.' },
]

export default function ProjectDetail() {
  const { slug } = useParams()
  const project = projects.find((p) => p.slug === slug) ?? projects[0]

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
            <a href="#playground" className="btn primary">Jump to the playground ↓</a>
            <a href="#flow" className="btn">How it works</a>
          </div>
        </div>
      </section>

      <section className="section">
        <div className="container">
          <span className="eyebrow">Overview</span>
          <h2 className="section-title">What this project is</h2>
          <div className="two-col">
            <div className="card">
              <h3>The problem</h3>
              <p className="muted">
                "Where is my refund?" is one of the most common support tickets, and answering it means checking four systems:
                orders, payments, shipments and refunds. Agents copy data between screens, customers wait, real software bugs get lost
                in the queue, and refund fraud (claims with no purchase, fake "never arrived") slips through when people are rushed.
              </p>
            </div>
            <div className="card">
              <h3>What the agent does</h3>
              <p className="muted">
                It reads the customer's message, calls tools over the same four data sources, grounds its answer in policy and finds the
                actual root cause. Money decisions are made by a deterministic Java risk engine, never by the LLM. Anything that needs a
                person lands in the right queue with a summary, root cause and a suggested reply that one click approves.
              </p>
            </div>
          </div>
        </div>
      </section>

      <section className="section">
        <div className="container">
          <span className="eyebrow">Usage guide</span>
          <h2 className="section-title">How to use the playground</h2>
          <p className="lead">It's a shared sandbox with mock data. Break whatever you like; "Reset sandbox" restores everything.</p>
          <div className="steps">
            <div className="card step"><h4>Pick a persona</h4><p>Each customer has a history and a trust score: Honest Hannah (trusted), New-account Ned, Serial Sam (low trust), Story-changer Stacy, Injection Ivan and Bug-hit Ben.</p></div>
            <div className="card step"><h4>Run a scenario or type</h4><p>One-click scenarios send a ready message (stuck refund, $1,000 with no purchase, double charge...). Or write your own and try to trick it.</p></div>
            <div className="card step"><h4>Watch behind the scenes</h4><p>The flow map lights up step by step. Click any step to inspect the raw data: masked text, SQL, tool JSON, risk breakdown, prompts and tokens.</p></div>
            <div className="card step"><h4>See what changed</h4><p>The DB diff lists every inserted and updated row (refunds, tickets, notifications, trust events, audit log) with before/after values.</p></div>
            <div className="card step"><h4>Be the human in the loop</h4><p>Open Help Desk to approve, edit or reject the AI's suggestion. Approving runs the action and your reply appears in the customer chat.</p></div>
            <div className="card step"><h4>Change the data, ask again</h4><p>In Data Admin, mark a refund FAILED with an error code, add a duplicate payment, or return an item and watch the trust score and the bot's answer change.</p></div>
          </div>
        </div>
      </section>

      <section className="section" id="flow">
        <div className="container">
          <span className="eyebrow">Architecture & data flow</span>
          <h2 className="section-title">How a message flows through the system</h2>
          <p className="lead">One Spring Boot app with clear modules (order, payment, shipment, refund, trust, risk, ticketing, notification, agent, audit). In production each module could become its own microservice behind Kafka.</p>
          <div className="arch">
            <div className="arch-label">Request path (streamed to the browser over Server-Sent Events)</div>
            <div className="arch-row">
              <div className="arch-node">React chat<small>POST /chat/stream</small></div><span className="arch-arrow">→</span>
              <div className="arch-node">Rate limit<small>per-IP filter</small></div><span className="arch-arrow">→</span>
              <div className="arch-node">PII mask + Guardrails</div><span className="arch-arrow">→</span>
              <div className="arch-node hl">Agent orchestrator<small>SupportAgent.java</small></div><span className="arch-arrow">→</span>
              <div className="arch-node">Intent (Claude / rules)</div>
            </div>
            <div className="arch-label">Facts, decisions, side effects</div>
            <div className="arch-row">
              <div className="arch-node">Tools<small>orders · payments · shipments · refunds</small></div><span className="arch-arrow">→</span>
              <div className="arch-node">Policy RAG</div><span className="arch-arrow">→</span>
              <div className="arch-node">Trust Score<small>persistent 0–100</small></div><span className="arch-arrow">→</span>
              <div className="arch-node hl">Risk Engine<small>deterministic Java</small></div><span className="arch-arrow">→</span>
              <div className="arch-node">Router<small>queue + priority</small></div>
            </div>
            <div className="arch-label">Outputs</div>
            <div className="arch-row">
              <div className="arch-node">Refunds / payments</div>
              <div className="arch-node">Tickets<small>Help Desk · Warehouse · Eng · Fraud</small></div>
              <div className="arch-node">Notifications<small>manager · on-call · fraud</small></div>
              <div className="arch-node">Audit log + trust events</div>
              <div className="arch-node hl">Reply to customer</div>
            </div>
          </div>
          <div className="flow-explain">
            {FLOW.map((f, i) => (
              <div className="card" key={f.id}>
                <h4><span className="idx">{String(i + 1).padStart(2, '0')}</span>{f.name}</h4>
                <p>{f.text}</p>
              </div>
            ))}
          </div>
        </div>
      </section>

      <section className="section">
        <div className="container">
          <span className="eyebrow">Decision rules</span>
          <h2 className="section-title">Trust score, risk score and routing</h2>
          <div className="two-col">
            <div className="card">
              <h3>Trust Score (long-term, per customer)</h3>
              <table className="rules">
                <thead><tr><th>Event</th><th>Points</th></tr></thead>
                <tbody>
                  <tr><td>New customer starts at</td><td>60</td></tr>
                  <tr><td>Order delivered and kept (cap +20)</td><td>+2</td></tr>
                  <tr><td>Account age &gt; 1 yr / &gt; 3 yrs</td><td>+5 / +10</td></tr>
                  <tr><td>Return (carrier-confirmed damage)</td><td>−5 (−2)</td></tr>
                  <tr><td>Return rate &gt; 30% in 12 months</td><td>−15</td></tr>
                  <tr><td>Prompt injection / abuse in chat</td><td>−10</td></tr>
                  <tr><td>Claim proven false by Fraud team</td><td>−20</td></tr>
                </tbody>
              </table>
              <p className="muted" style={{ marginTop: 14, fontSize: 14 }}>
                <span className="dot" style={{ background: 'var(--ok)' }} />≥80 Trusted: fast-track, auto-refunds up to $200<br />
                <span className="dot" style={{ background: 'var(--warn)' }} />50–79 Standard: auto-refunds up to $75, evidence for damage<br />
                <span className="dot" style={{ background: 'var(--error)' }} />&lt;50 Low: never auto-refunded, short polite templates
              </p>
            </div>
            <div className="card">
              <h3>Risk Score (per request, 0–100)</h3>
              <table className="rules">
                <thead><tr><th>Signal</th><th>Points</th></tr></thead>
                <tbody>
                  <tr><td>Hard checks: order exists, is yours, is paid, amount ≤ refundable, in window</td><td>fail = deny</td></tr>
                  <tr><td>Trust tier: trusted / standard / low</td><td>−10 / +5 / +25</td></tr>
                  <tr><td>New account (&lt; 7 days) · little history</td><td>+20 · +10</td></tr>
                  <tr><td>Refund rate &gt; 30% · 2+ claims in 30 days</td><td>+20 · +15</td></tr>
                  <tr><td>"Never arrived" vs carrier photo/signature</td><td>+35</td></tr>
                  <tr><td>Damage claim without photo · claim &gt; $500</td><td>+10 · +10</td></tr>
                  <tr><td>Story changed across turns · prompt injection</td><td>+20 · +30</td></tr>
                </tbody>
              </table>
              <p className="muted" style={{ marginTop: 14, fontSize: 14 }}>
                ≥70 Fraud review · 45–69 Help Desk · 25–44 evidence or review · &lt;25 auto-approve within the tier's limit.
                Injection attempts never auto-approve.
              </p>
            </div>
          </div>
        </div>
      </section>

      <section className="section">
        <div className="container">
          <span className="eyebrow">Engineering notes</span>
          <h2 className="section-title">What broke and how I fixed it</h2>
          <div className="two-col">
            <div className="card story">
              <h4>An injection attempt could still auto-approve a refund</h4>
              <span className="label">What broke</span>
              <p>A unit test for "my manager approved this" failed: for a trusted customer, −10 (trusted) + 30 (injection) = 20, which is under the auto-approve bar of 25. Points alone let the manipulation through.</p>
              <span className="label">Fix</span>
              <p>Added a hard rule in <code>RiskEngine</code>: any injection attempt routes to a human, whatever the score. The test now guards it.</p>
            </div>
            <div className="card story">
              <h4>"$1000" was read as $100</h4>
              <span className="label">What broke</span>
              <p>The New-account Ned scenario came back as a plain denial instead of a fraud alert. The amount regex matched 1–3 digits for thousands separators, so "$1000" stopped at "100" and never crossed the $500 fraud threshold.</p>
              <span className="label">Fix</span>
              <p>Rewrote the pattern to accept any digit run with optional comma groups, and added the scenario to the regression run.</p>
            </div>
            <div className="card story">
              <h4>Policy retrieval crashed on repeated words</h4>
              <span className="label">What broke</span>
              <p>"I returned my headphones... my refund" returned HTTP 400. <code>Set.of(...)</code> throws on duplicate elements, and the tokenized message contained "my" twice.</p>
              <span className="label">Fix</span>
              <p>Tokens now go into a <code>HashSet</code>. Lesson: immutable factory methods are strict; user text never is.</p>
            </div>
            <div className="card story">
              <h4>Keeping the LLM away from money</h4>
              <span className="label">Design decision</span>
              <p>LLMs can be talked into things. The model only classifies the message and polishes wording; facts come from tool calls and every refund decision comes from plain Java rules that are unit-tested and explainable.</p>
              <span className="label">Result</span>
              <p>The playground runs fully without an API key, and with one, Claude can't approve a cent.</p>
            </div>
          </div>
        </div>
      </section>

      <section className="section" id="playground" style={{ paddingTop: 56 }}>
        <div className="container wide">
          <span className="eyebrow">Playground</span>
          <h2 className="section-title">Try it: chat, change data, approve tickets</h2>
          <p className="lead" style={{ marginBottom: 24 }}>Pick a persona and a scenario, or type your own message. The right side shows everything happening inside.</p>
          <Playground />
        </div>
      </section>
    </>
  )
}
