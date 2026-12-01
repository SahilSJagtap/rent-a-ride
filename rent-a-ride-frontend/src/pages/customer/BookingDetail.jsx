import { useEffect, useState } from 'react';
import { Link, useParams } from 'react-router-dom';
import { customerApi } from '../../api/endpoints';
import { useAsync } from '../../lib/hooks';
import {
  MAX_PAYMENT_ATTEMPTS,
  PAYMENT_WINDOW_MINUTES,
  SHOW_PAYMENT_SIMULATOR,
  fmtDate,
  fmtDateTime,
  label,
  money,
  parseDate,
  plural,
} from '../../lib/format';
import {
  Button,
  CheckField,
  ConfirmDialog,
  DataTable,
  ErrorNote,
  Facts,
  FormAlert,
  Loading,
  PageHeader,
  Panel,
  SelectField,
  StatusBadge,
  TextAreaField,
  fieldError,
} from '../../components/ui';
import { useToast } from '../../components/Toast';

const METHODS = [
  ['UPI', 'UPI'],
  ['CARD', 'Card'],
  ['NET_BANKING', 'Net banking'],
  ['WALLET', 'Wallet'],
];

function useRemaining(deadline) {
  const [now, setNow] = useState(() => Date.now());
  useEffect(() => {
    if (!deadline) return undefined;
    const id = setInterval(() => setNow(Date.now()), 1000);
    return () => clearInterval(id);
  }, [deadline]);
  return deadline ? Math.max(0, deadline - now) : 0;
}

function mmss(ms) {
  const total = Math.ceil(ms / 1000);
  return `${String(Math.floor(total / 60)).padStart(2, '0')}:${String(total % 60).padStart(2, '0')}`;
}

function PayPanel({ booking, attempts, onChanged }) {
  const toast = useToast();
  const created = parseDate(booking.createdAt);
  const deadline = created ? created.getTime() + PAYMENT_WINDOW_MINUTES * 60000 : 0;
  const remaining = useRemaining(deadline);
  const [method, setMethod] = useState('UPI');
  const [simulate, setSimulate] = useState(false);
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState(null);
  const [failure, setFailure] = useState(null);
  const open = remaining > 0;

  async function pay(e) {
    e.preventDefault();
    setBusy(true);
    setError(null);
    setFailure(null);
    try {
      const res = await customerApi.pay({
        bookingId: booking.id,
        method,
        simulateFailure: SHOW_PAYMENT_SIMULATOR && simulate ? true : undefined,
      });
      if (res.status === 'SUCCESS') {
        toast.success('Payment received. Your booking is confirmed.');
      } else if (res.bookingStatus === 'PAYMENT_FAILED') {
        setFailure(`Payment attempt ${res.attemptNumber} failed. You have used all ${MAX_PAYMENT_ATTEMPTS} attempts, so this booking is closed. Please book again.`);
      } else {
        setFailure(`Payment attempt ${res.attemptNumber} of ${MAX_PAYMENT_ATTEMPTS} failed. You can try again while the payment window is open.`);
      }
    } catch (err) {
      setError(err);
    } finally {
      setBusy(false);
      onChanged();
    }
  }

  return (
    <Panel title="Pay for this booking">
      <form className="stack form-narrow" onSubmit={pay}>
        <p className={open ? 'countdown' : 'countdown is-over'} role="timer">
          {open ? (
            <>
              Time left to pay: <strong>{mmss(remaining)}</strong>
            </>
          ) : (
            'The payment window has closed. This booking will be released shortly. Please book again.'
          )}
        </p>
        <p>
          Amount due: <strong>{money(booking.totalAmount)}</strong>
          {attempts > 0 && <span className="muted"> (attempt {Math.min(attempts + 1, MAX_PAYMENT_ATTEMPTS)} of {MAX_PAYMENT_ATTEMPTS})</span>}
        </p>
        <SelectField label="Payment method" value={method} onChange={(e) => setMethod(e.target.value)}>
          {METHODS.map(([v, l]) => (
            <option key={v} value={v}>
              {l}
            </option>
          ))}
        </SelectField>
        <p className="hint">No card number or PIN is collected here. This app only records the payment method.</p>
        {SHOW_PAYMENT_SIMULATOR && (
          <CheckField
            label="Simulate a failed payment"
            hint="Test option. It works only while the backend has ALLOW_SIMULATED_FAILURE turned on."
            checked={simulate}
            onChange={(e) => setSimulate(e.target.checked)}
          />
        )}
        {failure && <FormAlert>{failure}</FormAlert>}
        <FormAlert error={error} />
        <div>
          <Button type="submit" loading={busy} disabled={!open}>
            Pay {money(booking.totalAmount)}
          </Button>
        </div>
      </form>
    </Panel>
  );
}

