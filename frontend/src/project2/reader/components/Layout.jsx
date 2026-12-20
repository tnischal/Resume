import { useEffect, useState } from 'react';
import { Link, useLocation } from '../lib/router.jsx';
import { useTheme } from '../lib/theme.jsx';
import FeatherMark from './FeatherMark.jsx';
import { AutoIcon, BookIcon, CloseIcon, MenuIcon, MoonIcon, OpenBookIcon, SearchIcon, SunIcon } from './Icons.jsx';

const THEME_LABEL = { system: 'Theme: match device', light: 'Theme: light', dark: 'Theme: dark' };

function ThemeToggle() {
  const { mode, cycle } = useTheme();
  const Icon = mode === 'light' ? SunIcon : mode === 'dark' ? MoonIcon : AutoIcon;
  return (
    <button type="button" className="icon-btn" onClick={cycle} title={THEME_LABEL[mode]} aria-label={THEME_LABEL[mode] + '. Press to change.'}>
      <Icon />
    </button>
  );
}

function NavLink({ to, icon, children }) {
  const { pathname } = useLocation();
  const active = pathname === to || pathname.startsWith(to + '/');
  return (
    <Link to={to} className="nav__link" aria-current={active ? 'page' : undefined}>
      <span className="nav__icon" aria-hidden="true">{icon}</span>
      <span>{children}</span>
    </Link>
  );
}

/** On laptops the links sit in the header; on phones they open from the ☰ button as a list of large buttons. */
export function Header() {
  const [open, setOpen] = useState(false);
  const { pathname } = useLocation();

  useEffect(() => { setOpen(false); }, [pathname]);

  useEffect(() => {
    if (!open) return undefined;
    const onKey = (e) => { if (e.key === 'Escape') setOpen(false); };
    window.addEventListener('keydown', onKey);
    return () => window.removeEventListener('keydown', onKey);
  }, [open]);

  return (
    <header className={open ? 'topbar is-menu-open' : 'topbar'}>
      <Link to="/" className="brand" aria-label="श्री तारतम सागर, home">
        <FeatherMark className="brand__mark" simple />
        <span className="brand__name">श्री तारतम सागर</span>
      </Link>
      <div className="topbar__end">
        <nav className={open ? 'nav is-open' : 'nav'} id="main-nav" aria-label="Main">
          <NavLink to="/books" icon={<BookIcon />}>Tartam Sagar</NavLink>
          <NavLink to="/read" icon={<OpenBookIcon />}>Tartam Sagar with Meaning</NavLink>
          <NavLink to="/search" icon={<SearchIcon />}>Search Chaupaai</NavLink>
          {/* Outside the reader: the portfolio's Project 2 page. */}
          <a href="/projects/tartam-sagar#ask" className="nav__link"><span>Ask AI</span></a>
        </nav>
        <ThemeToggle />
        <button type="button" className="icon-btn nav-toggle" onClick={() => setOpen((o) => !o)}
          aria-expanded={open} aria-controls="main-nav" aria-label={open ? 'Close menu' : 'Open menu'}>
          {open ? <CloseIcon /> : <MenuIcon />}
        </button>
      </div>
      {open && <div className="nav-scrim" onClick={() => setOpen(false)} aria-hidden="true" />}
    </header>
  );
}

export function Footer() {
  return (
    <footer className="site-footer">
      This website is proudly created by Claude AI.
    </footer>
  );
}
