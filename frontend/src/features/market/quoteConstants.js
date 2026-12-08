export const QUOTE_TEXT = Object.freeze({ loading: 'Loading the latest available quote…', stale: 'This quote is stale. Its source time is preserved below.', unavailable: 'A quote is not currently available for this stock.', retry: 'Retry quote request', timestamp: 'Source time', missingValue: '—', providerError: 'The market-data provider is temporarily unavailable.' });
export const QUOTE_STATISTICS = Object.freeze([['open', 'Open'], ['high', 'High'], ['low', 'Low'], ['previousClose', 'Previous close'], ['volume', 'Volume']]);
export const QUOTE_ANNOUNCEMENTS = Object.freeze({
  loading: 'Loading quote',
  loaded: 'Quote loaded',
  delayedPrefix: 'Quote delayed. As of',
  unavailable: 'Quote unavailable. No current price',
  retryAvailable: 'Quote temporarily unavailable. Retry available.',
});
