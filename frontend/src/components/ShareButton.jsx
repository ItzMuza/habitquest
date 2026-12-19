import { useState } from 'react';
import { api, ApiError } from '../api';
import { useToast } from '../toast';
import Icon from './Icon';
import Modal from './Modal';
import Field from './Field';

/**
 * "Share to the feed" for a medal (kind="MEDAL", refId = book id on my shelf)
 * or a duel win (kind="DUEL", refId = duel id). Opens a small dialog with an optional message.
 */
export default function ShareButton({ kind, refId, title, className = 'btn btn-secondary' }) {
  const toast = useToast();
  const [open, setOpen] = useState(false);
  const [text, setText] = useState('');
  const [error, setError] = useState('');
  const [busy, setBusy] = useState(false);
  const [shared, setShared] = useState(false);

  const send = async () => {
    setBusy(true);
    setError('');
    try {
      await api.post('/api/feed/share', { kind, refId, text });
      setShared(true);
      setOpen(false);
      toast.success('Shared to the feed!');
    } catch (e) {
      setError(e instanceof ApiError ? e.message : 'Something went wrong.');
    } finally {
      setBusy(false);
    }
  };

  return (
    <>
      <button className={className} disabled={shared} onClick={() => setOpen(true)}>
        <Icon name="message" />{shared ? 'Shared' : 'Share to feed'}
      </button>
      {open && (
        <Modal title="Share a little win" subtitle={title} onClose={() => setOpen(false)}>
          <Field label="Add a message" optional hint="Your medal or win is attached to the post automatically.">
            <textarea rows={3} maxLength={500} value={text} onChange={(e) => setText(e.target.value)}
                      placeholder="Tell the community how it felt…" />
          </Field>
          {error && <div className="error">{error}</div>}
          <div className="form-actions">
            <button className="btn btn-quiet" onClick={() => setOpen(false)}>Cancel</button>
            <button className="btn btn-primary" disabled={busy} onClick={send}>Post to feed</button>
          </div>
        </Modal>
      )}
    </>
  );
}
