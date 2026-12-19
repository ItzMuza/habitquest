import Icon from './Icon';
import ProgressBar from './ProgressBar';

const fmt = (iso) => new Date(iso).toLocaleDateString('en-US', { month: 'short', day: 'numeric', year: 'numeric' });

/** One achievement tile: colored when unlocked, faded with a progress bar when locked. */
export default function AchievementBadge({ a }) {
  return (
    <div className={`ach ${a.unlocked ? 'unlocked' : 'locked'}`}>
      <span className="ach-ico"><Icon name={a.unlocked ? a.icon : 'lock'} /></span>
      <div className="ach-body">
        <b>{a.title}</b>
        <div className="muted small">{a.description}</div>
        {a.unlocked
          ? <div className="muted small">{fmt(a.unlockedAt)}{a.rewardXp > 0 && ` · +${a.rewardXp} XP`}</div>
          : <><ProgressBar percent={a.percent} thin /><div className="muted small">{a.progress} / {a.threshold}</div></>}
      </div>
    </div>
  );
}
