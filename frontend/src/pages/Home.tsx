import { useState } from 'react'
import { Link } from 'react-router-dom'
import { useResume } from '../resume/ResumeContext'
import type { Job } from '../resume/types'
import { projects } from '../data/projects'

export default function Home() {
  const { resume, error } = useResume()
  if (!resume) {
    return (
      <section className="section">
        <div className="container">
          <p className="lead">{error ? `Could not load the resume (${error}).` : 'Loading…'}</p>
        </div>
      </section>
    )
  }
  const { profile, highlights, skills, experience, education } = resume
  return (
    <>
      <section className="hero">
        <div className="container hero-grid">
          <div>
            <span className="eyebrow">{profile.tagline}</span>
            <h1>
              {profile.name.split(' ')[0]} <span className="accent">{profile.name.split(' ').slice(1).join(' ')}</span>
            </h1>
            <div className="role">{profile.title}</div>
            <p className="lead">{profile.summary}</p>
            <div className="actions">
              <Link to="/projects" className="btn primary">Explore AI Projects →</Link>
              <a href={`mailto:${profile.email}`} className="btn">Email me</a>
              <a href={profile.linkedin} target="_blank" rel="noreferrer" className="btn ghost">LinkedIn ↗</a>
            </div>
            <div className="meta-row">
              <span>📍 {profile.location}</span>
              <span>💼 Software Developer @ Ryder</span>
              <span>🎓 NIT Warangal</span>
            </div>
          </div>
          <div className="terminal" aria-hidden>
            <div className="terminal-bar"><span /><span /><span /></div>
            <pre>
<span className="k">@Service</span>{'\n'}
<span className="k">public class</span> <span className="s">Nischal</span> {'{'}{'\n'}
{'  '}String role = <span className="s">"Software Engineer"</span>;{'\n'}
{'  '}int years = <span className="s">4</span>;{'\n'}
{'  '}List&lt;String&gt; core = List.of({'\n'}
{'    '}<span className="s">"Java 17"</span>, <span className="s">"Spring Boot"</span>, <span className="s">"Kafka"</span>,{'\n'}
{'    '}<span className="s">"AWS ECS"</span>, <span className="s">"MongoDB"</span>, <span className="s">"React"</span>);{'\n'}
{'  '}String next = <span className="s">"Applied AI agents"</span>;{'\n'}
{'  '}String studying = <span className="s">"AWS SAA"</span>;{'\n'}
{'}'}
            </pre>
          </div>
        </div>
        <div className="container stats">
          {highlights.map((h) => (
            <div className="stat" key={h.label}><b>{h.value}</b><span>{h.label}</span></div>
          ))}
        </div>
      </section>

      <section className="section" id="skills">
        <div className="container">
          <span className="eyebrow">Technical skills</span>
          <h2 className="section-title">Toolbox</h2>
          <div className="skills-grid">
            {skills.map((g) => (
              <div className="card" key={g.group}>
                <h4>{g.group}</h4>
                <div className="chips">
                  {g.items.map((s) => <span className="chip" key={s}>{s}</span>)}
                </div>
              </div>
            ))}
          </div>
        </div>
      </section>

      <section className="section" id="projects-teaser">
        <div className="container">
          <span className="eyebrow">AI Projects</span>
          <h2 className="section-title">Enterprise AI, built so you can see inside it</h2>
          <p className="lead">Each project runs live on this site with mock data you can edit. Chat with it, break it, and watch every internal step: tool calls, decisions, database changes and escalations.</p>
          <div className="project-grid">
            {projects.map((p) => (
              <Link to={`/projects/${p.slug}`} className="card project-card" key={p.slug}>
                <div style={{ display: 'flex', justifyContent: 'space-between' }}>
                  <span className="num">PROJECT {String(p.number).padStart(2, '0')}</span>
                  <span className="status">● {p.status}</span>
                </div>
                <h3>{p.title}</h3>
                <p className="muted" style={{ margin: 0 }}>{p.tagline}</p>
                <span className="go">Open the playground →</span>
              </Link>
            ))}
          </div>
        </div>
      </section>

      <section className="section" id="experience">
        <div className="container">
          <span className="eyebrow">Experience</span>
          <h2 className="section-title">Where I've worked</h2>
          <div className="timeline">
            {experience.map((job) => <JobCard key={job.company} job={job} />)}
          </div>
        </div>
      </section>

      <section className="section" id="education">
        <div className="container two-col" style={{ marginTop: 0 }}>
          <div>
            <span className="eyebrow">Education</span>
            <h2 className="section-title">{education.degree}</h2>
            <p className="lead" style={{ marginBottom: 0 }}>{education.school}, {education.location} · {education.date}</p>
          </div>
          <div className="card">
            <span className="eyebrow">Let's talk</span>
            <h3 style={{ fontSize: 22 }}>Open to backend, full-stack and applied-AI roles</h3>
            <p className="muted">Java · Spring Boot · Microservices · Kafka · AWS · React</p>
            <div style={{ display: 'flex', gap: 10, flexWrap: 'wrap' }}>
              <a href={`mailto:${profile.email}`} className="btn primary">{profile.email}</a>
              <a href={profile.linkedin} target="_blank" rel="noreferrer" className="btn">LinkedIn ↗</a>
            </div>
          </div>
        </div>
      </section>
    </>
  )
}

function JobCard({ job }: { job: Job }) {
  const [open, setOpen] = useState(false)
  const shown = open ? job.bullets : job.bullets.slice(0, 5)
  return (
    <div className="tl-item card">
      <div className="tl-head">
        <h3>{job.role}</h3>
        <span className="period">{job.period}</span>
      </div>
      <div className="tl-company">{job.company} <span>· {job.location}</span></div>
      <ul className="bullets">
        {shown.map((b) => <li key={b}>{b}</li>)}
      </ul>
      {job.bullets.length > 5 && (
        <button className="link-btn" onClick={() => setOpen(!open)}>
          {open ? 'Show less' : `Show all ${job.bullets.length} highlights`}
        </button>
      )}
      <div className="env"><b>Environment:</b> {job.environment}</div>
    </div>
  )
}
