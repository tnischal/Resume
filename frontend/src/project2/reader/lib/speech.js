/*
 * Read-aloud helpers. Each language is spoken by our neural text-to-speech server (POST /api/tts, Piper) when it
 * has a voice for it, played with an HTML5 <audio> element. Otherwise (Gujarati, or the server not running) the
 * device's own voices read it through the browser's speechSynthesis.
 *
 * A "segment" is one piece of text in one language:  { id, lang, text }
 *   id    groups segments for highlighting (e.g. every part of verse 12 shares one id)
 *   lang  a BCP-47 tag such as 'hi-IN'; it is sent (as 'hi') to the TTS endpoint and also put on the element as lang="…"
 */
import { CLIENT_HEADERS, ensureSession } from './api.js';

/** The browser can play audio from the server. */
export const audioSupported = typeof window !== 'undefined'
    && typeof window.Audio === 'function'
    && typeof window.fetch === 'function'
    && typeof URL !== 'undefined' && typeof URL.createObjectURL === 'function';

/** The browser has its own voices (speechSynthesis), used when the server can't read a language. */
export const browserSpeechSupported = typeof window !== 'undefined'
    && 'speechSynthesis' in window && typeof window.SpeechSynthesisUtterance === 'function';

/** Something can read aloud: the server's audio or the device's voices. */
export const speechSupported = audioSupported || browserSpeechSupported;

/** Language tag for each meaning/explanation code and each verse script. */
export const SPEECH_LANG = { EN: 'en-US', NE: 'ne-NP', HI: 'hi-IN', GU: 'gu-IN' };
export const SCRIPT_LANG = {
    dev: 'hi-IN',   // the verse in Devanagari
    gu: 'gu-IN',    // the verse in Gujarati letters
    en: 'en-IN',    // the verse in Roman letters
};

export const LANGUAGE_NAMES = { en: 'English', hi: 'Hindi', ne: 'Nepali', gu: 'Gujarati' };

/** 'hi_IN' (Android) and 'HI-in' both become 'hi-in'. */
const norm = (tag) => String(tag || '').replace(/_/g, '-').toLowerCase();
/** 'hi-IN' -> 'hi', 'ne-NP' -> 'ne': the language code the TTS endpoint takes. */
export const baseLang = (tag) => norm(tag).split('-')[0];

// ---- The device's own voices (fallback) -------------------------------------------------------------------------

/**
 * Device voices to try for a language, best first. Nepali shares Devanagari with Hindi, so a Hindi voice reads it
 * understandably when no Nepali voice is installed. Gujarati has no stand-in.
 */
const FALLBACKS = {
    en: ['en-US', 'en-IN', 'en-GB', 'en'],
    hi: ['hi-IN', 'hi'],
    ne: ['ne-NP', 'ne', 'hi-IN', 'hi'],
    gu: ['gu-IN', 'gu'],
};

/** A voice's lang in the form utterance.lang expects ('hi_IN' -> 'hi-IN'). */
export const voiceLang = (voice) => String(voice.lang || '').replace(/_/g, '-');

// The Web Speech API does not say whether a voice is male or female, so it is guessed from the voice's name.
const MALE = /\b(male|guy|christopher|eric|roger|steffan|andrew|brian|davis|tony|jason|ryan|thomas|prabhat|ravi|alex|fred|daniel|aaron|arthur|rishi|tom|evan|nathan|reed|rocko|grandpa|eddy|ralph|david|mark|george|madhur|hemant|sagar|niranjan|aarav|kunal)\b/i;
const FEMALE = /\b(female|woman|google|samantha|victoria|karen|moira|tessa|veena|lekha|kalpana|swara|hemkala|dhwani|aria|jenny|michelle|zira|hazel|susan|heera|neerja|kiyara|ava|allison|emma|libby|sonia|natasha|catherine|isha)\b/i;

export function voiceGender(voice) {
    const name = String(voice.name || '');
    if (MALE.test(name)) return 'male';
    if (FEMALE.test(name)) return 'female';
    return null;
}

const CLEAR = /natural|neural|premium|enhanced|online|wavenet/i;

/** The best installed device voice for `lang` (the language first, then gender, then clarity), or null. */
export function pickVoice(voices, lang, gender = 'female') {
    if (!voices || voices.length === 0) return null;
    const wanted = [lang, ...(FALLBACKS[baseLang(lang)] || [])].map(norm);
    const rank = (v) => {
        const g = voiceGender(v);
        return (g === gender ? 0 : g === null ? 5 : 10) + (CLEAR.test(v.name) ? 0 : 3) + (v.default ? 0 : 1);
    };
    for (const tag of wanted) {
        const exact = tag.includes('-');
        const found = voices.filter((v) => (exact ? norm(v.lang) === tag : baseLang(v.lang) === tag));
        if (found.length) return found.sort((a, b) => rank(a) - rank(b))[0];
    }
    return null;
}

