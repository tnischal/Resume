import { useEffect, useState, type FormEvent } from 'react'
import { p3 } from './api'
import Markdown from './Markdown'
import RunTrace from './RunTrace'
import type { Profile, ProfileForm, TraceStep } from './types'

const EMPTY: ProfileForm = { name: '', yearsExperience: 0, jobTitle: '', company: '', industry: '', region: '', methodology: '', tools: '', notes: '' }
const METHODS = ['Agile (Scrum)', 'Agile (Kanban)', 'SAFe', 'Waterfall', 'Hybrid']
const levelOf = (y: number) => (y >= 12 ? 'LEAD' : y >= 7 ? 'SENIOR' : y >= 3 ? 'MID' : 'JUNIOR')

export default function ProfileTab({ profile, onSaved, onNext }: { profile: Profile | null; onSaved: (p: Profile) => void; onNext: () => void }) {
  const [form, setForm] = useState<ProfileForm>(EMPTY)
  const [saving, setSaving] = useState(false)
  const [msg, setMsg] = useState<string | null>(null)
  const [standards, setStandards] = useState('')
  const [preview, setPreview] = useState(true)
  const [steps, setSteps] = useState<TraceStep[]>([])
  const [researching, setResearching] = useState(false)
  const [method, setMethod] = useState<string | null>(null)

  useEffect(() => {
    if (!profile) { setForm(EMPTY); setStandards(''); return }
    const { name, yearsExperience, jobTitle, company, industry, region, methodology, tools, notes } = profile
    setForm({ name, yearsExperience, jobTitle: jobTitle ?? '', company, industry: industry ?? '', region: region ?? '',
      methodology: methodology ?? '', tools: tools ?? '', notes: notes ?? '' })
    setStandards(profile.standardsProfile ?? '')
  }, [profile])

  const set = (k: keyof ProfileForm) => (e: { target: { value: string } }) =>
    setForm((f) => ({ ...f, [k]: k === 'yearsExperience' ? Number(e.target.value) : e.target.value }))

  const save = async (e: FormEvent) => {
    e.preventDefault()
    setSaving(true); setMsg(null)
    try { onSaved(await p3.saveProfile(form)); setMsg('Saved.') } catch (err) { setMsg((err as Error).message) } finally { setSaving(false) }
  }

  const research = async () => {
    setResearching(true); setSteps([]); setMsg(null)
    try {
      const r = await p3.research((s) => setSteps((prev) => [...prev, s]))
      setStandards(r.markdown); setMethod(r.method); setPreview(true)
    } catch (err) { setMsg((err as Error).message) } finally { setResearching(false) }
  }

  const saveStandards = async () => {
    try { onSaved(await p3.saveStandards(standards)); setMsg('Standards saved. Every task now follows them.') } catch (err) { setMsg((err as Error).message) }
  }

  return (
    <div className="ba-grid-2">
      <form className="card ba-form" onSubmit={save}>
        <h3>About you</h3>
        <p className="muted small">The agent writes for your seniority, company and way of working.</p>
        <div className="ba-row">
          <label>Name *<input required maxLength={120} value={form.name} onChange={set('name')} /></label>
          <label>Years of BA experience *<input type="number" min={0} max={50} step={0.5} required value={form.yearsExperience} onChange={set('yearsExperience')} /></label>
        </div>
        <p className="ba-level">Role level: <b>{levelOf(form.yearsExperience)}</b> <span className="muted">(from your years of experience)</span></p>
        <div className="ba-row">
          <label>Job title<input maxLength={120} value={form.jobTitle ?? ''} onChange={set('jobTitle')} placeholder="Senior Business Analyst" /></label>
          <label>Company *<input required maxLength={160} value={form.company} onChange={set('company')} /></label>
        </div>
        <div className="ba-row">
          <label>Industry<input maxLength={120} value={form.industry ?? ''} onChange={set('industry')} placeholder="Banking, healthcare, retail…" /></label>
          <label>Region<input maxLength={120} value={form.region ?? ''} onChange={set('region')} placeholder="United States, EU…" /></label>
        </div>
        <div className="ba-row">
          <label>Methodology
            <input list="ba-methods" maxLength={60} value={form.methodology ?? ''} onChange={set('methodology')} placeholder="Agile (Scrum)" />
            <datalist id="ba-methods">{METHODS.map((m) => <option key={m} value={m} />)}</datalist>
          </label>
          <label>Tools<input maxLength={500} value={form.tools ?? ''} onChange={set('tools')} placeholder="Jira, Confluence, Visio, SQL" /></label>
        </div>
        <label>Anything else the agent should know<textarea rows={3} maxLength={2000} value={form.notes ?? ''} onChange={set('notes')} placeholder="Team, sponsor, writing preferences…" /></label>
        <div className="ba-actions">
          <button className="btn primary" disabled={saving}>{saving ? 'Saving…' : 'Save profile'}</button>
          {profile?.complete && <button type="button" className="btn" onClick={onNext}>Next: company documents →</button>}
          {msg && <span className="muted small" aria-live="polite">{msg}</span>}
        </div>
      </form>

      <section className="card ba-form">
        <h3>Company standards</h3>
        <p className="muted small">
          The agent researches the regulations, frameworks and documentation conventions a BA at your company is expected to follow.
          Review and edit it: it becomes part of every task's instructions.
        </p>
        <div className="ba-actions">
          <button className="btn primary sm" disabled={!profile?.complete || researching} onClick={research}>
            {researching ? 'Researching…' : standards ? 'Research again' : 'Research my company'}
          </button>
          {standards && <button className="btn sm" onClick={() => setPreview((p) => !p)}>{preview ? 'Edit' : 'Preview'}</button>}
          {standards && <button className="btn sm" onClick={saveStandards}>Save standards</button>}
          {method && <span className="chip">{method}</span>}
        </div>
        {(researching || steps.length > 0) && !standards && <RunTrace steps={steps} running={researching} compact />}
        {standards && (preview
          ? <div className="ba-standards"><Markdown text={standards} /></div>
          : <textarea className="ba-code" rows={18} value={standards} onChange={(e) => setStandards(e.target.value)} />)}
        {!standards && !researching && <p className="muted small">{profile?.complete ? 'No standards yet.' : 'Save your profile first.'}</p>}
      </section>
    </div>
  )
}
