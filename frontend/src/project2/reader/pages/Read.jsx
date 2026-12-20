import { useCallback, useEffect, useMemo, useRef, useState } from 'react';
import VerseCard from '../components/VerseCard.jsx';
import { ArrowLeftIcon, ArrowRightIcon, CloseIcon, MenuIcon } from '../components/Icons.jsx';
import MultiPicker from '../components/MultiPicker.jsx';
import Picker from '../components/Picker.jsx';
import ScriptSwitch from '../components/ScriptSwitch.jsx';
import TextReader from '../components/TextReader.jsx';
import { EmptyState, ErrorState, Skeleton } from '../components/Status.jsx';
import { getBooks, getChapter, getChapters, getExplanations, getMeanings } from '../lib/api.js';
import { Link } from '../lib/router.jsx';
import { pickVerse, useScript } from '../lib/script.js';
import { SCRIPT_LANG, SPEECH_LANG } from '../lib/speech.js';
import { useSpeechReader } from '../lib/useSpeechReader.js';
import { useVerseLayout } from '../lib/verseLayout.js';
import { KEYS, readJson, writeJson } from '../lib/storage.js';
import { useAsync } from '../lib/useAsync.js';

// Meaning languages; several can be chosen. `field` is the verse's meaning field; its explanation is
// `<field>Explanation`. This order is the display order.
const LANGUAGES = [
    { code: 'EN', label: 'English', field: 'english' },
    { code: 'NE', label: 'नेपाली', field: 'nepali' },
    { code: 'HI', label: 'हिन्दी', field: 'hindi' },
    { code: 'GU', label: 'ગુજરાતી', field: 'gujarati' },   // offered only once it has data
];
const CODES = LANGUAGES.map((l) => l.code);
const SCALES = [0.9, 1, 1.12, 1.25, 1.4];

// Nothing is ticked at first (the verse only); the reader's choice is then remembered in this browser.
function loadLanguages() {
    const saved = readJson(KEYS.meaningLangs, []);
    return Array.isArray(saved) ? CODES.filter((c) => saved.includes(c)) : [];
}

function loadScaleIndex() {
    const saved = readJson(KEYS.fontScale, 1);
    const index = SCALES.indexOf(saved);
    return index >= 0 ? index : 1;
}

