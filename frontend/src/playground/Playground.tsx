import { useCallback, useEffect, useRef, useState } from 'react'
import { api, streamChat } from './api'
import type {
  AgentResult, ChatMessage, CustomerDetail, CustomerSummary, DiffSource, Notification, Scenario, Ticket, TraceEvent,
} from './types'
import ChatPanel from './ChatPanel'
import DataAdmin from './DataAdmin'
import { FraudView, HelpDeskView, ManagerView } from './OpsViews'
import TracePanel from './TracePanel'
import { tierColor } from './ui'

type Tab = 'chat' | 'admin' | 'helpdesk' | 'manager' | 'fraud'
type Dashboard = { openByQueue: Record<string, number>; byStatus: Record<string, number>; criticalOpen: number; totalTickets: number; flaggedCustomers: { id: number; name: string; trustScore: number }[] }
type Meta = { llmEnabled: boolean; llmModel: string }

const newConv = () => 'conv-' + Math.random().toString(36).slice(2, 10)

export default function Playground() {
  const [customers, setCustomers] = useState<CustomerSummary[]>([])
  const [selectedId, setSelectedId] = useState<number | null>(null)
  const [conv, setConv] = useState<Record<number, string>>({})
  const [tab, setTab] = useState<Tab>('chat')
  const [trace, setTrace] = useState<TraceEvent[]>([])
  const [running, setRunning] = useState(false)
  const [result, setResult] = useState<AgentResult | null>(null)
  const [diff, setDiff] = useState<DiffSource | null>(null)
  const [tickets, setTickets] = useState<Ticket[]>([])
  const [notifications, setNotifications] = useState<Notification[]>([])
  const [dashboard, setDashboard] = useState<Dashboard | null>(null)
  const [detail, setDetail] = useState<CustomerDetail | null>(null)
  const [messages, setMessages] = useState<ChatMessage[]>([])
  const [scenarios, setScenarios] = useState<Scenario[]>([])
  const [meta, setMeta] = useState<Meta | null>(null)
  const [error, setError] = useState<string | null>(null)
  const [pending, setPending] = useState<string | null>(null)
  const [activeScenario, setActiveScenario] = useState<Scenario | null>(null)
  const runningRef = useRef(false)

  const convId = selectedId != null ? conv[selectedId] : undefined

  const refresh = useCallback(async () => {
    try {
      const [cs, ts, ns, db] = await Promise.all([
        api.get<CustomerSummary[]>('/api/p1/admin/customers'),
        api.get<Ticket[]>('/api/p1/tickets'),
        api.get<Notification[]>('/api/p1/notifications'),
        api.get<Dashboard>('/api/p1/dashboard'),
      ])
      setCustomers(cs)
      setTickets(ts)
      setNotifications(ns)
      setDashboard(db)
      setSelectedId((cur) => cur ?? cs[0]?.id ?? null)
      setError(null)
    } catch (e) {
      setError('Backend not reachable. Start the Spring Boot app on port 8080. (' + (e as Error).message + ')')
    }
  }, [])

  const refreshCustomer = useCallback(async () => {
    if (selectedId == null) return
    try {
      setDetail(await api.get<CustomerDetail>(`/api/p1/admin/customers/${selectedId}`))
      if (convId) setMessages(await api.get<ChatMessage[]>(`/api/p1/conversations/${convId}/messages`))
      else setMessages([])
    } catch { /* customer removed by reset */ }
  }, [selectedId, convId])

  useEffect(() => {
    refresh()
    api.get<Scenario[]>('/api/p1/scenarios').then(setScenarios).catch(() => {})
    api.get<Meta>('/api/p1/meta').then(setMeta).catch(() => {})
  }, [refresh])

  useEffect(() => { refreshCustomer() }, [refreshCustomer])

  // Poll so Help Desk approvals show up in the customer chat, and new tickets appear in the queues.
  useEffect(() => {
    const t = setInterval(() => {
      if (document.hidden || runningRef.current) return
      refresh()
      refreshCustomer()
    }, 4000)
    return () => clearInterval(t)
  }, [refresh, refreshCustomer])

  const send = useCallback(async (customerId: number, conversationId: string, message: string) => {
    runningRef.current = true
    setRunning(true)
    setTrace([])
    setResult(null)
    setPending(message)
    setError(null)
    try {
      const r = await streamChat({ customerId, conversationId, message }, {
        onStep: (e) => setTrace((prev) => [...prev, e]),
      })
      setResult(r)
      setDiff({ label: 'Chat message → agent pipeline', changes: r.dbChanges })
    } catch (e) {
      setError((e as Error).message)
    } finally {
      setPending(null)
      runningRef.current = false
      setRunning(false)
      await refresh()
      const [d, m] = await Promise.all([
        api.get<CustomerDetail>(`/api/p1/admin/customers/${customerId}`),
        api.get<ChatMessage[]>(`/api/p1/conversations/${conversationId}/messages`),
      ])
      setDetail(d)
      setMessages(m)
    }
  }, [refresh])

  const sendFromChat = (message: string) => {
    if (selectedId == null || running) return
    let c = conv[selectedId]
    if (!c) {
      c = newConv()
      setConv((prev) => ({ ...prev, [selectedId]: c }))
    }
    send(selectedId, c, message)
  }

  const runScenario = async (s: Scenario) => {
    if (running) return
    const cust = customers.find((c) => c.persona === s.persona)
    if (!cust) return
    const c = newConv()
    setSelectedId(cust.id)
    setConv((prev) => ({ ...prev, [cust.id]: c }))
    setMessages([])
    setTab('chat')
    setActiveScenario(s)
    for (const m of s.messages) {
      await send(cust.id, c, m)
    }
  }

  const resetSandbox = async () => {
    if (running) return
    await api.post('/api/p1/admin/sandbox/reset')
    setConv({})
    setTrace([])
    setResult(null)
    setDiff(null)
    setMessages([])
    setActiveScenario(null)
    setSelectedId(null)
    await refresh()
  }

  const newConversation = () => {
    if (selectedId == null) return
    setConv((prev) => ({ ...prev, [selectedId]: newConv() }))
    setMessages([])
  }

  const onMutation = (label: string, changes: DiffSource['changes'], actions?: string[]) => {
    setDiff({ label, changes, actions })
    refresh()
    refreshCustomer()
  }

  const openCount = (queues: string[]) => tickets.filter((t) => t.status === 'OPEN' && queues.includes(t.queue)).length
  const selected = customers.find((c) => c.id === selectedId) ?? null

  const tabs: { id: Tab; label: string; badge?: number; color?: string }[] = [
    { id: 'chat', label: '🧑 Customer chat' },
    { id: 'admin', label: '🛠 Data admin' },
    { id: 'helpdesk', label: '🎧 Help desk', badge: openCount(['HELP_DESK', 'WAREHOUSE']), color: 'var(--warn)' },
    { id: 'manager', label: '👔 Manager & Eng', badge: openCount(['ENGINEERING']), color: 'var(--error)' },
    { id: 'fraud', label: '🛡 Fraud', badge: openCount(['FRAUD']), color: 'var(--llm)' },
  ]

  return (
    <div className="pg">
      <div className="pg-top">
        <div className="pg-personas">
          {customers.map((c) => (
            <button key={c.id} className={'persona' + (c.id === selectedId ? ' active' : '')}
              onClick={() => { setSelectedId(c.id); setActiveScenario(null) }} title={c.personaHint}>
              <span className="persona-score" style={{ color: tierColor(c.trustTier), borderColor: tierColor(c.trustTier) }}>{c.trustScore}</span>
              <span className="persona-text">
                <b>{c.persona}</b>
                <small>{c.name}{c.vip ? ' · VIP' : ''}{c.flagged ? ' · 🚩' : ''}</small>
              </span>
            </button>
          ))}
        </div>
        <div className="pg-top-actions">
          <span className={'llm-badge' + (meta?.llmEnabled ? ' on' : '')} title="Set ANTHROPIC_API_KEY on the server to enable Claude">
            {meta ? (meta.llmEnabled ? `LLM: ${meta.llmModel}` : 'LLM off · rule-based mode') : '…'}
          </span>
          <button className="btn sm" onClick={resetSandbox} disabled={running}>↺ Reset sandbox</button>
        </div>
      </div>

      <div className="pg-scenarios">
        {(['support', 'fraud', 'engineering'] as const).map((cat) => (
          <div className="scn-group" key={cat}>
            <span className={'scn-label ' + cat}>{cat === 'support' ? 'Support' : cat === 'fraud' ? 'Fraud & abuse' : 'Software bugs'}</span>
            {scenarios.filter((s) => s.category === cat).map((s) => (
              <button key={s.key} className={'scn ' + cat + (activeScenario?.key === s.key ? ' active' : '')} disabled={running}
                onClick={() => runScenario(s)} title={s.expect}>
                {s.title}
              </button>
            ))}
          </div>
        ))}
      </div>
      {activeScenario && (
        <div className="scn-expect"><b>Watch for:</b> {activeScenario.expect}</div>
      )}
      {error && <div className="pg-error">⚠ {error}</div>}

      <div className="pg-grid">
        <div className="pg-left">
          <div className="pg-tabs">
            {tabs.map((t) => (
              <button key={t.id} className={'pg-tab' + (tab === t.id ? ' active' : '')} onClick={() => setTab(t.id)}>
                {t.label}
                {!!t.badge && <span className="badge" style={{ background: t.color }}>{t.badge}</span>}
              </button>
            ))}
          </div>
          <div className="pg-panel">
            {tab === 'chat' && (
              <ChatPanel customer={selected} detail={detail} messages={messages} pending={pending} running={running}
                onSend={sendFromChat} onNewConversation={newConversation} lastResult={result} />
            )}
            {tab === 'admin' && <DataAdmin detail={detail} customers={customers} onMutation={onMutation}
              onSelectCustomer={(id) => setSelectedId(id)} />}
            {tab === 'helpdesk' && <HelpDeskView tickets={tickets} customers={customers} onMutation={onMutation} />}
            {tab === 'manager' && <ManagerView tickets={tickets} customers={customers} notifications={notifications} dashboard={dashboard} onMutation={onMutation} />}
            {tab === 'fraud' && <FraudView tickets={tickets} customers={customers} notifications={notifications} dashboard={dashboard} onMutation={onMutation} />}
          </div>
        </div>
        <TracePanel trace={trace} running={running} result={result} diff={diff} />
      </div>
    </div>
  )
}
