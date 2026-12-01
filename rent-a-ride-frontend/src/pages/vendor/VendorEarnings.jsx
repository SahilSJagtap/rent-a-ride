import { useState } from 'react';
import { vendorApi } from '../../api/endpoints';
import { useAsync, usePaged } from '../../lib/hooks';
import { fmtDateTime, money } from '../../lib/format';
import {
  Button,
  ErrorNote,
  Facts,
  Loading,
  Modal,
  PageHeader,
  PagedTable,
  StatusBadge,
  Tabs,
} from '../../components/ui';
import { VendorSummaryView } from '../../components/Finance';

function Summary() {
  const q = useAsync(() => vendorApi.financeSummary(), []);
  if (q.loading && !q.data) return <Loading />;
  if (q.error && !q.data) return <ErrorNote error={q.error} onRetry={q.reload} />;
  return <VendorSummaryView s={q.data} />;
}

function PerBooking() {
  const q = usePaged((p) => vendorApi.financeBookings(p), []);
  const columns = [
    { header: 'Booking', key: 'bookingReference' },
    { header: 'Booking status', render: (r) => <StatusBadge status={r.bookingStatus} /> },
    { header: 'Customer paid', align: 'right', render: (r) => money(r.grossAmount) },
    { header: 'Commission', align: 'right', render: (r) => `${money(r.commissionAmount)} (${Number(r.commissionPercent)}%)` },
    { header: 'Your earning', align: 'right', render: (r) => money(r.vendorEarning) },
    { header: 'Record', render: (r) => <StatusBadge status={r.status} /> },
    { header: 'Payout ready', render: (r) => (r.eligibleForPayout ? 'Yes' : 'No') },
    { header: 'Recorded on', render: (r) => fmtDateTime(r.createdAt) },
  ];
  return <PagedTable q={q} columns={columns} caption="Earnings per booking" emptyTitle="No earnings yet" emptyText="A booking appears here after the customer pays." />;
}

function PayoutDetail({ id, onClose }) {
  const q = useAsync(() => vendorApi.payout(id), [id]);
  return (
    <Modal title="Payout details" onClose={onClose} footer={<Button variant="secondary" onClick={onClose}>Close</Button>}>
      {q.loading && !q.data && <Loading />}
      <ErrorNote error={q.error} onRetry={q.reload} />
      {q.data && (
        <Facts
          items={[
            { label: 'Reference', value: q.data.payoutReference },
            { label: 'Amount', value: money(q.data.amount) },
            { label: 'Status', value: <StatusBadge status={q.data.status} /> },
            { label: 'Bank transfer reference', value: q.data.transferReference || 'Not provided yet' },
            { label: 'Started', value: fmtDateTime(q.data.initiatedAt) },
            { label: 'Completed', value: q.data.completedAt ? fmtDateTime(q.data.completedAt) : '—' },
            { label: 'Attempts', value: q.data.attemptCount },
            ...(q.data.failureReason ? [{ label: 'Failure reason', value: q.data.failureReason }] : []),
          ]}
        />
      )}
    </Modal>
  );
}

function Payouts() {
  const q = usePaged((p) => vendorApi.payouts(p), []);
  const [openId, setOpenId] = useState(null);
  const columns = [
    { header: 'Payout', key: 'payoutReference' },
    { header: 'Amount', align: 'right', render: (r) => money(r.amount) },
    { header: 'Status', render: (r) => <StatusBadge status={r.status} /> },
    { header: 'Started', render: (r) => fmtDateTime(r.initiatedAt) },
    { header: 'Completed', render: (r) => (r.completedAt ? fmtDateTime(r.completedAt) : '—') },
    {
      header: 'Details',
      render: (r) => (
        <Button size="sm" variant="secondary" onClick={() => setOpenId(r.id)}>
          View
        </Button>
      ),
    },
  ];
  return (
    <>
      <PagedTable q={q} columns={columns} caption="Payouts" emptyTitle="No payouts yet" emptyText="Payouts are started by an administrator once you have a balance." />
      {openId && <PayoutDetail id={openId} onClose={() => setOpenId(null)} />}
    </>
  );
}

export default function VendorEarnings() {
  const [tab, setTab] = useState('summary');
  return (
    <>
      <PageHeader title="Earnings" subtitle="What customers paid, the platform commission and what has been paid out to you." />
      <Tabs
        value={tab}
        onChange={setTab}
        tabs={[
          { id: 'summary', label: 'Summary' },
          { id: 'bookings', label: 'Per booking' },
          { id: 'payouts', label: 'Payouts' },
        ]}
      />
      <div className="tab-body">
        {tab === 'summary' && <Summary />}
        {tab === 'bookings' && <PerBooking />}
        {tab === 'payouts' && <Payouts />}
      </div>
    </>
  );
}
