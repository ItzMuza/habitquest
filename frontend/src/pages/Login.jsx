import { useState } from 'react';
import { Link, useLocation } from 'react-router-dom';
import { useAuth } from '../auth';
import Icon from '../components/Icon';
import Mascot from '../components/Mascot';
import Field from '../components/Field';

export default function Login() {
  const { login } = useAuth();
  const registered = useLocation().state?.registered;
  const [username, setUsername] = useState('');
  const [password, setPassword] = useState('');
  const [error, setError] = useState('');
  const [busy, setBusy] = useState(false);

  const submit = async (e) => {
    e.preventDefault();
    setBusy(true);
    setError('');
    try {
      await login(username, password);
    } catch (err) {
      setError(err.message);
      setBusy(false);
    }
  };

  return (
    <div className="auth-wrap">
      <div className="auth-side">
        <Mascot size={210} />
        <h2>Build habits. Read books. Win duels.</h2>
        <p>Small steps, real magic.</p>
      </div>
      <form className="card auth-card" onSubmit={submit}>
        <div className="brand"><span className="brand-mark"><Icon name="star" /></span><span>HabitQuest</span></div>
        <h1>Welcome back</h1>
        <p className="muted">Log in to continue your streak.</p>
        {error && <div className="msg bad">{error}</div>}
        {registered && <div className="msg ok">Account created! You can log in now.</div>}
        <Field label="Username">
          <input type="text" value={username} onChange={(e) => setUsername(e.target.value)} autoFocus required />
        </Field>
        <Field label="Password">
          <input type="password" value={password} onChange={(e) => setPassword(e.target.value)} required />
        </Field>
        <button type="submit" className="btn btn-primary full" disabled={busy}>Log in</button>
        <div className="switch">No account? <Link to="/register">Sign up</Link></div>
      </form>
    </div>
  );
}
