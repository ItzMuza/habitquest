import { useCallback, useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { api, ApiError } from '../api';
import { useAuth } from '../auth';
import { useToast } from '../toast';
import Icon from '../components/Icon';
import Modal from '../components/Modal';
import Field from '../components/Field';
import Mascot from '../components/Mascot';
import ItemIcon from '../components/ItemIcon';
import { timeAgo } from './Feed';

const ICONS = ['star', 'flame', 'book', 'medal', 'award', 'heart', 'sun', 'moon', 'dumbbell', 'droplet', 'pen', 'compass', 'clock'];
const DROP_LABELS = {
  BOTTLE_GOLD: 'Gold medal bottle',
  BOTTLE_SILVER: 'Silver medal bottle',
  BOTTLE_BRONZE: 'Bronze medal bottle',
  DUEL_WIN: 'Duel win',
};

const errorText = (e) => (e instanceof ApiError ? e.message : 'Something went wrong.');
const fieldErrors = (e) => (e instanceof ApiError ? e.errors || {} : {});

/** Admin panel: overview, books and quiz questions, achievements, items and drop chances, players, post moderation. */
export default function Admin() {
  const { user } = useAuth();
  const [tab, setTab] = useState('overview');

  if (user.role !== 'ADMIN') {
    return (
      <section className="banner narrow-banner">
        <div>
          <div className="eyebrow">ADMIN ONLY</div>
          <h2>This room is for admins.</h2>
          <p>Ask an admin for access. To make an admin, set role = 'ADMIN' for a user in the users table.</p>
          <Link className="btn btn-primary" to="/dashboard">Back to dashboard</Link>
        </div>
        <Mascot mood="sleepy" />
      </section>
    );
  }

  const tabs = [
    ['overview', 'Overview'], ['books', 'Books & quizzes'], ['achievements', 'Achievements'],
    ['items', 'Items & drops'], ['users', 'Players'], ['posts', 'Moderation'],
  ];
  return (
    <>
      <div className="page-head">
        <div>
          <div className="eyebrow">ADMIN PANEL</div>
          <h1>Keep the quest running</h1>
          <p className="muted">Manage books, quiz questions, achievements, items and the community.</p>
        </div>
      </div>
      <div className="tabs-row">
        <div className="tabs">
          {tabs.map(([k, label]) => (
            <button key={k} className={tab === k ? 'active' : ''} onClick={() => setTab(k)}>{label}</button>
          ))}
        </div>
      </div>
      {tab === 'overview' && <Overview />}
      {tab === 'books' && <Books />}
      {tab === 'achievements' && <Achievements />}
      {tab === 'items' && <Items />}
      {tab === 'users' && <Users />}
      {tab === 'posts' && <Moderation />}
    </>
  );
}

// ---------- Overview ----------

function Overview() {
  const [o, setO] = useState(null);
  useEffect(() => { api.get('/api/admin/overview').then(setO); }, []);
  if (!o) return <div className="muted">Loading…</div>;
  const cards = [
    ['Players', o.users, 'user'], ['Books', o.books, 'book'], ['Quiz questions', o.questions, 'pen'],
    ['Achievements', o.achievements, 'award'], ['Posts', o.posts, 'message'], ['Duels', o.duels, 'sword'],
  ];
  return (
    <div className="stats admin-stats">
      {cards.map(([label, n, icon]) => (
        <section className="card stat" key={label}>
          <div className="muted">{label}<Icon name={icon} /></div>
          <div className="stat-num">{n}</div>
        </section>
      ))}
    </div>
  );
}

// ---------- Books and quiz questions ----------

function Books() {
  const toast = useToast();
  const [books, setBooks] = useState(null);
  const [edit, setEdit] = useState(null); // {} = new, book = edit
  const [pool, setPool] = useState(null); // book whose questions are open
  const load = useCallback(() => api.get('/api/admin/books').then(setBooks), []);
  useEffect(() => { load(); }, [load]);

  const remove = async (b) => {
    if (!window.confirm(`Delete “${b.title}” and its questions?`)) return;
    try {
      await api.del(`/api/admin/books/${b.id}`);
      toast.success('Book deleted');
      load();
    } catch (e) {
      toast.success(errorText(e));
    }
  };

  return (
    <section className="card">
      <div className="card-head">
        <h3>Book catalog</h3>
        <button className="btn btn-primary btn-sm" onClick={() => setEdit({})}><Icon name="plus" />Add book</button>
      </div>
      <p className="muted small">A duel and a quiz need at least 5 questions per book.</p>
      {!books ? <div className="muted">Loading…</div> : (
        <div className="table-wrap">
          <table className="table">
            <thead><tr><th>Book</th><th>Genre</th><th>Pages</th><th>Questions</th><th /></tr></thead>
            <tbody>
              {books.map((b) => (
                <tr key={b.id}>
                  <td><span className="swatch" style={{ background: b.coverColor }} /><b>{b.title}</b><div className="muted small">{b.author}</div></td>
                  <td>{b.genre || '–'}</td>
                  <td>{b.totalPages}</td>
                  <td><span className={`pill ${b.questions >= 5 ? 'pill-green' : 'pill-coral'}`}>{b.questions}</span></td>
                  <td className="row-actions">
                    <button className="btn btn-secondary btn-sm" onClick={() => setPool(b)}>Questions</button>
                    <button className="icon-btn" title="Edit" onClick={() => setEdit(b)}><Icon name="pen" /></button>
                    <button className="icon-btn" title="Delete" onClick={() => remove(b)}><Icon name="trash" /></button>
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}
      {edit && <BookModal book={edit} onClose={() => setEdit(null)} onSaved={() => { setEdit(null); load(); }} />}
      {pool && <QuestionsModal book={pool} onClose={() => { setPool(null); load(); }} />}
    </section>
  );
}

function BookModal({ book, onClose, onSaved }) {
  const isNew = !book.id;
  const [f, setF] = useState({
    title: book.title || '', author: book.author || '', genre: book.genre || '',
    totalPages: book.totalPages || 300, coverColor: book.coverColor || '#2e2680',
  });
  const [errors, setErrors] = useState({});
  const [message, setMessage] = useState('');
  const set = (k) => (e) => setF({ ...f, [k]: e.target.value });

  const save = async () => {
    setErrors({});
    setMessage('');
    const body = { ...f, totalPages: Number(f.totalPages) || 0 };
    try {
      if (isNew) await api.post('/api/admin/books', body);
      else await api.put(`/api/admin/books/${book.id}`, body);
      onSaved();
    } catch (e) {
      setErrors(fieldErrors(e));
      setMessage(errorText(e));
    }
  };

  return (
    <Modal title={isNew ? 'Add a book' : 'Edit book'} onClose={onClose}>
      <Field label="Title" error={errors.title}><input type="text" value={f.title} onChange={set('title')} /></Field>
      <Field label="Author" error={errors.author}><input type="text" value={f.author} onChange={set('author')} /></Field>
      <Field label="Genre" optional error={errors.genre}><input type="text" value={f.genre} onChange={set('genre')} /></Field>
      <Field label="Pages" error={errors.totalPages}><input type="number" min="1" value={f.totalPages} onChange={set('totalPages')} /></Field>
      <Field label="Cover color" error={errors.coverColor}><input type="color" value={f.coverColor} onChange={set('coverColor')} /></Field>
      {message && !Object.keys(errors).length && <div className="error">{message}</div>}
      <div className="form-actions">
        <button className="btn btn-quiet" onClick={onClose}>Cancel</button>
        <button className="btn btn-primary" onClick={save}>Save</button>
      </div>
    </Modal>
  );
}

function QuestionsModal({ book, onClose }) {
  const [list, setList] = useState(null);
  const [text, setText] = useState('');
  const [options, setOptions] = useState(['', '', '']);
  const [correct, setCorrect] = useState(0);
  const [error, setError] = useState('');
  const load = useCallback(() => api.get(`/api/admin/books/${book.id}/pool`).then(setList), [book.id]);
  useEffect(() => { load(); }, [load]);

  const add = async () => {
    setError('');
    try {
      await api.post(`/api/admin/books/${book.id}/questions`, { text, options, correctIndex: correct });
      setText('');
      setOptions(['', '', '']);
      setCorrect(0);
      load();
    } catch (e) {
      setError(errorText(e));
    }
  };
  const remove = async (id) => { await api.del(`/api/admin/questions/${id}`); load(); };

  return (
    <Modal title={`Questions: ${book.title}`} subtitle={list ? `${list.length} in the pool` : ''} onClose={onClose}>
      <div className="q-list">
        {list && list.length === 0 && <div className="muted small">No questions yet.</div>}
        {list && list.map((q) => (
          <div className="q-item" key={q.id}>
            <div className="grow">
              <b>{q.text}</b>
              <ul className="q-options">
                {q.options.map((o, i) => <li key={i} className={i === q.correctIndex ? 'right' : ''}>{o}</li>)}
              </ul>
            </div>
            <button className="icon-btn" title="Delete question" onClick={() => remove(q.id)}><Icon name="trash" /></button>
          </div>
        ))}
      </div>
      <h3 className="mt">Add a question</h3>
      <Field label="Question"><input type="text" maxLength={300} value={text} onChange={(e) => setText(e.target.value)} /></Field>
      <Field label="Answers" hint="Choose the right one with the circle. Leave extra answers empty.">
        {options.map((o, i) => (
          <div className="opt-row" key={i}>
            <input type="radio" name="correct" checked={correct === i} onChange={() => setCorrect(i)} />
            <input type="text" maxLength={200} placeholder={`Answer ${i + 1}`} value={o}
                   onChange={(e) => setOptions(options.map((x, j) => (j === i ? e.target.value : x)))} />
          </div>
        ))}
        {options.length < 4 && <button type="button" className="btn btn-quiet btn-sm" onClick={() => setOptions([...options, ''])}>+ Add answer</button>}
      </Field>
      {error && <div className="error">{error}</div>}
      <div className="form-actions">
        <button className="btn btn-quiet" onClick={onClose}>Close</button>
        <button className="btn btn-primary" disabled={!text.trim()} onClick={add}>Add question</button>
      </div>
    </Modal>
  );
}

// ---------- Achievements ----------

function Achievements() {
  const toast = useToast();
  const [list, setList] = useState(null);
  const [edit, setEdit] = useState(null);
  const load = useCallback(() => api.get('/api/admin/achievements').then(setList), []);
  useEffect(() => { load(); }, [load]);

  const remove = async (a) => {
    if (!window.confirm(`Delete “${a.title}”? Players lose it too.`)) return;
    await api.del(`/api/admin/achievements/${a.id}`);
    toast.success('Achievement deleted');
    load();
  };

  return (
    <section className="card">
      <div className="card-head">
        <h3>Achievements</h3>
        <button className="btn btn-primary btn-sm" onClick={() => setEdit({})}><Icon name="plus" />Add achievement</button>
      </div>
      {!list ? <div className="muted">Loading…</div> : (
        <div className="table-wrap">
          <table className="table">
            <thead><tr><th>Achievement</th><th>Counts</th><th>Goal</th><th>Bonus</th><th /></tr></thead>
            <tbody>
              {list.map((a) => (
                <tr key={a.id}>
                  <td><span className="ach-ico mini"><Icon name={a.icon} /></span> <b>{a.title}</b><div className="muted small">{a.description}</div></td>
                  <td className="small">{a.type.replaceAll('_', ' ').toLowerCase()}</td>
                  <td>{a.threshold}</td>
                  <td>+{a.rewardXp} XP</td>
                  <td className="row-actions">
                    <button className="icon-btn" title="Edit" onClick={() => setEdit(a)}><Icon name="pen" /></button>
                    <button className="icon-btn" title="Delete" onClick={() => remove(a)}><Icon name="trash" /></button>
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}
      {edit && <AchievementModal a={edit} onClose={() => setEdit(null)} onSaved={() => { setEdit(null); load(); }} />}
    </section>
  );
}

function AchievementModal({ a, onClose, onSaved }) {
  const isNew = !a.id;
  const [types, setTypes] = useState([]);
  const [f, setF] = useState({
    code: a.code || '', title: a.title || '', description: a.description || '', icon: a.icon || 'star',
    type: a.type || 'HABITS_COMPLETED', threshold: a.threshold || 1, rewardXp: a.rewardXp ?? 0,
  });
  const [errors, setErrors] = useState({});
  const [message, setMessage] = useState('');
  useEffect(() => { api.get('/api/admin/achievement-types').then(setTypes); }, []);
  const set = (k) => (e) => setF({ ...f, [k]: e.target.value });

  const save = async () => {
    setErrors({});
    setMessage('');
    const body = { ...f, code: f.code.trim().toUpperCase(), threshold: Number(f.threshold) || 0, rewardXp: Number(f.rewardXp) || 0 };
    try {
      if (isNew) await api.post('/api/admin/achievements', body);
      else await api.put(`/api/admin/achievements/${a.id}`, body);
      onSaved();
    } catch (e) {
      setErrors(fieldErrors(e));
      setMessage(errorText(e));
    }
  };

  return (
    <Modal title={isNew ? 'Add an achievement' : 'Edit achievement'} onClose={onClose}>
      <Field label="Code" hint="Capital letters, digits and _. For example STREAK_30." error={errors.code}>
        <input type="text" value={f.code} onChange={set('code')} />
      </Field>
      <Field label="Title" error={errors.title}><input type="text" value={f.title} onChange={set('title')} /></Field>
      <Field label="Description" error={errors.description}><input type="text" value={f.description} onChange={set('description')} /></Field>
      <Field label="Icon">
        <div className="icon-picker">
          {ICONS.map((i) => (
            <button type="button" key={i} className={`icon-option ${f.icon === i ? 'selected' : ''}`} onClick={() => setF({ ...f, icon: i })}><Icon name={i} /></button>
          ))}
        </div>
      </Field>
      <Field label="What it counts" error={errors.type}>
        <select value={f.type} onChange={set('type')}>
          {types.map((t) => <option key={t} value={t}>{t.replaceAll('_', ' ').toLowerCase()}</option>)}
        </select>
      </Field>
      <Field label="Goal (number to reach)" error={errors.threshold}><input type="number" min="1" value={f.threshold} onChange={set('threshold')} /></Field>
      <Field label="Bonus XP" error={errors.rewardXp}><input type="number" min="0" value={f.rewardXp} onChange={set('rewardXp')} /></Field>
      {message && !Object.keys(errors).length && <div className="error">{message}</div>}
      <div className="form-actions">
        <button className="btn btn-quiet" onClick={onClose}>Cancel</button>
        <button className="btn btn-primary" onClick={save}>Save</button>
      </div>
    </Modal>
  );
}

// ---------- Items and drop chances ----------

function Items() {
  const toast = useToast();
  const [items, setItems] = useState(null);
  const [drops, setDrops] = useState(null);
  const [values, setValues] = useState({});
  useEffect(() => {
    api.get('/api/admin/items').then(setItems);
    api.get('/api/admin/drops').then((d) => {
      setDrops(d);
      setValues(Object.fromEntries(d.map((r) => [r.source, r.chancePercent])));
    });
  }, []);

  const save = async (source) => {
    try {
      await api.put(`/api/admin/drops/${source}`, { chancePercent: Number(values[source]) });
      toast.success('Drop chance saved');
    } catch (e) {
      toast.success(errorText(e));
    }
  };

  return (
    <div className="grid">
      <section className="card">
        <h3>Drop chances</h3>
        <p className="muted small">Chance (in percent) to find an Armor or a Sword. Changes apply immediately, no code needed.</p>
        {!drops ? <div className="muted">Loading…</div> : drops.map((r) => (
          <div className="drop-row" key={r.source}>
            <span className="grow"><b>{DROP_LABELS[r.source] || r.source}</b></span>
            <input type="number" min="0" max="100" value={values[r.source] ?? 0}
                   onChange={(e) => setValues({ ...values, [r.source]: e.target.value })} />
            <span className="muted">%</span>
            <button className="btn btn-secondary btn-sm" onClick={() => save(r.source)}>Save</button>
          </div>
        ))}
      </section>
      <section className="card">
        <h3>Items in the game</h3>
        <p className="muted small">How many items players own right now.</p>
        {!items ? <div className="muted">Loading…</div> : items.map((i) => (
          <div className="item-admin" key={i.type}>
            <ItemIcon type={i.type} size={36} />
            <div className="grow">
              <b>{i.label}</b>
              <div className="muted small">{i.available} available · {i.armed} ready · {i.inBet} in a bet · {i.used} used</div>
            </div>
          </div>
        ))}
      </section>
    </div>
  );
}

// ---------- Players ----------

function Users() {
  const toast = useToast();
  const [users, setUsers] = useState(null);
  useEffect(() => { api.get('/api/admin/users').then(setUsers); }, []);

  const gift = async (u, type) => {
    await api.post(`/api/admin/users/${u.id}/items`, { type });
    toast.success(`${type === 'ARMOR' ? 'Armor' : 'Sword'} sent to ${u.username}`);
  };

  return (
    <section className="card">
      <h3>Players</h3>
      <p className="muted small">Send an Armor or a Sword to a player, handy for testing duels and penalties.</p>
      {!users ? <div className="muted">Loading…</div> : (
        <div className="table-wrap">
          <table className="table">
            <thead><tr><th>Player</th><th>Role</th><th>Level</th><th>XP</th><th /></tr></thead>
            <tbody>
              {users.map((u) => (
                <tr key={u.id}>
                  <td><b>{u.username}</b><div className="muted small">{u.email}</div></td>
                  <td><span className={`pill ${u.role === 'ADMIN' ? 'pill-purple' : 'pill-lav'}`}>{u.role}</span></td>
                  <td>{u.level}</td>
                  <td>{u.xp}</td>
                  <td className="row-actions">
                    <button className="btn btn-secondary btn-sm" onClick={() => gift(u, 'ARMOR')}>+ Armor</button>
                    <button className="btn btn-secondary btn-sm" onClick={() => gift(u, 'SWORD')}>+ Sword</button>
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}
    </section>
  );
}

// ---------- Moderation ----------

function ModPost({ post, onDeleted }) {
  const [open, setOpen] = useState(false);
  const [comments, setComments] = useState(null);

  const toggle = async () => {
    if (!open && !comments) setComments(await api.get(`/api/feed/posts/${post.id}/comments`));
    setOpen(!open);
  };
  const removePost = async () => {
    if (!window.confirm('Delete this post and its comments?')) return;
    await api.del(`/api/feed/posts/${post.id}`);
    onDeleted(post.id);
  };
  const removeComment = async (id) => {
    await api.del(`/api/feed/comments/${id}`);
    setComments((l) => l.filter((c) => c.id !== id));
  };

  return (
    <div className="mod-post">
      <div className="mod-head">
        <span className="avatar">{post.author.initials}</span>
        <div className="grow">
          <b>{post.author.username}</b> <span className="muted small">{timeAgo(post.createdAt)}</span>
          <div>{post.text}</div>
          {post.attachment && <div className="muted small">Attached: {post.attachment.title}</div>}
        </div>
        <button className="btn btn-secondary btn-sm" onClick={toggle}>{post.comments} comments</button>
        <button className="btn btn-danger btn-sm" onClick={removePost}>Delete</button>
      </div>
      {open && comments && (
        <div className="mod-comments">
          {comments.length === 0 && <div className="muted small">No comments.</div>}
          {comments.map((c) => (
            <div className="comment" key={c.id}>
              <span className="avatar">{c.author.initials}</span>
              <div className="grow"><b>{c.author.username}</b> <span className="muted small">{timeAgo(c.createdAt)}</span><div>{c.text}</div></div>
              <button className="icon-btn" title="Delete comment" onClick={() => removeComment(c.id)}><Icon name="trash" /></button>
            </div>
          ))}
        </div>
      )}
    </div>
  );
}

function Moderation() {
  const [posts, setPosts] = useState(null);
  const [page, setPage] = useState(0);
  const [more, setMore] = useState(false);

  const load = useCallback(async (p) => {
    const r = await api.get(`/api/feed?scope=all&page=${p}`);
    setPosts((old) => (p === 0 || !old ? r.posts : [...old, ...r.posts]));
    setPage(r.page);
    setMore(r.hasMore);
  }, []);
  useEffect(() => { load(0); }, [load]);

  return (
    <section className="card">
      <h3>Moderate the feed</h3>
      <p className="muted small">Delete posts or comments that break the community guidelines. Newest first.</p>
      {!posts ? <div className="muted">Loading…</div> : posts.length === 0 ? <div className="empty">No posts yet.</div> : (
        posts.map((p) => <ModPost key={p.id} post={p} onDeleted={(id) => setPosts((l) => l.filter((x) => x.id !== id))} />)
      )}
      {more && <button className="btn btn-secondary mt" onClick={() => load(page + 1)}>Show more</button>}
    </section>
  );
}
