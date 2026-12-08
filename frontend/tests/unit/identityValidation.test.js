import { describe, expect, it } from 'vitest';
import {
  FIELD_LIMITS,
  normalizeMobile,
  toLoginIdentifier,
  toMobileDigits,
  toRegistrationMobile,
  validateLoginField,
  validateRegistrationField,
} from '../../src/features/identity/validation';

describe('identity field validation', () => {
  it('matches the Identity registration name and email constraints', () => {
    expect(validateRegistrationField('fullName', 'Alex Morgan')).toBeUndefined();
    expect(validateRegistrationField('fullName', "Anne-Marie O'Neil Jr.")).toBeUndefined();
    expect(validateRegistrationField('fullName', 'A')).toMatch(/at least 2/);
    expect(validateRegistrationField('fullName', 'Alex 2')).toMatch(/numbers or symbols/);
    expect(validateRegistrationField('email', 'alex@example.com')).toBeUndefined();
    expect(validateRegistrationField('email', 'alex@example')).toBe('Enter a valid email address.');
  });

  it('accepts only 10-digit Indian mobile numbers starting with 6, 7, 8 or 9', () => {
    expect(validateRegistrationField('mobile', '9876543210')).toBeUndefined();
    expect(validateRegistrationField('mobile', '6123456789')).toBeUndefined();
    expect(validateRegistrationField('mobile', '')).toBe('Enter your mobile number.');
    expect(validateRegistrationField('mobile', '5876543210')).toBe('Mobile number must start with 6, 7, 8 or 9.');
    expect(validateRegistrationField('mobile', '98765')).toBe('Mobile number must be 10 digits.');
  });

  it('keeps only 10 digits from typed or pasted mobile numbers and adds +91 for the API', () => {
    expect(toMobileDigits('98a76-54 3210')).toBe('9876543210');
    expect(toMobileDigits('+91 98765 43210')).toBe('9876543210');
    expect(toMobileDigits('09876543210')).toBe('9876543210');
    expect(toMobileDigits('987654321099')).toBe('9876543210');
    expect(toRegistrationMobile('9876543210')).toBe('+919876543210');
  });

  it('requires a long password with a capital letter, a number and a symbol', () => {
    expect(validateRegistrationField('password', '   ')).toBe('Create a password.');
    expect(validateRegistrationField('password', 'Short1!')).toBe('Password must be at least 12 characters.');
    expect(validateRegistrationField('password', 'validpassword')).toBe('Include a capital letter, a number & a symbol.');
    expect(validateRegistrationField('password', 'Validpassword')).toBe('Include a number & a symbol.');
    expect(validateRegistrationField('password', 'Validpassword1')).toBe('Include a symbol.');
    expect(validateRegistrationField('password', 'ValidPassword!123')).toBeUndefined();
  });

  it('requires the confirmation to match the password', () => {
    const draft = { password: 'ValidPassword!123' };
    expect(validateRegistrationField('confirmPassword', '', draft)).toBe('Re-enter your password.');
    expect(validateRegistrationField('confirmPassword', 'ValidPassword!124', draft)).toBe('Passwords do not match.');
    expect(validateRegistrationField('confirmPassword', 'ValidPassword!123', draft)).toBeUndefined();
  });

  it('keeps sign-in validation lenient but catches obvious mistakes', () => {
    expect(validateLoginField('identifier', '')).toBe('Enter your email address or mobile number.');
    expect(validateLoginField('identifier', 'alex@')).toBe('Enter a valid email address.');
    expect(validateLoginField('identifier', '+91 98765 43210')).toBeUndefined();
    expect(validateLoginField('identifier', '9876543210')).toBeUndefined();
    expect(validateLoginField('identifier', 'alex')).toBe('Enter a valid email address or mobile number.');
    expect(validateLoginField('password', '')).toBe('Enter your password.');
  });

  it('normalizes sign-in mobile identifiers to the stored +91 format', () => {
    expect(normalizeMobile(' +91 (98765) 432-10 ')).toBe('+919876543210');
    expect(toLoginIdentifier(' Alex@Example.com ')).toBe('Alex@Example.com');
    expect(toLoginIdentifier('+91 98765 43210')).toBe('+919876543210');
    expect(toLoginIdentifier('98765 43210')).toBe('+919876543210');
    expect(toLoginIdentifier('919876543210')).toBe('+919876543210');
  });

  it('defines field-specific maximum lengths', () => {
    expect(FIELD_LIMITS).toEqual({ fullName: 120, email: 254, mobile: 10, password: 128, identifier: 254 });
  });
});
