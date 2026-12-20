/*
 * Draws verse and meaning text on <canvas> instead of putting it in the page.
 * Text that is never in the DOM cannot be selected, copied or read from "view source".
 */

const DEVA_SERIF = '"Noto Serif Devanagari", "Noto Serif", "Nirmala UI", "Kohinoor Devanagari", serif';
const DEVA_SANS = '"Noto Sans Devanagari", "Nirmala UI", "Kohinoor Devanagari", sans-serif';
const LATIN_SERIF = '"Newsreader Variable", Georgia, "Times New Roman", serif';
const GUJ_SERIF = '"Noto Serif Gujarati", "Gujarati Sangam MN", "Nirmala UI", "Shruti", serif';
const LATIN_SANS = '"Figtree Variable", system-ui, -apple-system, "Segoe UI", sans-serif';

// size is in CSS px at font scale 1. `after` is the gap below the block.
const STYLES = {
  verse: { size: 21, weight: 700, color: '--verse', family: DEVA_SERIF, lineHeight: 1.8, after: 10 },
  verseEN: { size: 21, weight: 600, color: '--verse', family: LATIN_SERIF, lineHeight: 1.65, after: 10 },
  verseGU: { size: 21, weight: 700, color: '--verse', family: GUJ_SERIF, lineHeight: 1.85, after: 10 },
  EN: { size: 17.5, weight: 400, color: '--en', family: LATIN_SERIF, lineHeight: 1.6, after: 8, tag: 'English', tagFamily: LATIN_SANS },
  NE: { size: 16.5, weight: 400, color: '--ne', family: DEVA_SANS, lineHeight: 1.75, after: 8, tag: 'नेपाली', tagFamily: DEVA_SANS },
  GU: { size: 16.5, weight: 400, color: '--gu', family: GUJ_SERIF, lineHeight: 1.85, after: 8, tag: 'ગુજરાતી', tagFamily: GUJ_SERIF },
  HI: { size: 16.5, weight: 400, color: '--hi', family: DEVA_SANS, lineHeight: 1.75, after: 8, tag: 'हिन्दी', tagFamily: DEVA_SANS },
  // Explanations: shown under the dashed line after the meaning, a little smaller, in the language's colour, with no
  // label, across the full width. `paragraphs` keeps the blank lines between paragraphs.
  xEN: { size: 16, weight: 400, color: '--en', family: LATIN_SERIF, lineHeight: 1.6, after: 8, paragraphs: true },
  xNE: { size: 15.5, weight: 400, color: '--ne', family: DEVA_SANS, lineHeight: 1.75, after: 8, paragraphs: true },
  xHI: { size: 15.5, weight: 400, color: '--hi', family: DEVA_SANS, lineHeight: 1.75, after: 8, paragraphs: true },
  xGU: { size: 15.5, weight: 400, color: '--gu', family: GUJ_SERIF, lineHeight: 1.85, after: 8, paragraphs: true },
};

// Browsers (Safari on iPhone above all) refuse to draw on a canvas larger than about 16.7 million pixels, which a
// long explanation at 3x pixel density can exceed. Above this the canvas is drawn at a lower density instead.
const MAX_CANVAS_PIXELS = 16000000;
// A blank line between paragraphs is this fraction of a full line.
const PARAGRAPH_GAP = 0.55;

const TAG_LINE = 15; // px between the two lines of a tag in the left column

const SUFFIX = { size: 15, weight: 700, color: '--accent', family: LATIN_SANS };
const GUTTER = 78;
const WIDE = 560;

function cssVar(name) {
  return getComputedStyle(document.documentElement).getPropertyValue(name).trim() || '#000';
}

function fontString(style, scale) {
  return `${style.weight} ${style.size * scale}px ${style.family}`;
}

/** Resolves when the web fonts used on canvas are ready (or after 2.5 s, so text never stays blank). */
export const fontsReady = (() => {
  if (!document.fonts || !document.fonts.load) return Promise.resolve();
  const loading = Promise.all([
    document.fonts.load('700 21px "Noto Serif Devanagari"', 'अआइ'),
    document.fonts.load('700 21px "Noto Serif Gujarati"', 'અઆઇ'),
    document.fonts.load('400 16px "Noto Serif Gujarati"', 'અઆઇ'),
    document.fonts.load('400 16px "Noto Sans Devanagari"', 'अआइ'),
    document.fonts.load('600 12px "Noto Sans Devanagari"', 'नेपाली'),
    document.fonts.load('400 17px "Newsreader Variable"', 'Ag'),
    document.fonts.load('600 12px "Figtree Variable"', 'Ag'),
  ]).catch(() => { /* fall back to system fonts */ });
  const timeout = new Promise((resolve) => setTimeout(resolve, 2500));
  return Promise.race([loading, timeout]);
})();

