export const marketQuoteSuccess = Object.freeze({
  stockId: '00000000-0000-0000-0000-000000000001',
  symbol: 'RELIANCE.NS',
  name: 'Reliance Industries Ltd.',
  currency: 'INR',
  market: 'NSE',
  lastPrice: 2921.45,
  changeAmount: 31.35,
  changePercent: 1.08,
  open: 2899.0,
  high: 2931.8,
  low: 2887.25,
  previousClose: 2890.1,
  volume: 4567890,
  marketStatus: 'OPEN',
  providerTimestampUtc: '2024-09-23T09:20:00Z',
  freshness: 'LIVE',
});

export const marketQuoteUnavailable = Object.freeze({
  ...marketQuoteSuccess,
  lastPrice: null,
  changeAmount: null,
  changePercent: null,
  providerTimestampUtc: null,
  marketStatus: 'UNKNOWN',
  freshness: 'UNAVAILABLE',
});

export const marketQuoteStale = Object.freeze({ ...marketQuoteSuccess, freshness: 'STALE' });

export const marketQuoteRetryableError = Object.freeze({
  status: 503,
  code: 'MARKET_DATA_UNAVAILABLE',
  message: 'Market data is temporarily unavailable.',
  retryable: true,
});
