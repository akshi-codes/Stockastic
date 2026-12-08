import { describe, expect, it } from 'vitest';
import { normalizeError, redact } from '../../src/api/errorHandling';
import { gatewayOnly } from '../helpers/gateway';
import { readFileSync } from 'node:fs';

const adapterFiles = ['identity', 'market', 'trading', 'portfolio'].map((domain) => readFileSync(new globalThis.URL(`../../src/features/${domain}/api.js`, import.meta.url), 'utf8'));
const gatewayClient = readFileSync(new globalThis.URL('../../src/api/gatewayClient.js', import.meta.url), 'utf8');
const loginScreen = readFileSync(new globalThis.URL('../../src/features/identity/screens/LoginScreen.jsx', import.meta.url), 'utf8');

describe('safety evidence', () => {
  it('does not expose credentials or private payloads in diagnostics', () => {
    const safe = JSON.stringify(redact({ accessToken: 'x', nested: { bankAccount: 'private' }, message: 'safe' }));
    expect(safe).not.toContain('x');
    expect(safe).not.toContain('private');
    expect(safe).toContain('safe');
  });
  it('normalizes denied/unavailable errors with a safe message and correlation id', () => {
    const denied = normalizeError({ response: { status: 403 }, config: { headers: { 'X-Correlation-Id': 'corr-fixture' } } });
    const unavailable = normalizeError({ response: { status: 503 }, config: { headers: { 'X-Correlation-Id': 'corr-fixture' } } });
    const rateLimited = normalizeError({ response: { status: 429, headers: { 'Retry-After': '30' }, data: { code: 'RATE_LIMITED' } } });
    const uncertain = normalizeError({ code: 'ETIMEDOUT' });
    expect(denied.category).toBe('denied');
    expect(unavailable.category).toBe('unavailable');
    expect(rateLimited.category).toBe('rateLimited');
    expect(rateLimited.retryAfter).toBe('30');
    expect(uncertain.category).toBe('uncertain');
    expect(denied.correlationId).toBe('corr-fixture');
    expect(denied.message).not.toMatch(/token|stack|internal|credential/i);
  });
  it('keeps all feature adapters on Gateway paths', () => adapterFiles.forEach((file) => {
    expect(file).not.toMatch(/https?:\/\/|localhost|database|direct-service/i);
    [...file.matchAll(/url:\s*['`]([^'`$]+)['`]/g)].forEach(([, url]) => expect(gatewayOnly(url)).toBe(true));
  }));
  it('keeps browser credentials and access context out of persistent storage, URLs, and diagnostics', () => {
    expect(gatewayClient).not.toMatch(/localStorage|sessionStorage/);
    expect(loginScreen).not.toMatch(/localStorage|sessionStorage|refreshToken|console\./);
  });
});
