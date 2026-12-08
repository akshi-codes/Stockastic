import { readFileSync } from 'node:fs';
import { describe, expect, it } from 'vitest';

const source = readFileSync(new globalThis.URL('../../src/features/identity/screens/RegistrationScreen.jsx', import.meta.url), 'utf8');

describe('identity registration recovery', () => {
  it('represents duplicate, unavailable, pending, and retry-safe outcomes', () => {
    expect(source).toMatch(/DUPLICATE_REGISTRATION/);
    expect(source).toMatch(/unavailable/);
    expect(source).toMatch(/resolveStatus\(draft\.email\.trim\(\), toRegistrationMobile\(draft\.mobile\)\)/);
    expect(source).toMatch(/state === 'loading'/);
    expect(source).toMatch(/resolveBeforeRetry/);
    expect(source).toMatch(/disabled=\{state === 'loading' \|\| !policyReady\}/);
  });

  it('keeps return travel on canonical anonymous routes without route-state secrets', () => {
    expect(source).toMatch(/to="\/sign-in"/);
    expect(source).not.toMatch(/<Link[^>]*\bstate=/);
  });
});
