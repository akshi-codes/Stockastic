import { describe, expect, it } from 'vitest';
import { PERSIST_ALLOWLIST } from '../../src/store/store';
describe('state boundaries', () => { it('does not persist authentication or domain payloads', () => { expect(PERSIST_ALLOWLIST).toEqual(['preferences']); }); });
describe('Portfolio privacy boundary', () => {
  it('does not add wallet data to the persistent Redux allowlist', () => {
    expect(PERSIST_ALLOWLIST.some((entry) => /wallet|portfolio|balance|account|token|credential/i.test(entry))).toBe(false);
  });
});
