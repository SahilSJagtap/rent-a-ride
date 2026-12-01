import { useState } from 'react';
import { adminApi } from '../../api/endpoints';
import { usePaged } from '../../lib/hooks';
import { fmtDate, fmtDateTime, label, money } from '../../lib/format';
import { PageHeader, PagedTable, SelectField, StatusBadge } from '../../components/ui';

const BOOKING_STATUSES = ['PENDING_PAYMENT', 'CONFIRMED', 'PAYMENT_FAILED', 'CANCELLED', 'COMPLETED'];

export function AdminBookings() {
  const [status, setStatus] = useState('');
  const q = usePaged((p) => adminApi.bookings({ status: status || undefined, ...p }), [status]);
  const columns = [
    { header: 'Booking', key: 'bookingReference' },
    { header: 'Customer', key: 'customerName' },
    {
      header: 'Vehicle',
      render: (b) => (
        <div className="cell-stack">
          <span>{b.vehicleName}</span>
          <span className="muted">{b.registrationNumber}</span>
        </div>
      ),
    },
    { header: 'Pickup', render: (b) => fmtDateTime(b.pickupAt) },
    { header: 'Return', render: (b) => fmtDate(b.returnDate) },
    { header: 'Days', align: 'right', key: 'billableDays' },
    { header: 'Total', align: 'right', render: (b) => money(b.totalAmount) },
    { header: 'Status', render: (b) => <StatusBadge status={b.status} /> },
    { header: 'Booked on', render: (b) => fmtDateTime(b.createdAt) },
  ];
  return (
    <>
      <PageHeader title="Bookings" subtitle="All bookings, newest first." />
      <div className="filter-bar">
        <SelectField label="Status" value={status} onChange={(e) => setStatus(e.target.value)}>
          <option value="">All statuses</option>
          {BOOKING_STATUSES.map((s) => (
            <option key={s} value={s}>
              {label(s)}
            </option>
          ))}
        </SelectField>
      </div>
      <PagedTable q={q} columns={columns} caption="Bookings" emptyTitle="No bookings match" />
    </>
  );
}

export function AdminPayments() {
  const q = usePaged((p) => adminApi.payments(p), []);
  const columns = [
    { header: 'Payment', key: 'paymentReference' },
    { header: 'Booking id', key: 'bookingId' },
    { header: 'Method', render: (p) => label(p.method) },
    { header: 'Attempt', align: 'right', key: 'attemptNumber' },
    { header: 'Amount', align: 'right', render: (p) => money(p.amount) },
    { header: 'Result', render: (p) => <StatusBadge status={p.status} /> },
    { header: 'Booking status', render: (p) => <StatusBadge status={p.bookingStatus} /> },
    { header: 'Time', render: (p) => fmtDateTime(p.createdAt) },
  ];
  return (
    <>
      <PageHeader title="Payments" subtitle="Every payment attempt, newest first." />
      <PagedTable q={q} columns={columns} caption="Payments" emptyTitle="No payments yet" />
    </>
  );
}

export function AdminReviews() {
  const q = usePaged((p) => adminApi.reviews(p), []);
  const columns = [
    { header: 'Customer', key: 'customerName' },
    { header: 'Vehicle id', key: 'vehicleId' },
    { header: 'Booking id', key: 'bookingId' },
    { header: 'Rating', align: 'right', render: (r) => `${r.rating} / 5` },
    { header: 'Comment', render: (r) => r.comment || <span className="muted">No comment</span> },
    { header: 'Posted', render: (r) => fmtDateTime(r.createdAt) },
  ];
  return (
    <>
      <PageHeader title="Reviews" subtitle="Reviews customers left after finished rentals." />
      <PagedTable q={q} columns={columns} caption="Reviews" emptyTitle="No reviews yet" />
    </>
  );
}
