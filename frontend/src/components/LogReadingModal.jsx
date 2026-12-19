import { useState } from 'react';
import { api, ApiError } from '../api';
import { useToast } from '../toast';
import Modal from './Modal';
import Field from './Field';

/** "A few pages closer." Used on the dashboard and in the library. */
export default function LogReadingModal({ book, onClose, onSaved }) {
  const toast = useToast();
  const [minutes, setMinutes] = useState('');
  const [page, setPage] = useState(String(book.currentPage));
  const [errors, setErrors] = useState({});

  const save = async (e) => {
    e.preventDefault();
    setErrors({});
    try {
      const res = await api.post(`/api/library/${book.id}/log`, {
        minutes: minutes === '' ? null : Number(minutes),
        currentPage: page === '' ? null : Number(page),
      });
      toast.success(res.message);
      toast.achievements(res.newAchievements);
      onSaved(res);
    } catch (err) {
      if (err instanceof ApiError && Object.keys(err.errors).length) setErrors(err.errors);
      else setErrors({ currentPage: err.message });
    }
  };

  return (
    <Modal title="A few pages closer." subtitle={`Log your time with ${book.title}.`} onClose={onClose}>
      <form onSubmit={save}>
        <Field label="Reading minutes" error={errors.minutes} hint="Every minute counts toward your quest.">
          <input type="number" min="1" max="600" value={minutes} onChange={(e) => setMinutes(e.target.value)}
                 placeholder="Enter minutes" autoFocus />
        </Field>
        <Field label={`Current page (of ${book.totalPages})`} error={errors.currentPage}>
          <input type="number" min="0" max={book.totalPages} value={page} onChange={(e) => setPage(e.target.value)} />
        </Field>
        <div className="form-actions">
          <button type="button" className="btn btn-quiet" onClick={onClose}>Cancel</button>
          <button type="submit" className="btn btn-primary">Save reading</button>
        </div>
      </form>
    </Modal>
  );
}
