import { useState } from 'react';
import { vendorApi } from '../../api/endpoints';
import { useAsync, useCities, usePaged, usePickupPoints } from '../../lib/hooks';
import { money } from '../../lib/format';
import {
  Button,
  ConfirmDialog,
  FormAlert,
  Modal,
  PageHeader,
  PagedTable,
  SelectField,
  StatusBadge,
  TextAreaField,
  TextField,
  fieldError,
} from '../../components/ui';
import Plate from '../../components/Plate';
import { useToast } from '../../components/Toast';

const EMPTY = {
  registrationNumber: '',
  brand: '',
  model: '',
  category: 'CAR',
  dailyRate: '',
  status: 'ACTIVE',
  imageUrl: '',
  description: '',
  cityId: '',
  pickupPointId: '',
};

function VehicleForm({ vehicle, onClose, onSaved }) {
  const toast = useToast();
  const editing = Boolean(vehicle);
  const [form, setForm] = useState(
    vehicle
      ? {
          registrationNumber: vehicle.registrationNumber,
          brand: vehicle.brand,
          model: vehicle.model,
          category: vehicle.category,
          dailyRate: String(vehicle.dailyRate),
          status: vehicle.status,
          imageUrl: vehicle.imageUrl || '',
          description: vehicle.description || '',
          cityId: String(vehicle.cityId),
          pickupPointId: String(vehicle.pickupPointId),
        }
      : EMPTY
  );
  const [errors, setErrors] = useState({});
  const [error, setError] = useState(null);
  const [busy, setBusy] = useState(false);
  const cities = useCities();
  const points = usePickupPoints(form.cityId);

  const set = (k) => (e) => setForm((f) => ({ ...f, [k]: e.target.value }));
  const err = (k) => errors[k] || fieldError(error, k);

  function validate() {
    const e = {};
    if (!form.registrationNumber.trim()) e.registrationNumber = 'Enter the registration number.';
    if (!form.brand.trim()) e.brand = 'Enter the brand.';
    if (!form.model.trim()) e.model = 'Enter the model.';
    if (!form.pickupPointId) e.pickupPointId = 'Choose a pickup point.';
    const rate = Number(form.dailyRate);
    if (!form.dailyRate || !(rate > 0)) e.dailyRate = 'Enter a price greater than 0.';
    else if (!/^\d{1,8}(\.\d{1,2})?$/.test(form.dailyRate)) e.dailyRate = 'Use at most 8 digits and 2 decimals.';
    return e;
  }

  async function submit(ev) {
    ev.preventDefault();
    const e = validate();
    setErrors(e);
    setError(null);
    if (Object.keys(e).length) return;
    setBusy(true);
    const body = {
      pickupPointId: Number(form.pickupPointId),
      registrationNumber: form.registrationNumber.trim(),
      brand: form.brand.trim(),
      model: form.model.trim(),
      category: form.category,
      dailyRate: Number(form.dailyRate),
      status: form.status,
      imageUrl: form.imageUrl.trim() || null,
      description: form.description.trim() || null,
    };
    try {
      if (editing) await vendorApi.updateVehicle(vehicle.id, body);
      else await vendorApi.createVehicle(body);
      toast.success(editing ? 'Vehicle updated.' : 'Vehicle added.');
      onSaved();
    } catch (e2) {
      setError(e2);
      setBusy(false);
    }
  }

  return (
    <Modal
      wide
      title={editing ? 'Edit vehicle' : 'Add a vehicle'}
      onClose={onClose}
      footer={
        <>
          <Button variant="ghost" onClick={onClose} disabled={busy}>
            Go back
          </Button>
          <Button type="submit" form="vehicle-form" loading={busy}>
            {editing ? 'Save changes' : 'Add vehicle'}
          </Button>
        </>
      }
    >
      <form id="vehicle-form" className="form-grid" onSubmit={submit} noValidate>
        <TextField label="Registration number" value={form.registrationNumber} onChange={set('registrationNumber')} error={err('registrationNumber')} hint="For example MH12AB1234." />
        <SelectField label="Type" value={form.category} onChange={set('category')} error={err('category')}>
          <option value="CAR">Car</option>
          <option value="BIKE">Bike</option>
        </SelectField>
        <TextField label="Brand" value={form.brand} onChange={set('brand')} error={err('brand')} />
        <TextField label="Model" value={form.model} onChange={set('model')} error={err('model')} />
        <TextField label="Price per day (INR)" type="number" min="0.01" step="0.01" inputMode="decimal" value={form.dailyRate} onChange={set('dailyRate')} error={err('dailyRate')} hint="Changing the price never changes existing bookings." />
        <SelectField label="Listing status" value={form.status} onChange={set('status')} error={err('status')} disabled={vehicle?.status === 'SUSPENDED'}>
          <option value="ACTIVE">Active (can be booked)</option>
          <option value="DRAFT">Draft (hidden)</option>
          <option value="INACTIVE">Inactive (hidden)</option>
          {vehicle?.status === 'SUSPENDED' && <option value="SUSPENDED">Suspended by administrator</option>}
        </SelectField>
        <SelectField label="City" value={form.cityId} onChange={(e) => setForm((f) => ({ ...f, cityId: e.target.value, pickupPointId: '' }))}>
          <option value="">Choose a city</option>
          {(cities.data || []).map((c) => (
            <option key={c.id} value={c.id}>
              {c.name}, {c.state}
            </option>
          ))}
        </SelectField>
        <SelectField label="Pickup point" value={form.pickupPointId} onChange={set('pickupPointId')} error={err('pickupPointId')} disabled={!form.cityId}>
          <option value="">{form.cityId ? 'Choose a pickup point' : 'Choose a city first'}</option>
          {(points.data || []).map((p) => (
            <option key={p.id} value={p.id}>
              {p.name}
            </option>
          ))}
        </SelectField>
        <TextField className="span-2" label="Image link (optional)" type="url" placeholder="https://" value={form.imageUrl} onChange={set('imageUrl')} error={err('imageUrl')} />
        <TextAreaField className="span-2" label="Description (optional)" maxLength={1000} value={form.description} onChange={set('description')} error={err('description')} />
        <div className="span-2">
          <FormAlert error={error} />
        </div>
      </form>
    </Modal>
  );
}

