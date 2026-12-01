import { Navigate, useLocation } from 'react-router-dom';
import { homePathFor, useAuth } from './AuthContext';

/** Renders children only for signed-in users that have one of the given roles. */
export function RequireRole({ roles, children }) {
  const { isAuthenticated, user, role } = useAuth();
  const location = useLocation();

  if (!isAuthenticated) {
    return <Navigate to="/login" replace state={{ from: location.pathname + location.search }} />;
  }
  const allowed = (user?.roles || []).some((r) => roles.includes(r));
  if (!allowed) return <Navigate to={homePathFor(role)} replace />;
  return children;
}

export function RequireAuth({ children }) {
  const { isAuthenticated } = useAuth();
  const location = useLocation();
  if (!isAuthenticated) {
    return <Navigate to="/login" replace state={{ from: location.pathname + location.search }} />;
  }
  return children;
}
