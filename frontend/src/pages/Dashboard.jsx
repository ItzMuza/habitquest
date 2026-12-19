import { useCallback, useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { api, ApiError } from '../api';
import { useAuth } from '../auth';
import { useToast } from '../toast';
import Icon, { HABIT_ICONS } from '../components/Icon';
import Mascot from '../components/Mascot';
import Bottle from '../components/Bottle';
import BookCover from '../components/BookCover';
import ProgressBar from '../components/ProgressBar';
import Modal from '../components/Modal';
import Field from '../components/Field';
import LogReadingModal from '../components/LogReadingModal';
import ItemIcon from '../components/ItemIcon';

const DAYS = ['MONDAY', 'TUESDAY', 'WEDNESDAY', 'THURSDAY', 'FRIDAY', 'SATURDAY', 'SUNDAY'];

export default function Dashboard() {
  const { refresh } = useAuth();
  const toast = useToast();
  const [d, setD] = useState(null);
  const [addHabit, setAddHabit] = useState(false);
  const [logging, setLogging] = useState(false);

  const load = useCallback(() => api.get('/api/dashboard').then(setD), []);
  useEffect(() => { load(); }, [load]);

  if (!d) return <div className="muted">Loading…</div>;

  const toggle = async (id) => {
    const res = await api.post(`/api/habits/${id}/toggle`);
    if (res.swordUsed) toast.success(`Sword used! Double XP: +${res.xpEarned} XP`);
    toast.achievements(res.newAchievements);
    await Promise.all([load(), refresh()]);
  };

  const useArmor = async (missedId) => {
    try {
      await api.post(`/api/habits/missed/${missedId}/armor`);
      toast.success('Armor used. Your XP is back and the day counts for your streak.');
    } catch (e) {
      toast.success(e instanceof ApiError ? e.message : 'Something went wrong.');
    }
    await Promise.all([load(), refresh()]);
  };

  const activateSword = async () => {
    try {
      await api.post('/api/items/sword/activate');
      toast.success('Sword ready! The next habit you complete gives double XP.');
    } catch (e) {
      toast.success(e instanceof ApiError ? e.message : 'Something went wrong.');
    }
    await load();
  };

  const book = d.reading.currentBook;

  return (
    <>
      <div className="page-head">
        <div>
          <div className="eyebrow">{d.todayLabel}</div>
          <h1>Small steps. Real magic.</h1>
          <p className="muted">Welcome back, {d.username}. Your next chapter starts with today.</p>
        </div>
        <button className="btn btn-primary" onClick={() => setAddHabit(true)}><Icon name="plus" />Add habit</button>
      </div>

      {d.missed.length > 0 && (
        <section className="missed-banner">
          <div className="eyebrow coral">MISSED HABITS</div>
          <p className="muted small">Each missed habit costs XP. Armor gives it back and keeps the day in your streak.</p>
          {d.missed.map((m) => (
            <div className="missed-row" key={m.id}>
              <span className="habit-icon"><Icon name={m.icon} /></span>
              <div className="grow">
                <b>{m.habitName}</b>
                <div className="muted small">Missed on {new Date(m.date + 'T00:00:00').toLocaleDateString('en-US', { weekday: 'long', month: 'short', day: 'numeric' })} · −{m.penalty} XP</div>
              </div>
              <button className="btn btn-coral btn-sm" disabled={d.items.armor === 0} onClick={() => useArmor(m.id)}>
                {d.items.armor === 0 ? 'No Armor' : 'Use Armor'}
              </button>
            </div>
          ))}
        </section>
      )}

      <div className="grid">
        <div className="col">
          <section className="banner">
            <div>
              <div className="eyebrow">YOUR DAILY QUEST</div>
              <h2>A little better, every day.</h2>
              {d.totalCount > 0
                ? <p>You've completed <b>{d.doneCount}</b> of <b>{d.totalCount}</b> habits. Keep your momentum going. Your Questling is cheering you on.</p>
                : <p>You have no habits for today yet. Add your first one and start your quest.</p>}
              {d.remaining > 0 && <span className="eyebrow">{d.remaining} more {d.remaining === 1 ? 'habit' : 'habits'} to a perfect day →</span>}
              {d.totalCount > 0 && d.remaining === 0 && <span className="eyebrow">A perfect day. Well done!</span>}
            </div>
            <Mascot mood={d.totalCount > 0 && d.remaining === 0 ? 'celebrating' : d.doneCount === 0 ? 'sleepy' : 'happy'} />
          </section>

          <section className="card">
            <div className="card-head"><h3>Today's habits</h3></div>
            <div className="card-sub">
              <span className="muted small">Your routines, your rhythm.</span>
              {d.totalCount > 0 && <span className="pill pill-green">{d.doneCount} / {d.totalCount} complete</span>}
            </div>
            {d.totalCount === 0 && (
              <div className="empty">
                <p>No habits yet.</p>
                <button className="btn btn-secondary" onClick={() => setAddHabit(true)}>Create your first habit</button>
              </div>
            )}
            <ul className="habit-list">
              {d.habits.map((h) => (
                <li key={h.id} className={`habit-row ${h.done ? 'done' : ''}`}>
                  <span className="habit-icon"><Icon name={h.icon} /></span>
                  <div className="habit-text">
                    <div className="habit-name">{h.name}</div>
                    {h.description && <div className="muted small">{h.description}</div>}
                  </div>
                  <span className="xp">{d.items.swordArmed > 0 && !h.done ? `+${h.xpReward * 2} XP (x2)` : `+${h.xpReward} XP`}</span>
                  <button className={`check ${h.done ? 'checked' : ''}`} onClick={() => toggle(h.id)}
                          aria-label={h.done ? 'Undo' : 'Mark as done'}>
                    {h.done && <Icon name="check" />}
                  </button>
                </li>
              ))}
            </ul>
          </section>

          <section className="card week">
            <div>
              <h3>Your week is taking shape</h3>
              <div className="muted small">{d.weekCompleted} habits completed this week</div>
            </div>
            <div className="week-days">
              {d.week.map((c, i) => (
                <div className="day" key={i}>
                  <span className={`dot ${c.done ? 'dot-done' : c.today ? 'dot-today' : ''}`}>
                    {c.done ? <Icon name="check" /> : c.today ? '···' : ''}
                  </span>
                  <span className="muted small">{c.label}</span>
                </div>
              ))}
            </div>
          </section>
        </div>

        <div className="col">
          <section className="card level">
            <div className="level-top">
              <span className="level-star"><Icon name="star" /></span>
              <div>
                <div className="eyebrow grey">GROWING EVERY DAY</div>
                <h3 className="big">Level {d.level} · {d.levelTitle}</h3>
              </div>
            </div>
            <div className="xp-line">
              <b className="purple">{d.xpIntoLevel} XP</b>
              <span className="muted small">{d.xpPerLevel} XP to level {d.level + 1}</span>
            </div>
            <ProgressBar percent={d.progressPercent} />
            <div className="muted small">{d.xpToNext} XP until your next adventure</div>
          </section>

          <section className="card">
            <div className="card-head"><h3>Your items</h3><Link className="link" to="/inventory">Inventory →</Link></div>
            <div className="items-row">
              <div className="item-mini"><ItemIcon type="ARMOR" size={34} /><b>{d.items.armor}</b><span className="muted small">Armor</span></div>
              <div className="item-mini"><ItemIcon type="SWORD" size={34} /><b>{d.items.sword}</b><span className="muted small">Sword</span></div>
            </div>
            {d.items.swordArmed > 0
              ? <div className="pill pill-gold">Sword ready: your next habit gives double XP</div>
              : <button className="btn btn-secondary btn-sm" disabled={d.items.sword === 0} onClick={activateSword}>Activate Sword</button>}
          </section>

          <section className="card">
            <div className="card-head"><h3>Your next chapter</h3><Link className="link" to="/library">Library →</Link></div>
            {book ? (
              <>
                <div className="next-body">
                  <BookCover book={book} small />
                  <div className="next-info">
                    <div className="habit-name">{book.title}</div>
                    <div className="muted small">{book.author}</div>
                    <div className="small purple"><b>Page {book.currentPage} of {book.totalPages}</b></div>
                    <ProgressBar percent={book.progressPercent} thin />
                    <div className="muted small">{book.progressPercent}% complete</div>
                  </div>
                </div>
                <div className="next-bottle">
                  <div>
                    <div className="habit-name">{d.reading.minutesToday} / {d.reading.goal} minutes today</div>
                    <div className="muted small">
                      {d.reading.minutesLeft > 0 ? `${d.reading.minutesLeft} more minutes to fill your bottle` : 'Your bottle is full!'}
                    </div>
                  </div>
                  <Bottle percent={d.reading.bottlePercent} size={40} />
                </div>
                <button className="btn btn-primary" onClick={() => setLogging(true)}><Icon name="plus" />Log reading</button>
              </>
            ) : (
              <div className="empty">
                <p>No book in progress.</p>
                <Link className="btn btn-secondary" to="/library">Add a book</Link>
              </div>
            )}
          </section>

          <section className="streak">
            <div className="streak-top">
              <span className="flame"><Icon name="flame" /></span>
              <div>
                <h3>{d.streak}-day streak</h3>
                <div className="small soft">
                  {d.streak > 0 ? "You're showing up. That's what counts!" : 'Complete a habit today to start your streak.'}
                </div>
              </div>
            </div>
            <p className="small soft">Finish one more habit each day to keep it growing.</p>
          </section>
        </div>
      </div>

      {addHabit && <AddHabitModal onClose={() => setAddHabit(false)} onSaved={() => { setAddHabit(false); load(); }} />}
      {logging && book && (
        <LogReadingModal book={book} onClose={() => setLogging(false)}
                         onSaved={() => { setLogging(false); load(); refresh(); }} />
      )}
    </>
  );
}

function AddHabitModal({ onClose, onSaved }) {
  const [form, setForm] = useState({ name: '', description: '', icon: 'book', days: [...DAYS] });
  const [errors, setErrors] = useState({});

  const toggleDay = (day) =>
    setForm((f) => ({ ...f, days: f.days.includes(day) ? f.days.filter((x) => x !== day) : [...f.days, day] }));

  const save = async (e) => {
    e.preventDefault();
    try {
      await api.post('/api/habits', form);
      onSaved();
    } catch (err) {
      setErrors(err instanceof ApiError && Object.keys(err.errors).length ? err.errors : { days: err.message });
    }
  };

  return (
    <Modal title="Add a habit" subtitle="Small and repeatable wins every time." onClose={onClose}>
      <form onSubmit={save}>
        <Field label="Name" error={errors.name}>
          <input type="text" value={form.name} onChange={(e) => setForm({ ...form, name: e.target.value })} placeholder="Read for 30 minutes" autoFocus />
        </Field>
        <Field label="Note" optional error={errors.description}>
          <input type="text" value={form.description} onChange={(e) => setForm({ ...form, description: e.target.value })} />
        </Field>
        <Field label="Icon">
          <div className="icon-picker">
            {HABIT_ICONS.map((i) => (
              <button type="button" key={i} className={`icon-option ${form.icon === i ? 'selected' : ''}`}
                      onClick={() => setForm({ ...form, icon: i })} aria-label={i}><Icon name={i} /></button>
            ))}
          </div>
        </Field>
        <Field label="Repeat on" error={errors.days}>
          <div className="day-picker">
            {DAYS.map((day) => (
              <button type="button" key={day} className={`day-option ${form.days.includes(day) ? 'selected' : ''}`}
                      onClick={() => toggleDay(day)}>{day.slice(0, 3)}</button>
            ))}
          </div>
        </Field>
        <div className="form-actions">
          <button type="button" className="btn btn-quiet" onClick={onClose}>Cancel</button>
          <button type="submit" className="btn btn-primary">Save habit</button>
        </div>
      </form>
    </Modal>
  );
}
