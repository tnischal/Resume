import { useCallback, useEffect, useState } from 'react'
import { api } from './api'
import type { CustomerSummary, Order, Payment, Refund, Shipment } from './types'
import { money, tierColor } from './ui'

type Tables = { customers: CustomerSummary[]; orders: Order[]; payments: Payment[]; shipments: Shipment[]; refunds: Refund[] }
type Enums = { orderStatus: string[]; paymentStatus: string[]; shipmentStatus: string[]; proofOfDelivery: string[]; refundStatus: string[] }
type TabId = keyof Tables

/** Fired whenever playground data changes, so the tables and the playground stay in sync. */
export const DATA_CHANGED = 'pg-data-changed'
export const announceDataChanged = () => window.dispatchEvent(new Event(DATA_CHANGED))

const TABS: { id: TabId; label: string }[] = [
  { id: 'customers', label: 'customers' },
  { id: 'orders', label: 'orders' },
  { id: 'payments', label: 'payments' },
  { id: 'shipments', label: 'shipments' },
  { id: 'refunds', label: 'refunds' },
]

export default function DataTables() {
  const [data, setData] = useState<Tables | null>(null)
  const [enums, setEnums] = useState<Enums | null>(null)
  const [tab, setTab] = useState<TabId>('orders')
  const [msg, setMsg] = useState<{ ok: boolean; text: string } | null>(null)

  const load = useCallback(() => {
    api.get<Tables>('/api/p1/admin/tables').then(setData).catch(() => setData(null))
  }, [])

  useEffect(() => {
    load()
    api.get<Enums>('/api/p1/admin/enums').then(setEnums).catch(() => {})
    window.addEventListener(DATA_CHANGED, load)
    return () => window.removeEventListener(DATA_CHANGED, load)
  }, [load])

  const add = async (label: string, url: string, body: unknown) => {
    setMsg(null)
    try {
      const r = await api.post<{ dbChanges: unknown[] }>(url, body)
      setMsg({ ok: true, text: `${label} saved (${r.dbChanges.length} row change${r.dbChanges.length === 1 ? '' : 's'}). Try asking about it in the playground.` })
      announceDataChanged()
    } catch (e) {
      setMsg({ ok: false, text: (e as Error).message })
    }
  }

  if (!data || !enums) return <div className="card empty">Start the Spring Boot backend to load the sandbox tables.</div>
  const custName = (id: number) => data.customers.find((c) => c.id === id)?.name ?? `#${id}`

  return (
    <div className="dt">
      <div className="dt-tabs">
        {TABS.map((t) => (
          <button key={t.id} className={tab === t.id ? 'active' : ''} onClick={() => { setTab(t.id); setMsg(null) }}>
            {t.label} <span>{data[t.id].length}</span>
          </button>
        ))}
      </div>
      <div className="dt-body">
        {tab === 'customers' && (
          <>
            <Table head={['id', 'name', 'persona', 'account age', 'orders', 'trust score', 'flags']}
              rows={data.customers.map((c) => [c.id, c.name, c.persona, `${c.accountAgeDays} days`, c.orderCount,
                <b key="t" style={{ color: tierColor(c.trustTier) }}>{c.trustScore} · {c.trustTier}</b>,
                [c.vip && 'VIP', c.flagged && '🚩 flagged'].filter(Boolean).join(' ') || '—'])} />
            <AddCustomer onAdd={add} />
          </>
        )}
        {tab === 'orders' && (
          <>
            <Table head={['id', 'customer', 'item', 'amount', 'status', 'ordered']}
              rows={data.orders.map((o) => [o.id, custName(o.customerId), o.item, money(o.amount), <Status key="s" v={o.status} />, new Date(o.createdAt).toLocaleDateString()])} />
            <AddOrder customers={data.customers} enums={enums} onAdd={add} />
          </>
        )}
        {tab === 'payments' && (
          <>
            <Table head={['id', 'order', 'amount', 'status', 'method']}
              rows={data.payments.map((p) => [p.id, `#${p.orderId}`, money(p.amount), <Status key="s" v={p.status} />, p.method])} />
            <AddPayment orders={data.orders} enums={enums} onAdd={add} />
          </>
        )}
        {tab === 'shipments' && (
          <>
            <Table head={['id', 'order', 'carrier', 'tracking', 'status', 'proof', 'last scan']}
              rows={data.shipments.map((s) => [s.id, `#${s.orderId}`, s.carrier, s.trackingNo, <Status key="s" v={s.status} />, s.proofOfDelivery,
                `${new Date(s.lastScanAt).toLocaleDateString()} · ${s.lastScanLocation ?? ''}`])} />
            <AddShipment orders={data.orders} enums={enums} onAdd={add} />
          </>
        )}
        {tab === 'refunds' && (
          <>
            <Table head={['id', 'order', 'amount', 'status', 'reason']}
              rows={data.refunds.map((r) => [r.id, `#${r.orderId}`, money(r.amount), <Status key="s" v={r.status} />, r.reason])} />
            <AddRefund orders={data.orders} enums={enums} onAdd={add} />
          </>
        )}
        {msg && <div className={'dt-msg ' + (msg.ok ? 'ok' : 'bad')}>{msg.ok ? '✓' : '⚠'} {msg.text}</div>}
      </div>
    </div>
  )
}

