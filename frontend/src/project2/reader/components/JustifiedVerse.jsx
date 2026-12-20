import { memo, useEffect, useMemo, useRef } from 'react';
import { drawJustified, verseKind } from '../lib/canvasText.js';
import { bookLines } from '../lib/verseLines.js';
import { useTheme } from '../lib/theme.jsx';

/**
 * One verse drawn on canvas (never in the DOM) the Tartam Sagar way: two parts to a line, the first line left,
 * the rest right, the number after the last line. `layout` comes from useVerseLayout().
 */
function JustifiedVerse({ verse, script, number, layout, scale }) {
  const canvasRef = useRef(null);
  const { resolved } = useTheme();
  const kind = verseKind(script);
  const lines = useMemo(() => bookLines(verse, script), [verse, script]);
  useEffect(() => {
    if (canvasRef.current) drawJustified(canvasRef.current, lines, number, layout, scale, kind);
  }, [lines, kind, number, layout, scale, resolved]);
  return <canvas ref={canvasRef} role="img" aria-label="Verse drawn as an image to protect the text" />;
}

export default memo(JustifiedVerse);
