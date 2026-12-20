import { useEffect, useId, useRef, useState } from 'react';

const Chevron = () => (
  <svg className="picker__chevron" width="14" height="14" viewBox="0 0 24 24" fill="none" stroke="currentColor"
    strokeWidth="2.2" strokeLinecap="round" strokeLinejoin="round" aria-hidden="true" focusable="false">
    <path d="M6 9l6 6 6-6" />
  </svg>
);

/**
 * A dropdown in the same pill style as Picker, but with a checkbox per option so several can be chosen.
 * The pill shows the chosen options ("English, हिन्दी") or `placeholder` when none is chosen.
 * options: [{ value, label }], values: array of chosen values (in any order), onToggle(value).
 */
export default function MultiPicker({ label, options, values, onToggle, placeholder = 'None', className = '' }) {
  const [open, setOpen] = useState(false);
  const rootRef = useRef(null);
  const menuId = useId();

  // Close on a click outside or on Escape.
  useEffect(() => {
    if (!open) return undefined;
    const onDown = (e) => { if (rootRef.current && !rootRef.current.contains(e.target)) setOpen(false); };
    const onKey = (e) => {
      if (e.key === 'Escape') {
        setOpen(false);
        rootRef.current?.querySelector('.picker__button')?.focus();
      }
    };
    document.addEventListener('pointerdown', onDown);
    document.addEventListener('keydown', onKey);
    return () => {
      document.removeEventListener('pointerdown', onDown);
      document.removeEventListener('keydown', onKey);
    };
  }, [open]);

  const chosen = options.filter((o) => values.includes(o.value));
  const summary = chosen.length ? chosen.map((o) => o.label).join(', ') : placeholder;

  return (
    <div className={`picker picker--multi ${open ? 'is-open' : ''} ${className}`.trim()} ref={rootRef}>
      <button type="button" className="picker__button" aria-haspopup="true" aria-expanded={open}
        aria-controls={menuId} onClick={() => setOpen((o) => !o)}>
        <span className="picker__label">{label}</span>
        <span className={chosen.length ? 'picker__value' : 'picker__value is-empty'}>{summary}</span>
      </button>
      <Chevron />
      {open && (
        <div className="picker__menu" id={menuId} role="group" aria-label={label}>
          {options.map((o) => (
            <label key={o.value} className="picker__option">
              <input type="checkbox" checked={values.includes(o.value)} onChange={() => onToggle(o.value)} />
              <span>{o.label}</span>
            </label>
          ))}
        </div>
      )}
    </div>
  );
}
