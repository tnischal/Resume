export type RoleLevel = 'JUNIOR' | 'MID' | 'SENIOR' | 'LEAD'
export type DocKind = 'POLICY' | 'GUARDRAIL' | 'TEMPLATE' | 'STANDARD' | 'GLOSSARY' | 'REFERENCE'
export type InputKind = 'TEXT' | 'AUDIO_TRANSCRIPT' | 'IMAGE_EXTRACT' | 'FILE' | 'FIELD'
export type ArtifactStatus = 'DRAFT' | 'APPROVED' | 'STALE'
export type ClarificationStatus = 'OPEN' | 'ANSWERED' | 'SKIPPED'

export type Profile = {
  name: string; yearsExperience: number; roleLevel: RoleLevel; roleGuidance: string; jobTitle: string | null
  company: string; industry: string | null; region: string | null; methodology: string | null; tools: string | null
  notes: string | null; standardsProfile: string | null; standardsUpdatedAt: string | null; complete: boolean
}
export type ProfileForm = Omit<Profile, 'roleLevel' | 'roleGuidance' | 'standardsProfile' | 'standardsUpdatedAt' | 'complete'>

export type TaskField = { key: string; label: string; type: 'text' | 'textarea' | 'select'; required: boolean; placeholder: string; options: string[] }
export type TaskDefinition = {
  key: string; name: string; phase: string; summary: string; core: boolean; idPrefix: string | null
  sections: string[]; fields: TaskField[]; rules: string[]; buildsOn: string[]; mustKnow: string[]; guidance: string; webResearch: boolean
}
export type Capabilities = { llm: boolean; model: string; audio: boolean; images: boolean; semanticSearch: boolean }
export type Catalog = { phases: { name: string; tasks: TaskDefinition[] }[]; capabilities: Capabilities }

export type KnowledgeDoc = { id: number; title: string; kind: DocKind; chars: number; chunkCount: number; preview: string; createdAt: string }
export type Initiative = { id: number; name: string; description: string | null; createdAt: string }
export type Input = { id: number; kind: InputKind; label: string; content: string; chars: number; taskKey: string | null; createdAt: string }
export type ArtifactSummary = {
  id: number; taskKey: string; taskName: string; title: string; version: number; status: ArtifactStatus
  staleReason: string | null; sourceArtifactIds: number[]; updatedAt: string
}
export type Clarification = {
  id: number; question: string; reason: string | null; answer: string | null; status: ClarificationStatus
  taskKey: string | null; artifactId: number | null; runId: number | null
}
export type ValidationIssue = { severity: 'ERROR' | 'WARNING' | 'INFO'; rule: string; message: string; source: 'RULES' | 'AI_REVIEW' }
export type ValidationReport = { passed: boolean; score: number; issues: ValidationIssue[]; checks: string[] }
export type Artifact = { summary: ArtifactSummary; content: string; validation: ValidationReport; openQuestions: Clarification[]; lastRunId: number | null }
export type ArtifactVersion = { version: number; note: string; runId: number | null; createdAt: string; content: string }
export type InitiativeDetail = { initiative: Initiative; inputs: Input[]; artifacts: ArtifactSummary[]; clarifications: Clarification[] }
export type TaskContext = {
  taskKey: string; artifacts: ArtifactSummary[]; suggestedArtifactIds: number[]; inputs: Input[]
  answeredQuestions: number; previousFields: Record<string, string>
}
export type TraceStep = { id: number; title: string; detail: string; ms: number; kind: 'system' | 'retrieval' | 'llm' | 'validation' | 'hitl' | 'db'; data: unknown }
export type RunUsage = { model: string; llmCalls: number; inputTokens: number; outputTokens: number; costUsd: number; totalMs: number }
export type RunResult = {
  status: 'NEEDS_INPUT' | 'COMPLETED'; runId: number; questions: Clarification[]; assumptions: string[]
  artifact: Artifact | null; usage: RunUsage
}
export type RunView = { runId: number; taskKey: string; status: string; artifactId: number | null; steps: TraceStep[]; inputTokens: number; outputTokens: number; costUsd: number }
export type StandardsResult = { markdown: string; method: string; model: string; costUsd: number }
export type RunRequest = {
  taskKey: string; fields: Record<string, string>; artifactIds: number[]; inputIds: number[]; includeAnswers: boolean
  regenerateArtifactId: number | null; skipQuestions: boolean; instructions: string
}
