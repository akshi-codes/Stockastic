import { describe, expect, it } from 'vitest';
import { validateHandoff } from '../../src/integration/handoffSchema';
import { redact } from '../../src/api/errorHandling';
import { safeReturnDestination } from '../../src/routes/redirectPolicy';
describe('frontend contracts', () => {
  it('rejects incomplete handoffs', () => expect(validateHandoff({ domain: 'Identity' }).valid).toBe(false));
  it('redacts sensitive values', () => expect(redact({ token: 'secret' }).token).toBe('[REDACTED]'));
  it('allows only internal return destinations', () => expect(safeReturnDestination('https://evil.test')).toBe('/market/discovery'));
});
