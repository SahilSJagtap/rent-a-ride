# Rent-A-Ride frontend: complete guide

A React app for your Spring Boot backend (`rent-a-ride-backend`). It covers every endpoint in the API: public browsing, customer booking and payment, the vendor desk, and the full admin and finance area.

- Stack: React 18, React Router 6, Vite 5. Plain CSS, no UI library, no state library.
- Only three runtime dependencies: `react`, `react-dom`, `react-router-dom`.

---

## 1. Run it

### 1.1 Start the backend

You need Java 21, Maven (the wrapper is included) and MySQL 8.0.16 or newer.

1. Create the schema: run `src/main/resources/schema.sql` in MySQL. It creates and selects `rentaride_db`.
2. Start the API from the backend folder:
   ```bash
   ./mvnw spring-boot:run
   ```
   Defaults come from `application.properties`: database `root` / `root` on `localhost:3306`, port `8080`. Override with `DB_URL`, `DB_USERNAME`, `DB_PASSWORD`.
3. On first start the backend creates the three roles and one admin:
   - email `admin@rentaride.com`
   - password `Admin@12345` (change it with `ADMIN_EMAIL` / `ADMIN_PASSWORD` before the first start, and always in production)

CORS already allows `http://localhost:5173` and `http://localhost:3000`, so the frontend works without backend changes. For another origin, set `CORS_ALLOWED_ORIGINS` (comma separated).

### 1.2 Start the frontend

```bash
cd rent-a-ride-frontend
npm install
npm run dev
```

Open http://localhost:5173. The dev server is pinned to port 5173 because that is what the backend allows.

### 1.3 Settings (`.env`)

| Variable | Default | Meaning |
|---|---|---|
| `VITE_API_BASE_URL` | `http://localhost:8080` | Where the backend lives |
| `VITE_PAYMENT_WINDOW_MINUTES` | `15` | Must match `rentaride.booking.payment-window-minutes`. Used only for the countdown |
| `VITE_SHOW_PAYMENT_SIMULATOR` | `true` | Shows the "simulate a failed payment" checkbox. Set `false` in production |

Restart `npm run dev` after editing `.env`. Production build: `npm run build`, then serve `dist/`. Single-page apps need every unknown path to return `index.html` (for example `try_files $uri /index.html;` in nginx).

---

## 2. Walk through the whole app (a good first test)

1. **Admin sets up locations.** Sign in as admin, open *Cities and pickup points*, add a city (for example Pune, Maharashtra) and a pickup point in it.
2. **Vendor registers.** Sign out, choose *Create account*, then *I want to list vehicles*. You land on the vendor desk with a "waiting for approval" notice. *Add a vehicle* is disabled.
3. **Admin approves.** Sign in as admin, open *Vendors* (the *Waiting for approval* tab is first), choose *Approve*.
4. **Vendor adds a vehicle.** Sign in as the vendor, open *Vehicles*, *Add a vehicle*. Pick the city, then the pickup point.
5. **Customer books.** Register as a customer, open *Find a vehicle*, pick dates, open the vehicle, *Book this vehicle*. You land on the booking page with a payment countdown.
6. **Pay.** Choose a method and pay. Tick *Simulate a failed payment* to test failures: three failed attempts close the booking.
7. **Complete the rental.** The vendor can mark the booking completed on or after its return date (so for a quick test, book with a pickup tomorrow and complete it after the return date, or adjust dates in the database).
8. **Review.** The customer sees a review form on the completed booking.
9. **Pay the vendor.** Admin opens *Finance*, *Vendor balances*, opens the vendor, *Start a payout*, then *Payouts*, *Mark paid*.

---

## 3. Project structure

```
src/
  main.jsx              entry: Router + AuthProvider + ToastProvider
  App.jsx               every route, grouped by role, with guards
  styles.css            all styling (design tokens at the top)
  api/
    client.js           fetch wrapper: base URL, JWT header, ApiError, session storage, 401 handling
    endpoints.js        EVERY backend endpoint, grouped: authApi, locationApi, vehicleApi,
                        userApi, customerApi, vendorApi, adminApi, financeApi
  auth/
    AuthContext.jsx     session state, signIn / signOut, auto sign-out at token expiry
    guards.jsx          RequireAuth, RequireRole
  lib/
    format.js           money (INR), dates, enum labels, validation patterns, constants
    hooks.js            useAsync, usePaged, useCities, usePickupPoints, useVendorOptions
  components/
    ui.jsx              buttons, form fields, badges, modal, tables, pager, tabs, stats
    Layouts.jsx         PublicLayout (top bar) and DashboardLayout (sidebar)
    Vehicle.jsx         vehicle row, thumbnail, rating
    Plate.jsx           number plate
    Finance.jsx         vendor finance summary (shared by vendor and admin)
    FinanceTables.jsx   commission records and payouts tables with their dialogs
    Toast.jsx, Icons.jsx
  pages/
    public/   Home, Vehicles, VehicleDetail, Login, Register
    shared/   Profile
    customer/ MyBookings, BookingDetail
    vendor/   VendorOverview, VendorVehicles, VendorBookings, VendorEarnings
    admin/    Overview, Users, Vendors, Vehicles, Locations, Monitoring (bookings, payments,
              reviews), Finance, FinanceVendors, FinanceLists (commission records, payouts, audit)
```

