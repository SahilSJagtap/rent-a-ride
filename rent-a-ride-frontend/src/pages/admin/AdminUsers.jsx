import { useState } from 'react';
import { adminApi } from '../../api/endpoints';
import { usePaged } from '../../lib/hooks';
import { fmtDate, label } from '../../lib/format';
import { Button, FormAlert, Modal, PageHeader, PagedTable, SelectField, StatusBadge } from '../../components/ui';
import { useToast } from '../../components/Toast';

function StatusDialog({ user, onClose, onDone }) {
  const toast = useToast();
  const [status, setStatus] = useState(user.status);
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState(null);

  async function save(e) {
    e.preventDefault();
    setBusy(true);
    setError(null);
    try {
      await adminApi.setUserStatus(user.id, status);
      toast.success(`${user.fullName} is now ${label(status).toLowerCase()}.`);
      onDone();
    } catch (err) {
      setError(err);
      setBusy(false);
    }
  }

  return (
    <Modal
      title={`Change status for ${user.fullName}`}
      onClose={busy ? () => {} : onClose}
      footer={
        <>
          <Button variant="ghost" onClick={onClose} disabled={busy}>
            Go back
          </Button>
          <Button type="submit" form="status-form" loading={busy} disabled={status === user.status}>
            Save status
          </Button>
        </>
      }
    >
      <form id="status-form" className="stack" onSubmit={save}>
        <SelectField label="Account status" value={status} onChange={(e) => setStatus(e.target.value)}>
          <option value="ACTIVE">Active</option>
          <option value="INACTIVE">Inactive</option>
          <option value="SUSPENDED">Suspended</option>
        </SelectField>
        <p className="hint">Users who are not active cannot sign in. The change applies to their very next request. You cannot change your own status.</p>
        <FormAlert error={error} />
      </form>
    </Modal>
  );
}

export default function AdminUsers() {
  const q = usePaged((p) => adminApi.users(p), []);
  const [target, setTarget] = useState(null);

  const columns = [
    { header: 'Name', key: 'fullName' },
    { header: 'Email', key: 'email' },
    { header: 'Phone', render: (u) => u.phone || '—' },
    { header: 'Role', render: (u) => [...(u.roles || [])].map(label).join(', ') },
    { header: 'Status', render: (u) => <StatusBadge status={u.status} /> },
    { header: 'Joined', render: (u) => fmtDate(u.createdAt) },
    {
      header: 'Action',
      render: (u) => (
        <Button size="sm" variant="secondary" onClick={() => setTarget(u)}>
          Change status
        </Button>
      ),
    },
  ];

  return (
    <>
      <PageHeader title="Users" subtitle="Everyone who has an account, newest first." />
      <PagedTable q={q} columns={columns} caption="Users" />
      {target && (
        <StatusDialog
          user={target}
          onClose={() => setTarget(null)}
          onDone={() => {
            setTarget(null);
            q.reload();
          }}
        />
      )}
    </>
  );
}
