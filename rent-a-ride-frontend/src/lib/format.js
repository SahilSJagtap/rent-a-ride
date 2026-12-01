// Display helpers. The backend sends LocalDate / LocalDateTime without a time zone
// (e.g. "2026-11-14T10:00:00" in the server's zone), so we parse them as local values.

export const PAYMENT_WINDOW_MINUTES = Number(import.meta.env.VITE_PAYMENT_WINDOW_MINUTES) || 15;
export const MAX_PAYMENT_ATTEMPTS = 3; // rentaride.payment.max-attempts

const inr = new Intl.NumberFormat('en-IN', { style: 'currency', currency: 'INR', maximumFractionDigits: 2 });

export function money(value) {
  if (value === null || value === undefined || value === '') return '—';
  const n = Number(value);
  return Number.isFinite(n) ? inr.format(n) : '—';
}

export function parseDate(value) {
  if (!value) return null;
  if (Array.isArray(value)) {
    const [y, mo, d, h = 0, mi = 0, s = 0] = value;
    return new Date(y, mo - 1, d, h, mi, s);
  }
  if (typeof value === 'string' && /^\d{4}-\d{2}-\d{2}$/.test(value)) {
    const [y, m, d] = value.split('-').map(Number);
    return new Date(y, m - 1, d);
  }
  const d = new Date(value);
  return Number.isNaN(d.getTime()) ? null : d;
}

export function fmtDate(value) {
  const d = parseDate(value);
  return d ? d.toLocaleDateString('en-IN', { day: 'numeric', month: 'short', year: 'numeric' }) : '—';
}

export function fmtDateTime(value) {
  const d = parseDate(value);
  return d
    ? d.toLocaleString('en-IN', { day: 'numeric', month: 'short', year: 'numeric', hour: 'numeric', minute: '2-digit' })
    : '—';
}

/** PENDING_PAYMENT -> "Pending payment" */
export function label(value) {
  if (!value) return '—';
  const s = String(value).replace(/_/g, ' ').toLowerCase();
  return s.charAt(0).toUpperCase() + s.slice(1);
}

export function isoDate(d) {
  const y = d.getFullYear();
  const m = String(d.getMonth() + 1).padStart(2, '0');
  const day = String(d.getDate()).padStart(2, '0');
  return `${y}-${m}-${day}`;
}
export const todayISO = () => isoDate(new Date());

export function addDaysISO(iso, n) {
  const d = parseDate(iso);
  d.setDate(d.getDate() + n);
  return isoDate(d);
}

export function daysBetween(fromIso, toIso) {
  const a = parseDate(fromIso);
  const b = parseDate(toIso);
  if (!a || !b) return 0;
  return Math.round((b - a) / 86400000);
}

export function plural(n, one, many) {
  return `${n} ${n === 1 ? one : many || `${one}s`}`;
}

// Same rules as the backend DTOs (used for friendly client-side checks before calling the API).
export const PHONE_PATTERN = /^[0-9+\- ]{7,20}$/;
export const EMAIL_PATTERN = /^[^\s@]+@[^\s@]+\.[^\s@]+$/;

// Shows the "simulate a failed payment" option on the payment form (backend: ALLOW_SIMULATED_FAILURE).
export const SHOW_PAYMENT_SIMULATOR = import.meta.env.VITE_SHOW_PAYMENT_SIMULATOR !== 'false';

/** crypto.randomUUID needs a secure context (https or localhost); fall back for plain http. */
export function uuid() {
  if (typeof crypto !== 'undefined' && crypto.randomUUID) return crypto.randomUUID();
  return 'xxxxxxxx-xxxx-4xxx-yxxx-xxxxxxxxxxxx'.replace(/[xy]/g, (c) => {
    const r = (Math.random() * 16) | 0;
    return (c === 'x' ? r : (r & 0x3) | 0x8).toString(16);
  });
}
