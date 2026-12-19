import { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { api } from '../api';
import Icon from '../components/Icon';
import Mascot from '../components/Mascot';
import MedalIcon from '../components/MedalIcon';
import Bottle from '../components/Bottle';
import ProgressBar from '../components/ProgressBar';
import AchievementBadge from '../components/AchievementBadge';

const fmt = (iso) => (iso ? new Date(iso + 'T00:00:00').toLocaleDateString('en-US', { month: 'short', day: 'numeric', year: 'numeric' }) : '');

export default function Profile() {
  const [p, setP] = useState(null);
  useEffect(() => { api.get('/api/profile').then(setP); }, []);
  if (!p) return <div className="muted">Loading…</div>;

  const maxMinutes = Math.max(30, ...p.week.map((d) => d.minutes));
  const totalMedals = p.goldMedals + p.silverMedals + p.bronzeMedals;

  return (
    <>
      <div className="profile-head">
        <div className="avatar-xl">{p.initials}</div>
        <div>
          <div className="profile-tags">
            <span className="pill pill-purple">LEVEL {p.level} · {p.levelTitle.toUpperCase()}</span>
            <span className="muted small">Questing since {p.memberSince}</span>
          </div>
          <h1>{p.username}</h1>
          <p className="muted">Collecting good habits and even better stories. One day at a time.</p>
        </div>
      </div>

      <div className="stats">
        <div className="card stat"><div className="muted">Habits completed <Icon name="check" /></div><div className="stat-num">{p.habitsCompleted}</div><div className="muted small">{p.habitsThisWeek} completed this week</div></div>
        <div className="card stat"><div className="muted">Reading minutes <Icon name="book" /></div><div className="stat-num">{p.readingMinutes.toLocaleString()}</div><div className="muted small">{p.minutesToday} minutes added today</div></div>
        <div className="card stat"><div className="muted">Current streak <Icon name="flame" /></div><div className="stat-num">{p.streak} {p.streak === 1 ? 'day' : 'days'}</div><div className="muted small">Best streak: {p.bestStreak} days</div></div>
        <div className="card stat"><div className="muted">Books finished <Icon name="book" /></div><div className="stat-num">{p.booksFinished}</div><div className="muted small">Of your {p.yearlyGoal}-book yearly goal</div></div>
      </div>

      <div className="grid">
        <div className="col">
          <section className="card">
            <div className="card-head">
              <h3>Little milestones. Big meaning.</h3>
              <Link className="link" to="/achievements">All achievements →</Link>
            </div>
            <div className="card-sub"><span className="muted small">{p.achievementsUnlocked} of {p.achievementsTotal} achievements unlocked</span></div>

            {p.recentAchievements.length > 0 ? (
              <div className="ach-recent">
                {p.recentAchievements.map((a) => (
                  <div className="ach-tile" key={a.code}>
                    <span className="ach-ico big"><Icon name={a.icon} /></span>
                    <b>{a.title}</b>
                    <div className="muted small">{a.description}</div>
                    <div className="muted small">{fmt(a.unlockedAt.slice(0, 10))}</div>
                  </div>
                ))}
              </div>
            ) : (
              <div className="empty"><p>Your first achievement is just a habit away.</p></div>
            )}

            {p.nextAchievement && (
              <div className="next-up">
                <Icon name="lock" />
                <div className="next-up-text">
                  <b>Next up: {p.nextAchievement.title}</b>
                  <div className="muted small">{p.nextAchievement.description} · {p.nextAchievement.progress} / {p.nextAchievement.threshold}</div>
                </div>
                <div className="next-up-bar"><ProgressBar percent={p.nextAchievement.percent} thin /></div>
              </div>
            )}
          </section>

          <section className="card">
            <div className="card-head"><h3>Your medal collection</h3><Link className="link" to="/library?status=finished">Library →</Link></div>
            <div className="card-sub">
              <span className="muted small">Earned by proving you really read the book.</span>
              <span className="muted small">{p.goldMedals} gold · {p.silverMedals} silver · {p.bronzeMedals} bronze</span>
            </div>
            {totalMedals === 0 ? (
              <div className="empty">
                <Bottle percent={60} size={48} />
                <p>Finish a book and break its bottle with a quiz to earn your first medal.</p>
              </div>
            ) : (
              <div className="medal-grid">
                {p.medals.map((m) => (
                  <div className="medal-tile" key={m.userBookId}>
                    <MedalIcon medal={m.medal} size={64} />
                    <b>{m.title}</b>
                    <div className="muted small">{m.author}</div>
                    <div className="muted small">{m.medalLabel} · {fmt(m.earnedAt)}</div>
                  </div>
                ))}
              </div>
            )}
          </section>
        </div>

        <div className="col">
          <section className="card bottle-card">
            <div className="card-head"><h3>Meet your Questling</h3><span className="eyebrow">{p.mood.toUpperCase()}</span></div>
            <div className="center"><Mascot mood={p.mood} size={190} /></div>
            <h3 className="deep">Growing right alongside you.</h3>
            <p className="small">Your little companion celebrates every step. Keep exploring to unlock new moods and gear.</p>
            <ProgressBar percent={(p.xpIntoLevel * 100) / p.xpPerLevel} />
            <div className="xp-line"><b className="purple small">{p.xpIntoLevel} / {p.xpPerLevel} XP</b><span className="muted small">Level {p.level}</span></div>
          </section>

          <section className="card">
            <h3>A week in chapters</h3>
            <div className="chart">
              {p.week.map((d, i) => (
                <div className="chart-col" key={i}>
                  <span className="chart-val small muted">{d.minutes}</span>
                  <div className="chart-track"><div className={`chart-bar ${d.today ? 'today' : ''}`} style={{ height: `${(d.minutes / maxMinutes) * 100}%` }} /></div>
                  <span className="muted small">{d.label}</span>
                </div>
              ))}
            </div>
            <div className="week-foot">
              <span className="muted small">{p.weekMinutes} minutes this week</span>
              {p.weekChangePercent != null && (
                <span className={`pill ${p.weekChangePercent >= 0 ? 'pill-green' : 'pill-lav'}`}>
                  {p.weekChangePercent >= 0 ? '+' : ''}{p.weekChangePercent}%
                </span>
              )}
            </div>
          </section>
        </div>
      </div>
    </>
  );
}
