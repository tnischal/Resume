export type Status = 'ok' | 'info' | 'warn' | 'error'

export type TraceEvent = {
  seq: number
  stage: string
  title: string
  summary: string
  status: Status
  durationMs: number
  data: unknown
  at: string
}

export type DbChange = {
  table: string
  op: 'INSERT' | 'UPDATE'
  id: unknown
  before: Record<string, unknown> | null
  after: Record<string, unknown> | null
}

export type AgentResult = {
  conversationId: string
  reply: string
  replySource: string
  decision: string
  dbChanges: DbChange[]
  trace: TraceEvent[]
  stats: Record<string, unknown>
}

export type CustomerSummary = {
  id: number
  name: string
  persona: string
  personaHint: string
  trustScore: number
  trustTier: 'TRUSTED' | 'STANDARD' | 'LOW'
  flagged: boolean
  vip: boolean
  accountAgeDays: number
  orderCount: number
}

export type Order = { id: number; customerId: number; item: string; amount: number; status: string; createdAt: string }
export type Payment = { id: number; orderId: number; amount: number; status: string; method: string }
export type Shipment = { id: number; orderId: number; carrier: string; trackingNo: string; status: string; proofOfDelivery: string; lastScanAt: string; lastScanLocation: string }
export type Refund = { id: number; orderId: number; amount: number; status: string; reason: string; errorCode: string | null }
export type TrustEvent = { id: number; delta: number; reason: string; scoreAfter: number; actor: string; createdAt: string }

export type Ticket = {
  id: number
  customerId: number
  orderId: number | null
  conversationId: string
  queue: 'HELP_DESK' | 'WAREHOUSE' | 'ENGINEERING' | 'FRAUD'
  priority: 'LOW' | 'MEDIUM' | 'HIGH' | 'CRITICAL'
  status: 'OPEN' | 'APPROVED' | 'REJECTED' | 'RESOLVED'
  intent: string
  summary: string
  rootCause: string
  suggestedReply: string
  suggestedAction: string
  amount: number | null
  riskScore: number | null
  trustScore: number | null
  riskBreakdown: string | null
  resolutionNote: string | null
  liveChat: boolean
  createdAt: string
}

export type CustomerDetail = CustomerSummary & {
  orders: { order: Order; payments: Payment[]; shipments: Shipment[]; refunds: Refund[] }[]
  trustHistory: TrustEvent[]
  tickets: Ticket[]
}

export type Notification = {
  id: number
  audience: 'HELP_DESK' | 'MANAGER' | 'ENGINEERING' | 'FRAUD' | 'WAREHOUSE'
  channel: string
  title: string
  body: string
  ticketId: number | null
  priority: string
  createdAt: string
}

export type ChatMessage = { id: number; role: 'CUSTOMER' | 'BOT' | 'AGENT'; text: string; createdAt: string }

export type Scenario = { key: string; title: string; persona: string; messages: string[]; expect: string; category: string }

export type DiffSource = { label: string; changes: DbChange[]; actions?: string[] }
