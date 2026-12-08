import { describe, expect, it } from 'vitest';
import { readFileSync } from 'node:fs';

const source = readFileSync(new globalThis.URL('../../src/features/identity/screens/LoginScreen.jsx', import.meta.url), 'utf8');
const feedback = readFileSync(new globalThis.URL('../../src/features/identity/components/AuthFormFeedback.jsx', import.meta.url), 'utf8');

describe('sign-in accessibility contract', () => {
  it('provides labelled keyboard form controls and a visible password toggle', () => {
    expect(source).toMatch(/Label htmlFor="login-identifier"/);
    expect(source).toMatch(/Label htmlFor="login-password"/);
    expect(source).toMatch(/type="submit"/);
    expect(source).toMatch(/aria-label=\{showPassword \? 'Hide password' : 'Show password'\}/);
    expect(source).toMatch(/aria-pressed=\{showPassword\}/);
  });

  it('moves validation or request failure focus to a non-interactive summary and communicates loading', () => {
    expect(source).toMatch(/errorSummaryRef\.current\?\.focus\(\)/);
    expect(feedback).toMatch(/tabIndex=\{-1\}/);
    expect(source).toMatch(/aria-busy=\{state === 'loading'\}/);
    expect(source).toMatch(/aria-invalid=\{Boolean\(errors\.identifier\)\}/);
  });

  it('keeps field and form errors inline in reserved, layout-stable space instead of toasts', () => {
    expect(source).not.toMatch(/Toast/);
    expect(source).toMatch(/<FieldMessage id="login-identifier-error"/);
    expect(source).toMatch(/<FormAlert[\s\S]*ref=\{errorSummaryRef\}/);
    expect(source).toMatch(/getReadableErrorMessage\(error, \{ context: 'signIn' \}\)/);
    expect(feedback).toMatch(/data-field-message/);
    expect(feedback).toMatch(/min-h-6/);
    expect(feedback).toMatch(/data-form-alert/);
    expect(feedback).toMatch(/min-h-\[4\.5rem\]/);
    expect(feedback).toMatch(/aria-live="polite"/);
    expect(feedback).toMatch(/aria-live="assertive"/);
  });

  it('caps every text input length', () => {
    expect(source.match(/maxLength=\{FIELD_LIMITS\.\w+\}/g)).toHaveLength(2);
  });
});
