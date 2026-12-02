# Rent-A-Ride

A vehicle rental platform for bikes and cars. Customers search and book vehicles from local vendors, vendors list and manage their fleet and see their earnings, and administrators run the platform: approvals, locations, commission and payouts.

- **Backend:** Spring Boot 3.3, Java 21, Spring Security with JWT, Spring Data JPA, MySQL
- **Frontend:** React 18, React Router 6, Vite 5 (plain CSS, no UI library)

## Features

### Customers
- Search vehicles by city, pickup point, type, price range and dates (booked vehicles are hidden)
- Book a vehicle, pay within a 15-minute window, and cancel (free until 24 hours before pickup)
- Up to 3 payment attempts per booking, with a simulated-failure option for testing
- Review a vehicle after a completed rental

### Vendors
- Register and wait for administrator approval
- Add, edit and remove vehicles, with a pickup point for each
- See bookings and mark them completed on or after the return date
- View earnings, per-booking commission and payouts

### Administrators
- Overview statistics, user management (activate, deactivate, suspend)
- Approve or reject vendors, suspend or reinstate vehicles
- Manage cities and pickup points
- Monitor bookings, payments and reviews
- Finance: commission rate and history, vendor balances, refunds, adjustments, payouts (simulated) and an audit log

## Repository layout

```
rent-a-ride/
  rent-a-ride-backend/    Spring Boot API
  rent-a-ride-frontend/   React app
  database/schema.sql     full MySQL schema (all tables)
  docs/                   screenshots
```

## Getting started

### Prerequisites
- Java 21
- Node.js 18 or newer
- MySQL 8.0.16 or newer

### 1. Database
Run `database/schema.sql` once against an empty MySQL server. It creates the `rentaride_db` database and all tables.

### 2. Backend
```bash
cd rent-a-ride-backend
./mvnw spring-boot:run        # Windows: mvnw.cmd spring-boot:run
```
The API runs on http://localhost:8080. Roles and one administrator are created on first start.

Settings are read from environment variables, with local defaults:

| Variable | Purpose |
|---|---|
| `DB_URL` | JDBC URL, default `jdbc:mysql://localhost:3306/rentaride_db` |
| `DB_USERNAME`, `DB_PASSWORD` | Database login |
| `JWT_SECRET` | Secret used to sign tokens. Use a long random value |
| `ADMIN_EMAIL`, `ADMIN_PASSWORD`, `ADMIN_FULL_NAME` | The seeded administrator |
| `CORS_ALLOWED_ORIGINS` | Allowed frontend origins, default `http://localhost:5173,http://localhost:3000` |
| `ALLOW_SIMULATED_FAILURE` | Lets the payment form simulate a failed payment (testing only) |

> Change the default database password, JWT secret and administrator password before deploying anywhere.

### 3. Frontend
```bash
cd rent-a-ride-frontend
cp .env.example .env          # Windows: copy .env.example .env
npm install
npm run dev
```
Open http://localhost:5173. The frontend settings are in `.env`:

| Variable | Default | Purpose |
|---|---|---|
| `VITE_API_BASE_URL` | `http://localhost:8080` | Backend address |
| `VITE_PAYMENT_WINDOW_MINUTES` | `15` | Must match the backend payment window (countdown only) |
| `VITE_SHOW_PAYMENT_SIMULATOR` | `true` | Shows the "simulate a failed payment" checkbox |

More detail is in [`rent-a-ride-frontend/GUIDE.md`](rent-a-ride-frontend/GUIDE.md).

## First run: adding data through the website

Do these in order, because each step depends on the one before it.

1. Sign in as the administrator (`ADMIN_EMAIL` / `ADMIN_PASSWORD`).
2. **Cities and pickup points:** add a city, then a pickup point in it.
3. Register a vendor account (**Create account**, then **I want to list vehicles**).
4. As the administrator, open **Vendors** and approve the vendor.
5. As the vendor, open **Vehicles** and add vehicles.
6. Register a customer account, search, book a vehicle and pay.
7. As the vendor, mark the booking completed on or after its return date.
8. As the customer, post a review.
9. As the administrator, open **Finance**, **Vendor balances**, start a payout, then mark it paid.

## Business rules

- Pickup is always at 10:00 AM. The price is the daily rate times the days between pickup and return date.
- A new booking is held for 15 minutes. Unpaid bookings are released automatically.
- Three failed payments close a booking.
- Unpaid bookings can be cancelled at any time. Paid bookings can be cancelled until 24 hours before pickup. There is no cancellation fee.
- Only approved vendors can add or change vehicles.
- Only completed bookings can be reviewed, once each.
- Refunds can be recorded only for cancelled bookings that were paid.
- Payouts are simulated and recorded by hand. No real money is moved.

## API overview

All endpoints are under `/api`.

| Area | Prefix | Access |
|---|---|---|
| Authentication | `/api/auth` | Public |
| Cities, pickup points, vehicle search | `/api/cities`, `/api/vehicles` | Public |
| Profile | `/api/users/me` | Signed in |
| Customer bookings, payments, reviews | `/api/customer` | Customer |
| Vendor vehicles, bookings, finance | `/api/vendor` | Vendor |
| Administration and finance | `/api/admin` | Admin |

Protected calls need the header `Authorization: Bearer <token>`. Errors return a JSON body with a `message` and, for validation failures, a `fieldErrors` map.

## Known limitations

- Admins cannot list or reactivate deactivated cities and pickup points.
- No damage claims or security deposits.
- No password reset or email notifications.
- Vehicle images are links only, with no upload.
- No automated tests yet.

## Screenshots

Add images to `docs/` and link them here, for example:

```md
![Home page](docs/home.png)
```

## License

Add a license of your choice (for example MIT) before making the repository public.
