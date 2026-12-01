// Admin finance tables used both on the global pages and on the per-vendor page.
import { useState } from 'react';
import { financeApi } from '../api/endpoints';
import { useAsync, usePaged } from '../lib/hooks';
import { fmtDateTime, label, money } from '../lib/format';
import {
  Button,
  ErrorNote,
  Facts,
  FormAlert,
  Loading,
  Modal,
  PagedTable,
  StatusBadge,
  TextAreaField,
  TextField,
  fieldError,
} from './ui';
import { useToast } from './Toast';

// ======================= booking financials =======================

function BookingFinancialDetail({ bookingId, onClose }) {
  const q = useAsync(() => financeApi.booking(bookingId), [bookingId]);
  const r = q.data;
  return (
    <Modal title="Commission details" onClose={onClose} footer={<Button variant="secondary" onClick={onClose}>Close</Button>}>
      {q.loading && !r && <Loading />}
      <ErrorNote error={q.error} onRetry={q.reload} />
      {r && (
        <Facts
          items={[
            { label: 'Booking', value: `${r.bookingReference} (${label(r.bookingStatus)})` },
            { label: 'Payment', value: r.paymentReference },
            { label: 'Vendor', value: r.businessName },
            { label: 'Customer paid', value: money(r.grossAmount) },
            { label: 'Commission rate', value: `${Number(r.commissionPercent)}%` },
            { label: 'Platform commission', value: money(r.commissionAmount) },
            { label: 'Vendor earning', value: money(r.vendorEarning) },
            { label: 'Record status', value: <StatusBadge status={r.status} /> },
            { label: 'Ready for payout', value: r.eligibleForPayout ? 'Yes' : 'No' },
            { label: 'Recorded on', value: fmtDateTime(r.createdAt) },
            { label: 'Refunded on', value: r.refundedAt ? fmtDateTime(r.refundedAt) : '—' },
          ]}
        />
      )}
    </Modal>
  );
}

function RefundDialog({ row, onClose, onDone }) {
  const toast = useToast();
  const [reason, setReason] = useState('');
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState(null);

  async function submit(e) {
    e.preventDefault();
    if (!reason.trim()) {
      setError({ message: 'Enter the reason for the refund.' });
      return;
    }
    setBusy(true);
    setError(null);
    try {
      await financeApi.refund(row.bookingId, reason.trim());
      toast.success(`Refund recorded for ${row.bookingReference}.`);
      onDone();
    } catch (err) {
      setError(err);
      setBusy(false);
    }
  }

  return (
    <Modal
      title={`Record refund for ${row.bookingReference}`}
      onClose={busy ? () => {} : onClose}
      footer={
        <>
          <Button variant="ghost" onClick={onClose} disabled={busy}>
            Go back
          </Button>
          <Button type="submit" form="refund-form" variant="danger" loading={busy}>
            Record refund
          </Button>
        </>
      }
    >
      <form id="refund-form" className="stack" onSubmit={submit} noValidate>
        <p>
          This removes the commission and vendor earning for this cancelled booking and marks the customer’s {money(row.grossAmount)} as refunded. It cannot be undone. The money itself is not moved by this app.
        </p>
        <TextAreaField label="Reason" maxLength={500} value={reason} onChange={(e) => setReason(e.target.value)} error={fieldError(error, 'reason')} />
        <FormAlert error={error} />
      </form>
    </Modal>
  );
}

