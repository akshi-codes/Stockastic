import { describe, expect, it } from 'vitest';
import { beginPreview, previewStateForError, rejectPreview, tradingState } from '../../src/features/trading/state';

describe('trading preview state', () => {
  it('keeps preview lifecycle separate from submit mutation', () => {
    const pending = beginPreview(tradingState);
    expect(pending.preview.status).toBe('loading');
    expect(pending.mutation.status).toBe('idle');
    expect(pending.mutation.submitted).toBe(false);
  });
  it('maps authoritative server codes to safe UX states', () => {
    expect(previewStateForError({ code: 'TRADING_ACCOUNT_INELIGIBLE', status: 403 })).toBe('account-ineligible');
    expect(previewStateForError({ code: 'STOCK_NOT_TRADABLE', status: 403 })).toBe('stock-not-tradable');
    expect(previewStateForError({ code: 'ELIGIBILITY_DEPENDENCY_UNAVAILABLE', status: 503 })).toBe('unavailable');
    expect(rejectPreview(tradingState, { code: 'STOCK_NOT_FOUND', status: 404 }).preview.status).toBe('not-found');
  });
});
