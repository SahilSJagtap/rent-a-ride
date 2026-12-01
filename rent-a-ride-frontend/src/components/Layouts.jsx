import { Link, NavLink, Outlet, useNavigate } from 'react-router-dom';
import { homePathFor, useAuth } from '../auth/AuthContext';
import { btnClass } from './ui';

function Brand({ to = '/' }) {
  return (
    <Link to={to} className="brand">
      Rent-A-Ride
    </Link>
  );
}

function UserMenu() {
  const { isAuthenticated, user, role, signOut } = useAuth();
  const navigate = useNavigate();
  if (!isAuthenticated) {
    return (
      <div className="topbar-actions">
        <Link to="/login" className="topbar-link">
          Sign in
        </Link>
        <Link to="/register" className="btn btn-plate btn-sm">
          Create account
        </Link>
      </div>
    );
  }
  return (
    <div className="topbar-actions">
      <Link to={homePathFor(role)} className="topbar-link">
        {role === 'ADMIN' ? 'Admin' : role === 'VENDOR' ? 'Vendor desk' : 'My bookings'}
      </Link>
      <Link to="/profile" className="topbar-link">
        {user?.fullName?.split(' ')[0] || 'Profile'}
      </Link>
      <button
        type="button"
        className="topbar-link as-button"
        onClick={() => {
          signOut();
          navigate('/');
        }}
      >
        Sign out
      </button>
    </div>
  );
}

/** Public pages: header, content, footer. */
export function PublicLayout() {
  return (
    <div className="shell">
      <header className="topbar on-board">
        <div className="container topbar-inner">
          <Brand />
          <nav className="topbar-nav" aria-label="Main">
            <NavLink to="/vehicles" className="topbar-link">
              Find a vehicle
            </NavLink>
          </nav>
          <UserMenu />
        </div>
      </header>
      <main id="main">
        <Outlet />
      </main>
      <footer className="footer">
        <div className="container">
          <p>Pickup is at 10:00 AM. Unpaid bookings are released after the payment window. Confirmed bookings can be cancelled until 24 hours before pickup.</p>
        </div>
      </footer>
    </div>
  );
}

/** Admin / vendor / customer areas: sidebar navigation + content. */
export function DashboardLayout({ title, links }) {
  const { user, signOut } = useAuth();
  const navigate = useNavigate();
  return (
    <div className="shell">
      <header className="topbar on-board">
        <div className="container topbar-inner">
          <Brand />
          <span className="topbar-area">{title}</span>
          <div className="topbar-actions">
            <Link to="/vehicles" className="topbar-link">
              Browse vehicles
            </Link>
            <Link to="/profile" className="topbar-link">
              {user?.fullName?.split(' ')[0] || 'Profile'}
            </Link>
            <button
              type="button"
              className="topbar-link as-button"
              onClick={() => {
                signOut();
                navigate('/');
              }}
            >
              Sign out
            </button>
          </div>
        </div>
      </header>
      <div className="dash container">
        <aside className="dash-side">
          <nav aria-label={`${title} navigation`}>
            {links.map((l) =>
              l.heading ? (
                <p key={l.heading} className="side-heading">
                  {l.heading}
                </p>
              ) : (
                <NavLink key={l.to} to={l.to} end={l.end} className={({ isActive }) => (isActive ? 'side-link is-active' : 'side-link')}>
                  {l.label}
                </NavLink>
              )
            )}
          </nav>
        </aside>
        <main id="main" className="dash-main">
          <Outlet />
        </main>
      </div>
    </div>
  );
}

export function NotFound() {
  return (
    <div className="container narrow section">
      <h1>Page not found</h1>
      <p className="muted">The page you opened does not exist or has moved.</p>
      <p>
        <Link to="/" className={btnClass('primary')}>
          Go to the home page
        </Link>
      </p>
    </div>
  );
}

