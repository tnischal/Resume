import { useCallback, useEffect, useRef, useState } from 'react'
import { api } from './api'
import { announceDataChanged } from './DataTables'

type TrafficEvent = {
  id: number
  at: string
  customer: string
  customerId: number | null
  orderId: number | null
  type: string
  topic: string
  producer: string
  consumers: string[]
  text: string
}
type Feed = { running: boolean; lastId: number; events: TrafficEvent[]; counts: Record<string, number> }

/** Colour per domain, taken from the Kafka topic prefix. */
const DOMAIN: Record<string, { color: string; icon: string }> = {
  orders: { color: 'var(--accent)', icon: '🛒' },
  payments: { color: 'var(--info)', icon: '💳' },
  shipments: { color: 'var(--warn)', icon: '🚚' },
  returns: { color: 'var(--orange)', icon: '↩' },
  refunds: { color: 'var(--llm)', icon: '💸' },
}
const domainOf = (topic: string) => DOMAIN[topic.split('.')[0]] ?? { color: 'var(--muted)', icon: '•' }

const SUMMARY: { label: string; types: string[] }[] = [
  { label: 'orders', types: ['ORDER_PLACED'] },
  { label: 'payments', types: ['PAYMENT_CAPTURED', 'PAYMENT_FAILED'] },
  { label: 'deliveries', types: ['DELIVERED'] },
  { label: 'returns', types: ['RETURN_REQUESTED'] },
  { label: 'refunds paid', types: ['REFUND_COMPLETED', 'PARTIAL_REFUND'] },
]

/**
 * Live store traffic: polls the backend's simulated Kafka event stream. Ten "Live shopper"
 * customers buy, get deliveries, return items and get refunds at random, and every event
 * updates the same tables the support agent reads.
 */
export default function LiveTraffic() {
  const [events, setEvents] = useState<TrafficEvent[]>([])
  const [running, setRunning] = useState(true)
  const [counts, setCounts] = useState<Record<string, number>>({})
  const [offline, setOffline] = useState(false)
  const lastId = useRef(0)

  const poll = useCallback(async () => {
    try {
      const f = await api.get<Feed>(`/api/p1/traffic?after=${lastId.current}`)
      setOffline(false)
      setRunning(f.running)
      setCounts(f.counts)
      if (f.lastId < lastId.current) {
        // Sandbox was reset: start the list over.
        lastId.current = 0
        setEvents([])
        return
      }
      if (f.events.length) {
        lastId.current = f.events[f.events.length - 1].id
        setEvents((prev) => [...f.events.slice().reverse(), ...prev].slice(0, 40))
        announceDataChanged()
      }
    } catch {
      setOffline(true)
    }
  }, [])

  useEffect(() => {
    poll()
    const t = setInterval(() => { if (!document.hidden) poll() }, 3000)
    return () => clearInterval(t)
  }, [poll])

  const toggle = async () => {
    const f = await api.post<Feed>(`/api/p1/traffic/${running ? 'pause' : 'resume'}`)
    setRunning(f.running)
  }

  const total = (types: string[]) => types.reduce((n, t) => n + (counts[t] ?? 0), 0)

  return (
    <div className="traffic">
      <div className="traffic-head">
        <div>
          <span className={'live' + (running && !offline ? '' : ' off')}>
            <span className="pulse">●</span> {offline ? 'OFFLINE' : running ? 'LIVE STORE TRAFFIC' : 'PAUSED'}
          </span>
          <div className="muted small">10 shoppers buying, receiving, returning and getting refunds at random. Each line is a Kafka event.</div>
        </div>
        <button className="btn sm" onClick={toggle} disabled={offline}>{running ? '❚❚ Pause' : '▶ Resume'}</button>
      </div>

      <div className="traffic-stats">
        {SUMMARY.map((s) => (
          <div key={s.label}><b>{total(s.types)}</b><span>{s.label}</span></div>
        ))}
      </div>

      <div className="traffic-list">
        {events.length === 0 && <div className="empty small">{offline ? 'Start the backend to see live traffic.' : 'Waiting for the first event…'}</div>}
        {events.map((e) => {
          const d = domainOf(e.topic)
          return (
            <div key={e.id} className="tev">
              <span className="tev-time mono">{new Date(e.at).toLocaleTimeString([], { hour: '2-digit', minute: '2-digit', second: '2-digit', hourCycle: 'h23' })}</span>
              <span className="tev-topic mono" style={{ color: d.color, borderColor: d.color }}>{d.icon} {e.topic}</span>
              <span className="tev-text">{e.text}</span>
              <span className="tev-route mono" title={`${e.producer} → ${e.consumers.join(', ')}`}>
                {e.producer} → {e.consumers.join(', ')}
              </span>
            </div>
          )
        })}
      </div>
    </div>
  )
}
