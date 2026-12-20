import type { AgentResult, TraceEvent } from './types'

async function req<T>(method: string, url: string, body?: unknown): Promise<T> {
  const res = await fetch(url, {
    method,
    headers: body ? { 'Content-Type': 'application/json' } : undefined,
    body: body ? JSON.stringify(body) : undefined,
  })
  const text = await res.text()
  const data = text ? JSON.parse(text) : null
  if (!res.ok) throw new Error(data?.error ?? `HTTP ${res.status}`)
  return data as T
}

export const api = {
  get: <T,>(url: string) => req<T>('GET', url),
  post: <T,>(url: string, body?: unknown) => req<T>('POST', url, body ?? {}),
  patch: <T,>(url: string, body: unknown) => req<T>('PATCH', url, body),
}

/**
 * Sends a chat message and reads the Server-Sent Events stream.
 * EventSource only supports GET, so this parses the stream from fetch() by hand.
 */
export async function streamChat(
  body: { customerId: number; conversationId?: string; message: string },
  handlers: { onMeta?: (m: { conversationId: string }) => void; onStep: (e: TraceEvent) => void },
): Promise<AgentResult> {
  const res = await fetch('/api/p1/chat/stream', {
    method: 'POST',
    headers: { 'Content-Type': 'application/json', Accept: 'text/event-stream' },
    body: JSON.stringify(body),
  })
  if (!res.ok || !res.body) {
    const t = await res.text()
    let msg = `HTTP ${res.status}`
    try { msg = JSON.parse(t).error ?? msg } catch { /* not json */ }
    throw new Error(msg)
  }
  const reader = res.body.getReader()
  const decoder = new TextDecoder()
  let buffer = ''
  let result: AgentResult | null = null
  for (;;) {
    const { value, done } = await reader.read()
    if (done) break
    buffer += decoder.decode(value, { stream: true })
    let idx
    while ((idx = buffer.indexOf('\n\n')) >= 0) {
      const raw = buffer.slice(0, idx)
      buffer = buffer.slice(idx + 2)
      let event = 'message'
      const dataLines: string[] = []
      for (const line of raw.split('\n')) {
        if (line.startsWith('event:')) event = line.slice(6).trim()
        else if (line.startsWith('data:')) dataLines.push(line.slice(5))
      }
      if (!dataLines.length) continue
      const payload = JSON.parse(dataLines.join('\n'))
      if (event === 'meta') handlers.onMeta?.(payload)
      else if (event === 'step') handlers.onStep(payload)
      else if (event === 'result') result = payload
      else if (event === 'error') throw new Error(payload.message)
    }
  }
  if (!result) throw new Error('Stream ended without a result')
  return result
}
