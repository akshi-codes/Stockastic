import { readFileSync } from 'node:fs';
import { describe, expect, it } from 'vitest';
import { previewStateForError } from '../../src/features/trading/state';

const source = readFileSync(new globalThis.URL('../../src/features/trading/screens/OrderScreen.jsx', import.meta.url), 'utf8');

describe('trading order preview integration contract', () => {
  it('covers Gateway error outcomes without client-side eligibility rules', () => {
    expect(previewStateForError({ code: 'TRADING_ACCOUNT_INELIGIBLE', status: 403 })).toBe('account-ineligible');
    expect(previewStateForError({ code: 'STOCK_NOT_TRADABLE', status: 403 })).toBe('stock-not-tradable');
    expect(previewStateForError({ code: 'STOCK_NOT_FOUND', status: 404 })).toBe('not-found');
    expect(previewStateForError({ code: 'ELIGIBILITY_DEPENDENCY_UNAVAILABLE', status: 503 })).toBe('unavailable');
    expect(source).toContain('tradingApi.previewOrder(value)');
    expect(source).toContain('Submission remains a separate action');
    expect(source).not.toMatch(/accountStatus|kycStatus|tradingEligible/);
  });
});
