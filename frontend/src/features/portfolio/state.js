export const PORTFOLIO_WALLET_READ_CONTRACT_APPROVED = false;

/**
 * Supported wallet meanings used by the shared feedback and accessibility
 * primitives. Each state has explicit text so status is not communicated by
 * colour alone and can be announced to assistive technology.
 */
export const WALLET_VIEW_STATES = Object.freeze([
  'loading',
  'success',
  'empty',
  'validation',
  'denied',
  'unavailable',
  'failure',
  'zero',
  'delayed',
  'stale',
  'not-yet-loaded',
]);

export const WALLET_STATE_LABELS = Object.freeze({
  loading: 'Loading wallet information.',
  success: 'Wallet information is current.',
  empty: 'No wallet information is available.',
  validation: 'Wallet information could not be validated.',
  denied: 'You do not have access to this wallet information.',
  unavailable: 'Wallet information is temporarily unavailable.',
  failure: 'Wallet information could not be loaded.',
  zero: 'Wallet balance is zero.',
  delayed: 'Wallet information is delayed.',
  stale: 'Wallet information may be stale.',
  'not-yet-loaded': 'Wallet information has not loaded yet.',
});

export const portfolioState = Object.freeze({
  holdings: 'not-yet-loaded',
  wallet: 'not-yet-loaded',
  freshness: 'unknown',
  data: null,
});

/**
 * Maps an authoritative value and its metadata to a user-facing meaning.
 * The frontend does not calculate balances, freshness, or ownership from an
 * unapproved response shape; it only reflects supplied state metadata.
 */
export const valueMeaning = (value, meta = {}) => {
  if (meta.notYetLoaded || value === undefined) return 'not-yet-loaded';
  if (meta.unavailable) return 'unavailable';
  if (meta.delayed) return 'delayed';
  if (meta.stale) return 'stale';
  if (value === 0) return 'zero';
  return 'current';
};

export const valueMeaningLabel = (value, meta = {}) => ({
  zero: 'Zero',
  unavailable: 'Unavailable',
  stale: 'Stale',
  delayed: 'Delayed',
  'not-yet-loaded': 'Not yet loaded',
  current: 'Current',
}[valueMeaning(value, meta)]);

export const isWalletViewState = (state) => WALLET_VIEW_STATES.includes(state);

export const walletStateLabel = (state) =>
  WALLET_STATE_LABELS[state] || WALLET_STATE_LABELS.failure;

export const createPortfolioState = (patch = {}) => ({ ...portfolioState, ...patch });

export const isWalletReadContractApproved = () => PORTFOLIO_WALLET_READ_CONTRACT_APPROVED;
