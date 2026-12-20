import { memo, useEffect, useMemo, useRef, useState } from 'react';
import { copyText } from '../lib/clipboard.js';
import { drawCard, fontsReady, verseKind } from '../lib/canvasText.js';
import { verseLines } from '../lib/verseLines.js';
import { SCRIPT_LANG, SPEECH_LANG } from '../lib/speech.js';
import { useTheme } from '../lib/theme.jsx';
import { CheckIcon, CopyIcon, PauseIcon, PlayIcon, SpeakerIcon } from './Icons.jsx';
import JustifiedVerse from './JustifiedVerse.jsx';

export function VerseCanvas({ blocks, scale, lang }) {
    const wrapRef = useRef(null);
    const canvasRef = useRef(null);
    const { resolved } = useTheme();

    useEffect(() => {
        const wrap = wrapRef.current;
        const canvas = canvasRef.current;
        let cancelled = false;
        let timer = 0;
        let lastWidth = 0;

        const paint = () => {
            if (cancelled) return;
            const width = Math.floor(wrap.clientWidth);
            if (width < 40) return;
            lastWidth = width;
            drawCard(canvas, blocks, width, scale);
        };

        fontsReady.then(paint);

        let observer;
        if (window.ResizeObserver) {
            observer = new ResizeObserver(() => {
                if (Math.floor(wrap.clientWidth) === lastWidth) return;
                clearTimeout(timer);
                timer = setTimeout(paint, 100);
            });
            observer.observe(wrap);
        }
        return () => {
            cancelled = true;
            clearTimeout(timer);
            if (observer) observer.disconnect();
        };
    }, [blocks, scale, resolved]);

    return (
        <div className="verse-canvas" ref={wrapRef} lang={lang}>
            <canvas ref={canvasRef} role="img" aria-label="Verse and meanings are drawn as an image to protect the text" />
        </div>
    );
}

const LISTEN = {
    idle: { label: 'Listen', title: 'Listen to this verse and its meaning', Icon: SpeakerIcon },
    playing: { label: 'Pause', title: 'Pause', Icon: PauseIcon },
    paused: { label: 'Resume', title: 'Resume', Icon: PlayIcon },
};

/** Reads one verse and its meanings aloud; while it does, the same button pauses and resumes. */
export function ListenVerseButton({ state = 'idle', onClick }) {
    const { label, title, Icon } = LISTEN[state] || LISTEN.idle;
    return (
        <button type="button" className={state === 'idle' ? 'copy-btn listen-verse' : 'copy-btn listen-verse is-on'}
                onClick={onClick} title={title} aria-label={title}>
            <Icon /><span className="listen-verse__text">{label}</span>
        </button>
    );
}
const LABELS = { idle: 'Copy', copied: 'Copied', failed: 'Couldn’t copy' };

export function CopyVerseButton({ text }) {
    const [state, setState] = useState('idle');
    const timer = useRef(0);
    useEffect(() => () => clearTimeout(timer.current), []);

    async function onClick() {
        const ok = await copyText(text);
        setState(ok ? 'copied' : 'failed');
        clearTimeout(timer.current);
        timer.current = setTimeout(() => setState('idle'), 1800);
    }

    return (
        <button type="button" className="copy-btn" data-state={state} onClick={onClick}>
            {state === 'copied' ? <CheckIcon /> : <CopyIcon />}
            <span aria-live="polite">{LABELS[state]}</span>
        </button>
    );
}

/**
 * - One verse with its meanings.
 * - The breadcrumb (book, chapter and verse numbers) is ordinary page text.
 * - `verse` and the meanings are drawn on canvas. The Copy button copies the verse and its meaning (never the explanation).
 * - Each part's wrapper carries lang="…" (hi-IN, gu-IN, en-US …), the same tag the read-aloud voice uses.
 * - `speaking`: this verse is being read aloud; it is tinted and kept on screen.
 * - `onListen(listenId)`: when given, a Listen button sits beside Copy; `listenState` ('idle' | 'playing' | 'paused')
 *   is this verse's reading state, so the button shows Listen, Pause or Resume.
 * - `layout` (from useVerseLayout): the verse is drawn exactly as on the Tartam Sagar page (two parts to a line,
 *   first line left, the rest right, the number after the last line), with Listen and Copy under it.
 *   Without it (Search) the card has a header with the book, chapter and verse numbers.
 */
