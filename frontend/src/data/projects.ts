export type Project = {
  slug: string
  number: number
  title: string
  tagline: string
  summary: string
  status: 'Live' | 'Building' | 'Planned'
  tags: string[]
  metrics: string[]
}

// Add new AI projects here; each gets a card on /projects and a page at /projects/:slug.
export const projects: Project[] = [
  {
    slug: 'support-agent',
    number: 1,
    title: 'Support Resolution Agent',
    tagline: 'An AI agent that investigates order, payment and shipment data, finds the root cause, and routes the case to the right team.',
    summary:
      'Customers ask "why no refund?" or "where is my package?". The agent calls tools over order, payment, shipment and refund data, retrieves policy, detects refund fraud with a deterministic risk engine and a persistent trust score, and escalates to Help Desk, Warehouse, Engineering or Fraud with a human in the loop. Every step is visible live.',
    status: 'Live',
    tags: ['Spring Boot', 'OpenAI', 'Tool calling', 'Risk engine', 'RAG', 'Human in the loop', 'SSE'],
    metrics: ['5 fraud scenarios', '5 role views', 'Live trace + DB diff'],
  },
]
