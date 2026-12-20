import { PauseIcon, PlayIcon, SpeakerIcon, StopIcon } from './Icons.jsx';

/**
 * Listen / Pause / Resume / Stop buttons for a reader from useSpeechReader() (always a female voice).
 * The page owns the reader so it can also highlight `reader.activeId`.
 *
 *   const reader = useSpeechReader(segments);
 *   <TextReader reader={reader} />
 *   <TextReader reader={reader} from={id} />   start at the segment with this id (e.g. the chapter on screen)
 */
export default function TextReader({ reader, from, label = 'सुनें · Listen' }) {
  const {
    supported, voicesReady, status, notes, message, play, pause, resume, stop,
  } = reader;

  if (!supported) {
    return (
      <div className="listen" role="group" aria-label="Read aloud">
        <button type="button" className="listen__btn" disabled title="This browser cannot read text aloud">
          <SpeakerIcon /><span>{label}</span>
        </button>
      </div>
    );
  }

  // How each language will be read on this device (e.g. "Nepali: read with a Hindi voice"), shown while reading.
  const note = message || (status !== 'idle' ? notes.join(' · ') : '');

  return (
    <div className="listen" role="group" aria-label="Read aloud">
      {status === 'idle' && (
        <button type="button" className="listen__btn" onClick={() => play({ from })} disabled={!voicesReady}>
          <SpeakerIcon /><span>{label}</span>
        </button>
      )}
      {status === 'playing' && (
        <button type="button" className="listen__btn is-on" onClick={pause}>
          <PauseIcon /><span>Pause</span>
        </button>
      )}
      {status === 'paused' && (
        <button type="button" className="listen__btn is-on" onClick={resume}>
          <PlayIcon /><span>Resume</span>
        </button>
      )}
      {status !== 'idle' && (
        <button type="button" className="listen__btn listen__btn--icon" onClick={stop} aria-label="Stop" title="Stop">
          <StopIcon />
        </button>
      )}
      <span className="listen__note" aria-live="polite">{note}</span>
    </div>
  );
}
