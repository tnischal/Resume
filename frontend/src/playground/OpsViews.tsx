import { useCallback, useEffect, useRef, useState } from 'react'
import { api } from './api'
import type { ChatMessage, CustomerSummary, DbChange, Notification, Ticket } from './types'
import { money, priorityColor, queueColor, timeAgo, tierColor, tierOf } from './ui'

type Mutation = (label: string, changes: DbChange[], actions?: string[]) => void
type Dashboard = { openByQueue: Record<string, number>; byStatus: Record<string, number>; criticalOpen: number; totalTickets: number; flaggedCustomers: { id: number; name: string; trustScore: number }[] } | null

type HitlResult = { actions: string[]; dbChanges: DbChange[] }

type Mode = 'chat' | 'approve' | 'reject'

/** Live transcript of the ticket's conversation, so the Help Desk sees what the customer says. */
function Transcript({ conversationId, refreshKey }: { conversationId: string; refreshKey: number }) {
  const [msgs, setMsgs] = useState<ChatMessage[]>([])
  const boxRef = useRef<HTMLDivElement>(null)
  const load = useCallback(() => {
    api.get<ChatMessage[]>(`/api/p1/conversations/${conversationId}/messages`).then(setMsgs).catch(() => {})
  }, [conversationId])
  useEffect(() => { load() }, [load, refreshKey])
  useEffect(() => {
    const t = setInterval(() => { if (!document.hidden) load() }, 4000)
    return () => clearInterval(t)
  }, [load])
  useEffect(() => { boxRef.current?.scrollTo({ top: boxRef.current.scrollHeight }) }, [msgs.length])
  if (!msgs.length) return null
  return (
    <div className="hd-transcript" ref={boxRef}>
      {msgs.map((m) => (
        <div key={m.id} className={'hd-line ' + m.role.toLowerCase()}>
          <b>{m.role === 'CUSTOMER' ? 'Customer' : m.role === 'BOT' ? 'AI bot' : 'You'}</b>
          <span>{m.text}</span>
        </div>
      ))}
    </div>
  )
}

