import { useSelector } from 'react-redux';
import { Navigate, useLocation } from 'react-router-dom';
import { LoginScreen } from './screens/LoginScreen';
import { selectIsAuthenticated } from '../../store/sessionSlice';
import { authenticatedDestination } from '../../routes/redirectPolicy';

export function IdentityPublicRoutes() {
  const location = useLocation();
  const authenticated = useSelector(selectIsAuthenticated);
  const user = useSelector((state) => state.session.user);
  if (authenticated) return <Navigate replace to={authenticatedDestination(user, location.search)} />;
  return <LoginScreen />;
}
