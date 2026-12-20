import { useEffect, useRef, useState } from 'react'
import { p3 } from './api'
import type { Capabilities } from './types'

type Mode = 'text' | 'audio' | 'image' | 'file'
const TEXT_FILES = '.txt,.md,.csv,.json,.xml,.html,.htm,.vtt,.srt,.yaml,.yml,.sql'

/** Multimodal input: typed notes, a recording (transcribed), an image (read by a vision model) or a text file. */
export default function EvidencePanel({ initiativeId, taskKey, caps, onAdded }: {
  initiativeId: number; taskKey: string; caps: Capabilities; onAdded: (id?: number) => Promise<void>
}) {
  const [mode, setMode] = useState<Mode>('text')
  const [label, setLabel] = useState('')
  const [text, setText] = useState('')
  const [hint, setHint] = useState('')
  const [busy, setBusy] = useState<string | null>(null)
  const [msg, setMsg] = useState<string | null>(null)
  const recorder = useRef<MediaRecorder | null>(null)
  const chunks = useRef<Blob[]>([])
  const [recording, setRecording] = useState(0)

  useEffect(() => {
    if (!recording) return
    const t = setInterval(() => setRecording((s) => s + 1), 1000)
    return () => clearInterval(t)
  }, [recording > 0]) // eslint-disable-line react-hooks/exhaustive-deps

  const done = async (work: () => Promise<{ id: number; chars: number }>, what: string) => {
    setBusy(what); setMsg(null)
    try {
      const input = await work()
      setLabel(''); setText(''); setHint('')
      setMsg(`Saved (${input.chars.toLocaleString()} characters) and ticked below.`)
      await onAdded(input.id)
    } catch (e) { setMsg((e as Error).message) } finally { setBusy(null) }
  }

  const addText = () => done(() => p3.addInput(initiativeId, { kind: 'TEXT', label: label || 'Notes', content: text, taskKey }), 'Saving')
  const addFile = (f?: File) => f && done(async () =>
    p3.addInput(initiativeId, { kind: 'FILE', label: label || f.name, content: await f.text(), taskKey }), 'Reading file')
  const addAudio = (blob: Blob, name: string) => done(() => p3.audio(initiativeId, blob, name, label, taskKey), 'Transcribing')
  const addImage = (f?: File) => f && done(() => p3.image(initiativeId, f, label || f.name, hint, taskKey), 'Reading image')

  const startRecording = async () => {
    try {
      const stream = await navigator.mediaDevices.getUserMedia({ audio: true })
      const rec = new MediaRecorder(stream)
      chunks.current = []
      rec.ondataavailable = (e) => chunks.current.push(e.data)
      rec.onstop = () => {
        stream.getTracks().forEach((t) => t.stop())
        setRecording(0)
        const type = rec.mimeType || 'audio/webm'
        addAudio(new Blob(chunks.current, { type }), `recording.${type.includes('mp4') ? 'm4a' : 'webm'}`)
      }
      rec.start()
      recorder.current = rec
      setRecording(1)
    } catch { setMsg('Microphone not available. Upload a recording instead.') }
  }

  const tabs: { id: Mode; label: string; off?: string }[] = [
    { id: 'text', label: 'Type or paste' },
    { id: 'audio', label: 'Audio', off: caps.audio ? undefined : 'Needs the AI model on the server' },
    { id: 'image', label: 'Image', off: caps.images ? undefined : 'Needs the AI model on the server' },
    { id: 'file', label: 'Text file' },
  ]

  return (
    <fieldset className="ba-evidence">
      <legend>Add evidence <span className="muted small">(meeting notes, transcripts, whiteboards, screenshots)</span></legend>
      <div className="ba-seg" role="tablist">
        {tabs.map((t) => (
          <button key={t.id} role="tab" aria-selected={mode === t.id} className={mode === t.id ? 'active' : ''} disabled={!!t.off} title={t.off}
            onClick={() => setMode(t.id)}>{t.label}</button>
        ))}
      </div>
      <input className="ba-label-input" placeholder="Label (optional), e.g. Workshop with Operations" value={label} onChange={(e) => setLabel(e.target.value)} maxLength={200} />
      {mode === 'text' && (
        <>
          <textarea rows={4} value={text} onChange={(e) => setText(e.target.value)} placeholder="Paste a transcript, email thread, notes or requirements" />
          <button className="btn sm" disabled={!!busy || !text.trim()} onClick={addText}>Save as evidence</button>
        </>
      )}
      {mode === 'audio' && (
        <div className="ba-actions">
          {recording ? (
            <button className="btn sm primary" onClick={() => recorder.current?.stop()}>■ Stop ({Math.floor((recording - 1) / 60)}:{String((recording - 1) % 60).padStart(2, '0')})</button>
          ) : (
            <button className="btn sm" disabled={!!busy} onClick={startRecording}>● Record</button>
          )}
          <label className="btn sm ba-file">Upload a recording<input type="file" accept="audio/*,video/webm,.m4a,.mp3,.wav,.webm" onChange={(e) => { const f = e.target.files?.[0]; if (f) addAudio(f, f.name) }} /></label>
          <span className="muted small">Max 10 MB. Transcribed by a speech-to-text model.</span>
        </div>
      )}
      {mode === 'image' && (
        <>
          <input placeholder="What does it show? (optional) e.g. as-is claims process on a whiteboard" value={hint} onChange={(e) => setHint(e.target.value)} maxLength={300} />
          <label className="btn sm ba-file">Choose an image<input type="file" accept="image/png,image/jpeg,image/webp,image/gif" onChange={(e) => addImage(e.target.files?.[0])} /></label>
          <span className="muted small">A vision model transcribes the text and describes diagrams as steps.</span>
        </>
      )}
      {mode === 'file' && (
        <label className="btn sm ba-file">Choose a text file<input type="file" accept={TEXT_FILES} onChange={(e) => addFile(e.target.files?.[0])} /></label>
      )}
      {(busy || msg) && <p className="muted small" aria-live="polite">{busy ? `${busy}…` : msg}</p>}
    </fieldset>
  )
}
