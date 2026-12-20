import { memo, useEffect, useMemo, useRef, useState } from 'react';
import ScriptSwitch from '../components/ScriptSwitch.jsx';
import TextReader from '../components/TextReader.jsx';
import { SCRIPT_LANG } from '../lib/speech.js';
import { useSpeechReader } from '../lib/useSpeechReader.js';
import { pickVerse, useScript } from '../lib/script.js';
import { useVerseLayout } from '../lib/verseLayout.js';
import JustifiedVerse from '../components/JustifiedVerse.jsx';
import { CloseIcon, MenuIcon } from '../components/Icons.jsx';
import { EmptyState, ErrorState, Skeleton } from '../components/Status.jsx';
import { getBooks, getChapter, getChapters } from '../lib/api.js';
import { Link, useSearchParams } from '../lib/router.jsx';
import { KEYS, readJson, writeJson } from '../lib/storage.js';

/** Read-aloud id of a verse: its chapter and position. */
const verseId = (chapter, i) => `${chapter.prakaranId}-${i}`;

const SCALES = [0.9, 1, 1.12, 1.25, 1.4];

function loadScaleIndex() {
  const index = SCALES.indexOf(readJson(KEYS.fontScale, 1));
  return index >= 0 ? index : 1;
}

/**
 * One verse, drawn on canvas (never in the DOM): two parts to a line, first line left, the rest right, number at the end.
 * `speaking`: it is being read aloud, so it is tinted and kept on screen.
 */
const PlainVerse = memo(function PlainVerse({ verse, script, number, layout, scale, speaking = false }) {
  const boxRef = useRef(null);
  useEffect(() => {
    if (!speaking || !boxRef.current) return;
    const reduce = window.matchMedia && window.matchMedia('(prefers-reduced-motion: reduce)').matches;
    boxRef.current.scrollIntoView({ block: 'center', behavior: reduce ? 'auto' : 'smooth' });
  }, [speaking]);
  return (
    <div ref={boxRef} className={speaking ? 'plain-verse is-speaking' : 'plain-verse'} lang={SCRIPT_LANG[script]}
      style={{ marginBottom: Math.round(18 * Math.min(2, Math.max(1, layout.factor))) }}>
      <JustifiedVerse verse={verse} script={script} number={number} layout={layout} scale={scale} />
    </div>
  );
});

/**
 * One chapter. Its width is set by its longest line, so every right-aligned line in the chapter ends at the same edge;
 * another chapter can be wider or narrower. Chapters far from the screen are swapped for an empty box
 * of the same height, so a long book does not keep thousands of canvases in memory.
 */
function ChapterBlock({ chapter, index, totalSoFar, scale, scroller, activeId }) {
  const script = useScript();
  const ref = useRef(null);
  const height = useRef(0);
  const [near, setNear] = useState(true);
  const layout = useVerseLayout(ref, chapter.verses, script, scale);

  useEffect(() => {
    const el = ref.current;
    if (!el || !window.IntersectionObserver) return undefined;
    const io = new IntersectionObserver(
      ([entry]) => {
        if (!entry.isIntersecting && el.offsetHeight > 0) height.current = el.offsetHeight;
        setNear(entry.isIntersecting);
      },
      { root: scroller, rootMargin: '1800px 0px' });
    io.observe(el);
    return () => io.disconnect();
  }, [scroller]);

  const style = {};
  if (layout) style.maxWidth = layout.target + layout.gutter;
  if (!near && height.current) style.height = height.current;

  return (
    <section className="vchapter" ref={ref} style={style} data-index={index} aria-label={`${chapter.prakaranId}. ${chapter.prakaranName}`}>
      {near && (
        <>
          <header className="chapter__head">
            <h2 className="chapter__title">{chapter.prakaranId}. {chapter.prakaranName}</h2>
          </header>
          {layout && chapter.verses.map((v, i) => {
            const shown = pickVerse(v, script);
            return <PlainVerse key={`${v.chaupaiId}-${i}`} verse={shown.text} script={shown.script}
              speaking={activeId === verseId(chapter, i)}
              number={v.chaupaiId} layout={layout} scale={scale} />;
          })}
          <p className="vchapter__end">
            <span>Prakaran No: <strong>{chapter.prakaranId}</strong></span>
            <span>Chaupai till now: <strong>{totalSoFar}</strong></span>
          </p>
        </>
      )}
    </section>
  );
}

