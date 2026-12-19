import { useCallback, useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { api, ApiError } from '../api';
import { useAuth } from '../auth';
import { useToast } from '../toast';
import Icon from '../components/Icon';
import MedalIcon from '../components/MedalIcon';
import Mascot from '../components/Mascot';

export function timeAgo(iso) {
  const sec = Math.max(0, Math.floor((Date.now() - new Date(iso).getTime()) / 1000));
  if (sec < 60) return 'just now';
  const min = Math.floor(sec / 60);
  if (min < 60) return `${min} min ago`;
  const h = Math.floor(min / 60);
  if (h < 24) return `${h} ${h === 1 ? 'hour' : 'hours'} ago`;
  const d = Math.floor(h / 24);
  return `${d} ${d === 1 ? 'day' : 'days'} ago`;
}

function Attachment({ a, mine }) {
  if (a.type === 'MEDAL') {
    return (
      <div className="attach attach-medal">
        <MedalIcon medal={a.medal} size={58} />
        <div>
          <div className="eyebrow">MEDAL EARNED</div>
          <h3>{a.title}</h3>
          <div className="muted small">{a.subtitle}</div>
        </div>
        <Mascot mood="celebrating" size={84} />
      </div>
    );
  }
  return (
    <div className="attach attach-duel">
      <Icon name="sword" className="coral" />
      <div className="grow">
        <b>{a.title}</b>
        <div className="muted small">{a.subtitle}</div>
      </div>
      {mine && a.duelId && <Link className="link coral" to={`/arena/${a.duelId}`}>View duel →</Link>}
    </div>
  );
}

function Comments({ post, onCount }) {
  const { user } = useAuth();
  const [list, setList] = useState(null);
  const [text, setText] = useState('');
  const [error, setError] = useState('');

  useEffect(() => { api.get(`/api/feed/posts/${post.id}/comments`).then(setList).catch(() => setList([])); }, [post.id]);

  const send = async () => {
    if (!text.trim()) return;
    try {
      const c = await api.post(`/api/feed/posts/${post.id}/comments`, { text });
      setList((l) => [...l, c]);
      setText('');
      setError('');
      onCount(1);
    } catch (e) {
      setError(e instanceof ApiError ? e.message : 'Something went wrong.');
    }
  };

  const remove = async (id) => {
    await api.del(`/api/feed/comments/${id}`);
    setList((l) => l.filter((c) => c.id !== id));
    onCount(-1);
  };

  return (
    <div className="comments">
      {!list && <div className="muted small">Loading…</div>}
      {list && list.length === 0 && <div className="muted small">No comments yet. Be the first to cheer them on.</div>}
      {list && list.map((c) => (
        <div className="comment" key={c.id}>
          <span className="avatar">{c.author.initials}</span>
          <div className="grow">
            <div><b>{c.author.username}</b> <span className="muted small">{timeAgo(c.createdAt)}</span></div>
            <div>{c.text}</div>
          </div>
          {(c.mine || user.role === 'ADMIN') && (
            <button className="icon-btn" title="Delete comment" onClick={() => remove(c.id)}><Icon name="trash" /></button>
          )}
        </div>
      ))}
      <div className="comment-form">
        <input type="text" maxLength={300} placeholder="Write a kind comment…" value={text}
               onChange={(e) => setText(e.target.value)} onKeyDown={(e) => e.key === 'Enter' && send()} />
        <button className="btn btn-primary btn-sm" disabled={!text.trim()} onClick={send}>Send</button>
      </div>
      {error && <div className="error">{error}</div>}
    </div>
  );
}

function PostCard({ post, onDelete }) {
  const { user } = useAuth();
  const [p, setP] = useState(post);
  const [open, setOpen] = useState(false);

  const like = async () => {
    const r = await api.post(`/api/feed/posts/${p.id}/like`);
    setP((x) => ({ ...x, liked: r.liked, likes: r.likes }));
  };

  return (
    <article className="card post">
      <div className="post-head">
        <span className="avatar avatar-lg">{p.author.initials}</span>
        <div className="grow">
          <b>{p.author.username}</b>
          <div className="muted small">Level {p.author.level} · {timeAgo(p.createdAt)}</div>
        </div>
        {(p.mine || user.role === 'ADMIN') && (
          <button className="icon-btn" title="Delete post" onClick={() => onDelete(p.id)}><Icon name="trash" /></button>
        )}
      </div>
      <p className="post-text">{p.text}</p>
      {p.attachment && <Attachment a={p.attachment} mine={p.mine} />}
      <div className="post-foot">
        <button className={`reaction ${p.liked ? 'liked' : ''}`} onClick={like}>
          <Icon name="heart" />{p.likes} {p.likes === 1 ? 'cheer' : 'cheers'}
        </button>
        <button className={`reaction ${open ? 'active' : ''}`} onClick={() => setOpen(!open)}>
          <Icon name="message" />{p.comments} {p.comments === 1 ? 'comment' : 'comments'}
        </button>
      </div>
      {open && <Comments post={p} onCount={(d) => setP((x) => ({ ...x, comments: x.comments + d }))} />}
    </article>
  );
}

function Leaderboard() {
  const [data, setData] = useState(null);
  useEffect(() => { api.get('/api/leaderboard/weekly').then(setData).catch(() => {}); }, []);
  if (!data) return null;
  return (
    <section className="card leaderboard">
      <div className="eyebrow soft">WEEKLY LEADERBOARD</div>
      <h3>Most XP this week</h3>
      <div className="small soft">{data.weekLabel} · habits and quiz medals</div>
      {data.top.length === 0 && <p className="soft small">Nobody has earned XP yet this week. Complete a habit and lead the board!</p>}
      <ol className="leaders">
        {data.top.map((l) => (
          <li key={l.player.id} className={l.me ? 'me' : ''}>
            <span className="rank">{l.rank}</span>
            <span className="avatar">{l.player.initials}</span>
            <span className="grow"><b>{l.player.username}</b>{l.me && ' (you)'}</span>
            <b>{l.xp} XP</b>
          </li>
        ))}
      </ol>
      {data.myRank && data.myRank > data.top.length && (
        <div className="small soft">You are #{data.myRank} with {data.myXp} XP.</div>
      )}
      {!data.myRank && data.top.length > 0 && <div className="small soft">Earn some XP to join the board.</div>}
    </section>
  );
}

export default function Feed() {
  const { user } = useAuth();
  const toast = useToast();
  const [scope, setScope] = useState('all');
  const [posts, setPosts] = useState(null);
  const [page, setPage] = useState(0);
  const [more, setMore] = useState(false);
  const [text, setText] = useState('');
  const [error, setError] = useState('');
  const [busy, setBusy] = useState(false);

  const load = useCallback(async (s, p) => {
    const r = await api.get(`/api/feed?scope=${s}&page=${p}`);
    setPosts((old) => (p === 0 || !old ? r.posts : [...old, ...r.posts]));
    setPage(r.page);
    setMore(r.hasMore);
  }, []);

  useEffect(() => { setPosts(null); load(scope, 0); }, [scope, load]);

  const publish = async () => {
    setBusy(true);
    setError('');
    try {
      const p = await api.post('/api/feed/posts', { text });
      setText('');
      if (scope === 'all' || scope === 'mine') setPosts((l) => [p, ...(l || [])]);
      toast.success('Shared with the community!');
    } catch (e) {
      setError(e instanceof ApiError ? e.message : 'Something went wrong.');
    } finally {
      setBusy(false);
    }
  };

  const remove = async (id) => {
    if (!window.confirm('Delete this post?')) return;
    await api.del(`/api/feed/posts/${id}`);
    setPosts((l) => l.filter((p) => p.id !== id));
  };

  return (
    <>
      <div className="page-head">
        <div>
          <div className="eyebrow">BETTER TOGETHER</div>
          <h1>Good habits are contagious.</h1>
          <p className="muted">A little encouragement goes a long way. Find yours here.</p>
        </div>
      </div>

      <div className="grid">
        <div className="col">
          <div className="tabs">
            <button className={scope === 'all' ? 'active' : ''} onClick={() => setScope('all')}>For you</button>
            <button className={scope === 'mine' ? 'active' : ''} onClick={() => setScope('mine')}>Your activity</button>
          </div>

          <section className="card composer">
            <div className="composer-row">
              <span className="avatar avatar-lg">{user.initials}</span>
              <textarea rows={2} maxLength={500} value={text} onChange={(e) => setText(e.target.value)}
                        placeholder="A small win, a good book, a little inspiration…" />
            </div>
            <div className="composer-foot">
              <span className="muted small">
                {text.length}/500 · Share a medal from <Link className="link" to="/library">your library</Link> or a win from <Link className="link" to="/arena">the arena</Link>.
              </span>
              <button className="btn btn-primary" disabled={busy || !text.trim()} onClick={publish}>Share a little win</button>
            </div>
            {error && <div className="error">{error}</div>}
          </section>

          {!posts && <div className="muted">Loading…</div>}
          {posts && posts.length === 0 && (
            <section className="card empty">
              <Mascot mood="sleepy" size={110} />
              <p>{scope === 'mine' ? 'You have not shared anything yet.' : 'The feed is quiet. Be the first to share a win!'}</p>
            </section>
          )}
          {posts && posts.map((p) => <PostCard key={p.id} post={p} onDelete={remove} />)}
          {posts && more && (
            <button className="btn btn-secondary" onClick={() => load(scope, page + 1)}>Show more</button>
          )}
          {posts && posts.length > 0 && !more && (
            <p className="muted small center">You are all caught up. A good moment for a few pages.</p>
          )}
        </div>

        <div className="col">
          <Leaderboard />
          <section className="card more-than-win">
            <h3>Progress, not perfection.</h3>
            <p className="muted small">Be kind. Celebrate the small things. Everyone's quest looks a little different.</p>
          </section>
        </div>
      </div>
    </>
  );
}
