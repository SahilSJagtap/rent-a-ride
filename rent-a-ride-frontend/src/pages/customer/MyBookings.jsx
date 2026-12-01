import { Link } from 'react-router-dom';
import { customerApi } from '../../api/endpoints';
import { usePaged } from '../../lib/hooks';
import { fmtDate, fmtDateTime, money } from '../../lib/format';
import { PageHeader, PagedTable, StatusBadge, btnClass } from '../../components/ui';

export default function MyBookings() {
  const q = usePaged((p) => customerApi.bookings(p), []);
  const columns = [
    { header: 'Booking', render: (b) => <Link to={`/account/bookings/${b.id}`}>{b.bookingReference}</Link> },
    { header: 'Vehicle', render: (b) => b.vehicleName },
    { header: 'Pickup', render: (b) => fmtDateTime(b.pickupAt) },
    { header: 'Return', render: (b) => fmtDate(b.returnDate) },
    { header: 'Total', align: 'right', render: (b) => money(b.totalAmount) },
    { header: 'Status', render: (b) => <StatusBadge status={b.status} /> },
    {
      header: 'Action',
      render: (b) => (
        <Link to={`/account/bookings/${b.id}`} className={btnClass('secondary', 'sm')}>
          {b.status === 'PENDING_PAYMENT' ? 'Pay now' : 'Open'}
        </Link>
      ),
    },
  ];
  return (
    <>
      <PageHeader
        title="My bookings"
        subtitle="Bookings you have not paid for are released after the payment window."
        actions={
          <Link to="/vehicles" className={btnClass('primary')}>
            Find a vehicle
          </Link>
        }
      />
      <PagedTable q={q} columns={columns} caption="My bookings" emptyTitle="You have no bookings yet" emptyText="Find a vehicle, pick your dates and book it." />
    </>
  );
}
