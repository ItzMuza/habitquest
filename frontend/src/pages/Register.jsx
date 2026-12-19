import { useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { api, ApiError } from '../api';
import Icon from '../components/Icon';
import Mascot from '../components/Mascot';
import Field from '../components/Field';

export default function Register() {
  const navigate = useNavigate();
  const [form, setForm] = useState({ username: '', email: '', password: '' });
  const [errors, setErrors] = useState({});
  const [busy, setBusy] = useState(false);
  const set = (k) => (e) => setForm({ ...form, [k]: e.target.value });

  const submit = async (e) => {
    e.preventDefault();
    setBusy(true);
    setErrors({});
    try {
      await api.post('/api/auth/register', form);
      navigate('/login', { state: { registered: true } });
    } catch (err) {
      setErrors(err instanceof ApiError && Object.keys(err.errors).length ? err.errors : { form: err.message });
      setBusy(false);
    }
  };

  return (
    <div className="auth-wrap">
      <div className="auth-side">
        <Mascot size={210} />
        <h2>Your little quest starts here.</h2>
        <p>Create an account and meet your Questling.</p>
      </div>
      <form className="card auth-card" onSubmit={submit}>
        <div className="brand"><span className="brand-mark"><Icon name="star" /></span><span>HabitQuest</span></div>
        <h1>Create account</h1>
        <p className="muted">Start building habits and winning duels.</p>
        {errors.form && <div className="msg bad">{errors.form}</div>}
        <Field label="Username" error={errors.username}>
          <input type="text" value={form.username} onChange={set('username')} />
        </Field>
        <Field label="Email" error={errors.email}>
          <input type="email" value={form.email} onChange={set('email')} />
        </Field>
        <Field label="Password" error={errors.password}>
          <input type="password" value={form.password} onChange={set('password')} />
        </Field>
        <button type="submit" className="btn btn-primary full" disabled={busy}>Sign up</button>
        <div className="switch">Already have an account? <Link to="/login">Log in</Link></div>
      </form>
    </div>
  );
}