export function BookingFinancialsTable({ vendorId, status, showVendor = true }) {
  const q = usePaged((p) => financeApi.bookings({ vendorId, status, ...p }), [vendorId, status]);
  const [detailId, setDetailId] = useState(null);
  const [refund, setRefund] = useState(null);

  const columns = [
    { header: 'Booking', key: 'bookingReference' },
    ...(showVendor ? [{ header: 'Vendor', key: 'businessName' }] : []),
    { header: 'Customer paid', align: 'right', render: (r) => money(r.grossAmount) },
    { header: 'Commission', align: 'right', render: (r) => `${money(r.commissionAmount)} (${Number(r.commissionPercent)}%)` },
    { header: 'Vendor earning', align: 'right', render: (r) => money(r.vendorEarning) },
    { header: 'Booking', render: (r) => <StatusBadge status={r.bookingStatus} /> },
    { header: 'Record', render: (r) => <StatusBadge status={r.status} /> },
    { header: 'Payout ready', render: (r) => (r.eligibleForPayout ? 'Yes' : 'No') },
    {
      header: 'Actions',
      render: (r) => (
        <div className="row-actions">
          <Button size="sm" variant="secondary" onClick={() => setDetailId(r.bookingId)}>
            Details
          </Button>
          {r.status === 'RECORDED' && r.bookingStatus === 'CANCELLED' && (
            <Button size="sm" variant="ghost" onClick={() => setRefund(r)}>
              Refund
            </Button>
          )}
        </div>
      ),
    },
  ];

  return (
    <>
      <PagedTable q={q} columns={columns} caption="Booking commission records" emptyTitle="No records match" emptyText="A record is created when a customer’s payment succeeds." />
      {detailId && <BookingFinancialDetail bookingId={detailId} onClose={() => setDetailId(null)} />}
      {refund && (
        <RefundDialog
          row={refund}
          onClose={() => setRefund(null)}
          onDone={() => {
            setRefund(null);
            q.reload();
          }}
        />
      )}
    </>
  );
}

// ======================= payouts =======================

function PayoutDetail({ id, onClose }) {
  const q = useAsync(() => financeApi.payout(id), [id]);
  const p = q.data;
  return (
    <Modal title="Payout details" onClose={onClose} footer={<Button variant="secondary" onClick={onClose}>Close</Button>}>
      {q.loading && !p && <Loading />}
      <ErrorNote error={q.error} onRetry={q.reload} />
      {p && (
        <Facts
          items={[
            { label: 'Reference', value: p.payoutReference },
            { label: 'Vendor', value: p.businessName },
            { label: 'Amount', value: money(p.amount) },
            { label: 'Status', value: <StatusBadge status={p.status} /> },
            { label: 'Bank transfer reference', value: p.transferReference || 'Not provided' },
            { label: 'Started by', value: p.initiatedByName },
            { label: 'Started', value: fmtDateTime(p.initiatedAt) },
            { label: 'Completed', value: p.completedAt ? fmtDateTime(p.completedAt) : '—' },
            { label: 'Attempts', value: p.attemptCount },
            { label: 'Failure reason', value: p.failureReason || '—' },
            { label: 'Mode', value: p.mode === 'SIMULATED_MANUAL' ? 'Simulated (no bank transfer is made)' : p.mode },
          ]}
        />
      )}
    </Modal>
  );
}

function CompleteDialog({ payout, onClose, onDone }) {
  const toast = useToast();
  const [ref, setRef] = useState('');
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState(null);

  async function submit(e) {
    e.preventDefault();
    setBusy(true);
    setError(null);
    try {
      await financeApi.completePayout(payout.id, ref.trim());
      toast.success(`Payout ${payout.payoutReference} marked as paid.`);
      onDone();
    } catch (err) {
      setError(err);
      setBusy(false);
    }
  }

  return (
    <Modal
      title="Mark payout as paid"
      onClose={busy ? () => {} : onClose}
      footer={
        <>
          <Button variant="ghost" onClick={onClose} disabled={busy}>
            Go back
          </Button>
          <Button type="submit" form="complete-form" loading={busy}>
            Mark as paid
          </Button>
        </>
      }
    >
      <form id="complete-form" className="stack" onSubmit={submit} noValidate>
        <p>
          Confirm that {money(payout.amount)} was transferred to {payout.businessName}. The transfer itself happens outside this app.
        </p>
        <TextField label="Bank transfer reference (optional)" maxLength={100} value={ref} onChange={(e) => setRef(e.target.value)} error={fieldError(error, 'transferReference')} />
        <FormAlert error={error} />
      </form>
    </Modal>
  );
}