function TicketCard({ t, customers, onMutation, approveLabel = 'Accept & send', rejectLabel = 'Reject' }: {
  t: Ticket; customers: CustomerSummary[]; onMutation: Mutation; approveLabel?: string; rejectLabel?: string
}) {
  // "Continue chatting" is the default: talk to the customer, verify, then accept or reject later.
  const canChat = !!t.conversationId
  const [mode, setMode] = useState<Mode>(canChat ? 'chat' : 'approve')
  const [chatText, setChatText] = useState('')
  const [reply, setReply] = useState(t.suggestedReply ?? '')
  const [busy, setBusy] = useState(false)
  const [err, setErr] = useState<string | null>(null)
  const [sent, setSent] = useState(0)
  const cust = customers.find((c) => c.id === t.customerId)
  const open = t.status === 'OPEN'

  const post = async (kind: 'approve' | 'reject' | 'message', body: object, label: string) => {
    setBusy(true)
    setErr(null)
    try {
      const r = await api.post<HitlResult>(`/api/p1/tickets/${t.id}/${kind}`, body)
      onMutation(label, r.dbChanges, r.actions)
      return true
    } catch (e) {
      setErr((e as Error).message)
      return false
    } finally {
      setBusy(false)
    }
  }

  const sendChat = async () => {
    if (!chatText.trim()) return
    if (await post('message', { reply: chatText.trim() }, `Help desk: message on T-${t.id}`)) {
      setChatText('')
      setSent((n) => n + 1)
    }
  }

  return (
    <div className={'ticket' + (open ? '' : ' closed')}>
      <div className="ticket-head">
        <span className="tid">T-{t.id}</span>
        <span className="pill" style={{ color: queueColor(t.queue), borderColor: queueColor(t.queue) }}>{t.queue.replace('_', ' ')}</span>
        <span className="pill" style={{ color: priorityColor(t.priority), borderColor: priorityColor(t.priority) }}>{t.priority}</span>
        {open && t.liveChat && <span className="pill live-pill">● LIVE CHAT · AI paused</span>}
        {!open && <span className="pill muted">{t.status}</span>}
        <span className="tago">{timeAgo(t.createdAt)}</span>
      </div>
      <div className="ticket-summary">{t.summary}</div>
      <div className="ticket-grid">
        <div><i>AI root cause</i><span>{t.rootCause}</span></div>
        <div><i>Suggested action</i><span className="mono">{t.suggestedAction ?? 'NONE'}{t.amount != null ? ` · ${money(t.amount)}` : ''}</span></div>
        <div><i>Customer</i><span>{cust?.name ?? '#' + t.customerId}{t.orderId ? ` · order #${t.orderId}` : ''}</span></div>
        <div><i>Trust at ticket time</i><span style={{ color: t.trustScore != null ? tierColor(tierOf(t.trustScore)) : undefined }}>{t.trustScore ?? '—'}</span></div>
      </div>
      {t.riskScore != null && (
        <div className="risk-box">
          <div className="risk-head">Risk score <b style={{ color: t.riskScore >= 70 ? 'var(--error)' : t.riskScore >= 45 ? 'var(--orange)' : 'var(--warn)' }}>{t.riskScore}</b>/100</div>
          <div className="risk-bar"><span style={{ width: `${t.riskScore}%` }} /></div>
          {t.riskBreakdown && <pre className="risk-lines">{t.riskBreakdown}</pre>}
        </div>
      )}
      {open ? (
        <>
          <div className="hd-modes" role="tablist">
            {canChat && (
              <button role="tab" aria-selected={mode === 'chat'} className={mode === 'chat' ? 'active chat' : ''} onClick={() => setMode('chat')}>💬 Continue chatting</button>
            )}
            <button role="tab" aria-selected={mode === 'approve'} className={mode === 'approve' ? 'active approve' : ''} onClick={() => setMode('approve')}>✓ {approveLabel}</button>
            <button role="tab" aria-selected={mode === 'reject'} className={mode === 'reject' ? 'active reject' : ''} onClick={() => setMode('reject')}>✕ {rejectLabel}</button>
          </div>

          {mode === 'chat' && (
            <>
              <Transcript conversationId={t.conversationId} refreshKey={sent} />
              <div className="hd-hint">
                Ask questions, request photos or verify details. The ticket stays open and the AI stops replying to
                this customer while you chat. Accept or reject when you're ready.
              </div>
              <form className="hd-chat" onSubmit={(e) => { e.preventDefault(); sendChat() }}>
                <input value={chatText} onChange={(e) => setChatText(e.target.value)} maxLength={2000}
                  placeholder={`Message ${cust?.name.split(' ')[0] ?? 'customer'}…`} disabled={busy} />
                <button className="btn sm primary" type="submit" disabled={busy || !chatText.trim()}>Send</button>
              </form>
              <div className="ticket-actions">
                {t.suggestedReply && <button className="link-btn small" type="button" onClick={() => setChatText(t.suggestedReply)}>Use AI draft</button>}
                {err && <span className="err">{err}</span>}
              </div>
            </>
          )}

          {mode === 'approve' && (
            <>
              <label className="field-label">Final reply to customer (AI draft, edit before sending)</label>
              <textarea value={reply} onChange={(e) => setReply(e.target.value)} rows={3} />
              <div className="ticket-actions">
                <button className="btn sm primary" disabled={busy}
                  onClick={() => post('approve', { reply }, `Help desk: accept T-${t.id}`)}>✓ {approveLabel}</button>
                <span className="muted small">Runs <span className="mono">{t.suggestedAction ?? 'NONE'}</span> and closes the ticket</span>
                {err && <span className="err">{err}</span>}
              </div>
            </>
          )}

          {mode === 'reject' && (
            <>
              <label className="field-label">Final reply to customer (optional)</label>
              <textarea value={reply} onChange={(e) => setReply(e.target.value)} rows={3} />
              <div className="ticket-actions">
                <button className="btn sm" disabled={busy}
                  onClick={() => post('reject', { reply, note: 'Rejected in playground' }, `Help desk: reject T-${t.id}`)}>✕ {rejectLabel}</button>
                <span className="muted small">No action runs; the ticket closes</span>
                {err && <span className="err">{err}</span>}
              </div>
            </>
          )}
        </>
      ) : (
        t.resolutionNote && <div className="muted small">Resolution: {t.resolutionNote}</div>
      )}
    </div>
  )
}

function TicketList({ tickets, customers, onMutation, empty, approveLabel, rejectLabel }: {
  tickets: Ticket[]; customers: CustomerSummary[]; onMutation: Mutation; empty: string; approveLabel?: string; rejectLabel?: string
}) {
  const [showClosed, setShowClosed] = useState(false)
  const open = tickets.filter((t) => t.status === 'OPEN')
  const closed = tickets.filter((t) => t.status !== 'OPEN')
  return (
    <>
      {open.length === 0 && <div className="empty">{empty}</div>}
      {open.map((t) => <TicketCard key={t.id} t={t} customers={customers} onMutation={onMutation} approveLabel={approveLabel} rejectLabel={rejectLabel} />)}
      {closed.length > 0 && (
        <button className="link-btn small" onClick={() => setShowClosed(!showClosed)}>{showClosed ? 'Hide' : 'Show'} {closed.length} resolved</button>
      )}
      {showClosed && closed.map((t) => <TicketCard key={t.id} t={t} customers={customers} onMutation={onMutation} />)}
    </>
  )
}

