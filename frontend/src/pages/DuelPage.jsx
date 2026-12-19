import { useCallback, useEffect, useState } from 'react';
import { Link, useNavigate, useParams } from 'react-router-dom';
import { api, ApiError } from '../api';
import { useAuth } from '../auth';
import { useToast } from '../toast';
import ItemIcon from '../components/ItemIcon';
import Mascot from '../components/Mascot';
import MedalIcon from '../components/MedalIcon';
import Field from '../components/Field';
import ShareButton from '../components/ShareButton';
import { Stake, timeLeft } from './Arena';

const secs = (ms) => (ms / 1000).toFixed(1) + ' s';

function Deck({ title, books, mark }) {
  return (
    <div>
      <div className="eyebrow grey">{title}</div>
      <div className="deck-grid">
        {books.length === 0 && <span className="muted small">Not chosen yet</span>}
        {books.map((b) => (
          <div key={b.id} className={`deck-card static ${mark === b.id ? 'marked' : ''}`}>
            <MedalIcon medal={b.medal} size={26} />
            <span><b>{b.title}</b><span className="muted small block">{b.author}</span></span>
          </div>
        ))}
      </div>
    </div>
  );
}

/** One duel: what has been decided, and what this player has to do next. */
export default function DuelPage() {
  const { id } = useParams();
  const navigate = useNavigate();
  const { refresh } = useAuth();
  const toast = useToast();
  const [d, setD] = useState(null);
  const [problem, setProblem] = useState('');

  const load = useCallback(() => api.get(`/api/duels/${id}`).then(setD).catch((e) => setProblem(e.message)), [id]);
  useEffect(() => { load(); }, [load]);

  if (problem) {
    return (
      <section className="banner narrow-banner">
        <div><h2>Duel not found.</h2><p>{problem}</p><Link className="btn btn-primary" to="/arena">Back to the arena</Link></div>
        <Mascot mood="sleepy" />
      </section>
    );
  }
  if (!d) return <div className="muted">Loading…</div>;

  const me = d.iAmChallenger ? d.challenger : d.opponent;
  const them = d.iAmChallenger ? d.opponent : d.challenger;
  const update = (nd) => { setD(nd); refresh(); };

  return (
    <>
      <div className="page-head">
        <div>
          <Link className="link" to="/arena">← Back to the arena</Link>
          <h1>{me.username} vs {them.username}</h1>
          <p className="muted">{d.statusLabel}{d.open && ` · ${timeLeft(d.deadline)}`}</p>
        </div>
      </div>

      <div className="grid">
        <div className="col">
          <section className="card">
            <div className="versus">
              <div className="side"><span className="avatar avatar-lg">{me.initials}</span><div><b>{me.username}</b><div className="muted small">You · Level {me.level}</div></div></div>
              <span className="vs">VS</span>
              <div className="side right"><span className="avatar avatar-lg alt">{them.initials}</span><div><b>{them.username}</b><div className="muted small">Level {them.level} · {them.levelTitle}</div></div></div>
            </div>
            <div className="bets">
              <div><div className="eyebrow grey">{d.iAmChallenger ? 'Your bet' : `${d.challenger.username}'s bet`}</div><Stake xp={d.challengerXp} items={d.challengerItems} /></div>
              <div><div className="eyebrow grey">{d.iAmChallenger ? `${d.opponent.username}'s bet` : 'Your bet'}</div>
                {d.status === 'INVITED' ? <span className="muted small">Equal bet when accepted</span> : <Stake xp={d.opponentXp} items={d.opponentItems} />}</div>
            </div>
          </section>

          <section className="card decks">
            <Deck title={`${d.challenger.username}'s deck`} books={d.challengerDeck} mark={d.iAmChallenger ? d.bookForMe?.id : d.bookForThem?.id} />
            {d.opponentDeck.length > 0 && <Deck title={`${d.opponent.username}'s deck`} books={d.opponentDeck} mark={d.iAmChallenger ? d.bookForThem?.id : d.bookForMe?.id} />}
            {(d.bookForMe || d.bookForThem) && <p className="muted small">Highlighted books are the ones each player is quizzed about.</p>}
          </section>
        </div>

        <div className="col">
          {d.myAction === 'RESPOND' && <RespondPanel d={d} onDone={update} onDeclined={() => { refresh(); toast.success('Challenge declined. Bets returned.'); navigate('/arena'); }} />}
          {d.myAction === 'PICK' && <PickPanel d={d} onDone={update} />}
          {d.myAction === 'PLAY' && (
            <section className="card center">
              <Mascot mood="happy" size={120} />
              <div className="eyebrow coral">YOUR TURN</div>
              <h3>You answer about “{d.bookForMe?.title}”</h3>
              <p className="muted">5 questions, 20 seconds each. You can play once, so make it count.</p>
              <button className="btn btn-coral" onClick={() => navigate(`/arena/${d.id}/play`)}>Start duel</button>
              <p className="muted small">{timeLeft(d.deadline)}</p>
            </section>
          )}
          {d.myAction === 'WAIT' && (
            <section className="card center">
              <Mascot mood="sleepy" size={110} />
              <h3>Waiting for {them.username}</h3>
              <p className="muted">
                {d.status === 'INVITED' && 'They have 24 hours to accept. If they do not, your bet comes back.'}
                {d.status === 'PICKING' && `${them.username} accepted the challenge. Now they choose the book you will be quizzed on.`}
                {d.status === 'ACTIVE' && (d.iPlayed ? 'You played. The result appears when your rival finishes.' : '')}
              </p>
              <p className="muted small">{timeLeft(d.deadline)}</p>
            </section>
          )}
          {d.myAction === 'DONE' && <ResultPanel d={d} them={them} />}
        </div>
      </div>
    </>
  );
}

