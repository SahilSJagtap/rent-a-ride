import { useEffect, useState } from 'react';
import { useSearchParams } from 'react-router-dom';
import { vehicleApi } from '../../api/endpoints';
import { usePaged, useCities, usePickupPoints } from '../../lib/hooks';
import { addDaysISO, daysBetween, todayISO } from '../../lib/format';
import { Button, Empty, ErrorNote, FormAlert, Loading, Pager, SelectField, TextField } from '../../components/ui';
import { VehicleRow } from '../../components/Vehicle';

const FIELDS = ['cityId', 'pickupPointId', 'category', 'minPrice', 'maxPrice', 'pickupDate', 'returnDate'];

function fromParams(sp) {
  const o = {};
  FIELDS.forEach((k) => (o[k] = sp.get(k) || ''));
  return o;
}

export default function Vehicles() {
  const [searchParams, setSearchParams] = useSearchParams();
  const applied = fromParams(searchParams);
  const [draft, setDraft] = useState(applied);
  const [formError, setFormError] = useState('');
  const today = todayISO();

  // Keep the form in sync when the URL changes (for example when arriving from the home page).
  const urlKey = searchParams.toString();
  useEffect(() => {
    setDraft(fromParams(searchParams));
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [urlKey]);

  const cities = useCities();
  const points = usePickupPoints(draft.cityId);

  const q = usePaged((p) => vehicleApi.search({ ...applied, ...p }), [urlKey], 8);

  const set = (key) => (e) => setDraft((d) => ({ ...d, [key]: e.target.value }));

  function apply(e) {
    e.preventDefault();
    if (Boolean(draft.pickupDate) !== Boolean(draft.returnDate)) {
      setFormError('Choose both a pickup date and a return date, or leave both empty.');
      return;
    }
    if (draft.pickupDate && draft.returnDate <= draft.pickupDate) {
      setFormError('The return date must be after the pickup date.');
      return;
    }
    if (draft.minPrice && draft.maxPrice && Number(draft.minPrice) > Number(draft.maxPrice)) {
      setFormError('The minimum price cannot be higher than the maximum price.');
      return;
    }
    setFormError('');
    const next = new URLSearchParams();
    FIELDS.forEach((k) => draft[k] && next.set(k, draft[k]));
    setSearchParams(next);
  }

  function clear() {
    setFormError('');
    setSearchParams(new URLSearchParams());
  }

  const days = applied.pickupDate && applied.returnDate ? daysBetween(applied.pickupDate, applied.returnDate) : 0;
  const dateQuery = applied.pickupDate && applied.returnDate ? `?pickupDate=${applied.pickupDate}&returnDate=${applied.returnDate}` : '';

  return (
    <div className="container section results-layout">
      <aside>
        <form className="filters" onSubmit={apply} noValidate>
          <h2>Filter vehicles</h2>
          <SelectField
            label="City"
            value={draft.cityId}
            onChange={(e) => setDraft((d) => ({ ...d, cityId: e.target.value, pickupPointId: '' }))}
          >
            <option value="">Any city</option>
            {(cities.data || []).map((c) => (
              <option key={c.id} value={c.id}>
                {c.name}, {c.state}
              </option>
            ))}
          </SelectField>
          <SelectField label="Pickup point" value={draft.pickupPointId} onChange={set('pickupPointId')} disabled={!draft.cityId}>
            <option value="">{draft.cityId ? 'Any pickup point' : 'Choose a city first'}</option>
            {(points.data || []).map((p) => (
              <option key={p.id} value={p.id}>
                {p.name}
              </option>
            ))}
          </SelectField>
          <SelectField label="Vehicle" value={draft.category} onChange={set('category')}>
            <option value="">Bike or car</option>
            <option value="BIKE">Bike</option>
            <option value="CAR">Car</option>
          </SelectField>
          <div className="two-up">
            <TextField label="Lowest price per day" type="number" min="0" step="1" inputMode="numeric" value={draft.minPrice} onChange={set('minPrice')} />
            <TextField label="Highest price per day" type="number" min="0" step="1" inputMode="numeric" value={draft.maxPrice} onChange={set('maxPrice')} />
          </div>
          <TextField
            label="Pickup date"
            type="date"
            min={today}
            value={draft.pickupDate}
            onChange={(e) => {
              const v = e.target.value;
              setDraft((d) => ({
                ...d,
                pickupDate: v,
                returnDate: v && (!d.returnDate || d.returnDate <= v) ? addDaysISO(v, 1) : d.returnDate,
              }));
            }}
            hint="Dates hide vehicles that are already booked."
          />
          <TextField label="Return date" type="date" min={draft.pickupDate ? addDaysISO(draft.pickupDate, 1) : today} value={draft.returnDate} onChange={set('returnDate')} />
          {formError && <FormAlert>{formError}</FormAlert>}
          <div className="row-actions">
            <Button type="submit">Show vehicles</Button>
            <Button variant="ghost" onClick={clear}>
              Clear filters
            </Button>
          </div>
        </form>
      </aside>

      <section aria-live="polite">
        <h1 className="h2">Vehicles</h1>
        {q.loading && !q.data && <Loading />}
        <ErrorNote error={q.error} onRetry={q.reload} />
        {q.data && q.data.content.length === 0 && (
          <Empty title="No vehicles match these filters">Try another city, wider prices or different dates.</Empty>
        )}
        {q.data && q.data.content.length > 0 && (
          <div className={q.loading ? 'vlist is-refreshing' : 'vlist'}>
            {q.data.content.map((v) => (
              <VehicleRow key={v.id} vehicle={v} days={days} query={dateQuery} />
            ))}
          </div>
        )}
        {q.data && <Pager page={q.data.page} totalPages={q.data.totalPages} totalElements={q.data.totalElements} onPage={q.setPage} />}
      </section>
    </div>
  );
}
