import { useCallback, useEffect, useMemo, useRef, useState } from 'react';
import {
    audioSupported, baseLang, browserSpeechSupported, chunkText, fetchSpeechAudio, getTtsStatus,
    PHRASE_CHARS, pickVoice, silentAudioUrl, speechSupported, voiceLang, voiceNotes,
} from './speech.js';

const synth = browserSpeechSupported ? window.speechSynthesis : null;
const GENDER = 'female';
const VOLUME = 0.95;
const GAP_PHRASE_MS = 240;  // slightly extended pause between clauses for natural breathing rhythm
const GAP_PART_MS = 700;    // pause between verse, meanings, and explanation
const GAP_VERSE_MS = 1200;  // pause before the next verse
const PREFETCH = 1;         // server phrases fetched ahead of the one playing, so there is no wait between them
const MAX_FAILURES = 2;     // server failures in a row before the rest is read by the device instead
const VOICE_WAIT_MS = 1500; // after this an empty device-voice list is taken as "this browser won't tell us"

// Device voices only (the server's speed is set on the server): slower for Devanagari so words stay distinct.
const DEVICE_RATE = { en: 0.9, hi: 0.70, ne: 0.68, gu: 0.75 };
const DEVICE_PITCH = 1;

/**
 * The device's voices. Chrome fills the list asynchronously and announces it with `voiceschanged`; Safari and
 * Firefox usually have it at once. `ready` turns true when it has arrived or after VOICE_WAIT_MS.
 */
function useVoices() {
    const [voices, setVoices] = useState(() => (synth ? synth.getVoices() : []));
    const [ready, setReady] = useState(voices.length > 0);

    useEffect(() => {
        if (!synth) return undefined;
        const load = () => {
            const list = synth.getVoices();
            setVoices(list);
            if (list.length) setReady(true);
        };
        load();
        const timer = setTimeout(() => setReady(true), VOICE_WAIT_MS);
        if (synth.addEventListener) synth.addEventListener('voiceschanged', load);
        else synth.onvoiceschanged = load;
        return () => {
            clearTimeout(timer);
            if (synth.removeEventListener) synth.removeEventListener('voiceschanged', load);
            else if (synth.onvoiceschanged === load) synth.onvoiceschanged = null;
        };
    }, []);

    return { voices, ready };
}

/**
 * Reads `segments` ([{ id, lang, text }]) aloud, one after another, each in its own language.
 *
 * Each phrase is spoken by the server's neural voice (POST /api/tts, played through one HTML5 <audio> element)
 * when the server has a voice for that language; otherwise by the device's own voice (speechSynthesis). So
 * Gujarati, for which there is no server voice, is read by the device, and if the server is not running or keeps
 * failing, the device reads everything.
 *
 *   status     'idle' | 'playing' | 'paused'
 *   activeId   id of the segment being read or fetched (for highlighting); kept while paused
 *   notes      how the languages read by the device will sound ("Gujarati: no voice on this device, skipped")
 *   message    a short note to show the reader when something went wrong, or ''
 *
 * play()                  reads all of `segments`
 * play({ from: id })      … starting at the first segment with that id (e.g. the chapter on screen)
 * play({ list: [...] })   reads just this list instead (e.g. one verse and its meanings)
 *
 * Pause pauses server audio where it is and Resume carries on from there; a device phrase (or one still loading,
 * or a pause between phrases) starts again from the beginning of that phrase.
 *
 * Pass a memoised array. When `segments` grows at the end (the next chapter has loaded) reading carries on into
 * it; any other change (another chapter, other languages ticked) stops it.
 */
