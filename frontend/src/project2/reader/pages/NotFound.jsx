import { Link } from '../lib/router.jsx';

export default function NotFound() {
  return (
    <main className="page page--narrow">
      <div className="state">
        <p className="state__title">That page doesn’t exist</p>
        <p className="state__text">The link may be old or mistyped.</p>
        <div className="state__actions">
          <Link to="/" className="btn btn--primary">Go to the home page</Link>
        </div>
      </div>
    </main>
  );
}
