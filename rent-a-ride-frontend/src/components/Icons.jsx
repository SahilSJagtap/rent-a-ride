const base = {
  viewBox: '0 0 24 24',
  fill: 'none',
  stroke: 'currentColor',
  strokeWidth: 1.6,
  strokeLinecap: 'round',
  strokeLinejoin: 'round',
  'aria-hidden': true,
  focusable: 'false',
};

export function CarIcon({ size = 24, ...p }) {
  return (
    <svg {...base} width={size} height={size} {...p}>
      <path d="M5 16l1.5-5.2A2 2 0 0 1 8.4 9.4h7.2a2 2 0 0 1 1.9 1.4L19 16" />
      <path d="M3.5 16h17v3a1 1 0 0 1-1 1H18a1 1 0 0 1-1-1v-1H7v1a1 1 0 0 1-1 1H4.5a1 1 0 0 1-1-1z" />
      <circle cx="7.5" cy="13" r=".6" />
      <circle cx="16.5" cy="13" r=".6" />
    </svg>
  );
}

export function BikeIcon({ size = 24, ...p }) {
  return (
    <svg {...base} width={size} height={size} {...p}>
      <circle cx="6" cy="16" r="3.5" />
      <circle cx="18" cy="16" r="3.5" />
      <path d="M6 16l3-6h5l4 6" />
      <path d="M9 10L8 8H6M14 10l-1.5-3H15" />
    </svg>
  );
}

export function StarIcon({ size = 16, filled = true, ...p }) {
  return (
    <svg {...base} width={size} height={size} fill={filled ? 'currentColor' : 'none'} {...p}>
      <path d="M12 3.5l2.6 5.3 5.9.9-4.3 4.1 1 5.8L12 16.9 6.8 19.6l1-5.8L3.5 9.7l5.9-.9z" />
    </svg>
  );
}

export function PinIcon({ size = 16, ...p }) {
  return (
    <svg {...base} width={size} height={size} {...p}>
      <path d="M12 21s-6-5.6-6-10a6 6 0 1 1 12 0c0 4.4-6 10-6 10z" />
      <circle cx="12" cy="11" r="2.2" />
    </svg>
  );
}

export function CloseIcon({ size = 18, ...p }) {
  return (
    <svg {...base} width={size} height={size} {...p}>
      <path d="M6 6l12 12M18 6L6 18" />
    </svg>
  );
}
