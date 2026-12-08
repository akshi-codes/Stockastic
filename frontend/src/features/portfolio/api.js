import { gatewayRequest } from '../../api/gatewayClient';
import { isWalletReadContractApproved } from './state';

/**
 * Rejects wallet reads while the Portfolio-owned versioned response contract is
 * pending. This keeps browser traffic on approved Gateway routes and prevents
 * the frontend from falling back to internal endpoints or guessed fields.
 */
const walletContractPending = () => Promise.reject({
  category: 'unavailable',
  message: 'The Portfolio wallet view is not available yet.',
});

/**
 * Read-only Gateway adapters for Portfolio presentation data.
 *
 * These methods intentionally expose no account creation, funding, withdrawal,
 * repair, or other financial mutation. The wallet adapter is schema-gated by
 * Portfolio ownership and never calls an internal service path from the browser.
 */
export const portfolioApi = Object.freeze({
  summary: () => gatewayRequest({ method: 'GET', url: '/api/v1/portfolio' }),
  allocation: () => gatewayRequest({ method: 'GET', url: '/api/v1/portfolio/allocation' }),
  performance: () => gatewayRequest({ method: 'GET', url: '/api/v1/portfolio/performance' }),
  holdings: () => gatewayRequest({ method: 'GET', url: '/api/v1/portfolio/holdings' }),
  wallet: () => isWalletReadContractApproved()
    ? gatewayRequest({ method: 'GET', url: '/api/v1/portfolio/wallet' })
    : walletContractPending(),
  ledger: () => gatewayRequest({ method: 'GET', url: '/api/v1/portfolio/wallet/ledger' }),
});

/**
 * Converts an optional Gateway response into the minimal ephemeral state needed
 * by a screen. Financial data remains in feature memory and is not persisted in
 * Redux or browser storage.
 */
export const portfolioPresentation = (response) => ({
  data: response ?? null,
  state: response == null ? 'empty' : 'success',
});
