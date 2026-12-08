import { describe, expect, it } from 'vitest';
import reducer, { authenticated, signedOut, unavailable } from '../../src/store/sessionSlice';
import { PERSIST_ALLOWLIST } from '../../src/store/store';

describe('session state boundary', () => {
  it('never persists authentication state or credentials', () => {
    expect(PERSIST_ALLOWLIST).toEqual(['preferences']);
  });

  it('rejects late hydration from an older generation', () => {
    const signed = reducer(undefined, signedOut({ generation: 4 }));
    const late = reducer(signed, authenticated({ generation: 3, user: { userId: 'late' }, claims: [] }));
    expect(late.status).toBe('signed-out');
    expect(late.user).toBeNull();
  });

  it('represents unavailable separately from denial and expiry', () => {
    expect(reducer(undefined, unavailable({ generation: 0 })).status).toBe('unavailable');
  });
});
