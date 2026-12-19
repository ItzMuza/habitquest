import { useEffect, useState } from 'react';
import { api } from '../api';
import AchievementBadge from '../components/AchievementBadge';

export default function Achievements() {
  const [list, setList] = useState(null);
  useEffect(() => { api.get('/api/achievements').then(setList); }, []);
  if (!list) return <div className="muted">Loading…</div>;

  const unlocked = list.filter((a) => a.unlocked).length;
  return (
    <>
      <div className="page-head">
        <div>
          <div className="eyebrow">LITTLE MILESTONES</div>
          <h1>Achievements</h1>
          <p className="muted">{unlocked} of {list.length} unlocked. Big meaning, small steps.</p>
        </div>
      </div>
      <div className="ach-grid">
        {list.map((a) => <div className="card" key={a.code}><AchievementBadge a={a} /></div>)}
      </div>
    </>
  );
}