export default function VendorVehicles() {
  const toast = useToast();
  const profile = useAsync(() => vendorApi.profile(), []);
  const q = usePaged((p) => vendorApi.vehicles(p), []);
  const [form, setForm] = useState(null); // null | { vehicle? }
  const [removing, setRemoving] = useState(null);
  const [busy, setBusy] = useState(false);
  const [removeError, setRemoveError] = useState(null);

  const approved = profile.data?.approvalStatus === 'APPROVED';

  async function remove() {
    setBusy(true);
    setRemoveError(null);
    try {
      await vendorApi.removeVehicle(removing.id);
      toast.success('Vehicle removed from listings.');
      setRemoving(null);
      q.reload();
    } catch (err) {
      setRemoveError(err);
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
    { header: 'Type', render: (v) => (v.category === 'BIKE' ? 'Bike' : 'Car') },
    { header: 'Pickup point', render: (v) => `${v.pickupPointName}, ${v.cityName}` },
    { header: 'Price per day', align: 'right', render: (v) => money(v.dailyRate) },
    { header: 'Status', render: (v) => <StatusBadge status={v.status} /> },
    {
      header: 'Actions',
      render: (v) => (
        <div className="row-actions">
          <Button size="sm" variant="secondary" disabled={!approved || v.status === 'SUSPENDED'} title={v.status === 'SUSPENDED' ? 'Suspended by an administrator' : undefined} onClick={() => setForm({ vehicle: v })}>
            Edit
          </Button>
          <Button size="sm" variant="ghost" disabled={!approved || v.status === 'INACTIVE'} onClick={() => setRemoving(v)}>
            Remove
          </Button>
        </div>
      ),
    },
  ];

  return (
    <>
      <PageHeader
        title="My vehicles"
        subtitle="Removing a vehicle hides it from search. Booking history stays intact."
        actions={
          <Button disabled={!approved} onClick={() => setForm({})}>
            Add a vehicle
          </Button>
        }
      />
      {profile.data && !approved && <FormAlert tone="info">Your vendor account is {profile.data.approvalStatus.toLowerCase()}. Only approved vendors can add or change vehicles.</FormAlert>}
      <PagedTable q={q} columns={columns} caption="My vehicles" emptyTitle="You have not listed any vehicles" emptyText="Add your first vehicle once your account is approved." />

      {form && (
        <VehicleForm
          vehicle={form.vehicle}
          onClose={() => setForm(null)}
          onSaved={() => {
            setForm(null);
            q.reload();
          }}
        />
      )}
      {removing && (
        <ConfirmDialog title="Remove this vehicle?" confirmLabel="Remove vehicle" danger busy={busy} error={removeError} onConfirm={remove} onClose={() => setRemoving(null)}>
          <p>
            {removing.brand} {removing.model} will be hidden from search. You cannot remove a vehicle that has active or upcoming bookings. You can list it again later by editing it.
          </p>
        </ConfirmDialog>
      )}
    </>
  );
}
