import { useState } from 'react';
import { vendorApi } from '../../api/endpoints';
import { usePaged } from '../../lib/hooks';
import { fmtDate, fmtDateTime, money, todayISO } from '../../lib/format';
import { Button, ConfirmDialog, PageHeader, PagedTable, StatusBadge } from '../../components/ui';
import { useToast } from '../../components/Toast';

export default function VendorBookings() {
  const toast = useToast();
  const q = usePaged((p) => vendorApi.bookings(p), []);
  const [target, setTarget] = useState(null);
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState(null);
  const today = todayISO();

  async function complete() {
    setBusy(true);
    setError(null);
    try {
      await vendorApi.completeBooking(target.id);
      toast.success(`Booking ${target.bookingReference} marked as completed.`);
      setTarget(null);
      q.reload();
    } catch (err) {
      setError(err);
    } finally {
      setBusy(false);
    }
  }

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
    { header: 'Total', align: 'right', render: (b) => money(b.totalAmount) },
    { header: 'Status', render: (b) => <StatusBadge status={b.status} /> },
    {
      header: 'Action',
      render: (b) =>
        b.status === 'CONFIRMED' ? (
          <div className="cell-stack">
            <Button size="sm" variant="secondary" onClick={() => setTarget(b)}>
              Mark completed
            </Button>
            {b.returnDate > today && <span className="muted">From {fmtDate(b.returnDate)}</span>}
          </div>
        ) : (
          <span className="muted">—</span>
        ),
    },
  ];

  return (
    <>
      <PageHeader title="Bookings" subtitle="Mark a paid booking as completed on or after its return date. Completed bookings become eligible for payout." />
      <PagedTable q={q} columns={columns} caption="Bookings for my vehicles" emptyTitle="No bookings yet" emptyText="Bookings for your vehicles appear here." />
      {target && (
        <ConfirmDialog title="Mark this booking as completed?" confirmLabel="Mark completed" busy={busy} error={error} onConfirm={complete} onClose={() => setTarget(null)}>
          <p>
            Confirm that {target.customerName} returned {target.vehicleName}. This makes your earnings for booking {target.bookingReference} eligible for payout and lets the customer review the rental.
          </p>
        </ConfirmDialog>
      )}
    </>
  );
}
