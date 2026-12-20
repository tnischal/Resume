// Shape of GET /api/resume (backend: dev.nischal.portfolio.resume.dto.ResumeDto).

export type Profile = {
  name: string
  title: string
  location: string
  email: string
  linkedin: string
  tagline: string
  summary: string
}

export type Highlight = { value: string; label: string }

export type SkillGroup = { group: string; items: string[] }

export type Job = {
  role: string
  company: string
  location: string
  period: string
  bullets: string[]
  environment: string
}

export type Education = { degree: string; school: string; location: string; date: string }

export type Resume = {
  profile: Profile
  highlights: Highlight[]
  skills: SkillGroup[]
  experience: Job[]
  education: Education
}
