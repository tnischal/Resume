/*
 * A chaupai is written as four parts:   part 1, part 2 | part 3, part 4 ||
 * Each part ends with a comma or a danda (।, ॥; in English letters a full stop). A verse with more than
 * four parts (5, 6 or more) continues on the next line, left-aligned, four parts to a line.
 */
export const PARTS_PER_LINE = 4;

const PART_DEVANAGARI_GUJARATI = /[^,।॥]+[,।॥]*/g;
const PART_ENGLISH = /[^,।॥.]+[,।॥.]*/g;

/** The parts of a verse, each with its closing comma or danda attached. */
export function verseParts(text, script = 'dev') {
  const clean = String(text || '').replace(/\\n/g, ' ').replace(/\s+/g, ' ').trim();
  const found = clean.match(script === 'en' ? PART_ENGLISH : PART_DEVANAGARI_GUJARATI) || [];
  return found.map((p) => p.trim()).filter((p) => p.replace(/[\s,।॥.]/g, '') !== '');
}

/** Lines of at most four parts. `full` is true for a line that has all four. */
export function verseLines(text, script = 'dev', perLine = PARTS_PER_LINE) {
  const parts = verseParts(text, script);
  if (parts.length === 0) return [];
  const lines = [];
  for (let i = 0; i < parts.length; i += perLine) {
    const chunk = parts.slice(i, i + perLine);
    lines.push({ text: chunk.join(' '), full: chunk.length === perLine });
  }
  return lines;
}

const PARTS_PER_BOOK_LINE = 2;
const BOOK_PART_DEVANAGARI_GUJARATI = /[^,।॥|]+[,।॥|]*/g;
const BOOK_PART_ENGLISH = /[^,।॥|.]+[,।॥|.]*/g;

/**
 * Lines for the Books page: two parts to a line.
 *   part 1, part 2 |        <- left-aligned
 *        part 3, part 4 ||  <- right-aligned
 * A verse with more parts (6, 8 ...) adds more right-aligned lines of two parts each.
 */
export function bookLines(text, script = 'dev') {
  const clean = String(text || '').replace(/\\n/g, ' ').replace(/\s+/g, ' ').trim();
  const found = clean.match(script === 'en' ? BOOK_PART_ENGLISH : BOOK_PART_DEVANAGARI_GUJARATI) || [];
  const parts = found.map((p) => p.trim()).filter((p) => p.replace(/[\s,।॥|.]/g, '') !== '');
  const lines = [];
  for (let i = 0; i < parts.length; i += PARTS_PER_BOOK_LINE) {
    lines.push({ text: parts.slice(i, i + PARTS_PER_BOOK_LINE).join(' '), full: false, align: i === 0 ? 'left' : 'right' });
  }
  return lines;
}
