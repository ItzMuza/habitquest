export default function ProgressBar({ percent, green = false, thin = false }) {
  return (
    <div className={`bar ${thin ? 'thin' : ''} ${green ? 'bar-green' : ''}`}>
      <div className="bar-fill" style={{ width: `${Math.max(0, Math.min(100, percent))}%` }} />
    </div>
  );
}
