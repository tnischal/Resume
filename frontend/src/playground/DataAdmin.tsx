import { useEffect, useState } from 'react'
import { api } from './api'
import type { CustomerDetail, CustomerSummary, DbChange } from './types'
import { money } from './ui'

type Mutation = (label: string, changes: DbChange[], actions?: string[]) => void
type Enums = { orderStatus: string[]; paymentStatus: string[]; shipmentStatus: string[]; proofOfDelivery: string[]; refundStatus: string[] }
type Tracked = { result: unknown; dbChanges: DbChange[] }

export default function DataAdmin({ detail, customers, onMutation, onSelectCustomer }: {
  detail: CustomerDetail | null; customers: CustomerSummary[]; onMutation: Mutation; onSelectCustomer: (id: number) => void
}) {
  const [enums, setEnums] = useState<Enums | null>(null)
  const [err, setErr] = useState<string | null>(null)
  const [showPast, setShowPast] = useState(false)

  useEffect(() => { api.get<Enums>('/api/p1/admin/enums').then(setEnums).catch(() => {}) }, [])

  const run = async (label: string, p: Promise<Tracked>) => {
    setErr(null)
    try {
      const r = await p
      onMutation('Data admin: ' + label, r.dbChanges)
    } catch (e) {
      setErr((e as Error).message)
    }
  }

  if (!detail || !enums) return <div className="empty">Loading…</div>
  const orders = detail.orders.filter((o) => showPast || !o.order.item.startsWith('Past purchase'))
  const pastCount = detail.orders.length - detail.orders.filter((o) => !o.order.item.startsWith('Past purchase')).length

  return (
    <div className="admin">
      <div className="ops-intro">
        Edit the mock data, then ask the bot again. For example: set a refund to <b>FAILED</b> with error <code>REFUND_API_500</code>,
        mark a shipment <b>DELIVERED</b> with photo proof, or return an order and watch the trust score drop. Every change shows up in the DB diff.
      </div>
      {err && <div className="pg-error">⚠ {err}</div>}

      <div className="admin-head">
        <label>Customer
          <select value={detail.id} onChange={(e) => onSelectCustomer(Number(e.target.value))}>
            {customers.map((c) => <option key={c.id} value={c.id}>{c.name} ({c.persona}) · trust {c.trustScore}</option>)}
          </select>
        </label>
        {pastCount > 0 && <button className="link-btn small" onClick={() => setShowPast(!showPast)}>{showPast ? 'Hide' : 'Show'} {pastCount} past orders</button>}
      </div>

      {orders.length === 0 && <div className="empty small">No orders for this customer yet. Create one below.</div>}
      {orders.map(({ order, payments, shipments, refunds }) => (
        <div className="admin-order" key={order.id}>
          <div className="ao-head">
            <b>#{order.id}</b> {order.item} <span className="muted">· {money(order.amount)}</span>
            <Sel value={order.status} options={enums.orderStatus}
              onChange={(v) => run(`order #${order.id} → ${v}`, api.patch(`/api/p1/admin/orders/${order.id}`, { status: v }))} label="order" />
          </div>
          <div className="ao-rows">
            {payments.map((p) => (
              <div className="ao-row" key={'p' + p.id}>
                <span className="ao-kind pay">payment {p.id}</span>{money(p.amount)}
                <Sel value={p.status} options={enums.paymentStatus}
                  onChange={(v) => run(`payment ${p.id} → ${v}`, api.patch(`/api/p1/admin/payments/${p.id}`, { status: v }))} />
              </div>
            ))}
            {shipments.map((s) => (
              <div className="ao-row" key={'s' + s.id}>
                <span className="ao-kind ship">shipment {s.id}</span>{s.carrier} {s.trackingNo}
                <Sel value={s.status} options={enums.shipmentStatus}
                  onChange={(v) => run(`shipment ${s.id} → ${v}`, api.patch(`/api/p1/admin/shipments/${s.id}`, { status: v }))} />
                <Sel value={s.proofOfDelivery} options={enums.proofOfDelivery} label="proof"
                  onChange={(v) => run(`shipment ${s.id} proof → ${v}`, api.patch(`/api/p1/admin/shipments/${s.id}`, { proofOfDelivery: v }))} />
                <span className="muted small">last scan {new Date(s.lastScanAt).toLocaleDateString()}</span>
              </div>
            ))}
            {refunds.map((r) => (
              <div className="ao-row" key={'r' + r.id}>
                <span className="ao-kind ref">refund {r.id}</span>{money(r.amount)}
                <Sel value={r.status} options={enums.refundStatus}
                  onChange={(v) => run(`refund ${r.id} → ${v}`, api.patch(`/api/p1/admin/refunds/${r.id}`, { status: v, errorCode: r.errorCode }))} />
                <input className="mini" defaultValue={r.errorCode ?? ''} placeholder="errorCode"
                  onBlur={(e) => e.target.value !== (r.errorCode ?? '') && run(`refund ${r.id} errorCode`, api.patch(`/api/p1/admin/refunds/${r.id}`, { status: r.status, errorCode: e.target.value }))} />
              </div>
            ))}
          </div>
          <div className="ao-actions">
            <button className="btn sm ghost" onClick={() => run(`duplicate charge on #${order.id}`, api.post('/api/p1/admin/payments', { orderId: order.id, amount: order.amount }))}>+ Duplicate charge</button>
            <button className="btn sm ghost" onClick={() => run(`refund on #${order.id}`, api.post('/api/p1/admin/refunds', { orderId: order.id, amount: order.amount, status: 'PROCESSING', reason: 'Created in playground' }))}>+ Refund</button>
          </div>
        </div>
      ))}

      <div className="admin-forms">
        <NewOrderForm customerId={detail.id} enums={enums} run={run} />
        <div>
          <NewCustomerForm run={run} />
          <TrustOverrideForm customerId={detail.id} score={detail.trustScore} run={run} />
        </div>
      </div>
    </div>
  )
}

