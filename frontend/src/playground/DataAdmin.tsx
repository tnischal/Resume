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
      {err && <div className="pg-error">⚠ {err}</div>}

      <div className="admin-head">
        <label>Customer
          <select value={detail.id} onChange={(e) => onSelectCustomer(Number(e.target.value))}>
            {customers.map((c) => <option key={c.id} value={c.id}>{c.name} ({c.persona}) · trust {c.trustScore}</option>)}
          </select>
        </label>
        {pastCount > 0 && <button className="link-btn small" onClick={() => setShowPast(!showPast)}>{showPast ? 'Hide' : 'Show'} {pastCount} past orders</button>}
      </div>

      {orders.length === 0 && <div className="empty small">No orders for this customer yet. Add one in the Orders table above.</div>}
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
