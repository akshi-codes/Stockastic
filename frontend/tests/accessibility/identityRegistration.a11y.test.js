import { readFileSync } from 'node:fs';
import { describe, expect, it } from 'vitest';

const source = readFileSync(new globalThis.URL('../../src/features/identity/screens/RegistrationScreen.jsx', import.meta.url), 'utf8');
const feedback = readFileSync(new globalThis.URL('../../src/features/identity/components/AuthFormFeedback.jsx', import.meta.url), 'utf8');

describe('identity registration accessibility', () => {
  it('labels inputs, associates errors, and uses accessible inline feedback', () => {
    expect(source).toMatch(/aria-labelledby="registration-title"/);
    expect(source).toMatch(/aria-describedby/);
    expect(source).toMatch(/aria-invalid/);
    expect(source).toMatch(/<FormAlert/);
    expect(source).toMatch(/<Checkbox/);
    expect(source).toMatch(/<Label/);
    expect(source).toMatch(/<Input/);
    expect(source).toMatch(/aria-pressed=\{showPassword\}/);
  });

  it('keeps field and form errors in reserved space without toasts', () => {
    expect(source).not.toMatch(/Toast/);
    expect(source).toMatch(/<FieldMessage id="consents-error"/);
    expect(source).toMatch(/ref=\{errorSummaryRef\}/);
    expect(feedback).toMatch(/data-field-message/);
    expect(feedback).toMatch(/data-form-alert/);
    expect(feedback).toMatch(/aria-live="polite"/);
  });

  it('caps every text input length', () => {
    expect(source.match(/maxLength=\{FIELD_LIMITS\.\w+\}/g)).toHaveLength(5);
  });

  it('collects a +91 mobile number and a confirmed password with labelled toggles', () => {
    expect(source).toMatch(/\{MOBILE_COUNTRY_CODE\}/);
    expect(source).toMatch(/inputMode="numeric"/);
    expect(source).toMatch(/onPaste=\{pasteMobile\}/);
    expect(source).toMatch(/Label htmlFor="registration-confirm-password"/);
    expect(source).toMatch(/aria-pressed=\{showConfirmPassword\}/);
    expect(source).toMatch(/<FieldMessage id="confirmPassword-error"/);
  });
});