function RespondPanel({ d, onDone, onDeclined }) {
  const [opts, setOpts] = useState(null);
  const [deck, setDeck] = useState([]);
  const [items, setItems] = useState([]);
  const [pick, setPick] = useState(null);
  const [error, setError] = useState('');
  useEffect(() => { api.get('/api/duels/options').then(setOpts); }, []);
  const need = d.challengerItems.length;

  const toggle = (list, setList, v, max) => setList(list.includes(v) ? list.filter((x) => x !== v) : list.length < max ? [...list, v] : list);
  const call = async (body) => {
    try {
      return await api.post(`/api/duels/${d.id}/respond`, body);
    } catch (e) {
      setError(e instanceof ApiError ? e.message : 'Something went wrong.');
      return null;
    }
  };

  return (
    <section className="card">
      <div className="eyebrow coral">YOU WERE CHALLENGED</div>
      <h3>Accept the duel?</h3>
      <p className="muted small">Match the bet ({d.challengerXp} XP{need > 0 ? ` and ${need} item${need > 1 ? 's' : ''}` : ''}), build your deck and choose which of their books they answer about.</p>
      {!opts ? <div className="muted">Loading…</div> : (
        <>
          <Field label={`Your deck (${deck.length}/${opts.maxDeck})`}>
            {opts.books.length === 0
              ? <div className="muted small">You have no medal books with a duel quiz yet, so you can only decline.</div>
              : <div className="deck-grid one">
                  {opts.books.map((b) => (
                    <button type="button" key={b.id} className={`deck-card ${deck.includes(b.id) ? 'selected' : ''}`} onClick={() => toggle(deck, setDeck, b.id, opts.maxDeck)}>
                      <MedalIcon medal={b.medal} size={24} /><b>{b.title}</b>
                    </button>
                  ))}
                </div>}
          </Field>
          <Field label="Book they must answer about" hint="Pick from their deck.">
            <div className="deck-grid one">
              {d.challengerDeck.map((b) => (
                <button type="button" key={b.id} className={`deck-card ${pick === b.id ? 'selected' : ''}`} onClick={() => setPick(b.id)}><b>{b.title}</b></button>
              ))}
            </div>
          </Field>
          {need > 0 && (
            <Field label={`Items to stake (${items.length}/${need})`}>
              <div className="deck-grid one">
                {opts.items.map((i) => (
                  <button type="button" key={i.id} className={`deck-card ${items.includes(i.id) ? 'selected' : ''}`} onClick={() => toggle(items, setItems, i.id, need)}>
                    <ItemIcon type={i.type} size={26} /><b>{i.label}</b>
                  </button>
                ))}
                {opts.items.length === 0 && <span className="muted small">You have no available items.</span>}
              </div>
            </Field>
          )}
          {error && <div className="error">{error}</div>}
          <div className="form-actions">
            <button className="btn btn-danger" onClick={async () => { if (await call({ accept: false })) onDeclined(); }}>Decline</button>
            <button className="btn btn-coral" disabled={deck.length === 0 || !pick || items.length !== need}
                    onClick={async () => { const r = await call({ accept: true, deckBookIds: deck, pickBookId: pick, betItemIds: items }); if (r) onDone(r); }}>Accept</button>
          </div>
        </>
      )}
    </section>
  );
}

