import { streamEvents } from '../lib/http'
import type {
  Artifact, ArtifactVersion, Catalog, Initiative, InitiativeDetail, Input, KnowledgeDoc, Profile, ProfileForm, RunRequest,
  RunResult, RunView, StandardsResult, TaskContext, TraceStep, DocKind,
} from './types'

const KEY = 'p3-workspace'
const BASE = '/api/p3'

/** The visitor's private workspace id (a random UUID in local storage). There are no accounts on the demo. */
export function workspaceId(): string {
  let id = localStorage.getItem(KEY)
  if (!id) {
    id = crypto.randomUUID()
    localStorage.setItem(KEY, id)
  }
  return id
}

/** Starts over with an empty workspace. The old one is deleted by the server after a week of no use. */
export function newWorkspace() {
  localStorage.setItem(KEY, crypto.randomUUID())
}

const headers = () => ({ 'X-Workspace-Id': workspaceId() })

async function req<T>(method: string, url: string, body?: unknown, form?: FormData): Promise<T> {
  const res = await fetch(BASE + url, {
    method,
    headers: form ? headers() : { ...headers(), ...(body !== undefined ? { 'Content-Type': 'application/json' } : {}) },
    body: form ?? (body !== undefined ? JSON.stringify(body) : undefined),
  })
  const text = await res.text()
  let data: { error?: string } | null = null
  try { data = text ? JSON.parse(text) : null } catch { /* not json */ }
  if (!res.ok) throw new Error(data?.error ?? `HTTP ${res.status}`)
  return data as T
}

const stream = <R,>(url: string, body: unknown, onStep: (s: TraceStep) => void) =>
  streamEvents<R>(BASE + url, body, (event, payload) => { if (event === 'step') onStep(payload as TraceStep) }, headers())

export const p3 = {
  catalog: () => req<Catalog>('GET', '/catalog'),
  profile: () => req<Profile | null>('GET', '/profile'),
  saveProfile: (p: ProfileForm) => req<Profile>('PUT', '/profile', p),
  saveStandards: (markdown: string) => req<Profile>('PUT', '/profile/standards', { markdown }),
  research: (onStep: (s: TraceStep) => void) => stream<StandardsResult>('/ai/research', {}, onStep),
  loadSample: () => req<Initiative>('POST', '/sample'),

  docs: () => req<KnowledgeDoc[]>('GET', '/docs'),
  addDoc: (title: string, kind: DocKind, content: string) => req<KnowledgeDoc>('POST', '/docs', { title, kind, content }),
  docContent: (id: number) => req<{ content: string }>('GET', `/docs/${id}`),
  deleteDoc: (id: number) => req<void>('DELETE', `/docs/${id}`),

  initiatives: () => req<Initiative[]>('GET', '/initiatives'),
  createInitiative: (name: string, description: string) => req<Initiative>('POST', '/initiatives', { name, description }),
  initiative: (id: number) => req<InitiativeDetail>('GET', `/initiatives/${id}`),
  deleteInitiative: (id: number) => req<void>('DELETE', `/initiatives/${id}`),
  context: (id: number, task: string) => req<TaskContext>('GET', `/initiatives/${id}/context?task=${encodeURIComponent(task)}`),
  addInput: (id: number, body: { kind: 'TEXT' | 'FILE'; label: string; content: string; taskKey: string }) =>
    req<Input>('POST', `/initiatives/${id}/inputs`, body),
  deleteInput: (id: number) => req<void>('DELETE', `/inputs/${id}`),
  audio: (id: number, file: Blob, name: string, label: string, taskKey: string) => {
    const f = new FormData(); f.append('file', file, name); f.append('label', label); f.append('taskKey', taskKey)
    return req<Input>('POST', `/ai/initiatives/${id}/audio`, undefined, f)
  },
  image: (id: number, file: File, label: string, hint: string, taskKey: string) => {
    const f = new FormData(); f.append('file', file); f.append('label', label); f.append('hint', hint); f.append('taskKey', taskKey)
    return req<Input>('POST', `/ai/initiatives/${id}/image`, undefined, f)
  },

  generate: (id: number, body: RunRequest, onStep: (s: TraceStep) => void) => stream<RunResult>(`/ai/initiatives/${id}/runs`, body, onStep),
  answer: (runId: number, answers: Record<number, string>, onStep: (s: TraceStep) => void) =>
    stream<RunResult>(`/ai/runs/${runId}/answers`, { answers }, onStep),
  run: (runId: number) => req<RunView>('GET', `/runs/${runId}`),

  artifact: (id: number) => req<Artifact>('GET', `/artifacts/${id}`),
  editArtifact: (id: number, content: string, note: string) => req<Artifact>('PUT', `/artifacts/${id}`, { content, note }),
  approve: (id: number) => req<Artifact>('POST', `/artifacts/${id}/approve`),
  versions: (id: number) => req<ArtifactVersion[]>('GET', `/artifacts/${id}/versions`),
  restore: (id: number, v: number) => req<Artifact>('POST', `/artifacts/${id}/versions/${v}/restore`),
  answerOpen: (id: number, answers: Record<number, string>) => req<Artifact>('POST', `/artifacts/${id}/answers`, { answers }),
}