/** How languages read by the device will sound: "Nepali: read with a Hindi voice", "Gujarati: no voice …". */
export function voiceNotes(voices, langs, gender = 'female') {
    if (!voices || voices.length === 0) return [];
    const notes = [];
    [...new Set(langs.map(baseLang))].forEach((base) => {
        const name = LANGUAGE_NAMES[base] || base;
        const voice = pickVoice(voices, base, gender);
        if (!voice) notes.push(`${name}: no voice on this device, skipped`);
        else if (baseLang(voice.lang) !== base) notes.push(`${name}: read with a ${LANGUAGE_NAMES[baseLang(voice.lang)] || voice.lang} voice`);
        else if (voiceGender(voice) !== gender) notes.push(`${name}: no ${gender} voice`);
    });
    return notes;
}

// ---- Text preparation -------------------------------------------------------------------------------------------

/** Tidies text before it is spoken, so the voice doesn't stumble or read punctuation aloud. */
function clean(text) {
    return String(text || '')
        .replace(/\\n/g, ' ')
        .replace(/[​-‍⁠﻿­]/g, '') // Strips soft hyphens and invisible joiners common in Devanagari web fonts
        .replace(/॥\s*[०-९0-9]+\s*॥/g, '॥')
        .replace(/\s*[—–-]\s*/g, ', ')                    // Forces clean breath pauses at dashes
        .replace(/…/g, '. ')
        .replace(/["“”„‘’]/g, '')
        .replace(/\s+/g, ' ')
        .trim();
}

/*
 * Text is cut into phrases at sentence or clause ends (commas, dandas, full stops), merged up to `max` characters.
 * Each phrase is one TTS request and one audio clip; a short phrase is also quick to fetch, so reading starts soon.
 */
const MAX_CHUNK = 180;
export const PHRASE_CHARS = { en: 200, hi: 55, ne: 55, gu: 65 }; // Shorter chunks for Devanagari ensure explicit clause articulation
const BREAKS = /[^.!?।॥;:,\n]+[.!?।॥;:,\n]*\s*/g;

export function chunkText(text, max = MAX_CHUNK) {
    const parts = clean(text).match(BREAKS) || [];
    const out = [];
    let buf = '';
    const push = () => { if (buf.trim()) out.push(buf.trim()); buf = ''; };
    for (const part of parts) {
        if (part.length > max) {
            push();
            let line = '';
            for (const word of part.split(' ')) {
                if (line && line.length + word.length + 1 > max) { out.push(line.trim()); line = ''; }
                line += `${word} `;
            }
            buf = line;
        } else if (buf.length + part.length > max) {
            push();
            buf = part;
        } else {
            buf += part;
        }
    }
    push();
    return out;
}

/**
 * For pages whose text is ordinary HTML: every element marked data-speak="<id>" becomes a segment, in page order,
 * in the language of its nearest lang="…" attribute. (The Read page draws its text on canvas, so it builds its
 * segments from the chapter data instead.)
 *
 *   <p data-speak="p1" lang="gu-IN">…</p>
 */
export function segmentsFromDom(root, fallbackLang = 'en-US') {
    if (!root) return [];
    return [...root.querySelectorAll('[data-speak]')].map((el) => ({
        id: el.dataset.speak,
        lang: (el.closest('[lang]') && el.closest('[lang]').lang) || fallbackLang,
        text: el.textContent,
    })).filter((s) => s.text && s.text.trim());
}

// ---- The TTS endpoint -------------------------------------------------------------------------------------------

const TTS_URL = '/api/p2/tts';
export const TTS_STYLE = 'female';
const RETRY_429_MS = 2500;   // the API allows a fixed number of requests a minute; wait a little and try again
// The server has no voice for this language (the device's voice reads it instead). 404, 405 and 501 mean the
// endpoint itself is missing, which is never reported as "language not available".
const UNSUPPORTED = new Set([415, 422]);
const NO_ENDPOINT = new Set([404, 405, 501]);

export class TtsError extends Error {
    constructor(status, message) {
        super(message);
        this.name = 'TtsError';
        this.status = status;
        /** True when retrying won't help: the server can't read this language or text. */
        this.unsupported = UNSUPPORTED.has(status);
        /** True when there is no TTS service at all (not deployed yet, or down): reading stops at once. */
        this.fatal = NO_ENDPOINT.has(status) || status === 403 || status === 503;
    }
}

function wait(ms, signal) {
    return new Promise((resolve, reject) => {
        const timer = setTimeout(resolve, ms);
        if (signal) {
            signal.addEventListener('abort', () => {
                clearTimeout(timer);
                reject(new DOMException('Aborted', 'AbortError'));
            }, { once: true });
        }
    });
}

function messageFor(status) {
    if (status === 429) return 'Too many requests. Please wait a moment and tap Listen again.';
    if (status === 403) return 'This page has expired. Please reload.';
    if (UNSUPPORTED.has(status)) return 'This language can’t be read aloud yet.';
    if (NO_ENDPOINT.has(status)) return 'Read aloud isn’t available: the speech service (/api/tts) is not set up on the server.';
    if (status === 503) return 'The speech service is not running. Please try again later.';
    return 'Couldn’t load the audio. Please try again.';
}

/**
 * Asks the server to speak one phrase. Resolves to the audio Blob (audio/mpeg or audio/wav).
 * Like the rest of the API it needs the reader's session: one is started if needed, a fresh one is fetched once
 * on 403, and a 429 (too many requests) is retried after a short wait. Rejects with an AbortError when `signal`
 * is aborted, or with a TtsError.
 */
export async function fetchSpeechAudio({ text, lang, signal }) {
    const body = JSON.stringify({ text, language: baseLang(lang), style: TTS_STYLE });
    let freshSession = false;
    for (let attempt = 0; attempt < 3; attempt++) {
        await ensureSession(freshSession);
        const res = await fetch(TTS_URL, {
            method: 'POST',
            headers: {
                ...CLIENT_HEADERS,
                'Content-Type': 'application/json',
                // JSON last, so the server can still send its small error messages.
                Accept: 'audio/mpeg, audio/wav;q=0.9, audio/*;q=0.8, application/json;q=0.1',
            },
            credentials: 'same-origin',
            cache: 'no-store',
            body,
            signal,
        });
        if (res.ok) {
            const blob = await res.blob();
            // An error page or JSON sent with 200 would only fail later, silently, in the <audio> element.
            if (!blob.size || /^(text|application)\//.test(blob.type)) throw new TtsError(res.status, messageFor(0));
            return blob;
        }
        if (res.status === 403 && !freshSession) { freshSession = true; continue; }
        if (res.status === 429 && attempt < 2) { await wait(RETRY_429_MS, signal); continue; }
        throw new TtsError(res.status, messageFor(res.status));
    }
    throw new TtsError(429, messageFor(429));
}

const NO_SERVER = { available: false, languages: [] };
let statusPromise = null;

/**
 * Which languages the server can speak: { available, languages: ['hi', 'ne', 'en'] }. Asked once per page (it
 * never fails: no server, an old server without /api/tts or an error all mean "not available").
 */
export function getTtsStatus() {
    if (!audioSupported) return Promise.resolve(NO_SERVER);
    if (!statusPromise) {
        statusPromise = (async () => {
            try {
                await ensureSession(false);
                const res = await fetch(`${TTS_URL}/status`, {
                    headers: { ...CLIENT_HEADERS, Accept: 'application/json' }, credentials: 'same-origin', cache: 'no-store',
                });
                if (!res.ok) return NO_SERVER;
                const body = await res.json();
                const languages = Array.isArray(body.languages) ? body.languages.map(String) : [];
                return { available: Boolean(body.available) && languages.length > 0, languages };
            } catch {
                return NO_SERVER;
            }
        })();
    }
    return statusPromise;
}

// ---- Unlocking audio on iOS -------------------------------------------------------------------------------------

let silentUrl = null;

/**
 * A 10 ms silent WAV. iOS Safari only lets an <audio> element play if it was first played during a tap, and our
 * audio arrives later, after a fetch. So the reader plays this on its element during the tap, and then reuses the
 * same element for every phrase.
 */
export function silentAudioUrl() {
    if (silentUrl) return silentUrl;
    const rate = 8000;
    const samples = 80;
    const buf = new ArrayBuffer(44 + samples * 2);
    const v = new DataView(buf);
    const str = (o, s) => [...s].forEach((c, k) => v.setUint8(o + k, c.charCodeAt(0)));
    str(0, 'RIFF'); v.setUint32(4, 36 + samples * 2, true); str(8, 'WAVE');
    str(12, 'fmt '); v.setUint32(16, 16, true); v.setUint16(20, 1, true); v.setUint16(22, 1, true);
    v.setUint32(24, rate, true); v.setUint32(28, rate * 2, true); v.setUint16(32, 2, true); v.setUint16(34, 16, true);
    str(36, 'data'); v.setUint32(40, samples * 2, true);   // the samples stay 0: silence
    silentUrl = URL.createObjectURL(new Blob([buf], { type: 'audio/wav' }));
    return silentUrl;
}
