export const marketState = Object.freeze({ status: 'not-yet-loaded', freshness: { kind: 'unknown', timestamp: null, timezone: null }, stream: 'disconnected', data: null });
export const freshnessLabel = (freshness = {}) => ({ current: 'Current', delayed: 'Delayed', stale: 'Stale', unavailable: 'Unavailable', unknown: 'Not yet loaded' }[freshness.kind] || 'Not yet loaded');
export const createMarketState = (patch = {}) => ({ ...marketState, ...patch, freshness: { ...marketState.freshness, ...(patch.freshness || {}) } });
export const createDiscoveryState = (patch = {}) => ({ status: 'not-yet-loaded', query: { q: '', exchange: '', market: '', sector: '', sort: 'symbol', page: 1, pageSize: 20 }, result: null, error: null, ...patch });
export const discoveryErrorStatus = (error) => {
  if (error?.status === 401 || error?.status === 403 || error?.category === 'denied') return 'denied';
  if (error?.status === 429 || error?.category === 'rateLimited') return 'rateLimited';
  if (error?.category === 'unavailable' || error?.category === 'uncertain' || error?.status === 503 || error?.status === 408) return 'unavailable';
  if (error?.status >= 500) return 'failure';
  if (error?.category === 'validation' || error?.status === 400 || error?.status === 422) return 'validation';
  return 'failure';
};
export const discoveryErrorState = (error) => {
  const status = discoveryErrorStatus(error);
  return createDiscoveryState({ status, error: { code: error?.code || 'DISCOVERY_REQUEST_FAILED', retryable: Boolean(error?.retryable) } });
};
export const discoveryPageState = (result) => ({ number: result?.page?.number || 1, pageSize: result?.page?.pageSize || 20, totalItems: result?.page?.totalItems || 0, totalPages: result?.page?.totalPages || 0, hasNext: Boolean(result?.page?.hasNext), hasPrevious: Boolean(result?.page?.hasPrevious) });

export const quoteErrorStatus = (error) => {
  if (error?.status === 401 || error?.status === 403 || error?.category === 'denied') return 'denied';
  if (error?.status === 429 || error?.category === 'rateLimited') return 'rateLimited';
  if (error?.retryable || error?.status === 503 || error?.status === 408) return 'unavailable';
  return 'failure';
};
export const quoteViewState = (quote) => quote?.freshness === 'STALE' ? 'stale' : quote?.freshness === 'UNAVAILABLE' ? 'unavailable' : 'success';
export const isRetryableQuoteError = (error) => Boolean(error?.retryable && [429, 503].includes(error?.status));
export const quoteStatusLabel = (quote) => quote?.freshness === 'STALE' ? 'Stale quote' : quote?.freshness === 'UNAVAILABLE' ? 'Quote unavailable' : quote?.marketStatus || 'Market status unavailable';
export const quoteErrorMessage = (error) => error?.code === 'PROVIDER_UNAVAILABLE' ? 'The market-data provider is temporarily unavailable.' : error?.message || 'The quote could not be loaded.';
export const quoteFreshnessText = (freshness) => ({ LIVE: 'Live', DELAYED: 'Delayed', STALE: 'Stale', UNAVAILABLE: 'Unavailable' }[freshness] || 'Unknown');
export const formatQuoteNumber = (value, options = {}) => value === null || value === undefined ? '—' : new Intl.NumberFormat('en-IN', options).format(value);
export const formatQuotePrice = (value, currency = 'INR') => value === null || value === undefined ? '—' : new Intl.NumberFormat('en-IN', { style: 'currency', currency, minimumFractionDigits: 2, maximumFractionDigits: 2 }).format(value);
export const formatQuoteTimestamp = (value) => value ? new Intl.DateTimeFormat('en-IN', {
  year: 'numeric', month: 'short', day: '2-digit',
  hour: '2-digit', minute: '2-digit', second: '2-digit', timeZoneName: 'short', timeZone: 'Asia/Kolkata',
}).format(new Date(value)) : 'Timestamp unavailable';
