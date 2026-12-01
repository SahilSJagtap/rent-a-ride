import { useState } from 'react';
import { adminApi, locationApi } from '../../api/endpoints';
import { useAsync, useCities } from '../../lib/hooks';
import {
  Button,
  CheckField,
  DataTable,
  Empty,
  ErrorNote,
  FormAlert,
  Loading,
  Modal,
  PageHeader,
  Panel,
  SelectField,
  StatusBadge,
  TextField,
  fieldError,
} from '../../components/ui';
import { useToast } from '../../components/Toast';

function CityForm({ city, onClose, onSaved }) {
  const toast = useToast();
  const editing = Boolean(city);
  const [form, setForm] = useState({
    name: city?.name || '',
    state: city?.state || '',
    country: city?.country || 'India',
    active: city ? city.active : true,
  });
  const [errors, setErrors] = useState({});
  const [error, setError] = useState(null);
  const [busy, setBusy] = useState(false);
  const err = (k) => errors[k] || fieldError(error, k);

  async function submit(e) {
    e.preventDefault();
    const next = {};
    ['name', 'state', 'country'].forEach((k) => {
      if (!form[k].trim()) next[k] = 'This field is required.';
    });
    setErrors(next);
    setError(null);
    if (Object.keys(next).length) return;
    setBusy(true);
    const body = { name: form.name.trim(), state: form.state.trim(), country: form.country.trim(), active: form.active };
    try {
      if (editing) await adminApi.updateCity(city.id, body);
      else await adminApi.createCity(body);
      toast.success(editing ? 'City updated.' : 'City added.');
      onSaved();
    } catch (e2) {
      setError(e2);
      setBusy(false);
    }
  }

  return (
    <Modal
      title={editing ? `Edit ${city.name}` : 'Add a city'}
      onClose={busy ? () => {} : onClose}
      footer={
        <>
          <Button variant="ghost" onClick={onClose} disabled={busy}>
            Go back
          </Button>
          <Button type="submit" form="city-form" loading={busy}>
            {editing ? 'Save changes' : 'Add city'}
          </Button>
        </>
      }
    >
      <form id="city-form" className="stack" onSubmit={submit} noValidate>
        <TextField label="City" value={form.name} onChange={(e) => setForm({ ...form, name: e.target.value })} error={err('name')} />
        <TextField label="State" value={form.state} onChange={(e) => setForm({ ...form, state: e.target.value })} error={err('state')} />
        <TextField label="Country" value={form.country} onChange={(e) => setForm({ ...form, country: e.target.value })} error={err('country')} />
        <CheckField label="Active" hint="Inactive cities are hidden from customers and vendors." checked={form.active} onChange={(e) => setForm({ ...form, active: e.target.checked })} />
        <FormAlert error={error} />
      </form>
    </Modal>
  );
}

function PointForm({ point, cities, defaultCityId, onClose, onSaved }) {
  const toast = useToast();
  const editing = Boolean(point);
  const [form, setForm] = useState({
    cityId: String(point?.cityId || defaultCityId || ''),
    name: point?.name || '',
    address: point?.address || '',
    active: point ? point.active : true,
  });
  const [errors, setErrors] = useState({});
  const [error, setError] = useState(null);
  const [busy, setBusy] = useState(false);
  const err = (k) => errors[k] || fieldError(error, k);

  async function submit(e) {
    e.preventDefault();
    const next = {};
    if (!form.cityId) next.cityId = 'Choose a city.';
    if (!form.name.trim()) next.name = 'This field is required.';
    if (!form.address.trim()) next.address = 'This field is required.';
    setErrors(next);
    setError(null);
    if (Object.keys(next).length) return;
    setBusy(true);
    const body = { cityId: Number(form.cityId), name: form.name.trim(), address: form.address.trim(), active: form.active };
    try {
      if (editing) await adminApi.updatePickupPoint(point.id, body);
      else await adminApi.createPickupPoint(body);
      toast.success(editing ? 'Pickup point updated.' : 'Pickup point added.');
      onSaved(body.cityId);
    } catch (e2) {
      setError(e2);
      setBusy(false);
    }
  }

  return (
    <Modal
      title={editing ? `Edit ${point.name}` : 'Add a pickup point'}
      onClose={busy ? () => {} : onClose}
      footer={
        <>
          <Button variant="ghost" onClick={onClose} disabled={busy}>
            Go back
          </Button>
          <Button type="submit" form="point-form" loading={busy}>
            {editing ? 'Save changes' : 'Add pickup point'}
          </Button>
        </>
      }
    >
      <form id="point-form" className="stack" onSubmit={submit} noValidate>
        <SelectField label="City" value={form.cityId} onChange={(e) => setForm({ ...form, cityId: e.target.value })} error={err('cityId')}>
          <option value="">Choose a city</option>
          {cities.map((c) => (
            <option key={c.id} value={c.id}>
              {c.name}, {c.state}
            </option>
          ))}
        </SelectField>
        <TextField label="Name" value={form.name} onChange={(e) => setForm({ ...form, name: e.target.value })} error={err('name')} />
        <TextField label="Address" value={form.address} onChange={(e) => setForm({ ...form, address: e.target.value })} error={err('address')} />
        <CheckField label="Active" hint="Inactive pickup points are hidden and their vehicles cannot be booked." checked={form.active} onChange={(e) => setForm({ ...form, active: e.target.checked })} />
        <FormAlert error={error} />
      </form>
    </Modal>
  );
}

