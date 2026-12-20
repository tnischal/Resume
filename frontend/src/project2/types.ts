export type IndexStatus = {
  state: 'OFFLINE' | 'INDEXING' | 'READY' | 'FAILED'
  indexed: number
  processed: number
  embeddingModel: string
  answerModel: string
  message: string | null
}

export type SourceVerse = {
  number: number
  score: number
  bookId: number
  bookName: string
  prakaranId: number
  prakaranName: string | null
  chaupaiId: number
  verse: string
  transliteration: string | null
  englishMeaning: string | null
  hindiMeaning: string | null
  nepaliMeaning: string | null
}

export type RagStep = { id: string; title: string; detail: string; ms: number; data: Record<string, unknown> }

export type AskAnswer = {
  answer: string | null
  cited: number[]
  sources: SourceVerse[]
  model: string
  tokens: number
  costUsd: number
  totalMs: number
}
