import { useEffect, useState } from 'react';
import { pickVerse } from './script.js';
import { fontsReady, measureVerseLines, NUMBER_GUTTER, verseKind } from './canvasText.js';
import { bookLines } from './verseLines.js';

const MAX_GROW = 2.2;   // the largest the verse text may grow on a very wide screen

/**
 * The shared layout of a chapter's verses, as on the Tartam Sagar (verses only) page: every verse is drawn at the
 * same size, sized so that the chapter's longest line fills the room, so all right-aligned lines end at one edge.
 *
 * `ref` is the chapter's element; the room is measured on its parent (the chapter itself is then given
 * maxWidth = layout.target + layout.gutter). Returns null until the fonts are loaded and the room is known.
 *
 *   layout = { factor, gutter, target }   (see drawJustified)
 */
export function useVerseLayout(ref, verses, script, scale) {
  const [layout, setLayout] = useState(null);

  useEffect(() => {
    const el = ref.current;
    if (!el || !el.parentElement || !verses) return undefined;
    const parent = el.parentElement;
    const picked = verses.map((v) => pickVerse(v, script));
    const kinds = new Set(picked.map((p) => p.script));
    let cancelled = false;
    let timer = 0;
    let lastWidth = 0;

    const compute = () => {
      if (cancelled) return;
      const cs = getComputedStyle(parent);
      const inner = parent.clientWidth - parseFloat(cs.paddingLeft) - parseFloat(cs.paddingRight);
      const room = Math.floor(inner) * (scale < 1 ? 0.8 : 1);   // A− leaves some margin
      if (room - NUMBER_GUTTER < 120) return;
      lastWidth = Math.floor(parent.clientWidth);
      const widest = Math.max(1, ...[...kinds].map((k) => Math.max(1, ...measureVerseLines(
        picked.filter((p) => p.script === k).flatMap((p) => bookLines(p.text, k).map((l) => l.text)),
        scale, verseKind(k)))));
      // Use the whole width: the text grows (up to MAX_GROW) on big screens and shrinks on small ones.
      let factor = Math.min(MAX_GROW, (room - NUMBER_GUTTER) / widest);
      let gutter = NUMBER_GUTTER;
      if (factor > 1) {
        gutter = Math.round(NUMBER_GUTTER * Math.min(1.8, factor));
        factor = Math.min(MAX_GROW, (room - gutter) / widest);
      }
      setLayout({ factor, gutter, target: Math.floor(widest * factor) });
    };

    fontsReady.then(compute);
    let observer;
    if (window.ResizeObserver) {
      observer = new ResizeObserver(() => {
        if (Math.floor(parent.clientWidth) === lastWidth) return;
        clearTimeout(timer);
        timer = setTimeout(compute, 100);
      });
      observer.observe(parent);
    }
    return () => { cancelled = true; clearTimeout(timer); if (observer) observer.disconnect(); };
  }, [ref, verses, scale, script]);

  return layout;
}
