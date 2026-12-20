// localStorage can be missing or throw (private mode, blocked cookies). Every call is guarded.
export function readJson(key, fallback) {
  try {
    const raw = window.localStorage.getItem(key);
    return raw === null ? fallback : JSON.parse(raw);
  } catch {
    return fallback;
  }
}

export function writeJson(key, value) {
  try {
    window.localStorage.setItem(key, JSON.stringify(value));
  } catch {
    /* storage unavailable: the choice just won't be remembered */
  }
}

export const KEYS = {
  meaningLangs: 'tartam.v4.meaningLangs',   // starts empty: no meaning ticked until the reader picks one
  fontScale: 'tartam.v2.fontScale',
  script: 'tartam.v2.script',
  theme: 'tartam.v2.theme',
  last: 'tartam.v2.last',
};
