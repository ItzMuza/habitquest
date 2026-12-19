/** Armor (shield) and Sword. type = 'ARMOR' | 'SWORD'. */
export default function ItemIcon({ type, size = 44 }) {
  if (type === 'ARMOR') {
    return (
      <svg width={size} viewBox="0 0 48 52" role="img" aria-label="Armor">
        <path d="M24 3 6 10v14c0 12 8 21 18 25 10-4 18-13 18-25V10z" fill="#2E2680" />
        <path d="M24 3 6 10v14c0 12 8 21 18 25z" fill="#4837C4" />
        <path d="M24 17v18M15 26h18" stroke="#fff" strokeWidth="4" strokeLinecap="round" />
      </svg>
    );
  }
  return (
    <svg width={size} viewBox="0 0 48 52" role="img" aria-label="Sword">
      <path d="M36 4h8v8L22 34l-8-8z" fill="#C9C4F2" />
      <path d="M36 4h8v8L22 34z" fill="#A99CF5" />
      <path d="M10 24l14 14-4 4-14-14z" fill="#E4572E" />
      <path d="M8 34l-4 8 8-4z" fill="#2E2680" />
      <path d="M4 44l6-6" stroke="#2E2680" strokeWidth="4" strokeLinecap="round" />
    </svg>
  );
}
