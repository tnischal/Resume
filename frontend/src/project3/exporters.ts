import { toSafeHtml } from './Markdown'

const fileName = (title: string, ext: string) =>
  title.replace(/[^\p{L}\p{N}]+/gu, '-').replace(/^-|-$/g, '').slice(0, 80) + '.' + ext

function download(name: string, type: string, content: BlobPart) {
  const url = URL.createObjectURL(new Blob([content], { type }))
  const a = document.createElement('a')
  a.href = url
  a.download = name
  a.click()
  setTimeout(() => URL.revokeObjectURL(url), 1000)
}

const PRINT_CSS = `body{font:11pt Calibri,Arial,sans-serif;color:#111;max-width:900px;margin:24px auto;line-height:1.45}
table{border-collapse:collapse;width:100%;margin:10px 0}th,td{border:1px solid #999;padding:5px 7px;vertical-align:top;text-align:left}
th{background:#e8eef5}h1{font-size:20pt}h2{font-size:14pt;border-bottom:1px solid #ccc;padding-bottom:3px;margin-top:22px}
code,pre{font-family:Consolas,monospace;font-size:9.5pt}pre{background:#f4f4f4;padding:8px;white-space:pre-wrap}`

const htmlDoc = (title: string, markdown: string) =>
  `<!DOCTYPE html><html><head><meta charset="utf-8"><title>${title.replace(/</g, '&lt;')}</title><style>${PRINT_CSS}</style></head><body>${toSafeHtml(markdown)}</body></html>`

export const exporters = {
  markdown: (title: string, md: string) => download(fileName(title, 'md'), 'text/markdown;charset=utf-8', md),

  /** An HTML document Word opens directly (File > Save As .docx keeps the tables and headings). */
  word: (title: string, md: string) => download(fileName(title, 'doc'), 'application/msword', '\ufeff' + htmlDoc(title, md)),

  /** Opens a print-ready page; the browser's "Save as PDF" makes the PDF. */
  pdf: (title: string, md: string) => {
    const w = window.open('', '_blank')
    if (!w) return
    w.document.write(htmlDoc(title, md))
    w.document.close()
    w.focus()
    setTimeout(() => w.print(), 300)
  },

  /** Every Markdown table as CSV (Excel, or a Jira CSV import for user stories and test cases). */
  csv: (title: string, md: string) => {
    const tables: string[][][] = []
    let current: string[][] | null = null
    for (const line of md.split('\n')) {
      const t = line.trim()
      if (t.startsWith('|') && t.endsWith('|')) {
        const cells = t.slice(1, -1).split('|').map((c) => c.trim())
        if (cells.every((c) => /^:?-{3,}:?$/.test(c))) continue
        current ??= []
        current.push(cells)
      } else if (current) {
        tables.push(current)
        current = null
      }
    }
    if (current) tables.push(current)
    if (!tables.length) return false
    const esc = (c: string) => `"${c.replace(/\*\*/g, '').replace(/"/g, '""')}"`
    download(fileName(title, 'csv'), 'text/csv;charset=utf-8',
      '\ufeff' + tables.map((rows) => rows.map((r) => r.map(esc).join(',')).join('\n')).join('\n\n'))
    return true
  },
}
