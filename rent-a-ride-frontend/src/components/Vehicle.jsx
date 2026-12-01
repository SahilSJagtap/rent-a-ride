import { useState } from 'react';
import { Link } from 'react-router-dom';
import { BikeIcon, CarIcon, PinIcon, StarIcon } from './Icons';
import Plate from './Plate';
import { money, plural } from '../lib/format';

export function CategoryIcon({ category, size = 40 }) {
  return category === 'BIKE' ? <BikeIcon size={size} /> : <CarIcon size={size} />;
}

export function VehicleThumb({ vehicle }) {
  const [broken, setBroken] = useState(false);
  if (vehicle.imageUrl && !broken) {
    return (
      <img
        className="thumb"
        src={vehicle.imageUrl}
        alt={`${vehicle.brand} ${vehicle.model}`}
        loading="lazy"
        onError={() => setBroken(true)}
      />
    );
  }
  return (
    <div className="thumb thumb-empty" role="img" aria-label={vehicle.category === 'BIKE' ? 'Bike' : 'Car'}>
      <CategoryIcon category={vehicle.category} />
    </div>
  );
}

export function Rating({ value, count }) {
  if (!count) return <span className="muted">No reviews yet</span>;
  return (
    <span className="rating">
      <StarIcon size={15} /> {Number(value).toFixed(1)}
      <span className="muted"> ({plural(count, 'review')})</span>
    </span>
  );
}

/** One search result. `query` keeps the chosen dates when the user opens the vehicle page. */
export function VehicleRow({ vehicle: v, days, query = '' }) {
  const to = `/vehicles/${v.id}${query}`;
  return (
    <article className="vrow">
      <Link to={to} className="vrow-media" tabIndex={-1} aria-hidden="true">
        <VehicleThumb vehicle={v} />
      </Link>
      <div className="vrow-main">
        <h3>
          <Link to={to}>
            {v.brand} {v.model}
          </Link>
        </h3>
        <Plate number={v.registrationNumber} />
        <p className="muted with-icon">
          <PinIcon /> {v.pickupPointName}, {v.cityName}
        </p>
        <p className="muted">Listed by {v.vendorName}</p>
      </div>
      <div className="vrow-price">
        <strong>{money(v.dailyRate)}</strong>
        <span className="muted">per day</span>
        {days > 0 && (
          <span className="vrow-total">
            {money(Number(v.dailyRate) * days)} for {plural(days, 'day')}
          </span>
        )}
        <Link to={to} className="btn btn-primary btn-sm">
          View and book
        </Link>
      </div>
    </article>
  );
}
