export function Skeleton({ rows = 3 }) {
  return (
    <div className="skeleton-list" role="status" aria-live="polite" aria-label="Loading">
      {Array.from({ length: rows }, (_, i) => (
        <div className="skeleton-card" key={i}>
          <span className="skeleton-line skeleton-line--short" />
          <span className="skeleton-line" />
          <span className="skeleton-line skeleton-line--mid" />
        </div>
      ))}
    </div>
  );
}

export function ErrorState({ error, onRetry }) {
  const status = error && typeof error.status === 'number' ? error.status : -1;
  const expired = status === 403 || status === 0;
  return (
    <div className="state state--error" role="alert">
      <p className="state__title">{expired ? 'This page needs a refresh' : 'We couldn’t load this'}</p>
      <p className="state__text">{(error && error.message) || 'Something went wrong. Please try again.'}</p>
      <div className="state__actions">
        {expired
          ? <button type="button" className="btn btn--primary" onClick={() => window.location.reload()}>Reload page</button>
          : onRetry && <button type="button" className="btn btn--primary" onClick={onRetry}>Try again</button>}
      </div>
    </div>
  );
}

export function EmptyState({ title, children }) {
  return (
    <div className="state">
      <p className="state__title">{title}</p>
      {children && <p className="state__text">{children}</p>}
    </div>
  );
}
