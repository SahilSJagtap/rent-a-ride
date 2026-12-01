import { useState } from 'react';
import { Link } from 'react-router-dom';
import { adminApi } from '../../api/endpoints';
import { usePaged } from '../../lib/hooks';
import { fmtDateTime } from '../../lib/format';
import { Button, ConfirmDialog, PageHeader, PagedTable, StatusBadge, Tabs } from '../../components/ui';
import { useToast } from '../../components/Toast';

export default function AdminVendors() {
  const toast = useToast();
  const [filter, setFilter] = useState('PENDING');
  const status = filter === 'ALL' ? undefined : filter;
  const q = usePaged((p) => adminApi.vendors({ status, ...p }), [status]);
  const [action, setAction] = useState(null); // { vendor, kind: 'approve' | 'reject' }
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState(null);

  async function run() {
    setBusy(true);
    setError(null);
    try {
      if (action.kind === 'approve') await adminApi.approveVendor(action.vendor.id);
      else await adminApi.rejectVendor(action.vendor.id);
      toast.success(`${action.vendor.businessName} ${action.kind === 'approve' ? 'approved' : 'rejected'}.`);
      setAction(null);
      q.reload();
    } catch (err) {
      setError(err);
    } finally {
      setBusy(false);
    }
  }

  const columns = [
    { header: 'Business', key: 'businessName' },
    {
      header: 'Owner',
      render: (v) => (
        <div className="cell-stack">
          <span>{v.fullName}</span>
          <span className="muted">{v.email}</span>
        </div>
      ),
    },
    { header: 'Approval', render: (v) => <StatusBadge status={v.approvalStatus} /> },
    { header: 'Registered', render: (v) => fmtDateTime(v.createdAt) },
    { header: 'Reviewed', render: (v) => (v.reviewedAt ? fmtDateTime(v.reviewedAt) : '—') },
    {
      header: 'Actions',
      render: (v) => (
        <div className="row-actions">
          {v.approvalStatus !== 'APPROVED' && (
            <Button size="sm" onClick={() => { setError(null); setAction({ vendor: v, kind: 'approve' }); }}>
              Approve
            </Button>
          )}
          {v.approvalStatus !== 'REJECTED' && (
            <Button size="sm" variant="ghost" onClick={() => { setError(null); setAction({ vendor: v, kind: 'reject' }); }}>
              Reject
            </Button>
          )}
          <Link to={`/admin/finance/vendors/${v.id}`} className="btn btn-secondary btn-sm">
            Finance
          </Link>
        </div>
      ),
    },
  ];

  return (
    <>
      <PageHeader title="Vendors" subtitle="Only approved vendors can list vehicles and receive payouts." />
      <Tabs
        value={filter}
        onChange={setFilter}
        tabs={[
          { id: 'PENDING', label: 'Waiting for approval' },
          { id: 'APPROVED', label: 'Approved' },
          { id: 'REJECTED', label: 'Rejected' },
          { id: 'ALL', label: 'All' },
        ]}
      />
      <div className="tab-body">
        <PagedTable q={q} columns={columns} caption="Vendors" emptyTitle="No vendors in this list" />
      </div>
      {action && (
        <ConfirmDialog
          title={action.kind === 'approve' ? `Approve ${action.vendor.businessName}?` : `Reject ${action.vendor.businessName}?`}
          confirmLabel={action.kind === 'approve' ? 'Approve vendor' : 'Reject vendor'}
          danger={action.kind === 'reject'}
          busy={busy}
          error={error}
          onConfirm={run}
          onClose={() => setAction(null)}
        >
          {action.kind === 'approve' ? (
            <p>The vendor can list vehicles straight away, and their active vehicles become visible to customers.</p>
          ) : (
            <p>The vendor can no longer add or change vehicles, and their vehicles stop appearing in search.</p>
          )}
        </ConfirmDialog>
      )}
    </>
  );
}
