import { describe, expect, it } from 'vitest';
import { discoveryErrorState, discoveryErrorStatus, discoveryPageState } from '../../../../src/features/market/state';

describe('MD-US-002 discovery state', () => {
  it('maps safe retryable dependency failures without internal details', () => {
    expect(discoveryErrorState({ status: 503, code: 'UNAVAILABLE', retryable: true })).toMatchObject({ status: 'unavailable', error: { code: 'UNAVAILABLE', retryable: true } });
  });
  it('shows connection and timeout failures as retryable unavailability, not bad search input', () => {
    expect(discoveryErrorStatus({ category: 'unavailable' })).toBe('unavailable');
    expect(discoveryErrorStatus({ category: 'uncertain', status: 408 })).toBe('unavailable');
    expect(discoveryErrorStatus({ category: 'validation', status: 400 })).toBe('validation');
    expect(discoveryErrorStatus({ category: 'denied', status: 403 })).toBe('denied');
  });
  it('maps page metadata without exposing result records', () => {
    expect(discoveryPageState({ items: [{ stockId: 'one' }], page: { number: 2, pageSize: 20, totalItems: 41, totalPages: 3, hasNext: true, hasPrevious: true } })).toEqual({ number: 2, pageSize: 20, totalItems: 41, totalPages: 3, hasNext: true, hasPrevious: true });
  });
});
