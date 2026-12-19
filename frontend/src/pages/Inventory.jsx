import { useEffect, useState } from 'react';
import { api, ApiError } from '../api';
import { useToast } from '../toast';
import ItemIcon from '../components/ItemIcon';
import Mascot from '../components/Mascot';

const STATUS = {
  AVAILABLE: ['Available', 'pill-green'],
  ARMED: ['Ready', 'pill-gold'],
  IN_BET: ['In a duel', 'pill-coral'],
  USED: ['Used', 'pill-silver'],
};

const fmt = (iso) => new Date(iso).toLocaleDateString('en-US', { month: 'short', day: 'numeric' });

export default function Inventory() {
  const toast = useToast();
  const [inv, setInv] = useState(null);

  useEffect(() => { api.get('/api/items').then(setInv); }, []);
  if (!inv) return <div className="muted">Loading…</div>;

  const s = inv.summary;
  const activate = async () => {
    try {
      setInv(await api.post('/api/items/sword/activate'));
      toast.success('Sword ready! The next habit you complete gives double XP.');
    } catch (e) {
      toast.success(e instanceof ApiError ? e.message : 'Something went wrong.');
    }
  };

  return (
    <>
      <div className="page-head">
        <div>
          <div className="eyebrow">YOUR COLLECTION</div>
          <h1>Inventory</h1>
          <p className="muted">Items drop from broken bottles and duel wins. They cannot be bought.</p>
        </div>
      </div>

      <div className="stats three">
        <div className="card item-stat">
          <ItemIcon type="ARMOR" />
          <div>
            <div className="stat-num small-num">{s.armor}</div>
            <b>Armor</b>
            <div className="muted small">Saves a missed habit: XP comes back and the day keeps your streak.</div>
          </div>
        </div>
        <div className="card item-stat">
          <ItemIcon type="SWORD" />
          <div>
            <div className="stat-num small-num">{s.sword}{s.swordArmed > 0 && <span className="pill pill-gold ml">1 ready</span>}</div>
            <b>Sword</b>
            <div className="muted small">Doubles the XP of the next habit you complete.</div>
            <button className="btn btn-secondary btn-sm mt" disabled={s.sword === 0 || s.swordArmed > 0} onClick={activate}>
              {s.swordArmed > 0 ? 'Sword is ready' : 'Activate Sword'}
            </button>
          </div>
        </div>
        <div className="card item-stat">
          <span className="lock-ico">🔒</span>
          <div>
            <div className="stat-num small-num">{s.inBet}</div>
            <b>In duels</b>
            <div className="muted small">Locked until the duel ends.</div>
          </div>
        </div>
      </div>

      <section className="card">
        <div className="card-head"><h3>All items</h3></div>
        {inv.items.length === 0 ? (
          <div className="empty">
            <Mascot mood="sleepy" size={110} />
            <p>No items yet. Break a reading bottle with a quiz or win a duel to find one.</p>
          </div>
        ) : (
          <ul className="item-list">
            {inv.items.map((i) => (
              <li key={i.id}>
                <ItemIcon type={i.type} size={36} />
                <div className="grow">
                  <b>{i.label}</b>
                  <div className="muted small">From: {i.source} · {fmt(i.createdAt)}</div>
                </div>
                <span className={`pill ${STATUS[i.status][1]}`}>{STATUS[i.status][0]}</span>
              </li>
            ))}
          </ul>
        )}
      </section>
    </>
  );
}