/**
 * Real line breaks. The texts in the database often hold a typed "\n" (a backslash and an n, e.g. "…।\n\nदोस्रो…")
 * instead of an actual new line; these become new lines too ("\r\n" and "\r" likewise).
 */
export function lineBreaks(text) {
  return String(text ?? '').replace(/\\r\\n|\\n|\\r/g, '\n').replace(/\r\n?/g, '\n');
}

/** Lines that fit maxWidth. With keepParagraphs a blank line between paragraphs is kept as an empty line (''). */
function wrap(ctx, text, maxWidth, keepParagraphs = false) {
  const lines = [];
  lineBreaks(text).split(keepParagraphs ? /\n/ : /\n+/).forEach((paragraph) => {
    if (!paragraph.trim()) {
      if (keepParagraphs && lines.length && lines[lines.length - 1] !== '') lines.push('');
      return;
    }
    const words = paragraph.trim().split(/\s+/).filter(Boolean);
    let line = '';
    words.forEach((word) => {
      const test = line ? `${line} ${word}` : word;
      if (!line || ctx.measureText(test).width <= maxWidth) {
        line = test;
      } else {
        lines.push(line);
        line = word;
      }
      // Break a single word that is wider than the line.
      while (ctx.measureText(line).width > maxWidth && line.length > 1) {
        let cut = line.length - 1;
        while (cut > 1 && ctx.measureText(line.slice(0, cut)).width > maxWidth) cut--;
        lines.push(line.slice(0, cut));
        line = line.slice(cut);
      }
    });
    if (line) lines.push(line);
  });
  while (lines.length && lines[lines.length - 1] === '') lines.pop();
  return lines;
}

/** Height of each line: an empty line (paragraph gap) is shorter than a line of text. */
const lineHeights = (lines, lineHeight) => lines.map((l) => (l === '' ? lineHeight * PARAGRAPH_GAP : lineHeight));

/** Style name for a verse written in the given script ('dev' | 'en' | 'gu'). */
export const verseKind = (script) => (script === 'en' ? 'verseEN' : script === 'gu' ? 'verseGU' : 'verse');

/**
 * blocks: [{ kind: 'verse' | 'verseEN' | 'verseGU' | 'EN' | 'NE' | 'HI' | 'GU' | 'xEN' | 'xNE' | 'xHI' | 'xGU', text }].
 * Sizes the canvas and paints it.
 */
export function drawCard(canvas, blocks, width, scale = 1) {
  const ctx = canvas.getContext('2d');
  if (!ctx) return;
  const gutter = width >= WIDE ? GUTTER : 0;

  // Pass 1: layout
  const layout = [];
  let height = 0;
  blocks.forEach((block) => {
    const style = STYLES[block.kind];
    if (!style || !block.text) return;
    const tagged = Boolean(style.tag);
    const textWidth = width - (tagged ? gutter : 0) - (block.reserveRight || 0);
    ctx.font = fontString(style, scale);
    const suffix = block.suffix ? String(block.suffix) : '';
    const lines = wrap(ctx, suffix ? `${block.text} ${suffix}` : block.text, Math.max(textWidth, 60), Boolean(style.paragraphs));
    const lineHeight = style.size * scale * style.lineHeight;
    const heights = lineHeights(lines, lineHeight);
    const tagHeight = tagged && gutter === 0 ? 20 : 0;
    const tagLines = tagged ? style.tag.split('\n') : [];
    // In the left column a two-line tag must not run past the end of a one-line text.
    const textHeight = heights.reduce((a, b) => a + b, 0);
    const tagColumn = tagged && gutter ? lineHeight * 0.72 + (tagLines.length - 1) * TAG_LINE + 6 : 0;
    layout.push({ style, suffix, lines, heights, lineHeight, top: height, tagHeight, tagLines, gutter: tagged ? gutter : 0 });
    height += tagHeight + Math.max(textHeight, tagColumn) + style.after * scale;
  });
  height = Math.ceil(height + 2);
  const dpr = Math.min(window.devicePixelRatio || 1, 3, Math.sqrt(MAX_CANVAS_PIXELS / (width * height)));

  // Pass 2: paint
  canvas.width = Math.round(width * dpr);
  canvas.height = Math.round(height * dpr);
  canvas.style.width = `${width}px`;
  canvas.style.height = `${height}px`;
  ctx.setTransform(dpr, 0, 0, dpr, 0, 0);
  ctx.clearRect(0, 0, width, height);
  ctx.textBaseline = 'alphabetic';

  const muted = cssVar('--muted');
  layout.forEach((item) => {
    let y = item.top;
    if (item.style.tag) {
      ctx.font = `600 12.5px ${item.style.tagFamily}`;
      ctx.fillStyle = muted;
      if (item.tagHeight) {
        ctx.fillText(item.tagLines.join(' · '), 0, y + 13);
        y += item.tagHeight;
      } else {
        item.tagLines.forEach((t, k) => ctx.fillText(t, 0, y + item.lineHeight * 0.72 + k * TAG_LINE));
      }
    }
    ctx.font = fontString(item.style, scale);
    ctx.fillStyle = cssVar(item.style.color);
    let lineTop = y;
    item.lines.forEach((line, i) => {
      const baseline = lineTop + item.lineHeight * 0.72;
      lineTop += item.heights[i];
      if (line === '') return;
      const sfx = item.suffix;
      if (sfx && i === item.lines.length - 1 && line.endsWith(sfx)) {
        // Verse text, then the chaupai number in its own style on the same line.
        const head = line.slice(0, line.length - sfx.length);
        ctx.fillText(head, item.gutter, baseline);
        const x = item.gutter + ctx.measureText(head).width + (head ? 6 : 0);
        ctx.font = `${SUFFIX.weight} ${SUFFIX.size * scale}px ${SUFFIX.family}`;
        ctx.fillStyle = cssVar(SUFFIX.color);
        ctx.fillText(sfx, x, baseline);
        ctx.font = fontString(item.style, scale);
        ctx.fillStyle = cssVar(item.style.color);
      } else {
        ctx.fillText(line, item.gutter, baseline);
      }
    });
  });
}

