import { useSelector } from 'react-redux';
import { selectSessionStatus } from '../store/sessionSlice';
import { SiteShell } from './SiteShell';
import { publicNavbarProps } from './publicNavbar';

export function MarketDiscoveryShell({ children }) {
  const status = useSelector(selectSessionStatus);
  const showGuestActions = status !== 'bootstrapping' && status !== 'authenticated';
  const navbarProps = {
    ...publicNavbarProps,
    brandHref: null,
    secondaryAction: showGuestActions ? { label: 'Log in', to: '/sign-in' } : null,
    primaryAction: showGuestActions ? { label: 'Register', to: '/identity/register' } : null,
    buttonAction: status === 'authenticated' ? {
      label: 'Log out',
      description: 'Logout is not implemented yet. This placeholder button does not sign you out.',
    } : null,
  };

  return <SiteShell className="public-shell" navbarProps={navbarProps} showFooter={false}>
    <main className="public-content public-content-compact">{children}</main>
  </SiteShell>;
}