---

## 4. Every endpoint and where it is used

### Public (no sign-in)
| Endpoint | Screen |
|---|---|
| `POST /api/auth/register/customer` | Register, "I want to rent a vehicle" |
| `POST /api/auth/register/vendor` | Register, "I want to list vehicles" |
| `POST /api/auth/login` | Sign in |
| `GET /api/cities` | City dropdowns (home, search, vendor vehicle form, admin) |
| `GET /api/cities/{id}/pickup-points` | Pickup point dropdowns, admin locations |
| `GET /api/vehicles/search` | Home ("Available now"), Vehicles page with all filters |
| `GET /api/vehicles/{id}` | Vehicle page |
| `GET /api/vehicles/{id}/reviews` | Vehicle page, reviews (paged) |
| `GET /api/vehicles/{id}/rating` | Vehicle page, average rating |

### Any signed-in user
| Endpoint | Screen |
|---|---|
| `GET /api/users/me` | Profile, and a refresh of your account on app load |
| `PUT /api/users/me` | Profile, save |

### Customer (`/account`)
| Endpoint | Screen |
|---|---|
| `POST /api/customer/bookings` | Vehicle page, Book this vehicle |
| `GET /api/customer/bookings` | My bookings |
| `GET /api/customer/bookings/{id}` | Booking page |
| `POST /api/customer/bookings/{id}/cancel` | Booking page, Cancel booking |
| `POST /api/customer/payments` | Booking page, Pay |
| `GET /api/customer/bookings/{id}/payments` | Booking page, Payment attempts |
| `POST /api/customer/reviews` | Booking page, review form (completed bookings) |

### Vendor (`/vendor`)
| Endpoint | Screen |
|---|---|
| `GET /api/vendor/profile` | Overview, and the approval banner on Vehicles |
| `GET/POST /api/vendor/vehicles`, `PUT/DELETE /api/vendor/vehicles/{id}` | Vehicles: list, add, edit, remove |
| `GET /api/vendor/bookings` | Bookings |
| `POST /api/vendor/bookings/{id}/complete` | Bookings, Mark completed |
| `GET /api/vendor/finance/summary` | Earnings, Summary (and Overview) |
| `GET /api/vendor/finance/bookings` | Earnings, Per booking |
| `GET /api/vendor/finance/payouts`, `GET .../payouts/{id}` | Earnings, Payouts and details |

### Admin (`/admin`)
| Endpoint | Screen |
|---|---|
| `GET /api/admin/stats` | Overview |
| `GET /api/admin/users`, `PUT .../users/{id}/status` | Users, Change status |
| `POST/PUT /api/admin/cities`, `POST/PUT /api/admin/pickup-points` | Cities and pickup points |
| `GET /api/admin/vendors`, `PUT .../approve`, `PUT .../reject` | Vendors |
| `GET /api/admin/vehicles`, `PUT .../suspend`, `PUT .../reinstate` | Vehicles |
| `GET /api/admin/bookings`, `/payments`, `/reviews` | Bookings, Payments, Reviews |
| `GET/PUT /api/admin/finance/commission`, `GET .../commission/history` | Finance summary, Commission rate |
| `GET /api/admin/finance/summary` | Finance summary |
| `GET /api/admin/finance/vendors`, `GET .../vendors/{id}/summary` | Vendor balances, vendor finance page |
| `GET /api/admin/finance/bookings`, `GET .../bookings/{id}` | Commission records, Details |
| `POST /api/admin/finance/bookings/{id}/refund` | Commission records, Refund |
| `GET/POST /api/admin/finance/vendors/{id}/adjustments` | Vendor finance page, Adjustments |
| `POST /api/admin/finance/vendors/{id}/payouts` | Vendor finance page, Start a payout (sends `Idempotency-Key`) |
| `GET /api/admin/finance/payouts`, `GET .../payouts/{id}` | Payouts, Details |
| `PUT .../payouts/{id}/complete`, `/fail`, `/retry` | Payouts, Mark paid, Mark failed, Retry |
| `GET /api/admin/finance/audit-log` | Audit log |

---

## 5. How the important parts work

**Authentication.** Login or registration returns `{ token, expiresInMs, user }`. The app stores it in `localStorage` (key `rar.session`) and sends `Authorization: Bearer <token>` on protected calls. Public calls (search, cities, login) are sent without the token. A `401` on a protected call signs the user out and shows "Your session ended" on the sign-in page. The app also signs out by itself when the token expires. The backend re-reads roles and status on every request, so an admin suspending a user takes effect immediately.

