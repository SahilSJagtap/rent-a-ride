import { useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { vehicleApi } from '../../api/endpoints';
import { useAsync, useCities } from '../../lib/hooks';
import { PAYMENT_WINDOW_MINUTES, addDaysISO, todayISO } from '../../lib/format';
import { Button, Empty, ErrorNote, FormAlert, Loading, SelectField, TextField, btnClass } from '../../components/ui';
import { VehicleRow } from '../../components/Vehicle';

export default function Home() {
  const navigate = useNavigate();
  const cities = useCities();
  const featured = useAsync(() => vehicleApi.search({ size: 4 }), []);
  const [form, setForm] = useState({ cityId: '', category: '', pickupDate: '', returnDate: '' });
  const [error, setError] = useState('');
  const today = todayISO();

  const set = (key) => (e) => setForm((f) => ({ ...f, [key]: e.target.value }));

  function onPickupChange(e) {
    const value = e.target.value;
    setForm((f) => ({
      ...f,
      pickupDate: value,
      returnDate: value && (!f.returnDate || f.returnDate <= value) ? addDaysISO(value, 1) : f.returnDate,
    }));
  }

  function submit(e) {
    e.preventDefault();
    if (Boolean(form.pickupDate) !== Boolean(form.returnDate)) {
      setError('Choose both a pickup date and a return date, or leave both empty.');
      return;
    }
    if (form.pickupDate && form.returnDate <= form.pickupDate) {
      setError('The return date must be after the pickup date.');
      return;
    }
    setError('');
    const params = new URLSearchParams();
    Object.entries(form).forEach(([k, v]) => v && params.set(k, v));
    navigate(`/vehicles?${params.toString()}`);
  }

  return (
    <>
      <section className="hero on-board">
        <div className="container">
          <h1>Rent a bike or a car from a local vendor</h1>
          <p className="hero-sub">Choose a city and your dates. You see the exact pickup point and the full price before you book.</p>
          <form className="search-form" onSubmit={submit} noValidate>
            <SelectField label="City" value={form.cityId} onChange={set('cityId')}>
              <option value="">Any city</option>
              {(cities.data || []).map((c) => (
                <option key={c.id} value={c.id}>
                  {c.name}, {c.state}
                </option>
              ))}
            </SelectField>
            <SelectField label="Vehicle" value={form.category} onChange={set('category')}>
              <option value="">Bike or car</option>
              <option value="BIKE">Bike</option>
              <option value="CAR">Car</option>
            </SelectField>
            <TextField label="Pickup date" type="date" min={today} value={form.pickupDate} onChange={onPickupChange} />
            <TextField label="Return date" type="date" min={form.pickupDate ? addDaysISO(form.pickupDate, 1) : today} value={form.returnDate} onChange={set('returnDate')} />
            <Button type="submit" variant="plate" className="search-submit">
              Search vehicles
            </Button>
          </form>
          {error && <FormAlert>{error}</FormAlert>}
        </div>
      </section>

      <section className="container section">
        <h2>Before you book</h2>
        <div className="facts-row">
          <div>
            <h3>Pickup at 10:00 AM</h3>
            <p>Every rental starts at 10:00 AM at the vendor’s pickup point. You pay for each day from pickup up to, but not including, the return date.</p>
          </div>
          <div>
            <h3>Pay within {PAYMENT_WINDOW_MINUTES} minutes</h3>
            <p>Booking holds the vehicle while you pay. If payment does not arrive in time, the vehicle goes back on the shelf for others.</p>
          </div>
          <div>
            <h3>Cancel until 24 hours before</h3>
            <p>Paid bookings can be cancelled until 24 hours before pickup. A booking you have not paid for can be cancelled at any time.</p>
          </div>
        </div>
      </section>

      <section className="container section">
        <div className="section-head">
          <h2>Available now</h2>
          <Link to="/vehicles" className={btnClass('secondary', 'sm')}>
            See all vehicles
          </Link>
        </div>
        {featured.loading && <Loading />}
        <ErrorNote error={featured.error} onRetry={featured.reload} />
        {featured.data && featured.data.content.length === 0 && (
          <Empty title="No vehicles listed yet">Vendors add vehicles once an administrator approves their account.</Empty>
        )}
        {featured.data && featured.data.content.length > 0 && (
          <div className="vlist">
            {featured.data.content.map((v) => (
              <VehicleRow key={v.id} vehicle={v} />
            ))}
          </div>
        )}
      </section>
    </>
  );
}
