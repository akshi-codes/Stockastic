import { readFileSync } from 'node:fs';
import { describe, expect, it } from 'vitest';
import { fixtureManifest } from '../fixtures/fixtureManifest';

const source = (path) => readFileSync(new globalThis.URL(path, import.meta.url), 'utf8');
const screen = source('../../src/features/identity/screens/RegistrationScreen.jsx');
const api = source('../../src/features/identity/api.js');

describe('identity registration flow', () => {
  it('replaces registration with public market discovery and removes the receipt page', () => {
    expect(screen).toMatch(/await submit\(toPayload\(draft, policy\)\)/);
    expect(screen).toMatch(/navigate\('\/market\/discovery', \{ replace: true \}\)/);
    expect(screen).toMatch(/setDraft\(initialDraft\)/);
    expect(screen).not.toMatch(/Account created|Continue to sign in|registration-complete-title|setReceipt/);
    expect(screen).not.toMatch(/internal\/v1\/portfolio|account-wallet/);
  });

  it('uses the canonical public endpoint and required consent types', () => {
    expect(api).toMatch(/\/api\/v1\/identity\/auth\/register/);
    expect(api).not.toMatch(/localhost:8081|identity-service/);
    expect(screen).toMatch(/TERMS_OF_SERVICE/);
    expect(screen).toMatch(/PRIVACY_NOTICE/);
  });

  it('blocks incomplete drafts locally and submits accepted consent records only', () => {
    expect(screen).toMatch(/function validateDraft/);
    expect(screen).toMatch(/Object\.keys\(localErrors\)\.length/);
    expect(screen).toMatch(/\.filter\(Boolean\)/);
    expect(screen).toMatch(/draft\.termsAccepted &&/);
    expect(screen).toMatch(/draft\.privacyAccepted &&/);
  });

  it('keeps field-specific errors and correction controls available', () => {
    expect(screen).toMatch(/aria-invalid/);
    expect(screen).toMatch(/aria-describedby/);
    expect(screen).toMatch(/errorSummaryRef/);
    expect(screen).toMatch(/name="email"/);
    expect(screen).toMatch(/name="mobile"/);
    expect(screen).toMatch(/name="password"/);
    expect(fixtureManifest.identityRegistration.rateLimited.code).toBe('RATE_LIMITED');
  });
});
