/*
 * Talks to the Spring Boot API.
 *
 *  1. GET /api/p2/session starts the visitor's session and returns a short-lived page key.
 *  2. Verse text (chapters, search results) comes back AES-GCM encrypted with that key and is decrypted
 *     here, in memory, with WebCrypto. It never appears in the HTML.
 *  3. When the key has expired or served its maximum number of requests the server answers 403;
 *     we fetch a fresh key and retry once, so readers never see "page expired" during normal use.
 */

export const CLIENT_HEADERS = { 'X-Tartam-Client': 'reader' };

export class ApiError extends Error {
  constructor(status, message) {
    super(message);
    this.name = 'ApiError';
    this.status = status;
  }
}

function fromBase64(value) {
  const bin = atob(value);
  const out = new Uint8Array(bin.length);
  for (let i = 0; i < bin.length; i++) out[i] = bin.charCodeAt(i);
  return out;
}

async function toError(res) {
  if (res.status === 429) return new ApiError(429, 'बहुत तेज़। कुछ क्षण रुकें · Too many requests. Please wait a moment.');
  if (res.status === 403) return new ApiError(403, 'पृष्ठ पुराना हो गया · This page has expired. Please reload.');
  let message = 'Something went wrong. Please try again.';
  try {
    const body = await res.json();
    if (body && typeof body.error === 'string' && res.status !== 500) message = body.error;
  } catch {
    /* not JSON */
  }
  return new ApiError(res.status, message);
}

let keyPromise = null;

function loadKey(force = false) {
  if (force || !keyPromise) {
    const promise = (async () => {
      if (!window.crypto || !window.crypto.subtle) {
        throw new ApiError(0, 'Please open the site over https.');
      }
      const res = await fetch('/api/p2/session', {
        headers: CLIENT_HEADERS, credentials: 'same-origin', cache: 'no-store',
      });
      if (!res.ok) throw await toError(res);
      const { nonce, key } = await res.json();
      const cryptoKey = await crypto.subtle.importKey('raw', fromBase64(key), { name: 'AES-GCM' }, false, ['decrypt']);
      return { nonce, cryptoKey };
    })();
    promise.catch(() => { if (keyPromise === promise) keyPromise = null; });
    keyPromise = promise;
  }
  return keyPromise;
}

/**
 * Makes sure the visitor has a session (the API refuses calls without one). `fresh` asks for a new one, e.g. after
 * a 403. Used by calls made outside this file, such as the text-to-speech request.
 */
export async function ensureSession(fresh = false) {
  await loadKey(fresh);
}

/** GET that needs the session cookie but returns plain JSON (book and chapter names). */
async function getPlain(url, signal) {
  for (let attempt = 0; attempt < 2; attempt++) {
    await loadKey(attempt > 0);
    const res = await fetch(url, { headers: CLIENT_HEADERS, credentials: 'same-origin', cache: 'no-store', signal });
    if (res.status === 403 && attempt === 0) continue;
    if (!res.ok) throw await toError(res);
    return res.json();
  }
  throw new ApiError(403, 'This page has expired. Please reload.');
}

/** GET whose body is encrypted with the page key. Resolves to the decrypted JSON. */
async function getProtected(url, signal) {
  for (let attempt = 0; attempt < 2; attempt++) {
    const { nonce, cryptoKey } = await loadKey(attempt > 0);
    const res = await fetch(url, {
      headers: { ...CLIENT_HEADERS, 'X-Page-Nonce': nonce },
      credentials: 'same-origin', cache: 'no-store', signal,
    });
    if (res.status === 403 && attempt === 0) continue;
    if (!res.ok) throw await toError(res);
    const body = await res.json();
    const raw = fromBase64(body.p);
    const plain = await crypto.subtle.decrypt({ name: 'AES-GCM', iv: raw.slice(0, 12) }, cryptoKey, raw.slice(12));
    return JSON.parse(new TextDecoder().decode(plain));
  }
  throw new ApiError(403, 'This page has expired. Please reload.');
}

// Book and chapter lists rarely change, so keep them for the life of the page.
const catalogCache = new Map();

function cached(key, load) {
  if (!catalogCache.has(key)) {
    const promise = load();
    promise.catch(() => catalogCache.delete(key));
    catalogCache.set(key, promise);
  }
  return catalogCache.get(key);
}

export function getBooks() {
  return cached('books', () => getPlain('/api/p2/books'));
}

/** Meaning languages that have data, e.g. ['EN','NE','HI']. A new language shows up here as soon as it is in the database. */
export function getMeanings() {
  return cached('meanings', () => getPlain('/api/p2/meanings'));
}

/** Languages that have explanations, e.g. ['NE','HI']. Empty until explanations are loaded into the database. */
export function getExplanations() {
  return cached('explanations', () => getPlain('/api/p2/explanations'));
}

export function getChapters(bookId) {
  return cached('chapters:' + bookId, () => getPlain('/api/p2/books/' + encodeURIComponent(bookId) + '/chapters'));
}

/**
 * langs: array of 'EN' | 'NE' | 'HI' | 'GU' (meanings).
 * explain: one language code whose explanation is also sent, or '' for none.
 */
export function getChapter(bookId, chapterId, langs, explain, signal) {
  const url = '/api/p2/chapter?book=' + encodeURIComponent(bookId)
    + '&chapter=' + encodeURIComponent(chapterId)
    + '&langs=' + encodeURIComponent(langs.join(','))
    + (explain ? '&explain=' + encodeURIComponent(explain) : '');
  return getProtected(url, signal);
}

/**
 * page is zero-based, as in the API. bookId (optional) limits the results to one book.
 * The answer: { items, page, pageSize, totalItems, allItems, book, books: [{ bookId, bookName, count }] }
 */
export function searchVerses(keyword, page, bookId, signal) {
  return getProtected('/api/p2/search?q=' + encodeURIComponent(keyword) + '&page=' + page
    + (bookId != null ? '&book=' + encodeURIComponent(bookId) : ''), signal);
}