export function useSpeechReader(segments) {
    const { voices, ready: devicesReady } = useVoices();
    const [status, setStatus] = useState('idle');
    const [activeId, setActiveId] = useState(null);
    const [message, setMessage] = useState('');
    const [serverKnown, setServerKnown] = useState(false);
    const [serverVersion, setServerVersion] = useState(0);   // bumped when what the server can read changes

    const statusRef = useRef('idle');   // the same as `status`, for callbacks
    const queue = useRef([]);           // phrases: { id, part, lang, text }
    const index = useRef(0);            // the phrase being read
    const run = useRef(0);              // bumped on every play/pause/stop; callbacks from an older run are ignored
    const gapTimer = useRef(0);
    const audioRef = useRef(null);      // one element, reused for every server phrase (see silentAudioUrl)
    const utterance = useRef(null);     // held so Chrome doesn't garbage-collect it and drop its onend
    const cache = useRef(new Map());    // phrase index -> { controller, promise, url, dropped }
    const failures = useRef(0);
    const midPhrase = useRef(false);    // paused part-way through server audio: Resume continues it
    const server = useRef({ available: false, languages: new Set() });
    const mode = useRef('all');         // 'all': reading `segments` (which may grow); 'list': a one-off list
    const prevSegments = useRef(segments);
    const voicesRef = useRef(voices);
    voicesRef.current = voices;

    // Ask once which languages the server can speak.
    useEffect(() => {
        let alive = true;
        getTtsStatus().then((s) => {
            if (!alive) return;
            server.current = { available: s.available, languages: new Set(s.languages) };
            setServerKnown(true);
            setServerVersion((v) => v + 1);
        });
        return () => { alive = false; };
    }, []);

    const serverOff = useCallback(() => {
        if (!server.current.available) return;
        server.current = { ...server.current, available: false };
        setServerVersion((v) => v + 1);
    }, []);

    /** 'server' | 'device' | null (nothing on this device can read it): who reads a phrase in `lang`. */
    const engineFor = useCallback((lang) => {
        const s = server.current;
        if (audioSupported && s.available && s.languages.has(baseLang(lang))) return 'server';
        if (synth && (voicesRef.current.length === 0 || pickVoice(voicesRef.current, lang, GENDER))) return 'device';
        return null;
    }, []);

    const notes = useMemo(() => {
        const deviceLangs = (segments || []).map((s) => s.lang).filter((l) => engineFor(l) !== 'server');
        return voiceNotes(voices, deviceLangs, GENDER);
    }, [segments, voices, serverVersion, engineFor]);   // eslint-disable-line react-hooks/exhaustive-deps

    const setPhase = useCallback((s) => {
        statusRef.current = s;
        setStatus(s);
    }, []);

    const getAudio = useCallback(() => {
        if (!audioRef.current) {
            const a = new Audio();
            a.preload = 'auto';
            audioRef.current = a;
        }
        return audioRef.current;
    }, []);

    // ---- Server audio cache: fetched phrases, with their object URLs ----

    const release = useCallback((i) => {
        const entry = cache.current.get(i);
        if (!entry) return;
        entry.dropped = true;
        entry.controller.abort();
        if (entry.url) URL.revokeObjectURL(entry.url);
        cache.current.delete(i);
    }, []);

    const dropCache = useCallback(() => {
        [...cache.current.keys()].forEach(release);
    }, [release]);

    /** The object URL of phrase i's audio, fetched once and shared by the player and the prefetch. */
    const load = useCallback((i) => {
        const existing = cache.current.get(i);
        if (existing) return existing.promise;
        const item = queue.current[i];
        if (!item) return null;
        const entry = { controller: new AbortController(), url: null, dropped: false, promise: null };
        entry.promise = fetchSpeechAudio({ text: item.text, lang: item.lang, signal: entry.controller.signal })
            .then((blob) => {
                const url = URL.createObjectURL(blob);
                if (entry.dropped) {   // stopped while it was downloading
                    URL.revokeObjectURL(url);
                    throw new DOMException('Aborted', 'AbortError');
                }
                entry.url = url;
                return url;
            });
        entry.promise.catch(() => {});   // a prefetch nobody waits for must not log "unhandled rejection"
        cache.current.set(i, entry);
        return entry.promise;
    }, []);

    // ---- Stopping ----

    const silenceDevice = () => {
        utterance.current = null;
        if (synth && (synth.speaking || synth.pending)) synth.cancel();
    };

    /** Stops all sound and cancels every pending callback; fetched audio is kept. */
    const halt = useCallback(() => {
        run.current += 1;
        clearTimeout(gapTimer.current);
        midPhrase.current = false;
        const a = audioRef.current;
        if (a) {
            a.onended = null;
            a.onerror = null;
            a.pause();
            a.removeAttribute('src');
            a.load();
        }
        silenceDevice();
    }, []);

    /** halt() and also abort downloads and free the audio. */
    const reset = useCallback(() => {
        halt();
        dropCache();
    }, [halt, dropCache]);

    /** Plays a tiny silent clip on our element during the tap, so iOS lets it play the server's audio later. */
    const unlock = useCallback(() => {
        if (!audioSupported) return;
        const a = getAudio();
        a.onended = null;
        a.onerror = null;
        a.src = silentAudioUrl();
        const p = a.play();
        if (p) p.catch(() => {});   // replaced by the first phrase before it finishes: that's fine
    }, [getAudio]);

    const blocked = useCallback(() => {   // the browser wants a tap before it plays anything
        run.current += 1;
        setPhase('idle');
        setMessage('The browser blocked audio. Tap Listen again.');
    }, [setPhase]);

    // ---- Reading ----

    const speakFrom = useCallback((i, myRun) => {
        if (myRun !== run.current) return;
        const item = queue.current[i];
        if (!item) {   // finished
            index.current = 0;
            dropCache();
            setPhase('idle');
            setActiveId(null);
            return;
        }
        index.current = i;
        setActiveId(item.id);

        const next = () => {
            index.current = i + 1;   // so a Pause during the gap resumes with the next phrase, not this one again
            const after = queue.current[i + 1];
            if (!after) { speakFrom(i + 1, myRun); return; }
            let gap = 0;
            if (after.id !== item.id) gap = GAP_VERSE_MS;
            else if (after.part !== item.part) gap = GAP_PART_MS;
            else if (baseLang(item.lang) !== 'en') gap = GAP_PHRASE_MS;
            if (gap === 0) speakFrom(i + 1, myRun);
            else gapTimer.current = setTimeout(() => speakFrom(i + 1, myRun), gap);
        };

        // The device's own voice.
        const speakOnDevice = () => {
            if (myRun !== run.current) return;
            if (!synth) { next(); return; }
            const voice = pickVoice(voicesRef.current, item.lang, GENDER);
            if (!voice && voicesRef.current.length > 0) { next(); return; }   // no voice for it: skip
            const u = new SpeechSynthesisUtterance(item.text);
            // The lang must match the voice: Safari otherwise ignores the voice and picks one for the lang.
            u.lang = voice ? voiceLang(voice) : item.lang;
            if (voice) u.voice = voice;
            u.rate = DEVICE_RATE[baseLang(item.lang)] || DEVICE_RATE.en;
            u.pitch = DEVICE_PITCH;
            u.volume = VOLUME;
            u.onend = () => { if (myRun === run.current) next(); };
            u.onerror = (e) => {
                if (myRun !== run.current || e.error === 'interrupted' || e.error === 'canceled') return;
                if (e.error === 'not-allowed') { blocked(); return; }
                next();   // synthesis failed: skip this phrase
            };
            utterance.current = u;
            if (synth.paused) synth.resume();   // a left-over paused state would swallow the new utterance
            synth.speak(u);
        };

        const engine = engineFor(item.lang);
        if (engine === null) { next(); return; }   // nothing can read this language here
        if (engine === 'device') { speakOnDevice(); return; }

        // The server's neural voice. If it can't, this phrase (and, once the server is given up on, the rest) is
        // read by the device instead.
        const serverFailed = (err) => {
            if (myRun !== run.current || (err && err.name === 'AbortError')) return;
            if (err && err.unsupported) {
                const s = server.current;
                const languages = new Set(s.languages);
                languages.delete(baseLang(item.lang));
                server.current = { ...s, languages };
                setServerVersion((v) => v + 1);
            } else {
                failures.current += 1;
                if ((err && err.fatal) || failures.current >= MAX_FAILURES) {
                    serverOff();
                    dropCache();
                }
            }
            speakOnDevice();
        };

        // Free the phrases already read, fetch this one (or take it from the prefetch) and the next server ones.
        [...cache.current.keys()].filter((k) => k < i).forEach(release);
        const ready = load(i);
        for (let k = 1; k <= PREFETCH; k++) {
            const ahead = queue.current[i + k];
            if (ahead && engineFor(ahead.lang) === 'server') load(i + k);
        }

        ready.then((url) => {
            if (myRun !== run.current) return;
            const a = getAudio();
            a.onended = () => {
                if (myRun !== run.current) return;
                failures.current = 0;
                midPhrase.current = false;
                next();
            };
            a.onerror = () => serverFailed(new Error('Couldn’t play the audio.'));
            a.src = url;
            a.volume = VOLUME;
            const p = a.play();
            if (p) {
                p.catch((err) => {
                    if (myRun !== run.current || (err && err.name === 'AbortError')) return;
                    if (err && err.name === 'NotAllowedError') { blocked(); return; }
                    serverFailed(err);
                });
            }
        }, serverFailed);
    }, [blocked, dropCache, engineFor, getAudio, load, release, serverOff, setPhase]);

    /** Segments -> phrases. `offset` keeps `part` numbers unique when more segments are appended later. */
    const toPhrases = useCallback((list, offset = 0) => list.flatMap((s, k) => (
        chunkText(s.text, PHRASE_CHARS[baseLang(s.lang)])
            .map((text) => ({ id: s.id, part: offset + k, lang: s.lang, text }))
    )), []);

    const play = useCallback(({ from, list } = {}) => {
        if (!speechSupported) return;
        reset();
        setMessage('');
        failures.current = 0;
        const source = list || segments || [];
        mode.current = list ? 'list' : 'all';
        queue.current = toPhrases(source);
        if (!queue.current.some((q) => engineFor(q.lang) !== null)) {
            queue.current = [];
            setMessage(source.length ? 'No voice can read this text on this device.' : 'Nothing to read.');
            setPhase('idle');
            setActiveId(null);
            return;
        }
        const at = from == null ? 0 : queue.current.findIndex((q) => q.id === from);
        setPhase('playing');
        unlock();   // inside the click, before any await
        speakFrom(Math.max(0, at), run.current);
    }, [engineFor, reset, segments, setPhase, speakFrom, toPhrases, unlock]);

    const pause = useCallback(() => {
        if (statusRef.current !== 'playing') return;
        const a = audioRef.current;
        const playingAudio = a && a.getAttribute('src') && a.src !== silentAudioUrl() && !a.paused && !a.ended;
        if (playingAudio) {
            a.pause();               // onended stays attached: Resume simply carries on
            midPhrase.current = true;
        } else {
            // A device phrase, a phrase still loading, or the pause between phrases: cancel it (downloads are kept).
            run.current += 1;
            clearTimeout(gapTimer.current);
            midPhrase.current = false;
            silenceDevice();
        }
        setPhase('paused');
    }, [setPhase]);

    const resume = useCallback(() => {
        if (statusRef.current !== 'paused') return;
        setPhase('playing');
        if (midPhrase.current && audioRef.current) {
            midPhrase.current = false;
            const p = audioRef.current.play();
            if (p) {
                p.catch(() => {   // couldn't continue: start the phrase again instead
                    run.current += 1;
                    speakFrom(index.current, run.current);
                });
            }
            return;
        }
        run.current += 1;
        unlock();
        speakFrom(index.current, run.current);
    }, [setPhase, speakFrom, unlock]);

    const stop = useCallback(() => {
        reset();
        index.current = 0;
        setPhase('idle');
        setActiveId(null);
    }, [reset, setPhase]);

    // `segments` changed. If it only grew at the end (the Books page loaded the next chapter), the new verses join
    // the queue and reading carries on. Any other change (another chapter, other languages ticked) stops it, or the
    // voice would carry on reading the old text.
    useEffect(() => {
        const prev = prevSegments.current || [];
        const next = segments || [];
        prevSegments.current = segments;
        if (prev === segments) return;
        const grew = next.length > prev.length && prev.every((s, k) => (
            s.id === next[k].id && s.lang === next[k].lang && s.text === next[k].text));
        if (grew) {
            if (mode.current === 'all' && queue.current.length) {
                queue.current.push(...toPhrases(next.slice(prev.length), prev.length));
            }
            return;
        }
        stop();
    }, [segments, stop, toPhrases]);

    // Leaving the page stops the sound and frees what was downloaded.
    useEffect(() => reset, [reset]);

    return {
        supported: speechSupported, voicesReady: serverKnown || devicesReady, status, activeId, notes, message,
        play, pause, resume, stop,
    };
}
