// An original peacock-feather ("morpankh") motif: a burst of fine barbs around a layered eye.
import { useId } from 'react';

// Colours come from CSS custom properties set by the .feather class, so it works in both themes.

const BARBS = 84;

function barbPath(i) {
  const angle = (i / BARBS) * Math.PI * 2;
  const wave = 0.82 + 0.18 * Math.sin(i * 1.7) * Math.cos(i * 0.45);
  const rx = 150 * wave;
  const ry = 205 * wave;
  const inner = 0.36;
  const x1 = 160 + Math.cos(angle) * rx * inner;
  const y1 = 210 + Math.sin(angle) * ry * inner;
  const x2 = 160 + Math.cos(angle) * rx;
  const y2 = 210 + Math.sin(angle) * ry;
  return `M${x1.toFixed(1)} ${y1.toFixed(1)}L${x2.toFixed(1)} ${y2.toFixed(1)}`;
}

const paths = Array.from({ length: BARBS }, (_, i) => barbPath(i));

export default function FeatherMark({ className = '', simple = false }) {
  const gradientId = useId();
  return (
    <svg className={`feather ${className}`} viewBox={simple ? '80 108 160 220' : '0 0 320 560'} aria-hidden="true" focusable="false">
      {!simple && (
        <>
          <defs>
            <radialGradient id={gradientId} cx="50%" cy="50%" r="50%">
              <stop offset="0" stopColor="var(--feather-glow)" stopOpacity="0.55" />
              <stop offset="1" stopColor="var(--feather-glow)" stopOpacity="0" />
            </radialGradient>
          </defs>
          <ellipse cx="160" cy="210" rx="170" ry="225" fill={`url(#${gradientId})`} />
          <g stroke="var(--feather-barb)" strokeWidth="1.1" strokeLinecap="round" opacity="0.7">
            {paths.map((d) => <path key={d} d={d} />)}
          </g>
        </>
      )}
      <path d="M160 300 C158 400 166 480 190 556" stroke="var(--feather-shaft)" strokeWidth="3.2" fill="none" strokeLinecap="round" />
      <ellipse cx="160" cy="210" rx="74" ry="98" fill="var(--feather-ring-1)" />
      <ellipse cx="160" cy="210" rx="58" ry="78" fill="var(--feather-ring-2)" />
      <ellipse cx="160" cy="210" rx="40" ry="54" fill="var(--feather-ring-3)" />
      <ellipse cx="160" cy="210" rx="18" ry="26" fill="var(--feather-eye)" />
    </svg>
  );
}
