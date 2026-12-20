import type { ComponentType } from 'react'
import { useParams } from 'react-router-dom'
import { projects, type Project } from '../data/projects'
import TartamSagarDetail from '../project2/TartamSagarDetail'
import BaCopilotDetail from '../project3/BaCopilotDetail'
import Projects from './Projects'
import SupportAgentDetail from './SupportAgentDetail'

// One page component per project slug.
const PAGES: Record<string, ComponentType<{ project: Project }>> = {
  'support-agent': SupportAgentDetail,
  'tartam-sagar': TartamSagarDetail,
  'ba-copilot': BaCopilotDetail,
}

export default function ProjectDetail() {
  const { slug = '' } = useParams()
  const project = projects.find((p) => p.slug === slug)
  const Page = PAGES[slug]
  return project && Page ? <Page project={project} /> : <Projects />
}
