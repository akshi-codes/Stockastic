import { HoldingsScreen } from './screens/HoldingsScreen';
import { WalletScreen } from './screens/WalletScreen';

/**
 * Protected Portfolio routes. The elements are presentation-only; wallet
 * mutations and response-schema decisions remain owned by Portfolio.
 */
export const portfolioRoutes = Object.freeze([{ path: '/portfolio', element: <HoldingsScreen /> }, { path: '/portfolio/holdings', element: <HoldingsScreen /> }, { path: '/portfolio/wallet', element: <WalletScreen state="success" /> }]);
