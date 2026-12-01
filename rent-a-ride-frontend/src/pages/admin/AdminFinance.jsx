import { useState } from 'react';
import { financeApi } from '../../api/endpoints';
import { useAsync, usePaged } from '../../lib/hooks';
import { fmtDateTime, money } from '../../lib/format';
import {
  Button,
  ConfirmDialog,
  ErrorNote,
  Facts,
  FormAlert,
  Loading,
  PageHeader,
  PagedTable,
  Panel,
  StatusBadge,
  Stats,
  TextField,
} from '../../components/ui';
import { useToast } from '../../components/Toast';

function Summary() {
  const q = useAsync(() => financeApi.summary(), []);
  if (q.loading && !q.data) return <Loading />;
  if (q.error && !q.data) return <ErrorNote error={q.error} onRetry={q.reload} />;
  const s = q.data;
  return (
    <div className="stack-lg">
      <Stats
        items={[
          { label: 'Owed to vendors', value: money(s.totalOutstandingBalance), strong: true, hint: 'Balance not yet paid out or reserved.' },
          { label: 'Platform commission', value: money(s.totalPlatformCommission) },
          { label: 'Paid by customers', value: money(s.grossSuccessfulPayments) },
          { label: 'Paid out to vendors', value: money(s.totalPaidOut) },
        ]}
      />
      <Facts
        items={[
          { label: 'Current commission rate', value: `${Number(s.currentCommissionPercent)}%` },
          { label: 'Refunded to customers', value: money(s.refundedGrossAmount) },
          { label: 'Vendor earnings (net)', value: money(s.totalVendorEarnings) },
          { label: 'Ready for payout', value: money(s.eligibleEarnings) },
          { label: 'Waiting for completion', value: money(s.pendingEarnings) },
          { label: 'On hold (cancelled bookings)', value: money(s.heldCancelledEarnings) },
          { label: 'Adjustments', value: money(s.adjustmentsTotal) },
          { label: 'Payouts in progress', value: money(s.reservedInProgress) },
          { label: 'Failed payouts (released)', value: money(s.failedPayoutsAmount) },
        ]}
      />
    </div>
  );
}

function Commission() {
  const toast = useToast();
  const current = useAsync(() => financeApi.commission(), []);
  const history = usePaged((p) => financeApi.commissionHistory(p), [current.data?.id], 5);
  const [rate, setRate] = useState('');
  const [error, setError] = useState('');
  const [confirm, setConfirm] = useState(false);
  const [busy, setBusy] = useState(false);
  const [apiError, setApiError] = useState(null);

  function review(e) {
    e.preventDefault();
    const n = Number(rate);
    if (rate === '' || !Number.isFinite(n) || n < 0 || n > 100 || !/^\d{1,3}(\.\d{1,2})?$/.test(rate)) {
      setError('Enter a rate from 0 to 100 with at most 2 decimals.');
      return;
    }
    setError('');
    setApiError(null);
    setConfirm(true);
  }

  async function save() {
    setBusy(true);
    setApiError(null);
    try {
      await financeApi.updateCommission(Number(rate));
      toast.success(`Commission rate is now ${Number(rate)}%.`);
      setConfirm(false);
      setRate('');
      current.reload();
      history.reload();
    } catch (err) {
      setApiError(err);
    } finally {
      setBusy(false);
    }
  }

  return (
    <div className="stack-lg">
      {current.loading && !current.data && <Loading />}
      <ErrorNote error={current.error} onRetry={current.reload} />
      {current.data && (
        <Stats items={[{ label: 'Current commission rate', value: `${Number(current.data.ratePercent)}%`, strong: true, hint: `Set on ${fmtDateTime(current.data.createdAt)}` }]} />
      )}
      <form className="inline-form" onSubmit={review} noValidate>
        <TextField label="New rate (%)" type="number" min="0" max="100" step="0.01" inputMode="decimal" value={rate} onChange={(e) => setRate(e.target.value)} error={error} hint="Applies to payments made after the change. Bookings already paid keep their rate." />
        <Button type="submit" disabled={rate === ''}>
          Review change
        </Button>
      </form>
      <div>
        <h3>Rate history</h3>
        <PagedTable
          q={history}
          caption="Commission rate history"
          columns={[
            { header: 'Rate', align: 'right', render: (c) => `${Number(c.ratePercent)}%` },
            { header: 'Status', render: (c) => <StatusBadge status={c.active ? 'ACTIVE' : 'INACTIVE'} /> },
            { header: 'Changed by (user id)', render: (c) => c.createdById ?? 'System' },
            { header: 'Changed on', render: (c) => fmtDateTime(c.createdAt) },
          ]}
        />
      </div>
      {confirm && (
        <ConfirmDialog title="Change the commission rate?" confirmLabel={`Set rate to ${Number(rate)}%`} busy={busy} error={apiError} onConfirm={save} onClose={() => setConfirm(false)}>
          <p>The platform will keep {Number(rate)}% of every payment made from now on. Bookings that are already paid keep their current rate.</p>
        </ConfirmDialog>
      )}
    </div>
  );
}

export default function AdminFinance() {
  return (
    <>
      <PageHeader title="Finance" subtitle="Money in, commission kept, and what is owed to vendors." />
      <FormAlert tone="info">Payouts are simulated and recorded by hand. This system does not move money in any bank.</FormAlert>
      <Panel title="Summary">
        <Summary />
      </Panel>
      <Panel title="Commission rate">
        <Commission />
      </Panel>
    </>
  );
}
