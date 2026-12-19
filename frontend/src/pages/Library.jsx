import { useCallback, useEffect, useState } from 'react';
import { Link, useSearchParams } from 'react-router-dom';
import { api, ApiError } from '../api';
import { useAuth } from '../auth';
import { useToast } from '../toast';
import Icon from '../components/Icon';
import Bottle from '../components/Bottle';
import BookCover from '../components/BookCover';
import MedalIcon from '../components/MedalIcon';
import ProgressBar from '../components/ProgressBar';
import Modal from '../components/Modal';
import Field from '../components/Field';
import LogReadingModal from '../components/LogReadingModal';

const TABS = [
  ['all', 'All books', 'countAll'],
  ['reading', 'Reading', 'countReading'],
  ['want', 'Want to read', 'countWanted'],
  ['finished', 'Finished', 'countFinished'],
];

const fmt = (iso, opts) => (iso ? new Date(iso + 'T00:00:00').toLocaleDateString('en-US', opts) : '');

export default function Library() {
  const { refresh } = useAuth();
  const toast = useToast();
  const [params, setParams] = useSearchParams();
  const status = params.get('status') || 'all';
  const q = params.get('q') || '';
  const page = Number(params.get('page') || 1);

  const [lib, setLib] = useState(null);
  const [search, setSearch] = useState(q);
  const [adding, setAdding] = useState(false);
  const [logging, setLogging] = useState(null);

  const load = useCallback(() => {
    const qs = new URLSearchParams({ status, page });
    if (q) qs.set('q', q);
    return api.get(`/api/library?${qs}`).then(setLib);
  }, [status, q, page]);

  useEffect(() => { load(); }, [load]);

  const go = (changes) => {
    const next = new URLSearchParams(params);
    Object.entries(changes).forEach(([k, v]) => (v ? next.set(k, v) : next.delete(k)));
    setParams(next);
  };

  const startReading = async (id) => { await api.post(`/api/library/${id}/start`); load(); };
  const remove = async (b) => {
    if (!window.confirm(`Remove "${b.title}" from your shelf?`)) return;
    await api.del(`/api/library/${b.id}`);
    load();
  };

  if (!lib) return <div className="muted">Loading…</div>;
  const cur = lib.summary.currentBook;

  return (
    <>
      <div className="page-head">
        <div>
          <div className="eyebrow">ONE PAGE AT A TIME</div>
          <h1>Your reading world</h1>
          <p className="muted">Build a shelf of ideas. Turn a few pages into a daily adventure.</p>
        </div>
        <button className="btn btn-primary" onClick={() => setAdding(true)}><Icon name="plus" />Add a book</button>
      </div>

      <div className="lib-top">
        <section className="card current">
          {cur ? (
            <>
              <div className="current-head">
                <span className="pill pill-purple">CURRENTLY READING</span>
                {cur.startedAt && <span className="muted small">Started {fmt(cur.startedAt, { month: 'long', day: 'numeric' })}</span>}
              </div>
              <div className="current-body">
                <BookCover book={cur} />
                <div className="current-info">
                  <h2>{cur.title}</h2>
                  <div className="muted">{cur.author}{cur.genre && ` · ${cur.genre}`}</div>
                  <div className="xp-line">
                    <b className="purple">{cur.currentPage} / {cur.totalPages} pages</b>
                    <span className="muted small">{cur.progressPercent}%</span>
                  </div>
                  <ProgressBar percent={cur.progressPercent} />
                  <div className="btn-row">
                    <button className="btn btn-primary" onClick={() => setLogging(cur)}><Icon name="plus" />Log reading</button>
                  </div>
                </div>
              </div>
            </>
          ) : (
            <div className="empty">
              <p>You are not reading anything right now.</p>
              <button className="btn btn-secondary" onClick={() => setAdding(true)}>Add a book to start</button>
            </div>
          )}
        </section>

        <section className="card bottle-card">
          <div className="card-head"><h3>Your daily bottle</h3><span className="eyebrow">+30 XP</span></div>
          <div className="bottle-row">
            <Bottle percent={lib.summary.bottlePercent} />
            <div>
              <div className="big-num">{lib.summary.minutesToday} / {lib.summary.goal}</div>
              <div className="muted small">minutes read today</div>
              <ProgressBar percent={lib.summary.bottlePercent} thin />
            </div>
          </div>
          <p className="small">
            {lib.summary.minutesLeft > 0
              ? `Every minute adds a little magic. Read for ${lib.summary.minutesLeft} more minutes to fill today's bottle.`
              : 'Bottle full! Great job today.'}
          </p>
          <div className="eyebrow">Resets at midnight</div>
        </section>
      </div>

      <div className="tabs-row">
        <div className="tabs">
          {TABS.map(([key, label, count]) => (
            <button key={key} className={status === key ? 'active' : ''} onClick={() => go({ status: key === 'all' ? '' : key, page: '' })}>
              {label} · {lib[count]}
            </button>
          ))}
        </div>
        <form className="search" onSubmit={(e) => { e.preventDefault(); go({ q: search.trim(), page: '' }); }}>
          <Icon name="search" />
          <input type="text" value={search} onChange={(e) => setSearch(e.target.value)} placeholder="Search your books" />
        </form>
      </div>

      {lib.cards.length === 0 && (
        <div className="empty card">
          <p>No books here yet.</p>
          <button className="btn btn-secondary" onClick={() => setAdding(true)}>Add a book</button>
        </div>
      )}

      <div className="book-grid">
        {lib.cards.map((b) => (
          <article className="card book-card" key={b.id}>
            <div className="book-art">
              <BookCover book={b} />
              {b.medal && <span className="book-medal"><MedalIcon medal={b.medal} size={44} /></span>}
            </div>
            <div className="book-meta">
              <span className={`pill ${b.status === 'FINISHED' ? 'pill-green' : b.status === 'READING' ? 'pill-purple' : 'pill-lav'}`}>{b.statusLabel}</span>
              <button className="linkbtn" onClick={() => remove(b)} title="Remove from shelf">Remove</button>
            </div>
            <h3>{b.title}</h3>
            <div className="muted">{b.author}</div>
            <ProgressBar percent={b.progressPercent} green={b.status === 'FINISHED'} />
            {b.status === 'READING' && <div className="muted small">{b.currentPage} / {b.totalPages} pages</div>}
            {b.status === 'WANT_TO_READ' && <div className="muted small">{b.totalPages} pages · Ready when you are</div>}
            {b.status === 'FINISHED' && (
              <div className="muted small">
                Finished {fmt(b.finishedAt, { month: 'short', day: 'numeric' })}{b.xpAwarded > 0 && ` · +${b.xpAwarded} XP`}
              </div>
            )}
            <div className="btn-row">
              {b.status === 'READING' && <button className="btn btn-secondary btn-sm" onClick={() => setLogging(b)}>Log reading</button>}
              {b.status === 'WANT_TO_READ' && <button className="btn btn-secondary btn-sm" onClick={() => startReading(b.id)}>Start reading</button>}
              {b.quizAvailable && (
                <Link className="btn btn-primary btn-sm" to={`/library/${b.id}/quiz`}>Break the bottle</Link>
              )}
              {b.medal && <span className={`pill pill-medal pill-${b.medal.toLowerCase()}`}>{b.medalLabel} medal</span>}
            </div>
          </article>
        ))}
      </div>

      {lib.totalItems > 0 && (
        <div className="pager">
          <span className="muted small">Showing {lib.from}–{lib.to} of {lib.totalItems} books on your shelf</span>
          <div className="pager-btns">
            {lib.page > 1 && <button className="btn btn-secondary btn-sm" onClick={() => go({ page: lib.page - 1 })}>Previous</button>}
            <span className="pill pill-purple">Page {lib.page} of {lib.totalPages}</span>
            {lib.page < lib.totalPages && <button className="btn btn-secondary btn-sm" onClick={() => go({ page: lib.page + 1 })}>Next</button>}
          </div>
        </div>
      )}

      <section className="card year">
        <span className="year-ico"><Icon name="book" /></span>
        <div>
          <h3>A year of good stories</h3>
          <div className="muted small">{lib.yearFinished} of {lib.yearGoal} books finished in {lib.year}. One chapter closer.</div>
        </div>
        <div className="year-bar"><ProgressBar percent={lib.yearPercent} /></div>
        <Link className="btn btn-secondary btn-sm" to="/profile"><Icon name="arrow" />See your profile</Link>
      </section>

      {adding && (
        <AddBookModal onClose={() => setAdding(false)}
                      onSaved={(title) => { setAdding(false); toast.success(`Added "${title}" to your shelf.`); load(); }} />
      )}
      {logging && (
        <LogReadingModal book={logging} onClose={() => setLogging(null)}
                         onSaved={() => { setLogging(null); load(); refresh(); }} />
      )}
    </>
  );
}