type Add = (label: string, url: string, body: unknown) => Promise<void>

function Table({ head, rows }: { head: string[]; rows: React.ReactNode[][] }) {
  return (
    <div className="dt-scroll">
      <table className="dt-table">
        <thead><tr>{head.map((h) => <th key={h}>{h}</th>)}</tr></thead>
        <tbody>
          {rows.length === 0 && <tr><td colSpan={head.length} className="muted">No rows yet.</td></tr>}
          {rows.map((r, i) => <tr key={i}>{r.map((c, j) => <td key={j}>{c}</td>)}</tr>)}
        </tbody>
      </table>
    </div>
  )
}

function Status({ v }: { v: string }) {
  const good = ['DELIVERED', 'CAPTURED', 'COMPLETED', 'APPROVED', 'RETURN_RECEIVED']
  const bad = ['FAILED', 'LOST', 'DENIED', 'CANCELLED']
  const cls = good.includes(v) ? 'ok' : bad.includes(v) ? 'bad' : 'mid'
  return <span className={'dt-status ' + cls}>{v}</span>
}

function Opts({ list }: { list: string[] }) {
  return <>{list.map((o) => <option key={o} value={o}>{o}</option>)}</>
}

function OrderSelect({ orders, value, onChange }: { orders: Order[]; value: string; onChange: (v: string) => void }) {
  return (
    <select value={value} onChange={(e) => onChange(e.target.value)} required>
      <option value="">order…</option>
      {orders.map((o) => <option key={o.id} value={o.id}>#{o.id} {o.item}</option>)}
    </select>
  )
}

function AddCustomer({ onAdd }: { onAdd: Add }) {
  const [name, setName] = useState('')
  const [age, setAge] = useState('30')
  return (
    <form className="dt-add" onSubmit={(e) => { e.preventDefault(); if (name.trim()) { onAdd('Customer', '/api/p1/admin/customers', { name: name.trim(), accountAgeDays: Number(age) }); setName('') } }}>
      <span className="dt-add-label">+ Add customer</span>
      <input placeholder="Name" value={name} onChange={(e) => setName(e.target.value)} maxLength={60} required />
      <input type="number" min={0} max={3650} value={age} onChange={(e) => setAge(e.target.value)} title="Account age (days)" />
      <span className="muted small">days old · starts at trust 60</span>
      <button className="btn sm primary">Add</button>
    </form>
  )
}

function AddOrder({ customers, enums, onAdd }: { customers: CustomerSummary[]; enums: Enums; onAdd: Add }) {
  const [f, setF] = useState({ customerId: '', item: '', amount: '', orderStatus: 'DELIVERED', withPayment: true, withShipment: true })
  return (
    <form className="dt-add" onSubmit={(e) => {
      e.preventDefault()
      onAdd('Order', '/api/p1/admin/orders', {
        customerId: Number(f.customerId), item: f.item, amount: Number(f.amount), orderStatus: f.orderStatus,
        paymentStatus: f.withPayment ? 'CAPTURED' : null,
        shipmentStatus: f.withShipment ? (f.orderStatus === 'DELIVERED' ? 'DELIVERED' : 'IN_TRANSIT') : null,
        proofOfDelivery: 'PHOTO', daysAgo: 3,
      })
      setF({ ...f, item: '', amount: '' })
    }}>
      <span className="dt-add-label">+ Add order</span>
      <select value={f.customerId} onChange={(e) => setF({ ...f, customerId: e.target.value })} required>
        <option value="">customer…</option>
        {customers.map((c) => <option key={c.id} value={c.id}>{c.name}</option>)}
      </select>
      <input placeholder="Item" value={f.item} onChange={(e) => setF({ ...f, item: e.target.value })} maxLength={80} required />
      <input type="number" step="0.01" min="0.01" placeholder="Amount" value={f.amount} onChange={(e) => setF({ ...f, amount: e.target.value })} required />
      <select value={f.orderStatus} onChange={(e) => setF({ ...f, orderStatus: e.target.value })}><Opts list={enums.orderStatus} /></select>
      <label className="chk"><input type="checkbox" checked={f.withPayment} onChange={(e) => setF({ ...f, withPayment: e.target.checked })} /> + payment</label>
      <label className="chk"><input type="checkbox" checked={f.withShipment} onChange={(e) => setF({ ...f, withShipment: e.target.checked })} /> + shipment</label>
      <button className="btn sm primary">Add</button>
    </form>
  )
}

function AddPayment({ orders, enums, onAdd }: { orders: Order[]; enums: Enums; onAdd: Add }) {
  const [f, setF] = useState({ orderId: '', amount: '', status: 'CAPTURED' })
  return (
    <form className="dt-add" onSubmit={(e) => { e.preventDefault(); onAdd('Payment', '/api/p1/admin/payments', { orderId: Number(f.orderId), amount: Number(f.amount), status: f.status }) }}>
      <span className="dt-add-label">+ Add payment</span>
      <OrderSelect orders={orders} value={f.orderId} onChange={(v) => setF({ ...f, orderId: v, amount: String(orders.find((o) => String(o.id) === v)?.amount ?? '') })} />
      <input type="number" step="0.01" min="0.01" placeholder="Amount" value={f.amount} onChange={(e) => setF({ ...f, amount: e.target.value })} required />
      <select value={f.status} onChange={(e) => setF({ ...f, status: e.target.value })}><Opts list={enums.paymentStatus} /></select>
      <button className="btn sm primary">Add</button>
    </form>
  )
}

function AddShipment({ orders, enums, onAdd }: { orders: Order[]; enums: Enums; onAdd: Add }) {
  const [f, setF] = useState({ orderId: '', status: 'IN_TRANSIT', proofOfDelivery: 'NONE', carrier: 'UPS' })
  return (
    <form className="dt-add" onSubmit={(e) => { e.preventDefault(); onAdd('Shipment', '/api/p1/admin/shipments', { ...f, orderId: Number(f.orderId) }) }}>
      <span className="dt-add-label">+ Add shipment</span>
      <OrderSelect orders={orders} value={f.orderId} onChange={(v) => setF({ ...f, orderId: v })} />
      <input placeholder="Carrier" value={f.carrier} onChange={(e) => setF({ ...f, carrier: e.target.value })} maxLength={20} />
      <select value={f.status} onChange={(e) => setF({ ...f, status: e.target.value })}><Opts list={enums.shipmentStatus} /></select>
      <select value={f.proofOfDelivery} onChange={(e) => setF({ ...f, proofOfDelivery: e.target.value })}><Opts list={enums.proofOfDelivery} /></select>
      <button className="btn sm primary">Add</button>
    </form>
  )
}

function AddRefund({ orders, enums, onAdd }: { orders: Order[]; enums: Enums; onAdd: Add }) {
  const [f, setF] = useState({ orderId: '', amount: '', status: 'REQUESTED', reason: '' })
  return (
    <form className="dt-add" onSubmit={(e) => { e.preventDefault(); onAdd('Refund', '/api/p1/admin/refunds', { orderId: Number(f.orderId), amount: Number(f.amount), status: f.status, reason: f.reason || undefined }) }}>
      <span className="dt-add-label">+ Add refund</span>
      <OrderSelect orders={orders} value={f.orderId} onChange={(v) => setF({ ...f, orderId: v })} />
      <input type="number" step="0.01" min="0.01" placeholder="Amount" value={f.amount} onChange={(e) => setF({ ...f, amount: e.target.value })} required />
      <select value={f.status} onChange={(e) => setF({ ...f, status: e.target.value })}><Opts list={enums.refundStatus} /></select>
      <input placeholder="Reason" value={f.reason} onChange={(e) => setF({ ...f, reason: e.target.value })} maxLength={120} />
      <button className="btn sm primary">Add</button>
    </form>
  )
}
