import { useCallback, useEffect, useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { api, ApiError } from '../api';
import { useAuth } from '../auth';
import Icon from '../components/Icon';
import ItemIcon from '../components/ItemIcon';
import Mascot from '../components/Mascot';
import Modal from '../components/Modal';
import Field from '../components/Field';
import MedalIcon from '../components/MedalIcon';
import StreakDuels from '../components/StreakDuels';

export const ACTION_TEXT = {
  RESPOND: 'Answer challenge',
  PICK: 'Choose a book',
  PLAY: 'Play now',
  WAIT: 'View',
  DONE: 'View',
};

export const timeLeft = (iso) => {
  const ms = new Date(iso) - new Date();
  if (ms <= 0) return 'expired';
  const h = Math.floor(ms / 3600000);
  const m = Math.floor((ms % 3600000) / 60000);
  return h > 0 ? `${h}h ${m}m left` : `${m}m left`;
};

export function Stake({ xp, items }) {
  if (!xp && items.length === 0) return <span className="muted small">Friendly duel, no bet</span>;
  return (
    <span className="stake">
      {xp > 0 && <span className="pill pill-purple">{xp} XP</span>}
      {items.map((t, i) => <ItemIcon key={i} type={t} size={22} />)}
    </span>
  );
}

function DuelCard({ d, onOpen }) {
  const me = d.iAmChallenger ? d.challenger : d.opponent;
  const them = d.iAmChallenger ? d.opponent : d.challenger;
  const myXp = d.iAmChallenger ? d.challengerXp : d.opponentXp;
  const myItems = d.iAmChallenger ? d.challengerItems : d.opponentItems;
  const needsMe = d.open && ['RESPOND', 'PICK', 'PLAY'].includes(d.myAction);
  return (
    <section className="card">
      <div className="duel-head">
        <h3>{me.username} vs {them.username}</h3>
        {d.open
          ? <span className={`pill ${needsMe ? 'pill-coral' : 'pill-lav'}`}>{needsMe ? 'YOUR TURN' : d.statusLabel.toUpperCase()}</span>
          : <span className={`pill ${d.iWon ? 'pill-green' : 'pill-lav'}`}>{d.status === 'FINISHED' ? (d.iWon ? 'YOU WON' : 'YOU LOST') : d.statusLabel.toUpperCase()}</span>}
      </div>
      <div className="versus">
        <div className="side"><span className="avatar avatar-lg">{me.initials}</span><div><b>{me.username}</b><div className="muted small">You · Level {me.level}</div></div></div>
        <span className="vs">VS</span>
        <div className="side right"><span className="avatar avatar-lg alt">{them.initials}</span><div><b>{them.username}</b><div className="muted small">Level {them.level} · {them.levelTitle}</div></div></div>
      </div>
      <div className="duel-foot">
        <div className="muted small">Your bet: <Stake xp={myXp} items={myItems} />{d.open && <> · {timeLeft(d.deadline)}</>}</div>
        <button className={`btn ${needsMe ? 'btn-coral' : 'btn-secondary'} btn-sm`} onClick={() => onOpen(d.id)}>{ACTION_TEXT[d.myAction]}</button>
      </div>
    </section>
  );
}

export default function Arena() {
  const navigate = useNavigate();
  const { refresh } = useAuth();
  const [tab, setTab] = useState('mine');
  const [data, setData] = useState(null);
  const [rivals, setRivals] = useState(null);
  const [target, setTarget] = useState(null);

  const load = useCallback(() => api.get('/api/duels').then(setData), []);
  useEffect(() => { load(); refresh(); }, [load, refresh]);
  useEffect(() => { if (tab === 'rivals' && !rivals) api.get('/api/duels/rivals').then(setRivals); }, [tab, rivals]);

  if (!data) return <div className="muted">Loading…</div>;
  const open = (id) => navigate(`/arena/${id}`);
  const yourTurn = data.active.filter((d) => ['RESPOND', 'PICK', 'PLAY'].includes(d.myAction)).length;

  return (
    <>
      <div className="page-head">
        <div>
          <div className="eyebrow coral">A LITTLE FRIENDLY COMPETITION</div>
          <h1>The Duel Arena</h1>
          <p className="muted">Prove you really read it. Books are your deck, quizzes are your sword.</p>
        </div>
      </div>

      <section className="banner banner-coral">
        <div>
          <h2>A worthy rival. A better reading habit.</h2>
          <p>Pick 3 books you finished, bet some XP or items, and answer 5 questions about the book your rival chooses.</p>
        </div>
        <div className="score"><b>{data.won} / {data.played}</b><span className="eyebrow coral">DUELS WON</span></div>
        <Mascot mood="happy" size={130} />
      </section>

      <div className="tabs-row">
        <div className="tabs">
          <button className={tab === 'mine' ? 'active' : ''} onClick={() => setTab('mine')}>My duels</button>
          <button className={tab === 'rivals' ? 'active' : ''} onClick={() => setTab('rivals')}>Find a rival</button>
          <button className={tab === 'past' ? 'active' : ''} onClick={() => setTab('past')}>Past duels</button>
          <button className={tab === 'streak' ? 'active' : ''} onClick={() => setTab('streak')}>Streak duels</button>
        </div>
        {yourTurn > 0 && <span className="pill pill-coral">{yourTurn} waiting for you</span>}
      </div>

      <div className="grid">
        <div className="col">
          {tab === 'mine' && (data.active.length === 0
            ? <section className="card empty"><p>No active duels.</p><button className="btn btn-secondary" onClick={() => setTab('rivals')}>Find a rival</button></section>
            : data.active.map((d) => <DuelCard key={d.id} d={d} onOpen={open} />))}

          {tab === 'past' && (data.past.length === 0
            ? <section className="card empty"><p>Finished duels will show up here.</p></section>
            : data.past.map((d) => <DuelCard key={d.id} d={d} onOpen={open} />))}

          {tab === 'streak' && <StreakDuels onXpChanged={refresh} />}

          {tab === 'rivals' && (
            <section className="card">
              <div className="card-head"><h3>Readers at your level</h3></div>
              <div className="card-sub"><span className="muted small">Rivals within 3 levels of you.</span></div>
              {!rivals && <div className="muted">Looking for rivals…</div>}
              {rivals && rivals.length === 0 && <div className="empty"><p>No rivals at your level yet. Invite a friend to HabitQuest!</p></div>}
              {rivals && rivals.map((r) => (
                <div className="rival-row" key={r.id}>
                  <span className="avatar avatar-lg alt">{r.initials}</span>
                  <div className="grow"><b>{r.username}</b><div className="muted small">Level {r.level} · {r.levelTitle}</div></div>
                  <button className="btn btn-coral btn-sm" onClick={() => setTarget(r)}><Icon name="sword" />Challenge</button>
                </div>
              ))}
            </section>
          )}
        </div>

        <div className="col">
          <section className="card">
            <div className="card-head"><h3>How duels work</h3></div>
            <ol className="rules">
              <li>Pick up to <b>3 finished books</b> with a medal and place a bet.</li>
              <li>Your rival accepts, and chooses which of <b>your</b> books you answer about.</li>
              <li>You choose a book from <b>their</b> deck.</li>
              <li>Each player answers <b>5 questions, 20 seconds</b> each, within 24 hours.</li>
              <li>More correct answers wins. A tie is decided by speed.</li>
              <li>The winner takes both bets and may find an item.</li>
            </ol>
            <p className="muted small">If nobody plays in 24 hours, every bet goes back to its owner.</p>
          </section>
          <section className="card more-than-win">
            <h3>More than a win</h3>
            <div className="medal-row"><MedalIcon medal="GOLD" size={46} /><ItemIcon type="SWORD" /><ItemIcon type="ARMOR" /></div>
            <p className="muted small">Winners can find Armor or a Sword. <Link className="link" to="/inventory">See inventory →</Link></p>
          </section>
        </div>
      </div>

      {target && <ChallengeModal rival={target} onClose={() => setTarget(null)} onDone={(id) => { setTarget(null); refresh(); navigate(`/arena/${id}`); }} />}
    </>
  );
}

/** Deck (1 to 3 books), XP and items to bet. */
function ChallengeModal({ rival, onClose, onDone }) {
  const [opts, setOpts] = useState(null);
  const [deck, setDeck] = useState([]);
  const [xp, setXp] = useState(0);
  const [items, setItems] = useState([]);
  const [error, setError] = useState('');
  useEffect(() => { api.get('/api/duels/options').then(setOpts); }, []);

  const toggle = (list, setList, id, max) =>
    setList(list.includes(id) ? list.filter((x) => x !== id) : list.length < max ? [...list, id] : list);

  const send = async () => {
    try {
      const d = await api.post('/api/duels', { opponentId: rival.id, deckBookIds: deck, betXp: Number(xp) || 0, betItemIds: items });
      onDone(d.id);
    } catch (e) {
      setError(e instanceof ApiError ? e.message : 'Something went wrong.');
    }
  };

  return (
    <Modal title={`Challenge ${rival.username}`} subtitle="Your bet is locked as soon as you send the challenge." onClose={onClose}>
      {!opts ? <div className="muted">Loading…</div> : (
        <>
          <Field label={`Your deck (${deck.length}/${opts.maxDeck})`} hint="Only finished books with a medal can enter a deck.">
            {opts.books.length === 0
              ? <div className="muted small">You have no medal books with a duel quiz yet. Finish a book and break the bottle first.</div>
              : <div className="deck-grid">
                  {opts.books.map((b) => (
                    <button type="button" key={b.id} className={`deck-card ${deck.includes(b.id) ? 'selected' : ''}`}
                            onClick={() => toggle(deck, setDeck, b.id, opts.maxDeck)}>
                      <MedalIcon medal={b.medal} size={26} />
                      <span><b>{b.title}</b><span className="muted small block">{b.author}</span></span>
                    </button>
                  ))}
                </div>}
          </Field>
          <Field label="XP bet" hint={`You can stake up to ${opts.maxXpBet} XP (20% of your ${opts.xp} XP).`}>
            <input type="number" min="0" max={opts.maxXpBet} value={xp} onChange={(e) => setXp(e.target.value)} />
          </Field>
          <Field label={`Items to stake (${items.length}/${opts.maxItems})`} optional>
            {opts.items.length === 0
              ? <div className="muted small">You have no available items.</div>
              : <div className="deck-grid">
                  {opts.items.map((i) => (
                    <button type="button" key={i.id} className={`deck-card ${items.includes(i.id) ? 'selected' : ''}`}
                            onClick={() => toggle(items, setItems, i.id, opts.maxItems)}>
                      <ItemIcon type={i.type} size={28} /><b>{i.label}</b>
                    </button>
                  ))}
                </div>}
          </Field>
          {error && <div className="error">{error}</div>}
          <div className="form-actions">
            <button className="btn btn-quiet" onClick={onClose}>Cancel</button>
            <button className="btn btn-coral" disabled={deck.length === 0} onClick={send}>Send challenge</button>
          </div>
        </>
      )}
    </Modal>
  );
}
