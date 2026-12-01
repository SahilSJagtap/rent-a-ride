import { useState } from 'react';
import { userApi } from '../../api/endpoints';
import { useAuth } from '../../auth/AuthContext';
import { useAsync } from '../../lib/hooks';
import { PHONE_PATTERN, fmtDate, label } from '../../lib/format';
import { Button, ErrorNote, Facts, FormAlert, Loading, PageHeader, StatusBadge, TextField, fieldError } from '../../components/ui';
import { useToast } from '../../components/Toast';

function ProfileForm({ user }) {
  const { updateUser } = useAuth();
  const toast = useToast();
  const [form, setForm] = useState({ fullName: user.fullName || '', phone: user.phone || '' });
  const [errors, setErrors] = useState({});
  const [error, setError] = useState(null);
  const [busy, setBusy] = useState(false);

  async function submit(e) {
    e.preventDefault();
    const next = {};
    if (!form.fullName.trim()) next.fullName = 'Enter your full name.';
    if (form.phone.trim() && !PHONE_PATTERN.test(form.phone.trim())) next.phone = 'Use 7 to 20 digits, spaces, + or -.';
    setErrors(next);
    setError(null);
    if (Object.keys(next).length) return;
    setBusy(true);
    try {
      const saved = await userApi.update({ fullName: form.fullName.trim(), phone: form.phone.trim() || null });
      updateUser(saved);
      toast.success('Profile saved.');
    } catch (err) {
      setError(err);
    } finally {
      setBusy(false);
    }
  }

  return (
    <form className="stack form-narrow" onSubmit={submit} noValidate>
      <TextField label="Full name" value={form.fullName} onChange={(e) => setForm({ ...form, fullName: e.target.value })} error={errors.fullName || fieldError(error, 'fullName')} />
      <TextField label="Phone" type="tel" value={form.phone} onChange={(e) => setForm({ ...form, phone: e.target.value })} error={errors.phone || fieldError(error, 'phone')} />
      <TextField label="Email" value={user.email} readOnly hint="Your email is your sign-in name and cannot be changed here." />
      <FormAlert error={error} />
      <div>
        <Button type="submit" loading={busy}>
          Save changes
        </Button>
      </div>
    </form>
  );
}

export default function Profile() {
  const me = useAsync(() => userApi.me(), []);
  return (
    <div className="container narrow section">
      <PageHeader title="Your profile" />
      {me.loading && !me.data && <Loading />}
      <ErrorNote error={me.error} onRetry={me.reload} />
      {me.data && (
        <div className="stack-lg">
          <ProfileForm user={me.data} />
          <Facts
            items={[
              { label: 'Account type', value: (me.data.roles || []).map(label).join(', ') },
              { label: 'Status', value: <StatusBadge status={me.data.status} /> },
              { label: 'Member since', value: fmtDate(me.data.createdAt) },
            ]}
          />
        </div>
      )}
    </div>
  );
}
