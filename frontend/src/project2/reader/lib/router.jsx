// A very small History-API router: enough for a three-page app and one fewer dependency.
// Server side, ReaderPageController returns index.html for these same paths.
import { createContext, useCallback, useContext, useEffect, useMemo, useState } from 'react';

// The reader lives under this path of the portfolio. Pages and links inside it use paths without the prefix.
export const BASE = '/projects/tartam-sagar/reader';

const RouterContext = createContext(null);

function readLocation() {
  const { pathname, search } = window.location;
  return { pathname: pathname.startsWith(BASE) ? pathname.slice(BASE.length) || '/' : pathname, search };
}

export function Router({ children }) {
  const [location, setLocation] = useState(readLocation);

  useEffect(() => {
    const onPop = () => setLocation(readLocation());
    window.addEventListener('popstate', onPop);
    return () => window.removeEventListener('popstate', onPop);
  }, []);

  const navigate = useCallback((to, options = {}) => {
    if (options.replace) window.history.replaceState(null, '', BASE + to);
    else window.history.pushState(null, '', BASE + to);
    setLocation(readLocation());
    if (!options.keepScroll) window.scrollTo(0, 0);
  }, []);

  const value = useMemo(() => ({ location, navigate }), [location, navigate]);
  return <RouterContext.Provider value={value}>{children}</RouterContext.Provider>;
}

export function useRouter() {
  const ctx = useContext(RouterContext);
  if (!ctx) throw new Error('useRouter must be used inside <Router>');
  return ctx;
}

export function useLocation() {
  return useRouter().location;
}

export function useNavigate() {
  return useRouter().navigate;
}

/** Reads ?a=b&c=d from the URL. The setter takes a plain object and navigates. */
export function useSearchParams() {
  const { location, navigate } = useRouter();
  const params = useMemo(() => new URLSearchParams(location.search), [location.search]);
  const setParams = useCallback((next, options) => {
    const qs = new URLSearchParams(next).toString();
    navigate(location.pathname + (qs ? '?' + qs : ''), options);
  }, [location.pathname, navigate]);
  return [params, setParams];
}

/**
 * Matches "/read/:bookId?/:chapterId?" against a pathname.
 * Returns an object of params, or null when it does not match. A trailing "?" makes a segment optional.
 */
export function matchPath(pattern, pathname) {
  const want = pattern.split('/').filter(Boolean);
  const have = pathname.split('/').filter(Boolean);
  if (have.length > want.length) return null;
  const params = {};
  for (let i = 0; i < want.length; i++) {
    const part = want[i];
    const optional = part.endsWith('?');
    const name = part.replace(/\?$/, '');
    if (i >= have.length) {
      if (!optional) return null;
      continue;
    }
    if (name.startsWith(':')) params[name.slice(1)] = decodeURIComponent(have[i]);
    else if (name !== have[i]) return null;
  }
  return params;
}

export function Link({ to, replace, onClick, children, ...rest }) {
  const navigate = useNavigate();
  const handle = (event) => {
    if (onClick) onClick(event);
    if (event.defaultPrevented || event.button !== 0 || event.metaKey || event.ctrlKey
        || event.shiftKey || event.altKey || rest.target === '_blank') return;
    event.preventDefault();
    navigate(to, { replace });
  };
  return <a href={BASE + to} onClick={handle} {...rest}>{children}</a>;
}
