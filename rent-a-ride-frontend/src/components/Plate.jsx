// Self-drive rental vehicles in India carry black plates with yellow characters.
// The registration number is the one strong visual device in this UI.

export function formatReg(number = '') {
  const compact = String(number).replace(/[\s-]/g, '').toUpperCase();
  const m = compact.match(/^([A-Z]{2})(\d{1,2})([A-Z]{1,3})(\d{1,4})$/);
  return m ? `${m[1]} ${m[2]} ${m[3]} ${m[4]}` : String(number).toUpperCase();
}

export default function Plate({ number, size }) {
  return <span className={`plate${size === 'lg' ? ' plate-lg' : ''}`}>{formatReg(number)}</span>;
}