export default function AdminLocations() {
  const cities = useCities();
  const [cityId, setCityId] = useState('');
  const points = useAsync(() => (cityId ? locationApi.pickupPoints(cityId) : Promise.resolve([])), [cityId]);
  const [cityForm, setCityForm] = useState(null); // null | { city? }
  const [pointForm, setPointForm] = useState(null); // null | { point? }

  const cityList = cities.data || [];

  return (
    <>
      <PageHeader title="Cities and pickup points" subtitle="Vendors choose a pickup point for each vehicle, and customers see it before booking." />
      <FormAlert tone="info">This page lists active cities and pickup points. Once you deactivate one it no longer appears here.</FormAlert>

      <Panel title="Cities" actions={<Button size="sm" onClick={() => setCityForm({})}>Add a city</Button>}>
        {cities.loading && !cities.data && <Loading />}
        <ErrorNote error={cities.error} onRetry={cities.reload} />
        {cities.data && cityList.length === 0 && <Empty title="No cities yet">Add a city, then add pickup points inside it.</Empty>}
        {cityList.length > 0 && (
          <DataTable
            caption="Cities"
            rows={cityList}
            columns={[
              { header: 'City', key: 'name' },
              { header: 'State', key: 'state' },
              { header: 'Country', key: 'country' },
              { header: 'Status', render: (c) => <StatusBadge status={c.active ? 'ACTIVE' : 'INACTIVE'} /> },
              {
                header: 'Actions',
                render: (c) => (
                  <div className="row-actions">
                    <Button size="sm" variant="secondary" onClick={() => setCityForm({ city: c })}>
                      Edit
                    </Button>
                    <Button size="sm" variant="ghost" onClick={() => setCityId(String(c.id))}>
                      Pickup points
                    </Button>
                  </div>
                ),
              },
            ]}
          />
        )}
      </Panel>

      <Panel
        title="Pickup points"
        actions={
          <Button size="sm" disabled={cityList.length === 0} onClick={() => setPointForm({})}>
            Add a pickup point
          </Button>
        }
      >
        <div className="form-narrow">
          <SelectField label="Show pickup points in" value={cityId} onChange={(e) => setCityId(e.target.value)}>
            <option value="">Choose a city</option>
            {cityList.map((c) => (
              <option key={c.id} value={c.id}>
                {c.name}, {c.state}
              </option>
            ))}
          </SelectField>
        </div>
        {cityId && points.loading && !points.data && <Loading />}
        <ErrorNote error={points.error} onRetry={points.reload} />
        {cityId && points.data && points.data.length === 0 && <Empty title="No active pickup points in this city" />}
        {cityId && points.data && points.data.length > 0 && (
          <DataTable
            caption="Pickup points"
            rows={points.data}
            columns={[
              { header: 'Name', key: 'name' },
              { header: 'Address', key: 'address' },
              { header: 'City', key: 'cityName' },
              { header: 'Status', render: (p) => <StatusBadge status={p.active ? 'ACTIVE' : 'INACTIVE'} /> },
              {
                header: 'Action',
                render: (p) => (
                  <Button size="sm" variant="secondary" onClick={() => setPointForm({ point: p })}>
                    Edit
                  </Button>
                ),
              },
            ]}
          />
        )}
      </Panel>

      {cityForm && (
        <CityForm
          city={cityForm.city}
          onClose={() => setCityForm(null)}
          onSaved={() => {
            setCityForm(null);
            cities.reload();
            points.reload();
          }}
        />
      )}
      {pointForm && (
        <PointForm
          point={pointForm.point}
          cities={cityList}
          defaultCityId={cityId}
          onClose={() => setPointForm(null)}
          onSaved={(savedCityId) => {
            setPointForm(null);
            if (String(savedCityId) !== cityId) setCityId(String(savedCityId));
            else points.reload();
          }}
        />
      )}
    </>
  );
}
