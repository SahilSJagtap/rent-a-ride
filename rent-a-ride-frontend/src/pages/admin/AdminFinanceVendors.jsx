import { useEffect, useRef, useState } from 'react';
import { Link, useParams } from 'react-router-dom';
import { financeApi } from '../../api/endpoints';
import { useAsync, usePaged } from '../../lib/hooks';
import { fmtDateTime, label, money, uuid } from '../../lib/format';
import {
  Button,
  DataTable,
  Empty,
  ErrorNote,
  FormAlert,
  Loading,
  Modal,
  PageHeader,
  PagedTable,
  SelectField,
  Tabs,
  TextAreaField,
  TextField,
  btnClass,
  fieldError,
} from '../../components/ui';
import { VendorSummaryView } from '../../components/Finance';
import { BookingFinancialsTable, PayoutsTable } from '../../components/FinanceTables';
import { useToast } from '../../components/Toast';

// ---------- list of vendors that have money waiting ----------
export function AdminFinanceVendors() {
  const q = useAsync(() => financeApi.eligibleVendors(), []);
  return (
    <>
      <PageHeader
        title="Vendor balances"
        subtitle="Approved, active vendors who are owed money, largest balance first. To open any other vendor, use the Finance button on the Vendors page."
      />
      {q.loading && !q.data && <Loading />}
      <ErrorNote error={q.error} onRetry={q.reload} />
      {q.data && q.data.length === 0 && <Empty title="No vendor is owed money right now">A vendor appears here once a booking is completed.</Empty>}
      {q.data && q.data.length > 0 && (
        <DataTable
          rowKey="vendorId"
          caption="Vendors with a balance"
          rows={q.data}
          columns={[
            { header: 'Vendor', render: (v) => <Link to={`/admin/finance/vendors/${v.vendorId}`}>{v.businessName}</Link> },
            { header: 'Email', key: 'email' },
            { header: 'Ready for payout', align: 'right', render: (v) => money(v.eligibleEarnings) },
            { header: 'Adjustments', align: 'right', render: (v) => money(v.adjustmentsTotal) },
            { header: 'Paid or reserved', align: 'right', render: (v) => money(v.paidOrReserved) },
            { header: 'Balance', align: 'right', render: (v) => <strong>{money(v.outstandingPayable)}</strong> },
            {
              header: 'Action',
              render: (v) => (
                <Link to={`/admin/finance/vendors/${v.vendorId}`} className={btnClass('secondary', 'sm')}>
                  Open
                </Link>
              ),
            },
          ]}
        />
      )}
    </>
  );
}

// ---------- start a payout ----------
function PayoutDialog({ vendorId, summary, onClose, onDone }) {
  const toast = useToast();
  // One key per opened dialog: a double click or a network retry cannot create two payouts.
  const key = useRef(null);
  if (key.current === null) key.current = uuid();
  const [amount, setAmount] = useState(String(Number(summary.outstandingPayable) || ''));
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState(null);

  async function submit(e) {
    e.preventDefault();
    const n = Number(amount);
    if (!(n > 0) || !/^\d{1,10}(\.\d{1,2})?$/.test(amount)) {
      setError({ message: 'Enter an amount greater than 0 with at most 2 decimals.' });
      return;
    }
    setBusy(true);
    setError(null);
    try {
      const p = await financeApi.initiatePayout(vendorId, n, key.current);
      toast.success(`Payout ${p.payoutReference} started for ${money(p.amount)}.`);
      onDone();
    } catch (err) {
      setError(err);
      setBusy(false);
    }
  }

  return (
    <Modal
      title="Start a payout"
      onClose={busy ? () => {} : onClose}
      footer={
        <>
          <Button variant="ghost" onClick={onClose} disabled={busy}>
            Go back
          </Button>
          <Button type="submit" form="payout-form" loading={busy}>
            Start payout
          </Button>
        </>
      }
    >
      <form id="payout-form" className="stack" onSubmit={submit} noValidate>
        <p>
          {summary.businessName} is owed <strong>{money(summary.outstandingPayable)}</strong>. Starting a payout reserves the amount. Mark it as paid after you transfer the money.
        </p>
        <TextField label="Amount (INR)" type="number" min="0.01" step="0.01" inputMode="decimal" value={amount} onChange={(e) => setAmount(e.target.value)} error={fieldError(error, 'amount')} />
        <FormAlert error={error} />
      </form>
    </Modal>
  );
}

