import { describe, expect, it } from 'vitest';
import { readFileSync } from 'node:fs';
import { authenticatedDestination } from '../../src/routes/redirectPolicy';

const source = readFileSync(new globalThis.URL('../../src/features/identity/screens/LoginScreen.jsx', import.meta.url), 'utf8');

describe('identity login flow contract', () => {
  it('submits through the Gateway adapter and keeps the session in memory', () => {
    expect(source).toMatch(/identityApi\.login\(\{ identifier: toLoginIdentifier\(draft\.identifier\), password: draft\.password \}\)/);
    expect(source).toMatch(/setAccessToken\(result\.accessToken\)/);
    expect(source).toMatch(/hydrateCurrentUser\(dispatch, identityApi\.session\)/);
    expect(source).not.toMatch(/localStorage|sessionStorage|refreshToken/);
  });

  it('clears the password after success and every safe failure outcome', () => {
    expect(source.match(/password: ''/g).length).toBeGreaterThanOrEqual(2);
    expect(source).toMatch(/getReadableErrorMessage\(error, \{ context: 'signIn' \}\)/);
    expect(source).not.toMatch(/error\.message/);
  });

  it('uses only a safe role-authorized post-login destination', () => {
    expect(authenticatedDestination({ role: 'INVESTOR' }, '?returnTo=/portfolio')).toBe('/portfolio');
    expect(authenticatedDestination({ role: 'INVESTOR' }, '?returnTo=/admin/kyc')).toBe('/market/discovery');
    expect(authenticatedDestination({ role: 'ADMIN' }, '')).toBe('/admin/kyc');
    expect(authenticatedDestination({ role: 'INVESTOR' }, '?returnTo=https://evil.test')).toBe('/market/discovery');
  });
});
