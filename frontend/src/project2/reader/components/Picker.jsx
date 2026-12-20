import { useId } from 'react';

const Chevron = () => (
  <svg className="picker__chevron" width="14" height="14" viewBox="0 0 24 24" fill="none" stroke="currentColor"
    strokeWidth="2.2" strokeLinecap="round" strokeLinejoin="round" aria-hidden="true" focusable="false">
    <path d="M6 9l6 6 6-6" />
  </svg>
);

/**
 * A labelled dropdown in the toolbar: a small caption ("अर्थ · Meaning") over the chosen value, in one pill.
 * The native <select> does the work, so it stays keyboard and screen-reader friendly and opens the phone's own list.
 * options: [{ value, label }]
 */
export default function Picker({ label, value, options, onChange, className = '' }) {
  const id = useId();
  return (
    <div className={`picker ${className}`.trim()}>
      <label className="picker__label" htmlFor={id}>{label}</label>
      <select id={id} className="picker__select" value={value} onChange={(e) => onChange(e.target.value)}>
        {options.map((o) => <option key={o.value} value={o.value}>{o.label}</option>)}
      </select>
      <Chevron />
    </div>
  );
}
