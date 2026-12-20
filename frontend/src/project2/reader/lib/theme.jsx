import { createContext, useCallback, useContext, useEffect, useLayoutEffect, useMemo, useState } from 'react';
import { KEYS, readJson, writeJson } from './storage.js';

const ThemeContext = createContext({ mode: 'system', resolved: 'light', cycle: () => {} });
const ORDER = ['system', 'light', 'dark'];

function systemTheme() {
  return window.matchMedia && window.matchMedia('(prefers-color-scheme: dark)').matches ? 'dark' : 'light';
}

export function ThemeProvider({ children }) {
  const [mode, setMode] = useState(() => {
    const saved = readJson(KEYS.theme, 'system');
    return ORDER.includes(saved) ? saved : 'system';
  });
  const [system, setSystem] = useState(systemTheme);

  useEffect(() => {
    if (!window.matchMedia) return undefined;
    const query = window.matchMedia('(prefers-color-scheme: dark)');
    const onChange = () => setSystem(query.matches ? 'dark' : 'light');
    query.addEventListener('change', onChange);
    return () => query.removeEventListener('change', onChange);
  }, []);

  const resolved = mode === 'system' ? system : mode;

  // Layout effect: set the attribute before children (canvas painting) read the colours.
  useLayoutEffect(() => {
    document.documentElement.dataset.theme = resolved;
  }, [resolved]);

  const cycle = useCallback(() => {
    setMode((current) => {
      const next = ORDER[(ORDER.indexOf(current) + 1) % ORDER.length];
      writeJson(KEYS.theme, next);
      return next;
    });
  }, []);

  const value = useMemo(() => ({ mode, resolved, cycle }), [mode, resolved, cycle]);
  return <ThemeContext.Provider value={value}>{children}</ThemeContext.Provider>;
}

export function useTheme() {
  return useContext(ThemeContext);
}
