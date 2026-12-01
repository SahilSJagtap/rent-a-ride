import { useState } from 'react';
import { adminApi } from '../../api/endpoints';
import { usePaged } from '../../lib/hooks';
import { money } from '../../lib/format';
import { Button, ConfirmDialog, PageHeader, PagedTable, StatusBadge } from '../../components/ui';
import Plate from '../../components/Plate';
import { useToast } from '../../components/Toast';

export default function AdminVehicles() {
  const toast = useToast();
  const q = usePaged((p) => adminApi.vehicles(p), []);
  const [action, setAction] = useState(null); // { vehicle, kind }
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState(null);

  async function run() {
    setBusy(true);
    setError(null);
    try {
      if (action.kind === 'suspend') await adminApi.suspendVehicle(action.vehicle.id);
      else await adminApi.reinstateVehicle(action.vehicle.id);
      toast.success(action.kind === 'suspend' ? 'Vehicle suspended.' : 'Vehicle reinstated. The vendor can activate it again.');
      setAction(null);
      q.reload();
    } catch (err) {
      setError(err);
    } finally {
      setBusy(false);
    }
  }

  const columns = [
    {
      header: 'Vehicle',
      render: (v) => (
        <div className="cell-stack">
          <strong>
            {v.brand} {v.model}
          </strong>
          <Plate number={v.registrationNumber} />
        </div>
      ),
    },
    { header: 'Vendor', key: 'vendorName' },
    { header: 'Type', render: (v) => (v.category === 'BIKE' ? 'Bike' : 'Car') },
    { header: 'Pickup point', render: (v) => `${v.pickupPointName}, ${v.cityName}` },
    { header: 'Price per day', align: 'right', render: (v) => money(v.dailyRate) },
    { header: 'Status', render: (v) => <StatusBadge status={v.status} /> },
    {
      header: 'Action',
      render: (v) =>
        v.status === 'SUSPENDED' ? (
          <Button size="sm" variant="secondary" onClick={() => { setError(null); setAction({ vehicle: v, kind: 'reinstate' }); }}>
            Reinstate
          </Button>
        ) : (
          <Button size="sm" variant="ghost" onClick={() => { setError(null); setAction({ vehicle: v, kind: 'suspend' }); }}>
            Suspend
          </Button>
        ),
    },
  ];

  return (
    <>
      <PageHeader title="Vehicles" subtitle="Every vehicle on the platform, newest first." />
      <PagedTable q={q} columns={columns} caption="Vehicles" />
      {action && (
        <ConfirmDialog
          title={action.kind === 'suspend' ? 'Suspend this vehicle?' : 'Reinstate this vehicle?'}
          confirmLabel={action.kind === 'suspend' ? 'Suspend vehicle' : 'Reinstate vehicle'}
          danger={action.kind === 'suspend'}
          busy={busy}
          error={error}
          onConfirm={run}
          onClose={() => setAction(null)}
        >
          {action.kind === 'suspend' ? (
            <p>
              {action.vehicle.brand} {action.vehicle.model} disappears from search and cannot be booked or edited by its vendor until you reinstate it.
            </p>
          ) : (
            <p>The vehicle returns to Inactive. The vendor then sets it to Active when they are ready to take bookings.</p>
          )}
        </ConfirmDialog>
      )}
    </>
  );
}