function ReviewPanel({ booking }) {
  const toast = useToast();
  const [rating, setRating] = useState('5');
  const [comment, setComment] = useState('');
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState(null);
  const [done, setDone] = useState(false);

  async function submit(e) {
    e.preventDefault();
    setBusy(true);
    setError(null);
    try {
      await customerApi.createReview({ bookingId: booking.id, rating: Number(rating), comment: comment.trim() || null });
      toast.success('Thanks. Your review is now public.');
      setDone(true);
    } catch (err) {
      if (err.status === 409) setDone(true);
      setError(err);
    } finally {
      setBusy(false);
    }
  }

  if (done) {
    return (
      <Panel title="Your review">
        <FormAlert tone={error ? 'info' : 'ok'}>{error ? error.message : 'Your review has been posted.'}</FormAlert>
      </Panel>
    );
  }

  return (
    <Panel title="Review this rental">
      <form className="stack form-narrow" onSubmit={submit} noValidate>
        <SelectField label="Rating" value={rating} onChange={(e) => setRating(e.target.value)} error={fieldError(error, 'rating')}>
          {[5, 4, 3, 2, 1].map((n) => (
            <option key={n} value={n}>
              {n} out of 5
            </option>
          ))}
        </SelectField>
        <TextAreaField label="Comment (optional)" maxLength={1000} value={comment} onChange={(e) => setComment(e.target.value)} error={fieldError(error, 'comment')} hint="Up to 1000 characters." />
        <FormAlert error={error} />
        <div>
          <Button type="submit" loading={busy}>
            Post review
          </Button>
        </div>
      </form>
    </Panel>
  );
}

export default function BookingDetail() {
  const { id } = useParams();
  const toast = useToast();
  const booking = useAsync(() => customerApi.booking(id), [id]);
  const payments = useAsync(() => customerApi.payments(id), [id]);
  const [confirmCancel, setConfirmCancel] = useState(false);
  const [busy, setBusy] = useState(false);
  const [cancelError, setCancelError] = useState(null);

  const refresh = () => {
    booking.reload();
    payments.reload();
  };

  if (booking.loading && !booking.data) return <Loading />;
  if (booking.error && !booking.data) {
    return (
      <>
        <ErrorNote error={booking.error} onRetry={booking.reload} />
        <Link to="/account/bookings">Back to my bookings</Link>
      </>
    );
  }
  const b = booking.data;
  const list = payments.data || [];
  const canCancel = b.status === 'PENDING_PAYMENT' || b.status === 'CONFIRMED';

  async function cancel() {
    setBusy(true);
    setCancelError(null);
    try {
      await customerApi.cancelBooking(b.id);
      toast.success('Booking cancelled.');
      setConfirmCancel(false);
      refresh();
    } catch (err) {
      setCancelError(err);
    } finally {
      setBusy(false);
    }
  }

  return (
    <>
      <PageHeader
        title={`Booking ${b.bookingReference}`}
        subtitle={<StatusBadge status={b.status} />}
        actions={
          canCancel && (
            <Button variant="danger" onClick={() => setConfirmCancel(true)}>
              Cancel booking
            </Button>
          )
        }
      />

      <Panel title="Rental details">
        <Facts
          items={[
            { label: 'Vehicle', value: <Link to={`/vehicles/${b.vehicleId}`}>{b.vehicleName}</Link> },
            { label: 'Registration', value: b.registrationNumber },
            { label: 'Pickup point', value: b.pickupPointName },
            { label: 'Pickup', value: fmtDateTime(b.pickupAt) },
            { label: 'Return date', value: fmtDate(b.returnDate) },
            { label: 'Price', value: `${money(b.dailyRateSnapshot)} × ${plural(b.billableDays, 'day')}` },
            { label: 'Total', value: <strong>{money(b.totalAmount)}</strong> },
            { label: 'Booked on', value: fmtDateTime(b.createdAt) },
            ...(b.cancelledAt ? [{ label: 'Cancelled on', value: fmtDateTime(b.cancelledAt) }] : []),
          ]}
        />
      </Panel>

      {b.status === 'PENDING_PAYMENT' && <PayPanel booking={b} attempts={list.length} onChanged={refresh} />}
      {b.status === 'PAYMENT_FAILED' && <FormAlert>All payment attempts failed, so this booking is closed. You can book the vehicle again.</FormAlert>}
      {b.status === 'COMPLETED' && <ReviewPanel booking={b} />}

      <Panel title="Payment attempts">
        {payments.loading && !payments.data && <Loading />}
        <ErrorNote error={payments.error} onRetry={payments.reload} />
        {payments.data && list.length === 0 && <p className="muted">No payments yet.</p>}
        {list.length > 0 && (
          <DataTable
            caption="Payment attempts"
            rows={list}
            columns={[
              { header: 'Attempt', key: 'attemptNumber' },
              { header: 'Reference', key: 'paymentReference' },
              { header: 'Method', render: (p) => label(p.method) },
              { header: 'Amount', align: 'right', render: (p) => money(p.amount) },
              { header: 'Result', render: (p) => <StatusBadge status={p.status} /> },
              { header: 'Time', render: (p) => fmtDateTime(p.createdAt) },
            ]}
          />
        )}
      </Panel>

      {confirmCancel && (
        <ConfirmDialog
          title="Cancel this booking?"
          confirmLabel="Cancel booking"
          danger
          busy={busy}
          error={cancelError}
          onConfirm={cancel}
          onClose={() => setConfirmCancel(false)}
        >
          {b.status === 'CONFIRMED' ? (
            <p>Paid bookings can be cancelled until 24 hours before pickup. Money you paid for a cancelled booking is reviewed for refund by the platform.</p>
          ) : (
            <p>You have not paid for this booking, so it can be cancelled now without any charge.</p>
          )}
        </ConfirmDialog>
      )}
    </>
  );
}
