import { useEffect, useState } from 'react';
import { Link, useLocation, useNavigate } from 'react-router-dom';
import { authApi } from '../../api/endpoints';
import { homePathFor, useAuth } from '../../auth/AuthContext';
import { Button, FormAlert, TextField, fieldError } from '../../components/ui';

export default function Login() {
  const { signIn, isAuthenticated, role, expired } = useAuth();
  const navigate = useNavigate();
  const location = useLocation();
  const from = location.state?.from;
  const [form, setForm] = useState({ email: '', password: '' });
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState(null);

  useEffect(() => {
    if (isAuthenticated) navigate(from || homePathFor(role), { replace: true });
  }, [isAuthenticated, role, from, navigate]);

  async function submit(e) {
    e.preventDefault();
    setBusy(true);
    setError(null);
    try {
      const res = await authApi.login({ email: form.email.trim(), password: form.password });
      signIn(res);
    } catch (err) {
      setError(err);
      setBusy(false);
    }
  }

  return (
    <div className="container narrow section">
      <h1>Sign in</h1>
      {expired && <FormAlert tone="info">Your session ended. Sign in again to continue.</FormAlert>}
      <form className="stack form-narrow" onSubmit={submit} noValidate>
        <TextField label="Email" type="email" autoComplete="email" required value={form.email} onChange={(e) => setForm({ ...form, email: e.target.value })} error={fieldError(error, 'email')} />
        <TextField label="Password" type="password" autoComplete="current-password" required value={form.password} onChange={(e) => setForm({ ...form, password: e.target.value })} error={fieldError(error, 'password')} />
        <FormAlert error={error} />
        <Button type="submit" loading={busy} disabled={!form.email || !form.password}>
          Sign in
        </Button>
      </form>
      <p className="muted">
        New to Rent-A-Ride? <Link to="/register" state={location.state}>Create an account</Link>
      </p>
    </div>
  );
}
