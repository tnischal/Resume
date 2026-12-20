import { useState } from 'react'
import { api } from './api'
import type { CustomerSummary, DbChange, Notification, Ticket } from './types'
import { money, priorityColor, queueColor, timeAgo, tierColor, tierOf } from './ui'

type Mutation = (label: string, changes: DbChange[], actions?: string[]) => void
type Dashboard = { openByQueue: Record<string, number>; byStatus: Record<string, number>; criticalOpen: number; totalTickets: number; flaggedCustomers: { id: number; name: string; trustScore: number }[] } | null

type HitlResult = { actions: string[]; dbChanges: DbChange[] }

function TicketCard({ t, customers, onMutation, approveLabel = 'Approve & send', rejectLabel = 'Reject' }: {
  t: Ticket; customers: CustomerSummary[]; onMutation: Mutation; approveLabel?: string; rejectLabel?: string
}) {
  const [reply, setReply] = useState(t.suggestedReply ?? '')
  const [busy, setBusy] = useState(false)
  const [err, setErr] = useState<string | null>(null)
  const cust = customers.find((c) => c.id === t.customerId)
  const open = t.status === 'OPEN'

  const act = async (kind: 'approve' | 'reject') => {
    setBusy(true)
    setErr(null)
    try {
      const r = await api.post<HitlResult>(`/api/p1/tickets/${t.id}/${kind}`, { reply, note: kind === 'reject' ? 'Rejected in playground' : undefined })
      onMutation(`Help desk: ${kind} T-${t.id}`, r.dbChanges, r.actions)
    } catch (e) {
      setErr((e as Error).message)
    } finally {
      setBusy(false)
    }
  }

  return (
    <div className={'ticket' + (open ? '' : ' closed')}>
      <div className="ticket-head">
        <span className="tid">T-{t.id}</span>
        <span className="pill" style={{ color: queueColor(t.queue), borderColor: queueColor(t.queue) }}>{t.queue.replace('_', ' ')}</span>
        <span className="pill" style={{ color: priorityColor(t.priority), borderColor: priorityColor(t.priority) }}>{t.priority}</span>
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
          <label className="field-label">Reply to customer (AI draft, edit before sending)</label>
          <textarea value={reply} onChange={(e) => setReply(e.target.value)} rows={3} />
          <div className="ticket-actions">
            <button className="btn sm primary" disabled={busy} onClick={() => act('approve')}>✓ {approveLabel}</button>
            <button className="btn sm" disabled={busy} onClick={() => act('reject')}>✕ {rejectLabel}</button>
            {err && <span className="err">{err}</span>}
          </div>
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
        Approving runs the suggested action (e.g. releases the refund) and posts your reply into the customer's chat.
      </div>
      <TicketList tickets={tickets.filter((t) => t.queue === 'HELP_DESK' || t.queue === 'WAREHOUSE')} customers={customers}
        onMutation={onMutation} empty="Queue is empty. Try the Stuck refund, Lost package or Story changes scenarios." />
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
      <div className="ops-intro">When the data shows a <b>software problem</b> (refund API error, duplicate capture, services disagreeing on status) the agent files a bug and alerts the manager instead of sending the customer around in circles.</div>
      <TicketList tickets={tickets.filter((t) => t.queue === 'ENGINEERING')} customers={customers} onMutation={onMutation}
        approveLabel="Fixed: run action & notify customer" rejectLabel="Not a bug"
        empty="No bugs reported. Try the Refund API failure, Double charge or Status mismatch scenarios." />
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
        empty="No suspicious activity. Try the $1,000 refund, never arrived or injection scenarios." />
      <h4 className="ops-h">Fraud alerts</h4>
      <Notifications items={notifications} audiences={['FRAUD']} />
    </div>
  )
}
