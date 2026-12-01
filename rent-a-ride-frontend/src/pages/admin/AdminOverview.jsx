import { Link } from 'react-router-dom';
import { adminApi } from '../../api/endpoints';
import { useAsync } from '../../lib/hooks';
import { money } from '../../lib/format';
import { ErrorNote, FormAlert, Loading, PageHeader, Panel, Stats, btnClass } from '../../components/ui';

export default function AdminOverview() {
  const q = useAsync(() => adminApi.stats(), []);
  if (q.loading && !q.data) return <Loading />;
  if (q.error && !q.data) return <ErrorNote error={q.error} onRetry={q.reload} />;
  const s = q.data;
  return (
    <>
      <PageHeader title="Overview" subtitle="A snapshot of the whole platform." />
      {s.pendingVendors > 0 && (
        <FormAlert tone="info">
          {s.pendingVendors} vendor {s.pendingVendors === 1 ? 'account is' : 'accounts are'} waiting for approval.{' '}
          <Link to="/admin/vendors">Review vendors</Link>
        </FormAlert>
      )}
      <Panel title="People and vehicles">
        <Stats
          items={[
            { label: 'Users', value: s.totalUsers },
            { label: 'Customers', value: s.totalCustomers },
            { label: 'Vendors', value: s.totalVendors },
            { label: 'Vendors waiting for approval', value: s.pendingVendors, strong: s.pendingVendors > 0 },
            { label: 'Vehicles', value: s.totalVehicles },
          ]}
        />
      </Panel>
      <Panel title="Bookings" actions={<Link to="/admin/bookings" className={btnClass('secondary', 'sm')}>See all bookings</Link>}>
        <Stats
          items={[
            { label: 'All bookings', value: s.totalBookings },
            { label: 'Confirmed', value: s.confirmedBookings },
            { label: 'Completed', value: s.completedBookings },
            { label: 'Cancelled', value: s.cancelledBookings },
            { label: 'Revenue', value: money(s.totalRevenue), strong: true },
          ]}
        />
      </Panel>
    </>
  );
}