export default function Read({ bookId, chapterId }) {
    const [navOpen, setNavOpen] = useState(false);
    const [langs, setLangs] = useState(loadLanguages);
    // Unticked every time the page opens: explanations are long, so they are only downloaded when asked for.
    // Explanation language: '' (off) every time the page opens. One language only, because explanations are long;
    // only that one is downloaded.
    const [explain, setExplain] = useState('');
    const [scaleIndex, setScaleIndex] = useState(loadScaleIndex);
    const [refetchToken, setRefetchToken] = useState(0);
    const scrollerRef = useRef(null);
    const script = useScript();

    const langsRef = useRef(langs);
    langsRef.current = langs;

    const books = useAsync(() => getBooks(), []);
    const meanings = useAsync(() => getMeanings(), []);
    // Until the list arrives show the three languages that always exist; a language with no data is never shown.
    const offered = meanings.data || ['EN', 'NE', 'HI'];
    // The Explanation dropdown offers the languages that have explanations (all of them if that list can't be
    // loaded, e.g. from an older server). It does not depend on the meaning languages that are ticked.
    const explanations = useAsync(() => getExplanations(), []);
    const explainOptions = LANGUAGES.filter((l) => (Array.isArray(explanations.data)
        ? explanations.data.includes(l.code) : offered.includes(l.code)));
    const explainRef = useRef(explain);
    explainRef.current = explain;
    const chapters = useAsync(() => getChapters(bookId), [bookId], { enabled: Boolean(bookId) });
    const chapter = useAsync(
        (signal) => getChapter(bookId, chapterId, langsRef.current, explainRef.current, signal),
        [bookId, chapterId, refetchToken],
        { enabled: Boolean(bookId && chapterId) });

    const current = chapter.data
    && String(chapter.data.bookId) === String(bookId)
    && String(chapter.data.prakaranId) === String(chapterId)
        ? chapter.data : undefined;

    // Remember the reader's place for the "pick up where you left off" link on the home page.
    useEffect(() => {
        if (!current) return;
        writeJson(KEYS.last, {
            bookId: current.bookId, bookName: current.bookName,
            prakaranId: current.prakaranId, prakaranName: current.prakaranName, page: 'read',
        });
    }, [current]);

    // Start each chapter at the top.
    useEffect(() => {
        if (scrollerRef.current) scrollerRef.current.scrollTop = 0;
        setNavOpen(false);
    }, [bookId, chapterId]);

    function toggleLanguage(code) {
        const next = CODES.filter((c) => (c === code ? !langs.includes(c) : langs.includes(c)));
        setLangs(next);
        langsRef.current = next;
        writeJson(KEYS.meaningLangs, next);
        // Only the chosen languages are downloaded: ask again when one that was never loaded is ticked
        // (unticking just hides it).
        const loaded = chapter.data ? chapter.data.languages || [] : [];
        if (chapter.data && next.some((c) => !loaded.includes(c))) setRefetchToken((n) => n + 1);
    }

    function changeExplain(code) {
        setExplain(code);
        explainRef.current = code;
        // Choosing a language downloads its explanation; "Off" just hides it.
        if (code && chapter.data && chapter.data.explanation !== code) setRefetchToken((n) => n + 1);
    }

    function changeScale(delta) {
        const next = Math.min(SCALES.length - 1, Math.max(0, scaleIndex + delta));
        setScaleIndex(next);
        writeJson(KEYS.fontScale, SCALES[next]);
    }

    const bookList = books.data || [];
    const chapterList = chapters.data || [];
    const selectedBook = bookList.find((b) => String(b.bookId) === String(bookId));
    const chapterIndex = chapterList.findIndex((c) => String(c.prakaranId) === String(chapterId));
    const selectedChapter = chapterIndex >= 0 ? chapterList[chapterIndex] : undefined;
    const prev = chapterIndex > 0 ? chapterList[chapterIndex - 1] : undefined;
    const next = chapterIndex >= 0 && chapterIndex < chapterList.length - 1 ? chapterList[chapterIndex + 1] : undefined;
    const chosen = LANGUAGES.filter((l) => langs.includes(l.code));
    const explainLanguage = explain ? LANGUAGES.find((l) => l.code === explain) : undefined;
    const scale = SCALES[scaleIndex];
    // The verses are sized and lined up as on the Tartam Sagar page: one size for the whole chapter.
    const chapterRef = useRef(null);
    const layout = useVerseLayout(chapterRef, current ? current.verses : null, script, scale);

    // What "Listen" reads, in page order: each verse in the script shown, then each meaning ticked, then the
    // explanation if one is open, every part in its own language. Built from the decrypted chapter data because the
    // text itself is only ever drawn on canvas. The id is the verse card's key, so that card is highlighted.
    // Explanation parts are marked, because a verse's own Listen button reads the verse and its meanings only.
    const explainCode = explainLanguage ? explainLanguage.code : '';
    const segments = useMemo(() => {
        if (!current) return [];
        const meaningLangs = LANGUAGES.filter((l) => langs.includes(l.code));
        const explainLang = LANGUAGES.find((l) => l.code === explainCode);
        return current.verses.flatMap((v, i) => {
            const id = `${v.chaupaiId}-${i}`;
            const shown = pickVerse(v, script);
            const parts = [{ id, lang: SCRIPT_LANG[shown.script], text: shown.text }];
            meaningLangs.forEach((l) => parts.push({ id, lang: SPEECH_LANG[l.code], text: v[l.field] }));
            if (explainLang) parts.push({ id, lang: SPEECH_LANG[explainLang.code], text: v[explainLang.field + 'Explanation'], explanation: true });
            return parts.filter((p) => p.text && String(p.text).trim());
        });
    }, [current, script, langs, explainCode]);
    const reader = useSpeechReader(segments);

    // A verse's Listen button: reads that verse and its ticked meanings (never the explanation). Pressed again while
    // that verse is being read it pauses, then resumes. Kept stable (refs) so the verse cards don't all redraw.
    const readerRef = useRef(reader);
    readerRef.current = reader;
    const segmentsRef = useRef(segments);
    segmentsRef.current = segments;
    const listenToVerse = useCallback((id) => {
        const r = readerRef.current;
        if (r.activeId === id && r.status === 'playing') r.pause();
        else if (r.activeId === id && r.status === 'paused') r.resume();
        else r.play({ list: segmentsRef.current.filter((s) => s.id === id && !s.explanation) });
    }, []);

    const triggerLabel = useMemo(() => {
        if (selectedBook && selectedChapter) return `${selectedBook.bookName} — ${selectedChapter.prakaranId}. ${selectedChapter.prakaranName}`;
        if (selectedBook) return selectedBook.bookName;
        return 'Choose a book and chapter';
    }, [selectedBook, selectedChapter]);

    return (
        <main className="reader">
            <div className="reader__bar">
                <button type="button" className="reader__trigger" onClick={() => setNavOpen(true)} aria-expanded={navOpen} aria-controls="reader-nav">
                    <MenuIcon />
                    <span className="reader__trigger-text">{triggerLabel}</span>
                </button>
            </div>

            <div className={navOpen ? 'reader__scrim is-open' : 'reader__scrim'} onClick={() => setNavOpen(false)} aria-hidden="true" />

            <div className={navOpen ? 'reader__nav is-open' : 'reader__nav'} id="reader-nav">
                <div className="reader__nav-head">
                    <span>Books and chapters</span>
                    <button type="button" className="icon-btn" onClick={() => setNavOpen(false)} aria-label="Close"><CloseIcon /></button>
                </div>

                <nav className="panel panel--books" aria-label="Books">
                    <h2 className="panel__title">ग्रन्थ · Books</h2>
                    {books.error && <ErrorState error={books.error} onRetry={books.retry} />}
                    {!books.error && !books.data && <Skeleton rows={2} />}
                    <ul className="list">
                        {bookList.map((b) => (
                            <li key={b.bookId}>
                                <Link to={`/read/${b.bookId}`} className="list__item"
                                      aria-current={String(b.bookId) === String(bookId) ? 'true' : undefined}>
                                    <span>{b.bookName}</span>
                                </Link>
                            </li>
                        ))}
                    </ul>
                </nav>

                <nav className="panel panel--chapters" aria-label="Chapters">
                    <h2 className="panel__title">प्रकरण · Chapters</h2>
                    {!bookId && <p className="hint">Choose a book to see its chapters.</p>}
                    {bookId && chapters.error && <ErrorState error={chapters.error} onRetry={chapters.retry} />}
                    {bookId && !chapters.error && !chapters.data && <Skeleton rows={3} />}
                    <ul className="list">
                        {chapterList.map((c) => (
                            <li key={c.prakaranId}>
                                <Link to={`/read/${c.bookId}/${c.prakaranId}`} className="list__item list__item--chapter"
                                      aria-current={String(c.prakaranId) === String(chapterId) ? 'true' : undefined}>
                                    <span className="list__num">{c.prakaranId}</span>
                                    <span>{c.prakaranName}</span>
                                </Link>
                            </li>
                        ))}
                    </ul>
                </nav>
            </div>

            <section className="reader__content" aria-label="Verses" ref={scrollerRef}>
                <div className="toolbar">
                    <div className="toolbar__group toolbar__group--pickers">
                        <MultiPicker
                            label="अर्थ · Meaning"
                            placeholder="None"
                            values={langs}
                            options={LANGUAGES.filter((l) => offered.includes(l.code) || langs.includes(l.code))
                                .map((l) => ({ value: l.code, label: l.label }))}
                            onToggle={toggleLanguage}
                        />
                        <ScriptSwitch />
                        {explainOptions.length > 0 && (
                            <Picker
                                className={explain ? 'picker--on' : ''}
                                label="व्याख्या · Explanation"
                                value={explain}
                                options={[{ value: '', label: 'Off' },
                                    ...explainOptions.map((l) => ({ value: l.code, label: l.label }))]}
                                onChange={changeExplain}
                            />
                        )}
                        {current && <TextReader reader={reader} />}
                    </div>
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
                            <span className="hint-wide">Pick a book on the left, then a chapter.</span>
                            <span className="hint-narrow">Tap “Choose a book and chapter” above to pick a book, then a chapter.</span>
                            {' '}Its verses appear here.
                        </EmptyState>
                    )}
                    {bookId && !chapterId && (
                        <EmptyState title={selectedBook ? selectedBook.bookName : 'Choose a chapter'}>
                            Pick a chapter to start reading.
                        </EmptyState>
                    )}

                    {bookId && chapterId && chapter.error && <ErrorState error={chapter.error} onRetry={chapter.retry} />}
                    {bookId && chapterId && !chapter.error && !current && <Skeleton rows={4} />}

                    {current && (
                        <div ref={chapterRef} className={chapter.loading ? 'chapter is-loading' : 'chapter'} aria-busy={chapter.loading}
                            style={layout ? { maxWidth: layout.target + layout.gutter, marginInline: 'auto' } : undefined}>
                            <header className="chapter__head">
                                <p className="chapter__book">{current.bookName}</p>
                                <h1 className="chapter__title">{current.prakaranId}. {current.prakaranName}</h1>
                            </header>

                            {layout && current.verses.map((v, i) => {
                                const shown = pickVerse(v, script);
                                const id = `${v.chaupaiId}-${i}`;
                                return (
                                    <VerseCard
                                        key={id}
                                        speaking={reader.activeId === id}
                                        listenId={id}
                                        listenState={reader.activeId === id ? reader.status : 'idle'}
                                        onListen={reader.supported ? listenToVerse : undefined}
                                        chaupaiId={v.chaupaiId}
                                        verse={shown.text}
                                        script={shown.script}
                                        meanings={chosen.map((l) => ({ lang: l.code, text: v[l.field] }))}
                                        explanations={explainLanguage
                                            ? [{ lang: explainLanguage.code, text: v[explainLanguage.field + 'Explanation'] }]
                                            : undefined}
                                        scale={scale}
                                        layout={layout}
                                    />
                                );
                            })}

                            {(prev || next) && (
                                <nav className="chapter__pager" aria-label="Chapter navigation">
                                    {prev
                                        ? <Link to={`/read/${prev.bookId}/${prev.prakaranId}`} className="btn btn--outline"><ArrowLeftIcon /> <span className="chapter__pager-text">{prev.prakaranId}. {prev.prakaranName}</span></Link>
                                        : <span />}
                                    {next
                                        ? <Link to={`/read/${next.bookId}/${next.prakaranId}`} className="btn btn--outline"><span className="chapter__pager-text">{next.prakaranId}. {next.prakaranName}</span> <ArrowRightIcon /></Link>
                                        : <span />}
                                </nav>
                            )}
                        </div>
                    )}
                </div>
            </section>
        </main>
    );
}