function Notifications({ items, audiences }: { items: Notification[]; audiences: Notification['audience'][] }) {
  const list = items.filter((n) => audiences.includes(n.audience))
  if (!list.length) return <div className="empty small">No notifications yet.</div>
  return (
    <div className="notifs">
      {list.slice(0, 12).map((n) => (
        <div key={n.id} className="notif">
          <span className="ndot" style={{ background: priorityColor(n.priority) }} />
          <div>
            <div className="ntitle">{n.title}</div>
            <div className="nbody">{n.body}</div>
            <div className="nmeta">{n.audience} · via {n.channel} · {timeAgo(n.createdAt)}{n.ticketId ? ` · T-${n.ticketId}` : ''}</div>
          </div>
        </div>
      ))}
    </div>
  )
}

export function HelpDeskView({ tickets, customers, onMutation }: { tickets: Ticket[]; customers: CustomerSummary[]; onMutation: Mutation }) {
  return (
    <div className="ops">
      <div className="ops-intro">
        <b>Human in the loop.</b> The AI opened these tickets with a summary, root cause, risk breakdown and a draft reply.
        Start with <b>Continue chatting</b> to talk to the customer and verify; the AI pauses while you do. Then <b>Accept</b> (runs the suggested action, e.g. releases the refund) or <b>Reject</b>.
      </div>
      <TicketList tickets={tickets.filter((t) => t.queue === 'HELP_DESK' || t.queue === 'WAREHOUSE')} customers={customers}
        onMutation={onMutation} empty="Queue is empty. Try the “Story changes across turns” or “Prompt injection” chips in the chat." />
    </div>
  )
}

export function ManagerView({ tickets, customers, notifications, dashboard, onMutation }: {
  tickets: Ticket[]; customers: CustomerSummary[]; notifications: Notification[]; dashboard: Dashboard; onMutation: Mutation
}) {
  return (
    <div className="ops">
      <div className="kpis">
        <div className="kpi"><b>{dashboard?.totalTickets ?? 0}</b><span>tickets total</span></div>
        <div className="kpi"><b style={{ color: 'var(--error)' }}>{dashboard?.criticalOpen ?? 0}</b><span>critical open</span></div>
        {['HELP_DESK', 'WAREHOUSE', 'ENGINEERING', 'FRAUD'].map((q) => (
          <div className="kpi" key={q}><b style={{ color: queueColor(q) }}>{dashboard?.openByQueue?.[q] ?? 0}</b><span>{q.toLowerCase().replace('_', ' ')} open</span></div>
        ))}
      </div>
      <h4 className="ops-h">Notifications (manager, on-call engineering, warehouse)</h4>
      <Notifications items={notifications} audiences={['MANAGER', 'ENGINEERING', 'WAREHOUSE']} />
      <h4 className="ops-h">Engineering bug tickets</h4>
      <div className="ops-intro">When the data shows a <b>software problem</b> (refund API error, duplicate capture, services disagreeing on status) the agent files a bug and alerts the manager. This flow is coming in a later version; for now the playground focuses on refunds and fraud.</div>
      <TicketList tickets={tickets.filter((t) => t.queue === 'ENGINEERING')} customers={customers} onMutation={onMutation}
        approveLabel="Fixed: run action & notify customer" rejectLabel="Not a bug"
        empty="No bugs reported." />
    </div>
  )
}

export function FraudView({ tickets, customers, notifications, dashboard, onMutation }: {
  tickets: Ticket[]; customers: CustomerSummary[]; notifications: Notification[]; dashboard: Dashboard; onMutation: Mutation
}) {
  return (
    <div className="ops">
      <div className="ops-intro">
        <b>Trust & Safety.</b> High-risk refund attempts land here with the full risk breakdown. <i>Confirm fraud</i> applies −20 trust and keeps the
        account flagged; <i>Clear</i> unflags the customer and hands the case back to Help Desk.
      </div>
      {dashboard && dashboard.flaggedCustomers.length > 0 && (
        <div className="flagged">
          <span className="muted small">Flagged accounts:</span>
          {dashboard.flaggedCustomers.map((c) => (
            <span key={c.id} className="chip" style={{ borderColor: 'var(--error)' }}>🚩 {c.name} · trust {c.trustScore}</span>
          ))}
        </div>
      )}
      <TicketList tickets={tickets.filter((t) => t.queue === 'FRAUD')} customers={customers} onMutation={onMutation}
        approveLabel="Confirm fraud" rejectLabel="Clear (not fraud)"
        empty="No suspicious activity. Try the “$1,000 refund, no purchase” or “Never arrived” chips in the chat." />
      <h4 className="ops-h">Fraud alerts</h4>
      <Notifications items={notifications} audiences={['FRAUD']} />
    </div>
  )
}
