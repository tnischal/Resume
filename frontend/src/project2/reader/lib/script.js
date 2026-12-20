import { useSyncExternalStore } from 'react';
import { KEYS, readJson, writeJson } from './storage.js';

export const SCRIPTS = [
    { code: 'dev', label: 'देवनागरी' },
    { code: 'en', label: 'English' },
    { code: 'gu', label: 'ગુજરાતી' },
];

const CODES = SCRIPTS.map((s) => s.code);
const listeners = new Set();
let current = (() => {
    const saved = readJson(KEYS.script, 'dev');
    return CODES.includes(saved) ? saved : 'dev';
})();

function subscribe(fn) {
    listeners.add(fn);
    return () => listeners.delete(fn);
}

export function setScript(code) {
    if (!CODES.includes(code) || code === current) return;
    current = code;
    writeJson(KEYS.script, code);
    listeners.forEach((fn) => fn());
}

export function useScript() {
    return useSyncExternalStore(subscribe, () => current, () => 'dev');
}

/**
 * The text of a verse in the chosen script.
 */
export function pickVerse(v, script) {
    if (script === 'en' && v.verseEnglish) return { text: v.verseEnglish, script: 'en' };
    if (script === 'gu' && v.verseGujarati) return { text: v.verseGujarati, script: 'gu' };
    return { text: v.verse, script: 'dev' };
}