function AddBookModal({ onClose, onSaved }) {
  const [form, setForm] = useState({ title: '', author: '', genre: '', totalPages: '', status: 'READING' });
  const [errors, setErrors] = useState({});
  const set = (k) => (e) => setForm({ ...form, [k]: e.target.value });

  const save = async (e) => {
    e.preventDefault();
    try {
      await api.post('/api/library', { ...form, totalPages: form.totalPages === '' ? null : Number(form.totalPages) });
      onSaved(form.title.trim());
    } catch (err) {
      setErrors(err instanceof ApiError && Object.keys(err.errors).length ? err.errors : { title: err.message });
    }
  };

  return (
    <Modal title="Add a book" subtitle="Tell us what you are reading, or what you want to read next." onClose={onClose}>
      <form onSubmit={save}>
        <Field label="Title" error={errors.title}><input type="text" value={form.title} onChange={set('title')} placeholder="Atomic Habits" autoFocus /></Field>
        <Field label="Author" error={errors.author}><input type="text" value={form.author} onChange={set('author')} placeholder="James Clear" /></Field>
        <Field label="Genre" optional error={errors.genre}><input type="text" value={form.genre} onChange={set('genre')} placeholder="Personal growth" /></Field>
        <Field label="Number of pages" error={errors.totalPages}><input type="number" min="1" max="5000" value={form.totalPages} onChange={set('totalPages')} /></Field>
        <Field label="Where does it go?">
          <div className="day-picker">
            {[['READING', 'Reading now'], ['WANT_TO_READ', 'Want to read'], ['FINISHED', 'Already finished']].map(([v, label]) => (
              <button type="button" key={v} className={`day-option ${form.status === v ? 'selected' : ''}`}
                      onClick={() => setForm({ ...form, status: v })}>{label}</button>
            ))}
          </div>
        </Field>
        <div className="form-actions">
          <button type="button" className="btn btn-quiet" onClick={onClose}>Cancel</button>
          <button type="submit" className="btn btn-primary">Add to shelf</button>
        </div>
      </form>
    </Modal>
  );
}