export default function Verses({ bookId }) {
  const [navOpen, setNavOpen] = useState(false);
  const [scaleIndex, setScaleIndex] = useState(loadScaleIndex);
  const [books, setBooks] = useState({ data: undefined, error: null });
  const [chapterList, setChapterList] = useState(undefined);
  const [listError, setListError] = useState(null);
  const [loaded, setLoaded] = useState([]);
  const [loadError, setLoadError] = useState(null);
  const [nearEnd, setNearEnd] = useState(true);
  const [tries, setTries] = useState(0);
  const [start, setStart] = useState(0);       // index of the chapter the page starts from (chosen in the dropdown)
  const [visible, setVisible] = useState(0);   // index of the chapter at the top of the screen
  const scrollerRef = useRef(null);
  const sentinelRef = useRef(null);
  const [scroller, setScroller] = useState(null);
  const busy = useRef(false);
  const run = useRef(0);
  const [params] = useSearchParams();
  const wanted = useRef(null);   // ?chapter=N: open the book at prakaran N (the home page's "pick up" link)
  wanted.current = params.get('chapter');

  useEffect(() => { setScroller(scrollerRef.current); }, []);

  useEffect(() => {
    getBooks().then((data) => setBooks({ data, error: null }), (error) => setBooks({ data: undefined, error }));
  }, [tries]);

  // A new book starts again from its first chapter, or from ?chapter=N when given.
  useEffect(() => {
    run.current += 1;
    busy.current = false;
    setLoaded([]);
    setLoadError(null);
    setListError(null);
    setChapterList(undefined);
    setStart(0);
    setVisible(0);
    setNavOpen(false);
    if (scrollerRef.current) scrollerRef.current.scrollTop = 0;
    if (!bookId) return;
    const mine = run.current;
    getChapters(bookId).then(
      (list) => {
        if (run.current !== mine) return;
        const at = wanted.current ? list.findIndex((c) => String(c.prakaranId) === wanted.current) : -1;
        if (at > 0) { setStart(at); setVisible(at); }
        setChapterList(list);
      },
      (error) => { if (run.current === mine) setListError(error); });
  }, [bookId, tries]);

  // Watch the end of the page: while it is near the screen, fetch the next chapter.
  useEffect(() => {
    const el = sentinelRef.current;
    if (!el || !scroller || !window.IntersectionObserver) return undefined;
    const io = new IntersectionObserver(([entry]) => setNearEnd(entry.isIntersecting), { root: scroller, rootMargin: '1200px 0px' });
    io.observe(el);
    return () => io.disconnect();
  }, [scroller, bookId, chapterList]);

  useEffect(() => {
    if (!bookId || !chapterList || !nearEnd || loadError || busy.current) return;
    if (start + loaded.length >= chapterList.length) return;
    const mine = run.current;
    const target = chapterList[start + loaded.length];
    busy.current = true;
    getChapter(bookId, target.prakaranId, []).then(
      (data) => {
        if (run.current !== mine) return;
        busy.current = false;
        setLoaded((l) => (start + l.length === chapterList.indexOf(target) ? [...l, data] : l));
      },
      (error) => {
        if (run.current !== mine) return;
        busy.current = false;
        setLoadError(error);
      });
  }, [bookId, chapterList, start, nearEnd, loaded.length, loadError]);

  // Keep the dropdown on the chapter the reader is looking at.
  useEffect(() => {
    if (!scroller) return undefined;
    let frame = 0;
    const update = () => {
      frame = 0;
      const toolbar = scroller.querySelector('.toolbar');
      const line = toolbar ? toolbar.getBoundingClientRect().bottom + 1 : 0;
      let current = -1;
      scroller.querySelectorAll('.vchapter').forEach((el) => {
        if (el.getBoundingClientRect().top <= line) current = Number(el.dataset.index);
      });
      setVisible(current >= 0 ? current : start);
    };
    const onScroll = () => { if (!frame) frame = requestAnimationFrame(update); };
    update();
    // On phones the window scrolls; on wider screens the content pane does.
    scroller.addEventListener('scroll', onScroll, { passive: true });
    window.addEventListener('scroll', onScroll, { passive: true });
    return () => {
      cancelAnimationFrame(frame);
      scroller.removeEventListener('scroll', onScroll);
      window.removeEventListener('scroll', onScroll);
    };
  }, [scroller, start, loaded.length]);

  /** Go straight to a chapter: scroll to it if it is already on the page, otherwise load the book from there. */
  function jumpTo(index) {
    const el = scroller && scroller.querySelector(`.vchapter[data-index="${index}"]`);
    if (el) {
      const toolbar = scroller.querySelector('.toolbar');
      el.style.scrollMarginTop = toolbar
        ? `${(parseFloat(getComputedStyle(toolbar).top) || 0) + toolbar.offsetHeight + 8}px` : '';
      el.scrollIntoView({ block: 'start' });
      return;
    }
    run.current += 1;
    busy.current = false;
    setLoaded([]);
    setLoadError(null);
    setStart(index);
    setVisible(index);
    if (scrollerRef.current) scrollerRef.current.scrollTop = 0;
    window.scrollTo(0, 0);
  }

  function changeScale(delta) {
    const next = Math.min(SCALES.length - 1, Math.max(0, scaleIndex + delta));
    setScaleIndex(next);
    writeJson(KEYS.fontScale, SCALES[next]);
  }

  const bookList = books.data || [];
  const selectedBook = bookList.find((b) => String(b.bookId) === String(bookId));
  const scale = SCALES[scaleIndex];
  const done = chapterList && start + loaded.length >= chapterList.length;

  // Listen reads the verses only, in the script shown, from the chapter on screen onwards. As the page loads more
  // chapters (the voice scrolls it down) they are added to the end, so reading carries on through the book.
  const script = useScript();
  const segments = useMemo(() => loaded.flatMap((c) => c.verses.map((v, i) => {
    const shown = pickVerse(v, script);
    return { id: verseId(c, i), lang: SCRIPT_LANG[shown.script], text: shown.text };
  })).filter((seg) => seg.text && String(seg.text).trim()), [loaded, script]);
  const reader = useSpeechReader(segments);
  const onScreen = chapterList && chapterList[visible];
  const startAt = onScreen && loaded.some((c) => c.prakaranId === onScreen.prakaranId)
    ? `${onScreen.prakaranId}-0` : undefined;

  // Running total of chaupais from the beginning of the book (chapters before `start` are counted from the chapter list).
  const totals = useMemo(() => {
    let sum = (chapterList || []).slice(0, start).reduce((n, c) => n + (c.verseCount || 0), 0);
    return loaded.map((c) => (sum += c.verses.length));
  }, [loaded, chapterList, start]);

  // Remember the chapter on screen for the "pick up where you left off" link on the home page.
  const bookName = selectedBook ? selectedBook.bookName : '';
  const reading = loaded.length > 0;
  useEffect(() => {
    const chapter = reading && chapterList && chapterList[visible];
    if (!chapter) return;
    writeJson(KEYS.last, {
      bookId: chapter.bookId, bookName: bookName || loaded[0].bookName,
      prakaranId: chapter.prakaranId, prakaranName: chapter.prakaranName, page: 'books',
    });
  }, [reading, chapterList, visible, bookName]);   // eslint-disable-line react-hooks/exhaustive-deps

  return (
    <main className="reader reader--single">
      <div className="reader__bar">
        <button type="button" className="reader__trigger" onClick={() => setNavOpen(true)} aria-expanded={navOpen} aria-controls="verses-nav">
          <MenuIcon />
          <span className="reader__trigger-text">{selectedBook ? selectedBook.bookName : 'Choose a book'}</span>
        </button>
      </div>

      <div className={navOpen ? 'reader__scrim is-open' : 'reader__scrim'} onClick={() => setNavOpen(false)} aria-hidden="true" />

      <div className={navOpen ? 'reader__nav is-open' : 'reader__nav'} id="verses-nav">
        <div className="reader__nav-head">
          <span>Books</span>
          <button type="button" className="icon-btn" onClick={() => setNavOpen(false)} aria-label="Close"><CloseIcon /></button>
        </div>
        <nav className="panel panel--books panel--solo" aria-label="Books">
          <h2 className="panel__title">ग्रन्थ · Books</h2>
          {books.error && <ErrorState error={books.error} onRetry={() => setTries((n) => n + 1)} />}
          {!books.error && !books.data && <Skeleton rows={2} />}
          <ul className="list">
            {bookList.map((b) => (
              <li key={b.bookId}>
                <Link to={`/books/${b.bookId}`} className="list__item"
                  aria-current={String(b.bookId) === String(bookId) ? 'true' : undefined}>
                  <span>{b.bookName}</span>
                </Link>
              </li>
            ))}
          </ul>
        </nav>
      </div>

      <section className="reader__content" aria-label="Verses" ref={scrollerRef}>
        <div className="toolbar">
          {chapterList && chapterList.length > 0 && (
            <label className="toolbar__group chapter-jump">
              <span className="toolbar__legend">प्रकरण · Chapter</span>
              <select className="chapter-jump__select" value={visible} onChange={(e) => jumpTo(Number(e.target.value))}>
                {chapterList.map((c, i) => (
                  <option key={c.prakaranId} value={i}>{c.prakaranId}. {c.prakaranName}</option>
                ))}
              </select>
            </label>
          )}
          <ScriptSwitch />
          {loaded.length > 0 && <TextReader reader={reader} from={startAt} />}
          <div className="toolbar__group" role="group" aria-label="Text size">
            <button type="button" className="icon-btn icon-btn--text" onClick={() => changeScale(-1)}
              disabled={scaleIndex === 0} aria-label="Smaller text" title="Smaller text">A−</button>
            <button type="button" className="icon-btn icon-btn--text icon-btn--big" onClick={() => changeScale(1)}
              disabled={scaleIndex === SCALES.length - 1} aria-label="Larger text" title="Larger text">A+</button>
          </div>
        </div>

        <div className="reader__body">
          {!bookId && (
            <EmptyState title="Choose a book">
              <span className="hint-wide">Pick a book on the left.</span>
              <span className="hint-narrow">Tap “Choose a book” above to pick a book.</span>
              {' '}All its chapters, from the first to the last, appear here as verses only.
            </EmptyState>
          )}
          {bookId && listError && <ErrorState error={listError} onRetry={() => setTries((n) => n + 1)} />}
          {bookId && !listError && !chapterList && <Skeleton rows={4} />}

          {bookId && chapterList && (
            <>
              <header className="vbook__head">
                <h1 className="vbook__title">{selectedBook ? selectedBook.bookName : ''}</h1>
              </header>
              {loaded.map((c, i) => (
                <ChapterBlock key={c.prakaranId} chapter={c} index={start + i} totalSoFar={totals[i]} scale={scale} scroller={scroller}
                  activeId={reader.activeId} />
              ))}
              {loadError && <ErrorState error={loadError} onRetry={() => setLoadError(null)} />}
              {!done && !loadError && <Skeleton rows={2} />}
              {done && <p className="vbook__finish">॥ इति ॥ · End of {selectedBook ? selectedBook.bookName : 'the book'}</p>}
              <div ref={sentinelRef} className="vbook__sentinel" aria-hidden="true" />
            </>
          )}
        </div>
      </section>
    </main>
  );
}
