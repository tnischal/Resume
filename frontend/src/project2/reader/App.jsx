import { Footer, Header } from './components/Layout.jsx';
import Home from './pages/Home.jsx';
import NotFound from './pages/NotFound.jsx';
import Read from './pages/Read.jsx';
import Search from './pages/Search.jsx';
import Verses from './pages/Verses.jsx';
import { matchPath, useLocation } from './lib/router.jsx';

function useRoute() {
  const { pathname } = useLocation();
  if (pathname === '/') return { name: 'home', element: <Home /> };
  const read = matchPath('/read/:bookId?/:chapterId?', pathname);
  if (read) return { name: 'read', element: <Read bookId={read.bookId} chapterId={read.chapterId} /> };
  const verses = matchPath('/books/:bookId?', pathname);
  if (verses) return { name: 'read', element: <Verses bookId={verses.bookId} /> };
  if (matchPath('/search', pathname)) return { name: 'search', element: <Search /> };
  return { name: 'missing', element: <NotFound /> };
}

export default function App() {
  const { name, element } = useRoute();
  return (
    <div className={`app app--${name}`}>
      <Header />
      <div className="app__main">{element}</div>
      <Footer />
    </div>
  );
}