function FailDialog({ payout, onClose, onDone }) {
  const toast = useToast();
  const [reason, setReason] = useState('');
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState(null);

  async function submit(e) {
    e.preventDefault();
    if (!reason.trim()) {
      setError({ message: 'Enter the reason the payout failed.' });
      return;
    }
    setBusy(true);
    setError(null);
    try {
      await financeApi.failPayout(payout.id, reason.trim());
      toast.success(`Payout ${payout.payoutReference} marked as failed. The amount is available again.`);
      onDone();
    } catch (err) {
      setError(err);
      setBusy(false);
    }
  }

  return (
    <Modal
      title="Mark payout as failed"
      onClose={busy ? () => {} : onClose}
      footer={
        <>
          <Button variant="ghost" onClick={onClose} disabled={busy}>
            Go back
          </Button>
          <Button type="submit" form="fail-form" variant="danger" loading={busy}>
            Mark as failed
          </Button>
        </>
      }
    >
      <form id="fail-form" className="stack" onSubmit={submit} noValidate>
        <p>The reserved amount of {money(payout.amount)} goes back to the vendor’s balance. You can retry the payout later.</p>
        <TextAreaField label="Reason" maxLength={500} value={reason} onChange={(e) => setReason(e.target.value)} error={fieldError(error, 'reason')} />
        <FormAlert error={error} />
      </form>
    </Modal>
  );
}

export function PayoutsTable({ vendorId, status, showVendor = true, refreshKey = 0 }) {
  const toast = useToast();
  const q = usePaged((p) => financeApi.payouts({ vendorId, status, ...p }), [vendorId, status, refreshKey]);
  const [detailId, setDetailId] = useState(null);
  const [complete, setComplete] = useState(null);
  const [fail, setFail] = useState(null);
  const [retrying, setRetrying] = useState(null);

  async function retry(p) {
    setRetrying(p.id);
    try {
      await financeApi.retryPayout(p.id);
      toast.success(`Payout ${p.payoutReference} is in progress again.`);
      q.reload();
    } catch (err) {
      toast.error(err.message);
    } finally {
      setRetrying(null);
    }
  }

  const done = () => {
    setComplete(null);
    setFail(null);
    q.reload();
  };

  const columns = [
    { header: 'Payout', key: 'payoutReference' },
    ...(showVendor ? [{ header: 'Vendor', key: 'businessName' }] : []),
    { header: 'Amount', align: 'right', render: (p) => money(p.amount) },
    { header: 'Status', render: (p) => <StatusBadge status={p.status} /> },
    { header: 'Attempts', key: 'attemptCount' },
    { header: 'Started', render: (p) => fmtDateTime(p.initiatedAt) },
    {
      header: 'Actions',
      render: (p) => (
        <div className="row-actions">
          <Button size="sm" variant="secondary" onClick={() => setDetailId(p.id)}>
            Details
          </Button>
          {p.status === 'INITIATED' && (
            <>
              <Button size="sm" onClick={() => setComplete(p)}>
                Mark paid
              </Button>
              <Button size="sm" variant="ghost" onClick={() => setFail(p)}>
                Mark failed
              </Button>
            </>
          )}
          {p.status === 'FAILED' && (
            <Button size="sm" variant="secondary" loading={retrying === p.id} onClick={() => retry(p)}>
              Retry
            </Button>
          )}
        </div>
      ),
    },
  ];

  return (
    <>
      <PagedTable q={q} columns={columns} caption="Vendor payouts" emptyTitle="No payouts" emptyText="Start a payout from a vendor’s finance page." />
      {detailId && <PayoutDetail id={detailId} onClose={() => setDetailId(null)} />}
      {complete && <CompleteDialog payout={complete} onClose={() => setComplete(null)} onDone={done} />}
      {fail && <FailDialog payout={fail} onClose={() => setFail(null)} onDone={done} />}
    </>
  );
}