**Roles and routes.** `RequireRole` guards `/account` (customer), `/vendor` and `/admin`. A signed-in user who opens another role's area is redirected to their own home. After sign-in, admins go to `/admin`, vendors to `/vendor`, customers back to where they were, or to *My bookings*.

**Errors.** `ApiError` carries the backend message and, for validation failures (`400`), the `fieldErrors` map. Forms show each field error under its field, and everything else in an alert. Business-rule messages from the backend (for example "Vehicle is already booked for the selected dates") appear as written.

**Lists.** Every list uses the backend `PageResponse` (page size 10 by default, newest first, the backend fixes the sort). `usePaged` resets to the first page whenever a filter changes. Responses that arrive out of order are ignored.

**Money and dates.** Amounts are shown in INR with Indian grouping. The backend sends dates without a time zone (server zone is `Asia/Kolkata`), so they are shown as received. If a user's browser is in another zone, the payment countdown can be off by that difference.

### Business rules the UI reflects
- Pickup is always 10:00 AM. You pay for `return date − pickup date` days.
- A new booking is `PENDING_PAYMENT` for 15 minutes. The booking page shows a countdown. The backend sweeps expired bookings every minute, so a stale one can linger briefly. Refresh to see it.
- Payment: 3 failed attempts close the booking (`PAYMENT_FAILED`). The failure checkbox only works while the backend has `ALLOW_SIMULATED_FAILURE=true`.
- Cancel: any time while unpaid; after payment only until 24 hours before pickup. The backend decides, the UI shows its message.
- Vendors can add or change vehicles only when approved. Suspended vehicles cannot be edited by the vendor. "Remove" is a soft delete (status Inactive) and is refused when upcoming bookings exist.
- Vendors complete a booking on or after its return date. Only completed bookings can be reviewed, once each.
- Refunds can only be recorded for **cancelled** bookings that have a recorded payment, so the Refund button appears only on those rows.
- Payouts are simulated and manual. *Start a payout* reserves the amount, *Mark paid* confirms it, *Mark failed* releases it, *Retry* reserves it again. A fresh `Idempotency-Key` is generated each time the payout dialog opens, so a double click cannot create two payouts.

---

## 6. Design notes

The look comes from the subject: highway signage and the black-and-yellow plates on Indian self-drive rentals.

- Palette: signboard green `#0b5d44`, deep green `#07402f`, plate yellow `#f2c200`, a cool off-white `#f3f5f1`, ink `#1a2822`.
- Type: Barlow Condensed for headings and plates, Barlow for text (loaded from Google Fonts, with system fallbacks).
- The number plate is the single strong visual element. Everything else is flat, with thin rules instead of shadows or card grids.
- Accessibility: visible focus, a skip link, labelled form fields, native `<dialog>` modals (focus trap and Escape for free), reduced-motion support, and layouts that work down to phone width.

To restyle, change the variables at the top of `src/styles.css`.

---

## 7. Things I noticed in the backend (no change needed to run)

1. **Admins cannot list inactive cities or pickup points.** `GET /api/cities` and `.../pickup-points` return active items only, and no admin list endpoint exists. So once you deactivate a city or pickup point it disappears from the admin page and cannot be reactivated from the UI. Fix: add admin `GET` endpoints that return everything (a `findAll` on both repositories), then point `AdminLocations.jsx` at them.
2. **No endpoint lists a vendor's payments or a single vendor booking.** Not needed by the UI as built.
3. **Finance pages need vendor ids.** *Vendor balances* only lists vendors who are owed money. To open any other vendor's finance page, use the *Finance* button on the *Vendors* page.
4. **Default secrets are in `application.properties`** (JWT secret, admin password, `root`/`root`). Replace all of them with environment variables before deploying.

---

## 8. Troubleshooting

| Symptom | Likely cause and fix |
|---|---|
| "Cannot reach the server" | Backend not running, wrong `VITE_API_BASE_URL`, or the page is not served from an allowed origin. Use port 5173 or add your origin to `CORS_ALLOWED_ORIGINS` |
| Browser console shows a CORS error | Same as above. Remember to restart the backend after changing the variable |
| Sign-in says "Account is not active" | The user's status is Inactive or Suspended. Change it as admin |
| Vendor cannot add vehicles | The vendor account is not approved yet |
| Vehicle form has no pickup points | The city has no active pickup point. Add one in admin |
| Vehicles missing from search | The vehicle must be Active, its vendor approved, its pickup point active, and (with dates) free for the whole period |
| "Pickup time (10:00 AM) must be in the future" | Choosing today after 10:00 AM. Pick tomorrow or later |
| Payout "Amount exceeds the eligible unpaid balance" | The vendor balance is lower than the amount. Complete bookings first |
| Blank page on refresh in production | Your web server must fall back to `index.html` |

---

## 9. Adding a feature

1. Add the call to `src/api/endpoints.js`.
2. Build the page in `src/pages/<role>/`, using `usePaged` or `useAsync` for data and the components in `ui.jsx` for tables, forms and dialogs.
3. Add the route in `src/App.jsx` (and a sidebar link in the matching nav array).