function PickPanel({ d, onDone }) {
  const [pick, setPick] = useState(null);
  const [error, setError] = useState('');
  const send = async () => {
    try { onDone(await api.post(`/api/duels/${d.id}/pick`, { bookId: pick })); }
    catch (e) { setError(e instanceof ApiError ? e.message : 'Something went wrong.'); }
  };
  return (
    <section className="card">
      <div className="eyebrow coral">{d.opponent.username.toUpperCase()} ACCEPTED</div>
      <h3>Choose their book</h3>
      <p className="muted small">{d.opponent.username} will answer 5 questions about the book you choose from their deck. They chose “{d.bookForMe?.title}” for you.</p>
      <div className="deck-grid one">
        {d.opponentDeck.map((b) => (
          <button type="button" key={b.id} className={`deck-card ${pick === b.id ? 'selected' : ''}`} onClick={() => setPick(b.id)}>
            <MedalIcon medal={b.medal} size={24} /><span><b>{b.title}</b><span className="muted small block">{b.author}</span></span>
          </button>
        ))}
      </div>
      {error && <div className="error">{error}</div>}
      <div className="form-actions"><button className="btn btn-coral" disabled={!pick} onClick={send}>Start the duel</button></div>
    </section>
  );
}

export function ResultPanel({ d, them }) {
  const showScore = d.status === 'FINISHED' || d.status === 'DRAW';
  return (
    <section className="card center">
      {d.status === 'FINISHED' && d.iWon && <Mascot mood="celebrating" size={130} />}
      {!(d.status === 'FINISHED' && d.iWon) && <Mascot mood="sleepy" size={110} />}
      <div className="eyebrow coral">{d.status === 'FINISHED' ? (d.iWon ? 'VICTORY' : 'NOT THIS TIME') : d.statusLabel.toUpperCase()}</div>
      <h2>
        {d.status === 'FINISHED' && (d.iWon ? 'You won the duel!' : `${them.username} won`)}
        {d.status === 'DRAW' && 'A perfect draw'}
        {d.status === 'DECLINED' && 'Challenge declined'}
        {d.status === 'CANCELLED' && 'Nobody played in time'}
      </h2>
      {showScore && (
        <div className="score-row">
          <div><b>{d.myCorrect} / 5</b><div className="muted small">You · {secs(d.myMillis)}</div></div>
          <div><b>{d.theirCorrect} / 5</b><div className="muted small">{them.username} · {secs(d.theirMillis)}</div></div>
        </div>
      )}
      {d.status === 'FINISHED' && (
        <p className="muted">{d.iWon ? 'You take both bets.' : 'Your bet went to the winner.'}</p>
      )}
      {d.status !== 'FINISHED' && <p className="muted">Every bet went back to its owner.</p>}
      {d.droppedItem && d.iWon && (
        <div className="drop"><ItemIcon type={d.droppedItem} size={40} /><b>You found {d.droppedItem === 'ARMOR' ? 'an Armor' : 'a Sword'}!</b></div>
      )}
      <div className="btn-row center-row">
        {d.status === 'FINISHED' && d.iWon && (
          <ShareButton kind="DUEL" refId={d.id} title={`Your win against ${them.username}`} />
        )}
        <Link className="btn btn-secondary" to="/arena">Back to the arena</Link>
      </div>
    </section>
  );
}
