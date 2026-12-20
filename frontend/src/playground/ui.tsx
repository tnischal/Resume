import type { Status, TrustEvent } from './types'

export const tierColor = (tier: string) =>
  tier === 'TRUSTED' ? 'var(--ok)' : tier === 'STANDARD' ? 'var(--warn)' : 'var(--error)'

export const tierOf = (score: number) => (score >= 80 ? 'TRUSTED' : score >= 50 ? 'STANDARD' : 'LOW')

export const statusColor = (s: Status) =>
  s === 'ok' ? 'var(--ok)' : s === 'info' ? 'var(--info)' : s === 'warn' ? 'var(--warn)' : 'var(--error)'

export const priorityColor = (p: string) =>
  p === 'CRITICAL' ? 'var(--error)' : p === 'HIGH' ? 'var(--orange)' : p === 'MEDIUM' ? 'var(--warn)' : 'var(--info)'

export const queueColor = (q: string) =>
  q === 'FRAUD' ? 'var(--llm)' : q === 'ENGINEERING' ? 'var(--error)' : q === 'WAREHOUSE' ? 'var(--orange)' : 'var(--info)'

export const money = (v: unknown) => (v == null ? '—' : '$' + Number(v).toFixed(2))

export function timeAgo(iso: string) {
  const s = Math.max(0, (Date.now() - new Date(iso).getTime()) / 1000)
  if (s < 60) return `${Math.floor(s)}s ago`
  if (s < 3600) return `${Math.floor(s / 60)}m ago`
  if (s < 86400) return `${Math.floor(s / 3600)}h ago`
  return `${Math.floor(s / 86400)}d ago`
}

/** Tiny syntax-highlighted JSON viewer for the raw inspector. */
export function JsonView({ value }: { value: unknown }) {
  const json = JSON.stringify(value, null, 2) ?? 'null'
  const html = json
    .replace(/&/g, '&amp;').replace(/</g, '&lt;').replace(/>/g, '&gt;')
    .replace(/("(\\u[a-zA-Z0-9]{4}|\\[^u]|[^\\"])*"(\s*:)?|\b(true|false|null)\b|-?\d+(?:\.\d*)?(?:[eE][+-]?\d+)?)/g, (m) => {
      let cls = 'j-num'
      if (/^"/.test(m)) cls = /:$/.test(m) ? 'j-key' : 'j-str'
      else if (/true|false/.test(m)) cls = 'j-bool'
      else if (/null/.test(m)) cls = 'j-null'
      return `<span class="${cls}">${m}</span>`
    })
  return <pre className="json" dangerouslySetInnerHTML={{ __html: html }} />
}

export function TrustGauge({ score }: { score: number }) {
  const tier = tierOf(score)
  const r = 34
  const c = 2 * Math.PI * r
  const arc = c * 0.75
  return (
    <svg width="92" height="88" viewBox="0 0 92 88" className="gauge" aria-label={`Trust score ${score}`}>
      <g transform="rotate(135 46 46)">
        <circle cx="46" cy="46" r={r} fill="none" stroke="var(--border)" strokeWidth="8" strokeDasharray={`${arc} ${c}`} strokeLinecap="round" />
        <circle cx="46" cy="46" r={r} fill="none" stroke={tierColor(tier)} strokeWidth="8" strokeLinecap="round"
          strokeDasharray={`${(arc * score) / 100} ${c}`} style={{ transition: 'stroke-dasharray .6s ease' }} />
      </g>
      <text x="46" y="50" textAnchor="middle" fontSize="22" fontWeight="800" fill="var(--text)">{score}</text>
      <text x="46" y="80" textAnchor="middle" fontSize="9" fill={tierColor(tier)} fontWeight="700" letterSpacing="1">{tier}</text>
    </svg>
  )
}

export function Sparkline({ events }: { events: TrustEvent[] }) {
  if (events.length < 2) return null
  const w = 220, h = 46
  const pts = events.map((e, i) => [(i / (events.length - 1)) * w, h - (e.scoreAfter / 100) * h] as const)
  const y80 = h - 0.8 * h, y50 = h - 0.5 * h
  return (
    <svg width="100%" viewBox={`0 0 ${w} ${h}`} preserveAspectRatio="none" className="spark">
      <line x1="0" x2={w} y1={y80} y2={y80} stroke="var(--ok)" strokeOpacity=".25" strokeDasharray="3 3" />
      <line x1="0" x2={w} y1={y50} y2={y50} stroke="var(--error)" strokeOpacity=".25" strokeDasharray="3 3" />
      <polyline fill="none" stroke="var(--accent)" strokeWidth="2" points={pts.map((p) => p.join(',')).join(' ')} />
      <circle cx={pts[pts.length - 1][0]} cy={pts[pts.length - 1][1]} r="3" fill="var(--accent)" />
    </svg>
  )
}
