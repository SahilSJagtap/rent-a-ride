import { Link } from 'react-router-dom';
import { vendorApi } from '../../api/endpoints';
import { useAsync } from '../../lib/hooks';
import { fmtDateTime, money } from '../../lib/format';
import { ErrorNote, Facts, FormAlert, Loading, PageHeader, Panel, StatusBadge, Stats, btnClass } from '../../components/ui';

export default function VendorOverview() {
  const profile = useAsync(() => vendorApi.profile(), []);
  const vehicles = useAsync(() => vendorApi.vehicles({ size: 1 }), []);
  const bookings = useAsync(() => vendorApi.bookings({ size: 1 }), []);
  const finance = useAsync(() => vendorApi.financeSummary(), []);

  if (profile.loading && !profile.data) return <Loading />;
  if (profile.error && !profile.data) return <ErrorNote error={profile.error} onRetry={profile.reload} />;
  const p = profile.data;
  const approved = p.approvalStatus === 'APPROVED';

  return (
    <>
      <PageHeader title={p.businessName} subtitle="Your vendor desk" />

      {p.approvalStatus === 'PENDING' && (
        <FormAlert tone="info">Your account is waiting for administrator approval. You can list vehicles as soon as it is approved.</FormAlert>
      )}
      {p.approvalStatus === 'REJECTED' && (
        <FormAlert>Your vendor account was not approved, so you cannot list vehicles. Contact the platform administrator if you think this is a mistake.</FormAlert>
      )}

      <Panel title="Account">
        <Facts
          items={[
            { label: 'Business name', value: p.businessName },
            { label: 'Owner', value: `${p.fullName} (${p.email})` },
            { label: 'Approval', value: <StatusBadge status={p.approvalStatus} /> },
            { label: 'Reviewed on', value: p.reviewedAt ? fmtDateTime(p.reviewedAt) : 'Not reviewed yet' },
            { label: 'Registered on', value: fmtDateTime(p.createdAt) },
          ]}
        />
      </Panel>

      <Panel
        title="At a glance"
        actions={
          <>
            <Link to="/vendor/vehicles" className={btnClass('secondary', 'sm')}>
              Manage vehicles
            </Link>
            <Link to="/vendor/earnings" className={btnClass('secondary', 'sm')}>
              See earnings
            </Link>
          </>
        }
      >
        <Stats
          items={[
            { label: 'Vehicles listed', value: vehicles.data ? vehicles.data.totalElements : '—' },
            { label: 'Bookings received', value: bookings.data ? bookings.data.totalElements : '—' },
            { label: 'Balance to be paid out', value: finance.data ? money(finance.data.outstandingPayable) : '—', strong: true },
            { label: 'Paid out so far', value: finance.data ? money(finance.data.totalPaidOut) : '—' },
          ]}
        />
        {!approved && <p className="muted">Earnings appear after your first paid booking.</p>}
      </Panel>
    </>
  );
}
