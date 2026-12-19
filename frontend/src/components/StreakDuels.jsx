import { useCallback, useEffect, useState } from 'react';
import { api, ApiError } from '../api';
import { useToast } from '../toast';
import Icon from './Icon';
import Modal from './Modal';
import Field from './Field';

const pct = (days, total) => Math.round((days / total) * 100);

function Row({ name, habit, days, total, mine }) {
  return (
    <div className="streak-row">
      <div className="streak-who">
        <b>{name}{mine && ' (you)'}</b>
        <span className="muted small">{habit || 'Habit not chosen yet'}</span>
      </div>
      <div className="grow">
        <div className="bar bar-green"><div className="bar-fill" style={{ width: `${pct(days, total)}%` }} /></div>
      </div>
      <b className="streak-days">{days}/{total}</b>
    </div>
  );
}

function HabitPicker({ habits, value, onChange }) {
  if (habits.length === 0) return <div className="muted small">You have no habits yet. Create one on the dashboard first.</div>;
  return (
    <div className="deck-grid one">
      {habits.map((h) => (
        <button type="button" key={h.id} className={`deck-card ${value === h.id ? 'selected' : ''}`} onClick={() => onChange(h.id)}>
          <Icon name={h.icon} /><b>{h.name}</b>
        </button>
      ))}
    </div>
  );
}

function StreakCard({ d, habits, onChanged }) {
  const [habitId, setHabitId] = useState(null);
  const [error, setError] = useState('');

  const respond = async (accept) => {
    try {
      await api.post(`/api/streak-duels/${d.id}/respond`, { accept, habitId });
      onChanged();
    } catch (e) {
      setError(e instanceof ApiError ? e.message : 'Something went wrong.');
    }
  };

  return (
    <section className="card">
      <div className="duel-head">
        <h3>{d.me.username} vs {d.them.username}</h3>
        <span className={`pill ${d.canRespond ? 'pill-coral' : d.status === 'FINISHED' && d.iWon ? 'pill-green' : 'pill-lav'}`}>
          {d.canRespond ? 'YOUR TURN' : d.status === 'FINISHED' ? (d.iWon ? 'YOU WON' : 'YOU LOST') : d.statusLabel.toUpperCase()}
        </span>
      </div>

      {d.status !== 'INVITED' && d.status !== 'DECLINED' && d.status !== 'EXPIRED' && (
        <div className="streak-box">
          <Row name={d.me.username} habit={d.myHabit} days={d.myDays} total={d.totalDays} mine />
          <Row name={d.them.username} habit={d.theirHabit} days={d.theirDays} total={d.totalDays} />
        </div>
      )}

      {d.status === 'ACTIVE' && (
        <p className="muted small">
          {d.daysLeft} {d.daysLeft === 1 ? 'day' : 'days'} left (until {d.endDate}). Complete your habit every day. The winner gets {d.rewardXp} XP.
        </p>
      )}
      {d.status === 'FINISHED' && <p className="muted">{d.iWon ? `You won ${d.rewardXp} XP!` : `${d.winnerName} won ${d.rewardXp} XP.`}</p>}
      {d.status === 'DRAW' && <p className="muted">A draw. Nobody wins XP, but both streaks are alive.</p>}
      {d.status === 'DECLINED' && <p className="muted">The challenge was declined.</p>}
      {d.status === 'EXPIRED' && <p className="muted">Nobody answered in time.</p>}

      {d.status === 'INVITED' && !d.canRespond && (
        <p className="muted small">Waiting for {d.them.username} to accept. Your habit: <b>{d.myHabit}</b>.</p>
      )}

      {d.canRespond && (
        <>
          <p className="muted small">
            {d.them.username} keeps “{d.theirHabit}” for 7 days. Choose your habit: more completed days wins {d.rewardXp} XP.
          </p>
          <HabitPicker habits={habits} value={habitId} onChange={setHabitId} />
          {error && <div className="error">{error}</div>}
          <div className="form-actions">
            <button className="btn btn-danger" onClick={() => respond(false)}>Decline</button>
            <button className="btn btn-coral" disabled={!habitId} onClick={() => respond(true)}>Accept</button>
          </div>
        </>
      )}
    </section>
  );
}

function ChallengeModal({ habits, onClose, onDone }) {
  const [players, setPlayers] = useState(null);
  const [rival, setRival] = useState(null);
  const [habitId, setHabitId] = useState(null);
  const [error, setError] = useState('');
  useEffect(() => { api.get('/api/streak-duels/players').then(setPlayers); }, []);

  const send = async () => {
    try {
      await api.post('/api/streak-duels', { opponentId: rival, habitId });
      onDone();
    } catch (e) {
      setError(e instanceof ApiError ? e.message : 'Something went wrong.');
    }
  };

  return (
    <Modal title="Streak Duel" subtitle="Both of you keep a habit for 7 days. More completed days wins 50 XP." onClose={onClose}>
      <Field label="Your habit">
        <HabitPicker habits={habits} value={habitId} onChange={setHabitId} />
      </Field>
      <Field label="Rival">
        {!players && <div className="muted small">Loading players…</div>}
        {players && players.length === 0 && <div className="muted small">No other players yet. Invite a friend!</div>}
        {players && (
          <div className="deck-grid one">
            {players.map((p) => (
              <button type="button" key={p.id} className={`deck-card ${rival === p.id ? 'selected' : ''}`} onClick={() => setRival(p.id)}>
                <span className="avatar">{p.initials}</span><span><b>{p.username}</b><span className="muted small block">Level {p.level}</span></span>
              </button>
            ))}
          </div>
        )}
      </Field>
      {error && <div className="error">{error}</div>}
      <div className="form-actions">
        <button className="btn btn-quiet" onClick={onClose}>Cancel</button>
        <button className="btn btn-coral" disabled={!rival || !habitId} onClick={send}>Send challenge</button>
      </div>
    </Modal>
  );
}

/** The "Streak duels" tab of the arena (bonus mode). */
export default function StreakDuels({ onXpChanged }) {
  const toast = useToast();
  const [data, setData] = useState(null);
  const [habits, setHabits] = useState([]);
  const [open, setOpen] = useState(false);

  const load = useCallback(() => api.get('/api/streak-duels').then((r) => { setData(r); onXpChanged?.(); }), [onXpChanged]);
  useEffect(() => { load(); api.get('/api/streak-duels/habits').then(setHabits); }, [load]);

  if (!data) return <div className="muted">Loading…</div>;

  return (
    <>
      <section className="card streak-intro">
        <div className="grow">
          <div className="eyebrow coral">BONUS MODE</div>
          <h3>Streak Duel</h3>
          <p className="muted small">Pick a habit, pick a rival, race for 7 days. The player who completes their habit on more days wins 50 XP. {data.won} won of {data.played} played.</p>
        </div>
        <button className="btn btn-coral" onClick={() => setOpen(true)}><Icon name="flame" />New streak duel</button>
      </section>

      {data.active.length === 0 && data.past.length === 0 && (
        <section className="card empty"><p>No streak duels yet. Challenge a friend to keep a habit for a week.</p></section>
      )}
      {data.active.map((d) => <StreakCard key={d.id} d={d} habits={habits} onChanged={load} />)}
      {data.past.length > 0 && <div className="eyebrow grey">PAST STREAK DUELS</div>}
      {data.past.map((d) => <StreakCard key={d.id} d={d} habits={habits} onChanged={load} />)}

      {open && <ChallengeModal habits={habits} onClose={() => setOpen(false)}
                               onDone={() => { setOpen(false); toast.success('Challenge sent!'); load(); }} />}
    </>
  );
}
