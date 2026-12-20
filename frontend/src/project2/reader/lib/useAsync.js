import { useCallback, useEffect, useState } from 'react';

/**
 * Runs `load(signal)` whenever `deps` change and aborts the previous run.
 * Old data stays available while a new request is loading (so the screen does not flash empty).
 * Pass { enabled: false } to stay idle.
 */
export function useAsync(load, deps, { enabled = true } = {}) {
  const [state, setState] = useState({ data: undefined, error: null, loading: enabled });
  const [attempt, setAttempt] = useState(0);

  useEffect(() => {
    if (!enabled) {
      setState({ data: undefined, error: null, loading: false });
      return undefined;
    }
    const controller = new AbortController();
    let live = true;
    setState((s) => ({ data: s.data, error: null, loading: true }));
    load(controller.signal).then(
      (data) => { if (live) setState({ data, error: null, loading: false }); },
      (error) => {
        if (!live || (error && error.name === 'AbortError')) return;
        setState({ data: undefined, error, loading: false });
      });
    return () => { live = false; controller.abort(); };
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [...deps, enabled, attempt]);

  const retry = useCallback(() => setAttempt((n) => n + 1), []);
  return { ...state, retry };
}
