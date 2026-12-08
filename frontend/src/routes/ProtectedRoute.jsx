import { Navigate, Outlet, useLocation } from 'react-router-dom';
import { useSelector } from 'react-redux';
import { selectSessionStatus, selectCanAccess } from '../store/sessionSlice';
import { BootstrapPage, DeniedPage, RecoveryPage, UnavailablePage } from './fallbackPages';
export function ProtectedRoute({ authorization = 'authenticated' }) {
  const status = useSelector(selectSessionStatus);
  const canAccess = useSelector((state) => selectCanAccess(state, authorization));
  const location = useLocation();
  if (status === 'bootstrapping') return <BootstrapPage />;
  if (status === 'expired') return <RecoveryPage returnTo={location.pathname} />;
  if (status === 'revoked') return <DeniedPage />;
  if (status === 'unavailable') return <UnavailablePage onRetry={() => window.location.reload()} />;
  if (status !== 'authenticated') return <Navigate replace to={`/sign-in?returnTo=${encodeURIComponent(location.pathname)}`} />;
  return canAccess ? <Outlet /> : <DeniedPage />;
}
