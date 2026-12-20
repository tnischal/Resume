import { useEffect, useMemo, useRef } from 'react'
import { marked } from 'marked'
import DOMPurify from 'dompurify'

/** Model output is untrusted: Markdown is rendered to HTML and then sanitised before it touches the page. */
export function toSafeHtml(markdown: string): string {
  const html = marked.parse(markdown, { async: false, gfm: true }) as string
  return DOMPurify.sanitize(html, { USE_PROFILES: { html: true } })
}

let mermaidReady: Promise<typeof import('mermaid').default> | null = null
function loadMermaid() {
  mermaidReady ??= import('mermaid').then((m) => {
    const dark = document.documentElement.dataset.theme !== 'light'
    m.default.initialize({ startOnLoad: false, securityLevel: 'strict', theme: dark ? 'dark' : 'default' })
    return m.default
  })
  return mermaidReady
}

let diagramSeq = 0

/** Renders a Markdown document; ```mermaid blocks become diagrams (Mermaid is loaded only when a page has one). */
export default function Markdown({ text, className = '' }: { text: string; className?: string }) {
  const ref = useRef<HTMLDivElement>(null)
  const html = useMemo(() => toSafeHtml(text), [text])

  useEffect(() => {
    const root = ref.current
    if (!root) return
    const blocks = Array.from(root.querySelectorAll<HTMLElement>('pre > code.language-mermaid'))
    if (!blocks.length) return
    let cancelled = false
    loadMermaid().then(async (mermaid) => {
      for (const code of blocks) {
        if (cancelled) return
        const source = code.textContent ?? ''
        const holder = document.createElement('div')
        holder.className = 'ba-diagram'
        try {
          const { svg } = await mermaid.render(`ba-mermaid-${++diagramSeq}`, source)
          holder.innerHTML = DOMPurify.sanitize(svg, { USE_PROFILES: { svg: true, svgFilters: true }, ADD_TAGS: ['foreignObject'] })
        } catch {
          holder.className = 'ba-diagram ba-diagram-error'
          holder.textContent = 'This diagram has a syntax error. The source is shown below.'
          continue
        }
        code.parentElement?.replaceWith(holder)
      }
    })
    return () => { cancelled = true }
  }, [html])

  return <div ref={ref} className={`ba-md ${className}`} dangerouslySetInnerHTML={{ __html: html }} />
}