// ---------- adjustments ----------
function AdjustmentDialog({ vendorId, onClose, onDone }) {
  const toast = useToast();
  const [form, setForm] = useState({ amount: '', type: 'CORRECTION', bookingId: '', reason: '' });
  const [errors, setErrors] = useState({});
  const [error, setError] = useState(null);
  const [busy, setBusy] = useState(false);
  const err = (k) => errors[k] || fieldError(error, k);

  async function submit(e) {
    e.preventDefault();
    const next = {};
    const n = Number(form.amount);
    if (form.amount === '' || !Number.isFinite(n) || n === 0) next.amount = 'Enter a positive or negative amount. Zero is not allowed.';
    else if (!/^-?\d{1,10}(\.\d{1,2})?$/.test(form.amount)) next.amount = 'Use at most 2 decimals.';
    if (!form.reason.trim()) next.reason = 'Enter a reason.';
    setErrors(next);
    setError(null);
    if (Object.keys(next).length) return;
    setBusy(true);
    try {
      await financeApi.createAdjustment(vendorId, {
        amount: n,
        type: form.type,
        bookingId: form.bookingId ? Number(form.bookingId) : null,
        reason: form.reason.trim(),
      });
      toast.success('Adjustment recorded.');
      onDone();
    } catch (e2) {
      setError(e2);
      setBusy(false);
    }
  }

  return (
    <Modal
      title="Add an adjustment"
      onClose={busy ? () => {} : onClose}
      footer={
        <>
          <Button variant="ghost" onClick={onClose} disabled={busy}>
            Go back
          </Button>
          <Button type="submit" form="adjustment-form" loading={busy}>
            Record adjustment
          </Button>
        </>
      }
    >
      <form id="adjustment-form" className="stack" onSubmit={submit} noValidate>
        <TextField label="Amount (INR)" type="number" step="0.01" inputMode="decimal" value={form.amount} onChange={(e) => setForm({ ...form, amount: e.target.value })} error={err('amount')} hint="A positive amount adds to what the vendor is owed. A negative amount deducts from it." />
        <SelectField label="Type" value={form.type} onChange={(e) => setForm({ ...form, type: e.target.value })} error={err('type')}>
          <option value="CORRECTION">Correction</option>
          <option value="REFUND">Refund</option>
        </SelectField>
        <TextField label="Booking id (optional)" type="number" min="1" value={form.bookingId} onChange={(e) => setForm({ ...form, bookingId: e.target.value })} error={err('bookingId')} hint="Link the adjustment to one of this vendor’s bookings." />
        <TextAreaField label="Reason" maxLength={500} value={form.reason} onChange={(e) => setForm({ ...form, reason: e.target.value })} error={err('reason')} />
        <FormAlert error={error} />
      </form>
    </Modal>
  );
}

function Adjustments({ vendorId, refreshKey, onChanged }) {
  const q = usePaged((p) => financeApi.adjustments(vendorId, p), [vendorId, refreshKey]);
  const [open, setOpen] = useState(false);
  return (
    <div className="stack">
      <div>
        <Button size="sm" onClick={() => setOpen(true)}>
          Add an adjustment
        </Button>
      </div>
      <PagedTable
        q={q}
        caption="Adjustments"
        emptyTitle="No adjustments"
        emptyText="Adjustments correct what a vendor is owed."
        columns={[
          { header: 'Amount', align: 'right', render: (a) => money(a.amount) },
          { header: 'Type', render: (a) => label(a.type) },
          { header: 'Booking id', render: (a) => a.bookingId ?? '—' },
          { header: 'Reason', key: 'reason' },
          { header: 'Added by (user id)', key: 'createdById' },
          { header: 'Added on', render: (a) => fmtDateTime(a.createdAt) },
        ]}
      />
      {open && (
        <AdjustmentDialog
          vendorId={vendorId}
          onClose={() => setOpen(false)}
          onDone={() => {
            setOpen(false);
            onChanged();
          }}
        />
      )}
    </div>
  );
}

// ---------- one vendor ----------
export function AdminVendorFinance() {
  const { vendorId } = useParams();
  const [tab, setTab] = useState('summary');
  const [version, setVersion] = useState(0);
  const [payoutOpen, setPayoutOpen] = useState(false);
  const summary = useAsync(() => financeApi.vendorSummary(vendorId), [vendorId, version]);

  useEffect(() => {
    setTab('summary');
  }, [vendorId]);

  if (summary.loading && !summary.data) return <Loading />;
  if (summary.error && !summary.data) {
    return (
      <>
        <ErrorNote error={summary.error} onRetry={summary.reload} />
        <Link to="/admin/finance/vendors">Back to vendor balances</Link>
      </>
    );
  }
  const s = summary.data;
  const changed = () => setVersion((v) => v + 1);

  return (
    <>
      <PageHeader
        title={s.businessName}
        subtitle="Finance for this vendor"
        actions={
          <Button disabled={!(Number(s.outstandingPayable) > 0)} onClick={() => setPayoutOpen(true)} title={Number(s.outstandingPayable) > 0 ? undefined : 'Nothing is owed to this vendor right now'}>
            Start a payout
          </Button>
        }
      />
      <Tabs
        value={tab}
        onChange={setTab}
        tabs={[
          { id: 'summary', label: 'Summary' },
          { id: 'bookings', label: 'Bookings' },
          { id: 'adjustments', label: 'Adjustments' },
          { id: 'payouts', label: 'Payouts' },
        ]}
      />
      <div className="tab-body">
        {tab === 'summary' && <VendorSummaryView s={s} />}
        {tab === 'bookings' && <BookingFinancialsTable vendorId={vendorId} showVendor={false} />}
        {tab === 'adjustments' && <Adjustments vendorId={vendorId} refreshKey={version} onChanged={changed} />}
        {tab === 'payouts' && <PayoutsTable vendorId={vendorId} showVendor={false} refreshKey={version} />}
      </div>
      {payoutOpen && (
        <PayoutDialog
          vendorId={vendorId}
          summary={s}
          onClose={() => setPayoutOpen(false)}
          onDone={() => {
            setPayoutOpen(false);
            setTab('payouts');
            changed();
          }}
        />
      )}
    </>
  );
}
