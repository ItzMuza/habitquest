import { useId } from 'react';

/**
 * The reading bottle. percent 0-100 fills it, `cracked` shows the broken bottle
 * (after the quiz). `shake` plays a small wobble before it breaks.
 */
export default function Bottle({ percent = 0, cracked = false, size = 56, shake = false }) {
  const id = useId();
  const h = (62 * Math.max(0, Math.min(100, percent))) / 100;
  return (
    <svg className={`bottle ${shake ? 'bottle-shake' : ''}`} width={size} viewBox="0 0 60 90" aria-hidden="true">
      <defs>
        <clipPath id={id}><rect x="8" y="22" width="44" height="62" rx="12" /></clipPath>
      </defs>
      <rect x="19" y="3" width="22" height="9" rx="3" fill="#2E2680" />
      <rect x="23" y="12" width="14" height="11" fill="#fff" stroke="#5B4BDB" strokeWidth="3" />
      <rect x="8" y="22" width="44" height="62" rx="12" fill="#fff" />
      <g clipPath={`url(#${id})`}>
        <rect x="8" y={84 - h} width="44" height={h} fill="#A99CF5" />
      </g>
      <rect x="8" y="22" width="44" height="62" rx="12" fill="none" stroke="#5B4BDB" strokeWidth="3" />
      {cracked && (
        <path d="M34 24 28 42 38 50 26 68 32 84" fill="none" stroke="#2E2680" strokeWidth="3" strokeLinejoin="round" strokeLinecap="round" />
      )}
    </svg>
  );
}
