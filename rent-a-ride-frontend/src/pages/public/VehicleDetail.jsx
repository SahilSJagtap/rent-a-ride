import { useState } from 'react';
import { Link, useLocation, useNavigate, useParams, useSearchParams } from 'react-router-dom';
import { customerApi, vehicleApi } from '../../api/endpoints';
import { useAuth } from '../../auth/AuthContext';
import { useAsync, usePaged } from '../../lib/hooks';
import { PAYMENT_WINDOW_MINUTES, addDaysISO, daysBetween, fmtDate, money, plural, todayISO } from '../../lib/format';
import { Button, Empty, ErrorNote, Facts, FormAlert, Loading, Pager, TextField, btnClass, fieldError } from '../../components/ui';
import { StarIcon, PinIcon } from '../../components/Icons';
import Plate from '../../components/Plate';
import { Rating, VehicleThumb } from '../../components/Vehicle';
import { useToast } from '../../components/Toast';

function BookingPanel({ vehicle }) {
  const { isAuthenticated, user } = useAuth();
  const [sp] = useSearchParams();
  const location = useLocation();
  const navigate = useNavigate();
  const toast = useToast();
  const today = todayISO();
  const [pickupDate, setPickupDate] = useState(sp.get('pickupDate') || addDaysISO(today, 1));
  const [returnDate, setReturnDate] = useState(sp.get('returnDate') || addDaysISO(today, 2));
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState(null);

  const days = daysBetween(pickupDate, returnDate);
  const valid = pickupDate && returnDate && days >= 1;
  const isCustomer = (user?.roles || []).includes('CUSTOMER');

  async function submit(e) {
    e.preventDefault();
    if (!valid) {
      setError({ message: 'The return date must be after the pickup date.' });
      return;
    }
    setBusy(true);
    setError(null);
    try {
      const booking = await customerApi.createBooking({ vehicleId: vehicle.id, pickupDate, returnDate });
      toast.success(`Booking ${booking.bookingReference} created. Pay within ${PAYMENT_WINDOW_MINUTES} minutes to confirm it.`);
      navigate(`/account/bookings/${booking.id}`);
    } catch (err) {
      setError(err);
      setBusy(false);
    }
  }

  return (
    <form className="book-panel" onSubmit={submit} noValidate>
      <p className="price-line">
        <strong>{money(vehicle.dailyRate)}</strong> <span className="muted">per day</span>
      </p>
      <TextField
        label="Pickup date"
        type="date"
        min={today}
        value={pickupDate}
        onChange={(e) => {
          const v = e.target.value;
          setPickupDate(v);
          if (v && (!returnDate || returnDate <= v)) setReturnDate(addDaysISO(v, 1));
        }}
        error={fieldError(error, 'pickupDate')}
        hint="Pickup is at 10:00 AM."
      />
      <TextField label="Return date" type="date" min={pickupDate ? addDaysISO(pickupDate, 1) : today} value={returnDate} onChange={(e) => setReturnDate(e.target.value)} error={fieldError(error, 'returnDate')} />
      {valid && (
        <p className="total-line">
          {money(vehicle.dailyRate)} × {plural(days, 'day')} = <strong>{money(Number(vehicle.dailyRate) * days)}</strong>
        </p>
      )}
      <FormAlert error={error} />
      {!isAuthenticated && (
        <>
          <p className="muted">Sign in with a customer account to book this vehicle.</p>
          <Link to="/login" state={{ from: location.pathname + location.search }} className={btnClass('primary')}>
            Sign in to book
          </Link>
          <p className="muted">
            New here? <Link to="/register" state={{ from: location.pathname + location.search }}>Create a customer account</Link>
          </p>
        </>
      )}
      {isAuthenticated && !isCustomer && <FormAlert tone="info">Only customer accounts can book vehicles.</FormAlert>}
      {isAuthenticated && isCustomer && (
        <Button type="submit" loading={busy} disabled={!valid}>
          Book this vehicle
        </Button>
      )}
    </form>
  );
}

export default function VehicleDetail() {
  const { id } = useParams();
  const vehicle = useAsync(() => vehicleApi.get(id), [id]);
  const rating = useAsync(() => vehicleApi.rating(id), [id]);
  const reviews = usePaged((p) => vehicleApi.reviews(id, p), [id], 5);

  if (vehicle.loading && !vehicle.data) return <div className="container section"><Loading /></div>;
  if (vehicle.error && !vehicle.data) {
    return (
      <div className="container section">
        <ErrorNote error={vehicle.error} onRetry={vehicle.reload} />
        <Link to="/vehicles" className={btnClass('secondary')}>
          Back to all vehicles
        </Link>
      </div>
    );
  }
  const v = vehicle.data;

  return (
    <div className="container section detail-layout">
      <div>
        <p className="crumbs">
          <Link to="/vehicles">All vehicles</Link>
        </p>
        <div className="detail-media">
          <VehicleThumb vehicle={v} />
        </div>
        <h1>
          {v.brand} {v.model}
        </h1>
        <div className="detail-meta">
          <Plate number={v.registrationNumber} size="lg" />
          {rating.data && <Rating value={rating.data.averageRating} count={rating.data.totalReviews} />}
        </div>
        {v.description && <p className="prose">{v.description}</p>}
        <Facts
          items={[
            { label: 'Type', value: v.category === 'BIKE' ? 'Bike' : 'Car' },
            { label: 'Listed by', value: v.vendorName },
            { label: 'Pickup point', value: v.pickupPointName },
            { label: 'Address', value: v.pickupAddress },
            { label: 'City', value: v.cityName },
            { label: 'Pickup time', value: '10:00 AM on the pickup date' },
          ]}
        />

        <section className="reviews">
          <h2>Reviews</h2>
          {reviews.loading && !reviews.data && <Loading />}
          <ErrorNote error={reviews.error} onRetry={reviews.reload} />
          {reviews.data && reviews.data.content.length === 0 && <Empty title="No reviews yet">Only customers who finished a rental can review it.</Empty>}
          {reviews.data &&
            reviews.data.content.map((r) => (
              <article key={r.id} className="review">
                <p className="review-head">
                  <strong>{r.customerName}</strong>
                  <span className="stars" aria-label={`${r.rating} out of 5`}>
                    {[1, 2, 3, 4, 5].map((n) => (
                      <StarIcon key={n} size={14} filled={n <= r.rating} />
                    ))}
                  </span>
                  <span className="muted">{fmtDate(r.createdAt)}</span>
                </p>
                {r.comment && <p>{r.comment}</p>}
              </article>
            ))}
          {reviews.data && <Pager page={reviews.data.page} totalPages={reviews.data.totalPages} totalElements={reviews.data.totalElements} onPage={reviews.setPage} />}
        </section>
      </div>

      <aside>
        <BookingPanel vehicle={v} />
        <p className="muted with-icon side-note">
          <PinIcon /> {v.pickupPointName}, {v.cityName}
        </p>
      </aside>
    </div>
  );
}
