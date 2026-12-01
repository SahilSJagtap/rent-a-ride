import { useEffect } from 'react';
import { Navigate, Route, Routes, useLocation } from 'react-router-dom';
import { RequireAuth, RequireRole } from './auth/guards';
import { DashboardLayout, NotFound, PublicLayout } from './components/Layouts';

import Home from './pages/public/Home';
import Vehicles from './pages/public/Vehicles';
import VehicleDetail from './pages/public/VehicleDetail';
import Login from './pages/public/Login';
import Register from './pages/public/Register';
import Profile from './pages/shared/Profile';

import MyBookings from './pages/customer/MyBookings';
import BookingDetail from './pages/customer/BookingDetail';

import VendorOverview from './pages/vendor/VendorOverview';
import VendorVehicles from './pages/vendor/VendorVehicles';
import VendorBookings from './pages/vendor/VendorBookings';
import VendorEarnings from './pages/vendor/VendorEarnings';

import AdminOverview from './pages/admin/AdminOverview';
import AdminUsers from './pages/admin/AdminUsers';
import AdminVendors from './pages/admin/AdminVendors';
import AdminVehicles from './pages/admin/AdminVehicles';
import AdminLocations from './pages/admin/AdminLocations';
import { AdminBookings, AdminPayments, AdminReviews } from './pages/admin/AdminMonitoring';
import AdminFinance from './pages/admin/AdminFinance';
import { AdminFinanceVendors, AdminVendorFinance } from './pages/admin/AdminFinanceVendors';
import { AdminAuditLog, AdminFinanceBookings, AdminFinancePayouts } from './pages/admin/AdminFinanceLists';

const customerNav = [{ to: '/account/bookings', label: 'My bookings' }];

const vendorNav = [
  { to: '/vendor', label: 'Overview', end: true },
  { to: '/vendor/vehicles', label: 'Vehicles' },
  { to: '/vendor/bookings', label: 'Bookings' },
  { to: '/vendor/earnings', label: 'Earnings' },
];

const adminNav = [
  { to: '/admin', label: 'Overview', end: true },
  { heading: 'People' },
  { to: '/admin/users', label: 'Users' },
  { to: '/admin/vendors', label: 'Vendors' },
  { heading: 'Fleet' },
  { to: '/admin/vehicles', label: 'Vehicles' },
  { to: '/admin/locations', label: 'Cities and pickup points' },
  { heading: 'Activity' },
  { to: '/admin/bookings', label: 'Bookings' },
  { to: '/admin/payments', label: 'Payments' },
  { to: '/admin/reviews', label: 'Reviews' },
  { heading: 'Money' },
  { to: '/admin/finance', label: 'Finance summary', end: true },
  { to: '/admin/finance/vendors', label: 'Vendor balances' },
  { to: '/admin/finance/bookings', label: 'Commission records' },
  { to: '/admin/finance/payouts', label: 'Payouts' },
  { to: '/admin/finance/audit', label: 'Audit log' },
];

function ScrollToTop() {
  const { pathname } = useLocation();
  useEffect(() => {
    window.scrollTo(0, 0);
  }, [pathname]);
  return null;
}

export default function App() {
  return (
    <>
      <a href="#main" className="skip-link">
        Skip to content
      </a>
      <ScrollToTop />
      <Routes>
        <Route element={<PublicLayout />}>
          <Route index element={<Home />} />
          <Route path="vehicles" element={<Vehicles />} />
          <Route path="vehicles/:id" element={<VehicleDetail />} />
          <Route path="login" element={<Login />} />
          <Route path="register" element={<Register />} />
          <Route
            path="profile"
            element={
              <RequireAuth>
                <Profile />
              </RequireAuth>
            }
          />
          <Route path="*" element={<NotFound />} />
        </Route>

        <Route
          path="account"
          element={
            <RequireRole roles={['CUSTOMER']}>
              <DashboardLayout title="My account" links={customerNav} />
            </RequireRole>
          }
        >
          <Route index element={<Navigate to="bookings" replace />} />
          <Route path="bookings" element={<MyBookings />} />
          <Route path="bookings/:id" element={<BookingDetail />} />
        </Route>

        <Route
          path="vendor"
          element={
            <RequireRole roles={['VENDOR']}>
              <DashboardLayout title="Vendor desk" links={vendorNav} />
            </RequireRole>
          }
        >
          <Route index element={<VendorOverview />} />
          <Route path="vehicles" element={<VendorVehicles />} />
          <Route path="bookings" element={<VendorBookings />} />
          <Route path="earnings" element={<VendorEarnings />} />
        </Route>

        <Route
          path="admin"
          element={
            <RequireRole roles={['ADMIN']}>
              <DashboardLayout title="Administration" links={adminNav} />
            </RequireRole>
          }
        >
          <Route index element={<AdminOverview />} />
          <Route path="users" element={<AdminUsers />} />
          <Route path="vendors" element={<AdminVendors />} />
          <Route path="vehicles" element={<AdminVehicles />} />
          <Route path="locations" element={<AdminLocations />} />
          <Route path="bookings" element={<AdminBookings />} />
          <Route path="payments" element={<AdminPayments />} />
          <Route path="reviews" element={<AdminReviews />} />
          <Route path="finance" element={<AdminFinance />} />
          <Route path="finance/vendors" element={<AdminFinanceVendors />} />
          <Route path="finance/vendors/:vendorId" element={<AdminVendorFinance />} />
          <Route path="finance/bookings" element={<AdminFinanceBookings />} />
          <Route path="finance/payouts" element={<AdminFinancePayouts />} />
          <Route path="finance/audit" element={<AdminAuditLog />} />
        </Route>
      </Routes>
    </>
  );
}