function Sel({ value, options, onChange, label }: { value: string; options: string[]; onChange: (v: string) => void; label?: string }) {
  return (
    <select className="sel" value={value} onChange={(e) => onChange(e.target.value)} aria-label={label}>
      {options.map((o) => <option key={o} value={o}>{o}</option>)}
    </select>
  )
}

function NewOrderForm({ customerId, enums, run }: { customerId: number; enums: Enums; run: (l: string, p: Promise<Tracked>) => void }) {
  const [f, setF] = useState({ item: 'Wireless earbuds', amount: '79.99', orderStatus: 'DELIVERED', paymentStatus: 'CAPTURED', shipmentStatus: 'DELIVERED', proofOfDelivery: 'PHOTO', daysAgo: '5' })
  const set = (k: keyof typeof f) => (e: React.ChangeEvent<HTMLInputElement | HTMLSelectElement>) => setF({ ...f, [k]: e.target.value })
  return (
    <form className="card form" onSubmit={(e) => {
      e.preventDefault()
      run(`new order "${f.item}"`, api.post('/api/p1/admin/orders', { customerId, item: f.item, amount: Number(f.amount), orderStatus: f.orderStatus, paymentStatus: f.paymentStatus || null, shipmentStatus: f.shipmentStatus || null, proofOfDelivery: f.proofOfDelivery, daysAgo: Number(f.daysAgo) }))
    }}>
      <h4>Create order (+ payment + shipment)</h4>
      <div className="form-grid">
        <label>Item<input value={f.item} onChange={set('item')} maxLength={80} required /></label>
        <label>Amount ($)<input type="number" step="0.01" min="0.01" value={f.amount} onChange={set('amount')} required /></label>
        <label>Order status<select value={f.orderStatus} onChange={set('orderStatus')}>{enums.orderStatus.map((o) => <option key={o}>{o}</option>)}</select></label>
        <label>Payment<select value={f.paymentStatus} onChange={set('paymentStatus')}><option value="">none</option>{enums.paymentStatus.map((o) => <option key={o}>{o}</option>)}</select></label>
        <label>Shipment<select value={f.shipmentStatus} onChange={set('shipmentStatus')}><option value="">none</option>{enums.shipmentStatus.map((o) => <option key={o}>{o}</option>)}</select></label>
        <label>Proof of delivery<select value={f.proofOfDelivery} onChange={set('proofOfDelivery')}>{enums.proofOfDelivery.map((o) => <option key={o}>{o}</option>)}</select></label>
        <label>Ordered (days ago)<input type="number" min="0" max="400" value={f.daysAgo} onChange={set('daysAgo')} /></label>
      </div>
      <button className="btn sm primary" type="submit">Create order</button>
    </form>
  )
}

function NewCustomerForm({ run }: { run: (l: string, p: Promise<Tracked>) => void }) {
  const [name, setName] = useState('')
  const [age, setAge] = useState('1')
  return (
    <form className="card form" onSubmit={(e) => {
      e.preventDefault()
      if (!name.trim()) return
      run(`new customer ${name}`, api.post('/api/p1/admin/customers', { name: name.trim(), accountAgeDays: Number(age) }))
      setName('')
    }}>
      <h4>Create your own customer</h4>
      <div className="form-grid">
        <label>Name<input value={name} onChange={(e) => setName(e.target.value)} maxLength={60} placeholder="e.g. Interviewer Ian" /></label>
        <label>Account age (days)<input type="number" min="0" max="3650" value={age} onChange={(e) => setAge(e.target.value)} /></label>
      </div>
      <button className="btn sm" type="submit">Create (starts at trust 60)</button>
    </form>
  )
}

function TrustOverrideForm({ customerId, score, run }: { customerId: number; score: number; run: (l: string, p: Promise<Tracked>) => void }) {
  const [s, setS] = useState(String(score))
  const [note, setNote] = useState('')
  useEffect(() => setS(String(score)), [score, customerId])
  return (
    <form className="card form" onSubmit={(e) => {
      e.preventDefault()
      run('trust override', api.post(`/api/p1/admin/customers/${customerId}/trust-override`, { score: Number(s), note: note || 'Help Desk override' }))
      setNote('')
    }}>
      <h4>Help Desk trust override (audited)</h4>
      <div className="form-grid">
        <label>New score<input type="number" min="0" max="100" value={s} onChange={(e) => setS(e.target.value)} /></label>
        <label>Reason<input value={note} onChange={(e) => setNote(e.target.value)} maxLength={200} placeholder="Verified with customer" /></label>
      </div>
      <button className="btn sm" type="submit">Override</button>
    </form>
  )
}
