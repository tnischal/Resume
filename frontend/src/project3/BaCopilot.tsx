import { useCallback, useEffect, useState } from 'react'
import { newWorkspace, p3 } from './api'
import type { Catalog, Initiative, KnowledgeDoc, Profile } from './types'
import ProfileTab from './ProfileTab'
import DocsTab from './DocsTab'
import WorkTab from './WorkTab'
import './ba.css'

type Tab = 'profile' | 'docs' | 'work'

/** The BA Copilot playground: set up once (profile, company documents), then work task by task in initiatives. */
export default function BaCopilot() {
  const [catalog, setCatalog] = useState<Catalog | null>(null)
  const [profile, setProfile] = useState<Profile | null>(null)
  const [docs, setDocs] = useState<KnowledgeDoc[]>([])
  const [initiatives, setInitiatives] = useState<Initiative[]>([])
  const [activeId, setActiveId] = useState<number | null>(null)
  const [tab, setTab] = useState<Tab>('profile')
  const [busy, setBusy] = useState(false)
  const [error, setError] = useState<string | null>(null)

  const load = useCallback(async (preferInitiative?: number) => {
    setError(null)
    try {
      const [c, p, d, i] = await Promise.all([p3.catalog(), p3.profile(), p3.docs(), p3.initiatives()])
      setCatalog(c); setProfile(p); setDocs(d); setInitiatives(i)
      setActiveId((cur) => preferInitiative ?? (cur && i.some((x) => x.id === cur) ? cur : i[0]?.id ?? null))
      return p
    } catch (e) {
      setError((e as Error).message)
      return null
    }
  }, [])

  useEffect(() => {
    load().then((p) => { if (p?.complete) setTab('work') })
  }, [load])

  const loadSample = async () => {
    setBusy(true)
    try {
      const sample = await p3.loadSample()
      await load(sample.id)
      setTab('work')
    } catch (e) { setError((e as Error).message) } finally { setBusy(false) }
  }

  const startOver = async () => {
    newWorkspace()
    setActiveId(null)
    await load()
    setTab('profile')
  }

  const caps = catalog?.capabilities
  const taskCount = catalog?.phases.reduce((n, p) => n + p.tasks.length, 0) ?? 0

  return (
    <div className="ba">
      <div className="ba-topbar card">
        <div className="ba-caps">
          <span className="ba-dot" style={{ background: caps?.llm ? 'var(--ok)' : 'var(--warn)' }} />
          <b>{caps ? (caps.llm ? `AI on · ${caps.model}` : 'AI off: template drafts only') : 'Connecting…'}</b>
          {caps && <span className="muted"> · {taskCount} BA tasks · audio {caps.audio ? 'on' : 'off'} · images {caps.images ? 'on' : 'off'} · {caps.semanticSearch ? 'semantic' : 'keyword'} search</span>}
        </div>
        <div className="ba-top-actions">
          <button className="btn sm primary" disabled={busy} onClick={loadSample}>{busy ? 'Loading…' : 'Load sample workspace'}</button>
          <button className="btn sm ghost" onClick={startOver} title="Start again with an empty private workspace">Start over</button>
        </div>
      </div>
      {error && <p className="ba-error">{error}</p>}

      <nav className="ba-tabs" role="tablist">
        <TabButton id="profile" tab={tab} setTab={setTab} n="1" label="Your profile" done={!!profile?.complete} />
        <TabButton id="docs" tab={tab} setTab={setTab} n="2" label={`Company documents${docs.length ? ` (${docs.length})` : ''}`} done={docs.length > 0} />
        <TabButton id="work" tab={tab} setTab={setTab} n="3" label="Work on tasks" done={false} disabled={!profile?.complete} />
      </nav>

      {tab === 'profile' && <ProfileTab profile={profile} onSaved={(p) => { setProfile(p) }} onNext={() => setTab('docs')} />}
      {tab === 'docs' && <DocsTab docs={docs} onChange={setDocs} onNext={() => setTab('work')} canContinue={!!profile?.complete} />}
      {tab === 'work' && catalog && profile?.complete && (
        <WorkTab catalog={catalog} profile={profile} initiatives={initiatives} activeId={activeId}
          onSelect={setActiveId} onInitiativesChange={(list, id) => { setInitiatives(list); setActiveId(id) }} />
      )}
    </div>
  )
}

function TabButton({ id, tab, setTab, n, label, done, disabled }: {
  id: Tab; tab: Tab; setTab: (t: Tab) => void; n: string; label: string; done: boolean; disabled?: boolean
}) {
  return (
    <button role="tab" aria-selected={tab === id} className={`ba-tab ${tab === id ? 'active' : ''}`} disabled={disabled}
      onClick={() => setTab(id)} title={disabled ? 'Save your profile first' : undefined}>
      <span className="ba-tab-n">{done ? '✓' : n}</span>{label}
    </button>
  )
}
