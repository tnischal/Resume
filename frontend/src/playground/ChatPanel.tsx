import { useEffect, useRef, useState } from 'react'
import type { ChatMessage, CustomerSummary, Scenario } from './types'

type Props = {
  customers: CustomerSummary[]
  selectedId: number | null
  onSelect: (id: number) => void
  messages: ChatMessage[]
  pending: string | null
  running: boolean
  onSend: (m: string) => void
  onNewConversation: () => void
  scenarios: Scenario[]
  activeScenario: Scenario | null
  onScenario: (s: Scenario) => void
}

/** A plain chatbot window. The only customer control is "who is sending this message". */
const LIVE = 'Live shopper'

export default function ChatPanel({ customers, selectedId, onSelect, messages, pending, running, onSend, onNewConversation, scenarios, activeScenario, onScenario }: Props) {
  const [text, setText] = useState('')
  const listRef = useRef<HTMLDivElement>(null)
  const customer = customers.find((c) => c.id === selectedId)

  useEffect(() => {
    const el = listRef.current
    if (el) el.scrollTop = el.scrollHeight
  }, [messages, pending, running])

  const submit = () => {
    if (!text.trim() || running) return
    onSend(text.trim())
    setText('')
  }
  const first = customer?.name.split(' ')[0] ?? 'Customer'

  return (
    <div className="chat">
      <div className="chat-top">
        <label className="sender">
          <span>Sending as</span>
          <select value={selectedId ?? ''} onChange={(e) => onSelect(Number(e.target.value))} disabled={running}>
            <optgroup label="Story customers">
              {customers.filter((c) => c.persona !== LIVE).map((c) => <option key={c.id} value={c.id}>{c.name}</option>)}
            </optgroup>
            <optgroup label="Live shoppers (random traffic)">
              {customers.filter((c) => c.persona === LIVE).map((c) => <option key={c.id} value={c.id}>{c.name}</option>)}
            </optgroup>
          </select>
        </label>
        <button className="btn sm ghost" onClick={onNewConversation} disabled={running} title="Start a fresh conversation">New chat</button>
      </div>

      <div className="messages" ref={listRef}>
        {messages.length === 0 && !pending && (
          <div className="msg bot">
            <div className="msg-role">Support bot</div>
            <div className="msg-bubble">Hi {first}! 👋 I can help with orders, deliveries, refunds and billing. What can I do for you today?</div>
          </div>
        )}
        {messages.map((m) => (
          <div key={m.id} className={'msg ' + m.role.toLowerCase()}>
            <div className="msg-role">{m.role === 'CUSTOMER' ? first : m.role === 'BOT' ? 'Support bot' : 'Help desk specialist'}</div>
            <div className="msg-bubble">{m.text}</div>
          </div>
        ))}
        {pending && (
          <>
            <div className="msg customer"><div className="msg-role">{first}</div><div className="msg-bubble">{pending}</div></div>
            <div className="msg bot"><div className="msg-role">Support bot</div><div className="msg-bubble typing"><span /><span /><span /></div></div>
          </>
        )}
      </div>

      <form className="composer" onSubmit={(e) => { e.preventDefault(); submit() }}>
        <input value={text} onChange={(e) => setText(e.target.value)} maxLength={1000}
          placeholder={`Type a message as ${first}…`} disabled={running} />
        <button className="btn primary sm" type="submit" disabled={running || !text.trim()}>{running ? 'Thinking…' : 'Send'}</button>
      </form>

      {scenarios.length > 0 && (
        <div className="try">
          <span className="try-label">Try:</span>
          {scenarios.map((s) => (
            <button key={s.key} className={'try-chip' + (activeScenario?.key === s.key ? ' active' : '')} disabled={running}
              onClick={() => onScenario(s)} title={`${s.persona}: "${s.messages.join(' → ')}"`}>
              {s.title}
            </button>
          ))}
        </div>
      )}
      {activeScenario && <div className="scn-expect"><b>Watch for:</b> {activeScenario.expect}</div>}
    </div>
  )
}