function VerseCard({
                       bookName, prakaranId, chaupaiId, verse, meanings, explanations, scale, layout, script = 'dev', speaking = false,
                       listenId, listenState = 'idle', onListen,
                   }) {
    const meaningKey = JSON.stringify((meanings || []).filter((m) => m.text));
    const explainKey = JSON.stringify((explanations || []).filter((m) => m.text));
    const verseLang = SCRIPT_LANG[script] || SCRIPT_LANG.dev;
    const cardRef = useRef(null);

    // Keep the verse being read on screen so the reader can follow along.
    useEffect(() => {
        if (!speaking || !cardRef.current) return;
        const reduce = window.matchMedia && window.matchMedia('(prefers-reduced-motion: reduce)').matches;
        cardRef.current.scrollIntoView({ block: 'center', behavior: reduce ? 'auto' : 'smooth' });
    }, [speaking]);

    const meaningBlocks = useMemo(
        () => JSON.parse(meaningKey).map((m) => ({ kind: m.lang, text: m.text })),
        [meaningKey]
    );

    // Search's card: the verse four parts to a line (first line left, the rest right), then the meanings.
    const cardBlocks = useMemo(() => {
        if (layout) return [];
        const lines = verseLines(verse, script);
        const verseBlocks = lines.length > 0
            ? lines.map((l, idx) => ({ kind: verseKind(script), text: l.text, align: idx === 0 ? 'left' : 'right' }))
            : [{ kind: verseKind(script), text: verse, align: 'left' }];
        return [...verseBlocks, ...meaningBlocks];
    }, [layout, verse, script, meaningBlocks]);

    const explainBlocks = useMemo(
        () => JSON.parse(explainKey).map((m) => [{ kind: 'x' + m.lang, text: m.text }]),
        [explainKey]
    );

    const copyText = String(verse).trim();
    const listenButton = onListen
        ? <ListenVerseButton state={listenState} onClick={() => onListen(listenId)} /> : null;
    const explainSection = explainBlocks.length > 0 && (
        <div className="verse-card__explain">
            {explainBlocks.map((b) => (
                <VerseCanvas key={b[0].kind} blocks={b} scale={scale} lang={SPEECH_LANG[b[0].kind.slice(1)]} />
            ))}
        </div>
    );

    if (layout) {
        // One meaning gets its own lang; several share one canvas, so each keeps the page's language there.
        const meaningLang = meaningBlocks.length === 1 ? SPEECH_LANG[meaningBlocks[0].kind] : undefined;

        return (
            <article ref={cardRef} className={speaking ? 'verse-card verse-card--plain is-speaking' : 'verse-card verse-card--plain'}>
                <div className="verse-card__verse" lang={verseLang}>
                    <JustifiedVerse verse={verse} script={script} number={chaupaiId} layout={layout} scale={scale} />
                </div>
                <div className="verse-card__copy" lang="en">
                    {listenButton}
                    <CopyVerseButton text={copyText} />
                </div>
                {meaningBlocks.length > 0 && <VerseCanvas blocks={meaningBlocks} scale={scale} lang={meaningLang} />}
                {explainSection}
            </article>
        );
    }

    return (
        <article ref={cardRef} className={speaking ? 'verse-card is-speaking' : 'verse-card'}>
            <header className="verse-card__head">
                <div className="crumbs">
                    {bookName && <span className="crumbs__book">{bookName}</span>}
                    {prakaranId > 0 && <span className="crumbs__part">प्रकरण {prakaranId}</span>}
                    {chaupaiId > 0 && <span className="crumbs__part">चौपाई {chaupaiId}</span>}
                </div>
                <div className="verse-card__actions" lang="en">
                    {listenButton}
                    <CopyVerseButton text={copyText} />
                </div>
            </header>
            <VerseCanvas blocks={cardBlocks} scale={scale} />
            {explainSection}
        </article>
    );
}

export default memo(VerseCard);