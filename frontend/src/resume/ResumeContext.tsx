import { createContext, useContext, useEffect, useState, type ReactNode } from 'react'
import type { Resume } from './types'

// Resume content is served by the backend (GET /api/resume, from resources/resume/resume.json),
// fetched once and shared by the navbar, homepage and footer.

type ResumeState = { resume: Resume | null; error: string | null }

const ResumeContext = createContext<ResumeState>({ resume: null, error: null })

export function ResumeProvider({ children }: { children: ReactNode }) {
  const [state, setState] = useState<ResumeState>({ resume: null, error: null })

  useEffect(() => {
    let cancelled = false
    fetch('/api/resume')
      .then((res) => {
        if (!res.ok) throw new Error(`HTTP ${res.status}`)
        return res.json() as Promise<Resume>
      })
      .then((resume) => !cancelled && setState({ resume, error: null }))
      .catch((e: Error) => !cancelled && setState({ resume: null, error: e.message }))
    return () => {
      cancelled = true
    }
  }, [])

  return <ResumeContext.Provider value={state}>{children}</ResumeContext.Provider>
}

export function useResume(): ResumeState {
  return useContext(ResumeContext)
}
