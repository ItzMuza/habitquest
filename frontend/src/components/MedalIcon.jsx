const COLORS = {
  GOLD: { fill: '#E0A800', ring: '#C99100', label: 'Gold' },
  SILVER: { fill: '#A7ADB5', ring: '#8E949C', label: 'Silver' },
  BRONZE: { fill: '#B8742F', ring: '#9C5F22', label: 'Bronze' },
};

/** Medal with a purple ribbon. medal = 'GOLD' | 'SILVER' | 'BRONZE'. Without a medal it shows a faded outline. */
export default function MedalIcon({ medal, size = 64 }) {
  const c = COLORS[medal];
  return (
    <svg width={size} viewBox="0 0 64 76" role="img" aria-label={c ? `${c.label} medal` : 'No medal yet'}>
      <path d="M14 2h12l6 16-8 6z" fill={c ? '#5B4BDB' : '#DCD8F5'} />
      <path d="M50 2H38l-6 16 8 6z" fill={c ? '#4837C4' : '#CFCAF0'} />
      <circle cx="32" cy="46" r="24" fill={c ? c.fill : '#F1EFFB'} stroke={c ? c.ring : '#CFCAF0'} strokeWidth="3" strokeDasharray={c ? '0' : '4 4'} />
      {c && <circle cx="32" cy="46" r="17" fill="none" stroke="#fff" strokeOpacity=".45" strokeWidth="2" />}
      <polygon
        points="32,34 35.5,41.5 43.5,42.6 37.7,48.2 39.1,56.2 32,52.4 24.9,56.2 26.3,48.2 20.5,42.6 28.5,41.5"
        fill={c ? '#fff' : '#CFCAF0'}
      />
    </svg>
  );
}
