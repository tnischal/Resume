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
  {
    slug: 'tartam-sagar',
    number: 2,
    title: 'Ask the Scripture (RAG)',
    tagline: 'Ask a question in plain language. The app finds the 10 most relevant chaupais in Shri Tartam Sagar and the AI answers from them, with citations.',
    summary:
      'A reader for a sacred text of 30,000+ verses, extended with retrieval-augmented generation. The verse, its meanings and its explanation are embedded as separate chunks and searched with MongoDB Atlas Vector Search; a question is matched by meaning rather than keywords, and the LLM may only answer from the verses that were found.',
    status: 'Live',
    tags: ['Spring Boot', 'MongoDB', 'OpenAI', 'Embeddings', 'RAG', 'Atlas Vector Search', 'SSE'],
    metrics: ['Top 10 retrieval', 'Cited answers', 'Full reader + search'],
  },
  {
    slug: 'ba-copilot',
    number: 3,
    title: 'BA Copilot (AI agent for business analysts)',
    tagline: 'Set it up once with who you are and how your company works, then pick any BA task: BRD, FRD, user stories, process maps, UAT and 44 more.',
    summary:
      'A configurable agent for the whole business analyst job. It researches company standards, uses your guardrails and policies (RAG), takes text, audio and images as input, asks clarifying questions before drafting, validates its output with rules and an AI reviewer, and remembers every artifact per initiative so the next task builds on the last.',
    status: 'Live',
    tags: ['Spring Boot', 'OpenAI', 'Web search', 'Vision', 'Speech-to-text', 'RAG', 'Human in the loop', 'SSE'],
    metrics: ['49 tasks as config', 'Questions before drafting', 'Versioned, traceable artifacts'],
  },
]
