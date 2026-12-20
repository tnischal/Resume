import { useCallback, useEffect, useRef, useState } from 'react'
import { api, streamChat } from './api'
import type {
  AgentResult, ChatMessage, CustomerDetail, CustomerSummary, DiffSource, Notification, Scenario, Ticket, TraceEvent,
} from './types'
import ChatPanel from './ChatPanel'
import DataAdmin from './DataAdmin'
import { FraudView, HelpDeskView, ManagerView } from './OpsViews'
import TracePanel from './TracePanel'
import { DATA_CHANGED, announceDataChanged } from './DataTables'

type Dashboard = { openByQueue: Record<string, number>; byStatus: Record<string, number>; criticalOpen: number; totalTickets: number; flaggedCustomers: { id: number; name: string; trustScore: number }[] }
type Meta = { llmEnabled: boolean; llmModel: string }

const newConv = () => 'conv-' + Math.random().toString(36).slice(2, 10)

export default function Playground() {
  const [customers, setCustomers] = useState<CustomerSummary[]>([])
  const [selectedId, setSelectedId] = useState<number | null>(null)
  const [conv, setConv] = useState<Record<number, string>>({})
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

  // Rows added in the "Playground data" tables show up here too.
  useEffect(() => {
    const onChange = () => { refresh(); refreshCustomer() }
    window.addEventListener(DATA_CHANGED, onChange)
    return () => window.removeEventListener(DATA_CHANGED, onChange)
  }, [refresh, refreshCustomer])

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
      announceDataChanged()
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
    announceDataChanged()
  }

  const newConversation = () => {
    if (selectedId == null) return
    setConv((prev) => ({ ...prev, [selectedId]: newConv() }))
    setMessages([])
  }

  const onMutation = (label: string, changes: DiffSource['changes'], actions?: string[]) => {
    setDiff({ label, changes, actions })
    announceDataChanged()
  }

  const openCount = (queues: string[]) => tickets.filter((t) => t.status === 'OPEN' && queues.includes(t.queue)).length

  return (
    <div className="pg">
      <div className="pg-bar">
        <span className={'llm-badge' + (meta?.llmEnabled ? ' on' : '')} title="Set OPENAI_API_KEY on the server to enable the LLM">
          {meta ? (meta.llmEnabled ? `LLM: ${meta.llmModel}` : 'LLM off (no API key) · rule-based replies') : '…'}
        </span>
        <button className="btn sm" onClick={resetSandbox} disabled={running}>↺ Reset sandbox</button>
      </div>
      {error && <div className="pg-error">⚠ {error}</div>}

      <div className="pg-main">
        <div className="pg-col">
          <section className="pg-card chat-card">
            <header className="pg-card-head"><h3>🧑 Customer</h3><span className="muted small">chat with the AI support agent</span></header>
            <ChatPanel customers={customers} selectedId={selectedId}
              onSelect={(id) => { setSelectedId(id); setActiveScenario(null) }}
              messages={messages} pending={pending} running={running}
              onSend={sendFromChat} onNewConversation={newConversation}
              scenarios={scenarios} activeScenario={activeScenario} onScenario={runScenario} />
          </section>
          <section className="pg-card hd-card">
            <header className="pg-card-head">
              <h3>🎧 Help Desk</h3>
              <span className="muted small">human in the loop</span>
              {openCount(['HELP_DESK', 'WAREHOUSE']) > 0 && <span className="badge" style={{ background: 'var(--warn)' }}>{openCount(['HELP_DESK', 'WAREHOUSE'])} open</span>}
            </header>
            <div className="pg-card-body"><HelpDeskView tickets={tickets} customers={customers} onMutation={onMutation} /></div>
          </section>
        </div>
        <TracePanel trace={trace} running={running} result={result} diff={diff} />
      </div>

      <div className="pg-bottom">
        <section className="pg-card">
          <header className="pg-card-head"><h3>🛠 Data admin</h3><span className="muted small">change statuses, then ask again</span></header>
          <div className="pg-card-body">
            <DataAdmin detail={detail} customers={customers} onMutation={onMutation} onSelectCustomer={(id) => setSelectedId(id)} />
          </div>
        </section>
        <section className="pg-card">
          <header className="pg-card-head">
            <h3>👔 Manager & Eng</h3>
            {openCount(['ENGINEERING']) > 0 && <span className="badge" style={{ background: 'var(--error)' }}>{openCount(['ENGINEERING'])}</span>}
          </header>
          <div className="pg-card-body"><ManagerView tickets={tickets} customers={customers} notifications={notifications} dashboard={dashboard} onMutation={onMutation} /></div>
        </section>
        <section className="pg-card">
          <header className="pg-card-head">
            <h3>🛡 Fraud</h3>
            {openCount(['FRAUD']) > 0 && <span className="badge" style={{ background: 'var(--llm)' }}>{openCount(['FRAUD'])} open</span>}
          </header>
          <div className="pg-card-body"><FraudView tickets={tickets} customers={customers} notifications={notifications} dashboard={dashboard} onMutation={onMutation} /></div>
        </section>
      </div>
    </div>
  )
}
