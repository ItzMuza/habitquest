/** The Questling. Moods: happy, sleepy, celebrating. */
export default function Mascot({ mood = 'happy', size = 170 }) {
  const sleepy = mood === 'sleepy';
  const party = mood === 'celebrating';
  return (
    <svg className="mascot" width={size} viewBox="0 0 160 150" aria-hidden="true">
      <ellipse cx="80" cy="141" rx="46" ry="6" fill="#2E2680" opacity=".12" />
      {party && (
        <g strokeLinecap="round" strokeWidth="4">
          <path d="M22 28l6 8" stroke="#1FA58A" /><path d="M138 24l-6 9" stroke="#E4572E" />
          <path d="M44 8l2 8" stroke="#E0A800" /><path d="M118 6l-2 8" stroke="#5B4BDB" />
        </g>
      )}
      <path d="M40 52 L34 12 Q54 16 64 40 Z" fill="#5B4BDB" />
      <path d="M120 52 L126 12 Q106 16 96 40 Z" fill="#5B4BDB" />
      <ellipse cx="80" cy="88" rx="54" ry="50" fill="#5B4BDB" />
      <ellipse cx="24" cy="92" rx="14" ry="9" fill="#5B4BDB" transform={party ? 'rotate(-60 24 92)' : 'rotate(-20 24 92)'} />
      <ellipse cx="136" cy="92" rx="14" ry="9" fill="#5B4BDB" transform={party ? 'rotate(60 136 92)' : 'rotate(20 136 92)'} />
      <ellipse cx="60" cy="130" rx="15" ry="8" fill="#2E2680" />
      <ellipse cx="100" cy="130" rx="15" ry="8" fill="#2E2680" />
      <ellipse cx="60" cy="80" rx="14" ry="17" fill="#fff" />
      <ellipse cx="100" cy="80" rx="14" ry="17" fill="#fff" />
      <ellipse cx="62" cy="83" rx="7" ry="10" fill="#2E2680" />
      <ellipse cx="98" cy="83" rx="7" ry="10" fill="#2E2680" />
      <circle cx="64" cy="78" r="2.6" fill="#fff" /><circle cx="100" cy="78" r="2.6" fill="#fff" />
      {sleepy && <path d="M44 66h32M84 66h32" stroke="#5B4BDB" strokeWidth="14" />}
      {sleepy && <path d="M46 70q14 8 28 0M86 70q14 8 28 0" fill="none" stroke="#2E2680" strokeWidth="3" strokeLinecap="round" />}
      <ellipse cx="42" cy="104" rx="9" ry="5" fill="#A99CF5" />
      <ellipse cx="118" cy="104" rx="9" ry="5" fill="#A99CF5" />
      {sleepy
        ? <path d="M70 110 Q80 106 90 110" fill="none" stroke="#2E2680" strokeWidth="3" strokeLinecap="round" />
        : <path d="M68 106 Q80 118 92 106" fill="none" stroke="#2E2680" strokeWidth="3" strokeLinecap="round" />}
    </svg>
  );
}
