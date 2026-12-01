import { useState } from 'react';
import { Link, useLocation, useNavigate } from 'react-router-dom';
import { authApi } from '../../api/endpoints';
import { useAuth } from '../../auth/AuthContext';
import { EMAIL_PATTERN, PHONE_PATTERN } from '../../lib/format';
import { Button, FormAlert, TextField, fieldError } from '../../components/ui';
import { useToast } from '../../components/Toast';

export default function Register() {
  const { signIn } = useAuth();
  const navigate = useNavigate();
  const location = useLocation();
  const toast = useToast();
  const [kind, setKind] = useState('customer');
  const [form, setForm] = useState({ fullName: '', email: '', phone: '', password: '', businessName: '' });
  const [errors, setErrors] = useState({});
  const [error, setError] = useState(null);
  const [busy, setBusy] = useState(false);

  const set = (key) => (e) => setForm((f) => ({ ...f, [key]: e.target.value }));

  function validate() {
    const e = {};
    if (!form.fullName.trim()) e.fullName = 'Enter your full name.';
    if (!EMAIL_PATTERN.test(form.email.trim())) e.email = 'Enter a valid email address.';
    if (form.password.length < 8 || form.password.length > 72) e.password = 'Use 8 to 72 characters.';
    if (form.phone.trim() && !PHONE_PATTERN.test(form.phone.trim())) e.phone = 'Use 7 to 20 digits, spaces, + or -.';
    if (kind === 'vendor' && !form.businessName.trim()) e.businessName = 'Enter your business name.';
    return e;
  }

  async function submit(ev) {
    ev.preventDefault();
    const e = validate();
    setErrors(e);
    setError(null);
    if (Object.keys(e).length) return;
    setBusy(true);
    const body = {
      fullName: form.fullName.trim(),
      email: form.email.trim(),
      password: form.password,
      phone: form.phone.trim() || null,
    };
    try {
      if (kind === 'vendor') {
        const res = await authApi.registerVendor({ ...body, businessName: form.businessName.trim() });
        signIn(res);
        toast.success('Account created. An administrator must approve it before you can list vehicles.');
        navigate('/vendor', { replace: true });
      } else {
        const res = await authApi.registerCustomer(body);
        signIn(res);
        toast.success('Account created. You are signed in.');
        navigate(location.state?.from || '/vehicles', { replace: true });
      }
    } catch (err) {
      setError(err);
      setBusy(false);
    }
  }

  const err = (name) => errors[name] || fieldError(error, name);

  return (
    <div className="container narrow section">
      <h1>Create an account</h1>
      <div className="segmented" role="group" aria-label="Account type">
        <button type="button" aria-pressed={kind === 'customer'} className={kind === 'customer' ? 'is-active' : ''} onClick={() => setKind('customer')}>
          I want to rent a vehicle
        </button>
        <button type="button" aria-pressed={kind === 'vendor'} className={kind === 'vendor' ? 'is-active' : ''} onClick={() => setKind('vendor')}>
          I want to list vehicles
        </button>
      </div>
      <form className="stack form-narrow" onSubmit={submit} noValidate>
        <TextField label="Full name" autoComplete="name" value={form.fullName} onChange={set('fullName')} error={err('fullName')} />
        {kind === 'vendor' && <TextField label="Business name" value={form.businessName} onChange={set('businessName')} error={err('businessName')} />}
        <TextField label="Email" type="email" autoComplete="email" value={form.email} onChange={set('email')} error={err('email')} />
        <TextField label="Phone (optional)" type="tel" autoComplete="tel" value={form.phone} onChange={set('phone')} error={err('phone')} />
        <TextField label="Password" type="password" autoComplete="new-password" value={form.password} onChange={set('password')} error={err('password')} hint="8 to 72 characters." />
        {kind === 'vendor' && <FormAlert tone="info">Vendor accounts are reviewed by an administrator. You can list vehicles after approval.</FormAlert>}
        <FormAlert error={error} />
        <Button type="submit" loading={busy}>
          {kind === 'vendor' ? 'Create vendor account' : 'Create account'}
        </Button>
      </form>
      <p className="muted">
        Already have an account? <Link to="/login" state={location.state}>Sign in</Link>
      </p>
    </div>
  );
}
