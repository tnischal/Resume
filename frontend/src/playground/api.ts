import { streamEvents } from '../lib/http'
import type { AgentResult, TraceEvent } from './types'

export { api } from '../lib/http'

/** Sends a chat message and reports every pipeline step as it happens. */
export function streamChat(
  body: { customerId: number; conversationId?: string; message: string },
  handlers: { onMeta?: (m: { conversationId: string }) => void; onStep: (e: TraceEvent) => void },
): Promise<AgentResult> {
  return streamEvents<AgentResult>('/api/p1/chat/stream', body, (event, payload) => {
    if (event === 'meta') handlers.onMeta?.(payload as { conversationId: string })
    else if (event === 'step') handlers.onStep(payload as TraceEvent)
  })
}
