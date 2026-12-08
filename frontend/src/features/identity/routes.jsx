import { ProfileScreen } from './screens/ProfileScreen';
import { KycScreen } from './screens/KycScreen';
import { RegistrationScreen } from './screens/RegistrationScreen';
export const identityPublicRoutes = Object.freeze([
  { path: '/identity/register', authorization: 'public', element: <RegistrationScreen /> },
]);
export const identityRoutes = Object.freeze([
  { path: '/identity/profile', authorization: 'authenticated', element: <ProfileScreen state="success" /> },
  { path: '/identity/kyc', authorization: 'kyc', element: <KycScreen state="success" /> },
  { path: '/admin/kyc', authorization: 'admin', element: <KycScreen state="success" /> },
]);
