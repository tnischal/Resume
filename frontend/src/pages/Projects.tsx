import { Link } from 'react-router-dom'
import { projects } from '../data/projects'

export default function Projects() {
  return (
    <section className="section">
      <div className="container">
        <span className="eyebrow">AI Projects</span>
        <h1 className="section-title" style={{ fontSize: 'clamp(34px,5vw,52px)' }}>Enterprise-style AI, fully transparent</h1>
        <p className="lead">
          Every project is a working system inside one Spring Boot app (a modular monolith), with mock data that anyone can edit.
          Open a project to read how it's built, what broke and how I fixed it, then try the playground.
        </p>
        <div className="project-grid">
          {projects.map((p) => (
            <Link to={`/projects/${p.slug}`} className="card project-card" key={p.slug}>
              <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center' }}>
                <span className="num">PROJECT {String(p.number).padStart(2, '0')}</span>
                <span className="status">● {p.status}</span>
              </div>
              <h3>{p.title}</h3>
              <p className="muted" style={{ margin: 0 }}>{p.tagline}</p>
              <div className="chips">{p.tags.map((t) => <span className="chip" key={t}>{t}</span>)}</div>
              <div className="chips">{p.metrics.map((m) => <span className="chip accent" key={m}>{m}</span>)}</div>
              <span className="go">Read & try it →</span>
            </Link>
          ))}
          <div className="card project-card placeholder">
            <span className="num">PROJECT {String(projects.length + 1).padStart(2, '0')}</span>
            <h3 style={{ color: 'var(--text)' }}>Next project in progress</h3>
            <p style={{ margin: 0 }}>New enterprise AI projects are added one at a time.</p>
          </div>
        </div>
      </div>
    </section>
  )
}
