import { describe, expect, it } from 'vitest';
import { formatQuoteTimestamp, isRetryableQuoteError, quoteErrorMessage, quoteViewState } from '../../../../src/features/market/state';

describe('MD-US-004 quote degradation state', () => {
  it('distinguishes stale and successful unavailable snapshots', () => {
    expect(quoteViewState({ freshness: 'STALE' })).toBe('stale');
    expect(quoteViewState({ freshness: 'UNAVAILABLE' })).toBe('unavailable');
  });
  it('never treats missing quote numbers as retryable data', () => {
    expect(isRetryableQuoteError({ status: 502, retryable: true })).toBe(false);
    expect(isRetryableQuoteError({ status: 503, retryable: true })).toBe(true);
    expect(quoteErrorMessage({ code: 'PROVIDER_UNAVAILABLE' })).toContain('provider');
  });
  it('formats provider UTC timestamps in the documented India market timezone', () => {
    expect(formatQuoteTimestamp('2026-09-07T03:50:00Z')).toContain('09:20:00');
    expect(formatQuoteTimestamp('2026-09-07T03:50:00Z')).toContain('IST');
  });
});
