import { StateMessage } from '../components/feedback/StateMessage';
import { Link } from 'react-router-dom';
export const DeniedPage = () => <StateMessage role="alert" title="Access denied" message="Your account cannot access this content. No protected information was loaded." action="Return to market" onAction={() => { window.location.href = '/market/discovery'; }} />;
export const UnavailablePage = ({ onRetry }) => <StateMessage role="alert" title="Temporarily unavailable" message="We could not verify your session. No protected information was loaded." action="Retry" onAction={onRetry} />;
export const RecoveryPage = ({ returnTo = '/market/discovery' }) => <StateMessage role="alert" title="Session expired" message="Sign in again to continue securely." action={<Link to={`/sign-in?returnTo=${encodeURIComponent(returnTo)}`}>Sign in</Link>} />;
export const NotFoundPage = () => <StateMessage title="Page not found" message="This address is not a canonical Stockastic route." role="alert" />;
export const BootstrapPage = () => <StateMessage title="Checking session" message="Verifying your cookie session before protected content is shown." />;
