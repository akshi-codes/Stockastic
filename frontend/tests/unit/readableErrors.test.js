import { describe, expect, it } from 'vitest';
import { getReadableErrorMessage, getReadableFieldErrors } from '../../src/api/readableErrors';
import { normalizeError, redact } from '../../src/api/errorHandling';

const normalized = (status, data = {}, extra = {}) => redact(normalizeError({ response: { status, data, headers: extra.headers || {} }, config: { headers: {} } }));

describe('getReadableErrorMessage', () => {
  it('translates known backend codes into human-readable messages', () => {
    expect(getReadableErrorMessage(normalized(401, { code: 'INVALID_CREDENTIALS' }), { context: 'signIn' })).toBe('Your email, mobile number, or password is incorrect.');
    expect(getReadableErrorMessage(normalized(409, { code: 'DUPLICATE_REGISTRATION' }))).toBe('An account with this email or mobile number already exists. Try signing in instead.');
    expect(getReadableErrorMessage(normalized(503, { code: 'AUTHENTICATION_UNAVAILABLE' }))).toMatch(/temporarily unavailable/);
  });

  it('maps transport and status failures without leaking technical text', () => {
    const network = redact(normalizeError({ message: 'Network Error', code: 'ERR_NETWORK', config: { headers: {} } }));
    expect(getReadableErrorMessage(network)).toBe("We couldn't connect to the server. Check your connection and try again.");
    expect(getReadableErrorMessage(normalized(500, { code: 'INTERNAL_ERROR', message: 'java.lang.IllegalStateException' }))).toBe('Something went wrong on our side. Please try again.');
    expect(getReadableErrorMessage(normalized(502))).toBe('Something went wrong on our side. Please try again.');
    expect(getReadableErrorMessage(normalized(401), { context: 'signIn' })).toBe('Your email, mobile number, or password is incorrect.');
    expect(getReadableErrorMessage(new Error('Request failed with status code 418'))).toBe('Something went wrong. Please try again.');
    expect(getReadableErrorMessage(undefined)).toBe('Something went wrong. Please try again.');
  });

  it('includes a readable wait time for rate limits', () => {
    expect(getReadableErrorMessage(normalized(429, { code: 'RATE_LIMITED' }, { headers: { 'retry-after': '30' } }))).toBe('Too many attempts. Please try again in 30 seconds.');
    expect(getReadableErrorMessage(normalized(429, { code: 'RATE_LIMITED' }, { headers: { 'retry-after': '120' } }))).toBe('Too many attempts. Please try again in 2 minutes.');
    expect(getReadableErrorMessage(normalized(429))).toBe('Too many attempts. Please wait a moment and try again.');
  });

  it('explains uncertain registration outcomes', () => {
    const timeout = redact(normalizeError({ code: 'ECONNABORTED', config: { headers: {} } }));
    expect(getReadableErrorMessage(timeout, { context: 'registration' })).toMatch(/couldn't confirm whether your account was created/);
  });
});

describe('getReadableFieldErrors', () => {
  const messages = { email: 'Enter a valid email address.', password: 'Password must be 12–128 characters.', consents: 'Accept both.' };

  it('uses form-owned messages, strips nested paths, and recovers redacted password fields', () => {
    const error = normalized(400, { code: 'VALIDATION_ERROR', fieldErrors: [
      { field: 'email', code: 'INVALID', message: 'must be a well-formed email address' },
      { field: 'password', code: 'INVALID', message: 'size must be between 12 and 128' },
      { field: 'consents[0].documentVersion', code: 'INVALID', message: 'must not be blank' },
      { field: 'unknown', code: 'INVALID', message: 'ignored' },
    ] });
    expect(getReadableFieldErrors(error, messages, { redactedField: 'password' })).toEqual({
      email: messages.email,
      password: messages.password,
      consents: messages.consents,
    });
  });
});
