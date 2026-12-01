// Every backend endpoint, grouped by who may call it. Pages never build URLs themselves.
import { http } from './client';

const pub = { auth: false };

// ---------- public ----------
export const authApi = {
  login: (body) => http.post('/api/auth/login', body, pub),
  registerCustomer: (body) => http.post('/api/auth/register/customer', body, pub),
  registerVendor: (body) => http.post('/api/auth/register/vendor', body, pub),
};

export const locationApi = {
  cities: () => http.get('/api/cities', pub),
  pickupPoints: (cityId) => http.get(`/api/cities/${cityId}/pickup-points`, pub),
};

export const vehicleApi = {
  search: (params) => http.get('/api/vehicles/search', { params, auth: false }),
  get: (id) => http.get(`/api/vehicles/${id}`, pub),
  reviews: (id, params) => http.get(`/api/vehicles/${id}/reviews`, { params, auth: false }),
  rating: (id) => http.get(`/api/vehicles/${id}/rating`, pub),
};

// ---------- any signed-in user ----------
export const userApi = {
  me: () => http.get('/api/users/me'),
  update: (body) => http.put('/api/users/me', body),
};

// ---------- customer ----------
export const customerApi = {
  createBooking: (body) => http.post('/api/customer/bookings', body),
  bookings: (params) => http.get('/api/customer/bookings', { params }),
  booking: (id) => http.get(`/api/customer/bookings/${id}`),
  cancelBooking: (id) => http.post(`/api/customer/bookings/${id}/cancel`),
  pay: (body) => http.post('/api/customer/payments', body),
  payments: (bookingId) => http.get(`/api/customer/bookings/${bookingId}/payments`),
  createReview: (body) => http.post('/api/customer/reviews', body),
};

// ---------- vendor ----------
export const vendorApi = {
  profile: () => http.get('/api/vendor/profile'),
  vehicles: (params) => http.get('/api/vendor/vehicles', { params }),
  createVehicle: (body) => http.post('/api/vendor/vehicles', body),
  updateVehicle: (id, body) => http.put(`/api/vendor/vehicles/${id}`, body),
  removeVehicle: (id) => http.del(`/api/vendor/vehicles/${id}`),
  bookings: (params) => http.get('/api/vendor/bookings', { params }),
  completeBooking: (id) => http.post(`/api/vendor/bookings/${id}/complete`),
  // finance (vendor is always taken from the JWT, never sent by the client)
  financeSummary: () => http.get('/api/vendor/finance/summary'),
  financeBookings: (params) => http.get('/api/vendor/finance/bookings', { params }),
  payouts: (params) => http.get('/api/vendor/finance/payouts', { params }),
  payout: (id) => http.get(`/api/vendor/finance/payouts/${id}`),
};

// ---------- admin ----------
export const adminApi = {
  stats: () => http.get('/api/admin/stats'),

  users: (params) => http.get('/api/admin/users', { params }),
  setUserStatus: (id, status) => http.put(`/api/admin/users/${id}/status`, { status }),

  createCity: (body) => http.post('/api/admin/cities', body),
  updateCity: (id, body) => http.put(`/api/admin/cities/${id}`, body),
  createPickupPoint: (body) => http.post('/api/admin/pickup-points', body),
  updatePickupPoint: (id, body) => http.put(`/api/admin/pickup-points/${id}`, body),

  vendors: (params) => http.get('/api/admin/vendors', { params }),
  approveVendor: (id) => http.put(`/api/admin/vendors/${id}/approve`),
  rejectVendor: (id) => http.put(`/api/admin/vendors/${id}/reject`),

  vehicles: (params) => http.get('/api/admin/vehicles', { params }),
  suspendVehicle: (id) => http.put(`/api/admin/vehicles/${id}/suspend`),
  reinstateVehicle: (id) => http.put(`/api/admin/vehicles/${id}/reinstate`),

  bookings: (params) => http.get('/api/admin/bookings', { params }),
  payments: (params) => http.get('/api/admin/payments', { params }),
  reviews: (params) => http.get('/api/admin/reviews', { params }),
};

export const financeApi = {
  commission: () => http.get('/api/admin/finance/commission'),
  updateCommission: (ratePercent) => http.put('/api/admin/finance/commission', { ratePercent }),
  commissionHistory: (params) => http.get('/api/admin/finance/commission/history', { params }),

  summary: () => http.get('/api/admin/finance/summary'),
  eligibleVendors: () => http.get('/api/admin/finance/vendors'),
  vendorSummary: (vendorId) => http.get(`/api/admin/finance/vendors/${vendorId}/summary`),

  bookings: (params) => http.get('/api/admin/finance/bookings', { params }),
  booking: (bookingId) => http.get(`/api/admin/finance/bookings/${bookingId}`),
  refund: (bookingId, reason) => http.post(`/api/admin/finance/bookings/${bookingId}/refund`, { reason }),

  createAdjustment: (vendorId, body) => http.post(`/api/admin/finance/vendors/${vendorId}/adjustments`, body),
  adjustments: (vendorId, params) => http.get(`/api/admin/finance/vendors/${vendorId}/adjustments`, { params }),

  // Idempotency-Key makes a double-click or a network retry create only one payout.
  initiatePayout: (vendorId, amount, idempotencyKey) =>
    http.post(`/api/admin/finance/vendors/${vendorId}/payouts`, { amount }, {
      headers: idempotencyKey ? { 'Idempotency-Key': idempotencyKey } : undefined,
    }),
  payouts: (params) => http.get('/api/admin/finance/payouts', { params }),
  payout: (id) => http.get(`/api/admin/finance/payouts/${id}`),
  completePayout: (id, transferReference) =>
    http.put(`/api/admin/finance/payouts/${id}/complete`, transferReference ? { transferReference } : {}),
  failPayout: (id, reason) => http.put(`/api/admin/finance/payouts/${id}/fail`, { reason }),
  retryPayout: (id) => http.put(`/api/admin/finance/payouts/${id}/retry`),

  auditLog: (params) => http.get('/api/admin/finance/audit-log', { params }),
};
