import { useEffect, useRef, useState } from 'react';
import ScriptSwitch from '../components/ScriptSwitch.jsx';
import VerseCard from '../components/VerseCard.jsx';
import { ArrowLeftIcon, ArrowRightIcon, SearchIcon } from '../components/Icons.jsx';
import { EmptyState, ErrorState, Skeleton } from '../components/Status.jsx';
import { searchVerses } from '../lib/api.js';
import { useSearchParams } from '../lib/router.jsx';
import { pickVerse, useScript } from '../lib/script.js';
import { useAsync } from '../lib/useAsync.js';

export default function Search() {
  const [params, setParams] = useSearchParams();
  const script = useScript();
  const keyword = (params.get('q') || '').trim();
  const page = Math.max(1, parseInt(params.get('page') || '1', 10) || 1);
  const bookParam = parseInt(params.get('book') || '', 10);
  const bookId = Number.isNaN(bookParam) ? null : bookParam;
  const [input, setInput] = useState(keyword);
  const filterRef = useRef(null);

  useEffect(() => { setInput(keyword); }, [keyword]);

  // Tag the answer with the keyword it belongs to, so old results are never shown under a new keyword.
  const result = useAsync(
    (signal) => searchVerses(keyword, page - 1, bookId, signal).then((d) => ({ ...d, forKeyword: keyword })),
    [keyword, bookId, page], { enabled: keyword.length > 0 });

  function submit(event) {
    event.preventDefault();
    const next = input.trim();
    if (next.length < 2) return;
    setParams({ q: next });
  }

  // Build the URL for a page of one book's results (bookId null = all books). Changing the book starts at page 1.
  function show(book, p = 1) {
    const next = { q: keyword };
    if (book != null) next.book = String(book);
    if (p > 1) next.page = String(p);
    setParams(next, { keepScroll: p > 1 ? false : true });
  }

  const data = result.data && result.data.forKeyword === keyword ? result.data : undefined;
  const totalPages = data ? Math.max(1, Math.ceil(data.totalItems / data.pageSize)) : 1;
  const activeBook = data ? data.book : null;

  // On phones the book buttons form one swipeable row: keep the selected one in view.
  useEffect(() => {
    const row = filterRef.current;
    const chip = row && row.querySelector('.is-active');
    if (row && chip && row.scrollWidth > row.clientWidth) {
      row.scrollLeft = Math.max(0, chip.offsetLeft - row.offsetLeft - 16);
    }
  }, [activeBook, data]);

  return (
    <main className="page page--search">
      <h1 className="page__title">Search the verses</h1>
      <form className="search-form" onSubmit={submit} role="search" autoComplete="off">
        <label className="visually-hidden" htmlFor="q">Word to search for</label>
        <input
          id="q" name="q" type="search" className="search-input allow-input"
          minLength={2} maxLength={60} required autoFocus={keyword === ''}
          value={input} onChange={(e) => setInput(e.target.value)}
          placeholder="देवनागरी, English या ગુજરાતી · Type a word in any of the three"
        />
        <button type="submit" className="btn btn--primary"><SearchIcon /> Search</button>
      </form>

      <ScriptSwitch className="script-switch--page" />

      {keyword === '' && (
        <EmptyState title="Type a word to begin">
          Type in Devanagari, English letters or Gujarati. Enter at least two characters. Choose the script the verses are shown in above.
        </EmptyState>
      )}

      {keyword !== '' && result.error && <ErrorState error={result.error} onRetry={result.retry} />}

      {keyword !== '' && !result.error && !data && <Skeleton rows={4} />}

      {keyword !== '' && !result.error && data && (
        <div className={result.loading ? 'results is-loading' : 'results'} aria-busy={result.loading}>
          <p className="result-count" role="status">
            {data.allItems === 0
              ? <>No verses contain “{keyword}”. Check the spelling or try a shorter word.</>
              : <>
                  <strong>{data.allItems.toLocaleString()}</strong> {data.allItems === 1 ? 'verse' : 'verses'} found for “{keyword}”
                  {data.books.length > 1 && <> in {data.books.length} books</>}
                </>}
          </p>

          {data.books.length > 1 && (
            <nav className="book-filter" aria-label="Show results from one book" ref={filterRef}>
              <BookChip label="All books" count={data.allItems} active={activeBook == null} onClick={() => show(null)} />
              {data.books.map((b) => (
                <BookChip key={b.bookId} label={b.bookName} count={b.count}
                  active={activeBook === b.bookId} onClick={() => show(b.bookId)} />
              ))}
            </nav>
          )}

          {data.items.map((hit, i) => {
            const shown = pickVerse(hit, script);
            return (
            <VerseCard
              key={`${hit.searchId}-${hit.prakaranId}-${hit.chaupaiId}-${i}`}
              bookName={hit.bookName}
              prakaranId={hit.prakaranId}
              chaupaiId={hit.chaupaiId}
              verse={shown.text}
              script={shown.script}
              scale={1}
            />
            );
          })}

          {totalPages > 1 && (
            <nav className="pager" aria-label="Pages of results">
              <button type="button" className="btn btn--outline" disabled={data.page <= 0} onClick={() => show(activeBook, data.page)}>
                <ArrowLeftIcon /> Previous
              </button>
              <span className="pager__info">Page {data.page + 1} of {totalPages}</span>
              <button type="button" className="btn btn--outline" disabled={data.page + 1 >= totalPages} onClick={() => show(activeBook, data.page + 2)}>
                Next <ArrowRightIcon />
              </button>
            </nav>
          )}
        </div>
      )}
    </main>
  );
}

function BookChip({ label, count, active, onClick }) {
  return (
    <button type="button" className={active ? 'book-chip is-active' : 'book-chip'} aria-pressed={active} onClick={onClick}>
      <span className="book-chip__name">{label}</span>
      <span className="book-chip__count">{count.toLocaleString()}</span>
    </button>
  );
}