// ---- Verses-only reader: every line of a chapter has the same width -------------------------------------

/** Space kept to the right of the lines for the verse number. */
export const NUMBER_GUTTER = 52;

/** Line height (px) of a verse in the given script at the given text scale. */
export function verseLineHeight(script, scale = 1) {
  const style = STYLES[verseKind(script)];
  return style.size * scale * style.lineHeight;
}

/** Natural widths (px) of the given lines in the verse font. */
export function measureVerseLines(lines, scale, kind = 'verse') {
  const ctx = document.createElement('canvas').getContext('2d');
  ctx.font = fontString(STYLES[kind], scale);
  return lines.map((l) => ctx.measureText(l).width);
}

/**
 * Draws one verse as single lines, each stretched (by widening the gaps between words) to exactly
 * layout.target px, with the verse number in its own column to the right.
 * layout = { factor, target }: factor shrinks the font so that the longest line of the chapter fits.
 */
export function drawJustified(canvas, lines, number, layout, scale, kind = 'verse') {
  // lines: [{ text, full, align }]. A full (four-part) line is stretched to the chapter width, an align: 'right' line
  // ends at the chapter's right edge; the rest stay left-aligned.
  const ctx = canvas.getContext('2d');
  if (!ctx) return;
  const style = STYLES[kind];
  const size = style.size * scale * layout.factor;
  const lineHeight = size * (style.lineHeight || 1.7) * 0.95;
  const gutter = layout.gutter || NUMBER_GUTTER;
  const grow = Math.max(1, layout.factor);
  const width = layout.target + gutter;
  const height = Math.ceil(lines.length * lineHeight + 2);
  const dpr = Math.min(window.devicePixelRatio || 1, 3);

  canvas.width = Math.round(width * dpr);
  canvas.height = Math.round(height * dpr);
  canvas.style.width = `${width}px`;
  canvas.style.height = `${height}px`;
  ctx.setTransform(dpr, 0, 0, dpr, 0, 0);
  ctx.clearRect(0, 0, width, height);
  ctx.textBaseline = 'alphabetic';
  ctx.font = `${style.weight} ${size}px ${style.family}`;
  ctx.fillStyle = cssVar(style.color);

  const space = ctx.measureText(' ').width;
  let lastEnd = layout.target;
  lines.forEach((line, i) => {
    const baseline = i * lineHeight + lineHeight * 0.72;
    const words = line.text.split(/\s+/).filter(Boolean);
    const widths = words.map((w) => ctx.measureText(w).width);
    const natural = widths.reduce((a, b) => a + b, 0) + space * Math.max(0, words.length - 1);
    if (line.align === 'right') {
      ctx.fillText(line.text, Math.max(0, layout.target - natural), baseline);
      lastEnd = layout.target;
      return;
    }
    if (!line.full || words.length < 2) {
      ctx.fillText(line.text, 0, baseline);
      lastEnd = line.full ? layout.target : Math.min(natural, layout.target);
      return;
    }
    const gap = space + Math.max(0, layout.target - natural) / (words.length - 1);
    let x = 0;
    words.forEach((w, k) => {
      ctx.fillText(w, x, baseline);
      x += widths[k] + gap;
    });
    lastEnd = layout.target;
  });

  if (number > 0) {
    const last = (lines.length - 1) * lineHeight + lineHeight * 0.72;
    ctx.font = `${SUFFIX.weight} ${SUFFIX.size * scale * Math.min(grow, 1.8)}px ${SUFFIX.family}`;
    ctx.fillStyle = cssVar(SUFFIX.color);
    ctx.fillText(String(number), lastEnd + 16 * Math.min(grow, 1.8), last);   // right after the verse's last line
  }
}
