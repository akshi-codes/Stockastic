import { describe, expect, it } from 'vitest';
import { safeReturnDestination } from '../../src/routes/redirectPolicy';
import { normalizeError } from '../../src/api/errorHandling';

describe('terminal session recovery', () => {
  it('keeps return destinations same-origin and outside API paths', () => {
    expect(safeReturnDestination('/portfolio?private=value')).toBe('/portfolio');
    expect(safeReturnDestination('//evil.test')).toBe('/market/discovery');
    expect(safeReturnDestination('javascript:alert(1)')).toBe('/market/discovery');
    expect(safeReturnDestination('/api/v1/identity/me')).toBe('/market/discovery');
  });

  it('exposes only stable session codes and correlation', () => {
    const normalized = normalizeError({ response: { status: 401, data: { code: 'SESSION_INVALID', correlationId: 'safe-id', token: 'secret' } } });
    expect(normalized.code).toBe('SESSION_INVALID');
    expect(normalized.correlationId).toBe('safe-id');
    expect(JSON.stringify(normalized)).not.toContain('secret');
  });
});
