export const PASSWORD_MIN_LENGTH = 12;
export const MOBILE_COUNTRY_CODE = '+91';

export const FIELD_LIMITS = Object.freeze({
  fullName: 120,
  email: 254,
  mobile: 10,
  password: 128,
  identifier: 254,
});

const EMAIL_PATTERN = /^[^\s@]+@[^\s@.]+(\.[^\s@.]+)+$/;
const INDIAN_MOBILE_PATTERN = /^[6-9]\d{9}$/;
const LOGIN_MOBILE_PATTERN = /^\+?\d{7,15}$/;
const NAME_PATTERN = /^\p{L}[\p{L} .'-]*$/u;

export const normalizeMobile = (value) => value.trim().replace(/[\s().-]/g, '');

export function toMobileDigits(value) {
  let digits = String(value).replace(/\D/g, '');
  if (digits.length > FIELD_LIMITS.mobile && digits.startsWith('91')) digits = digits.slice(2);
  else if (digits.length > FIELD_LIMITS.mobile && digits.startsWith('0')) digits = digits.slice(1);
  return digits.slice(0, FIELD_LIMITS.mobile);
}

export const toRegistrationMobile = (digits) => `${MOBILE_COUNTRY_CODE}${digits}`;

export function toLoginIdentifier(value) {
  if (value.includes('@')) return value.trim();
  const mobile = normalizeMobile(value);
  if (INDIAN_MOBILE_PATTERN.test(mobile)) return toRegistrationMobile(mobile);
  if (/^91[6-9]\d{9}$/.test(mobile)) return `+${mobile}`;
  return mobile;
}

export function missingPasswordRules(value) {
  return [
    !/[A-Z]/.test(value) && 'a capital letter',
    !/\d/.test(value) && 'a number',
    !/[^A-Za-z0-9]/.test(value) && 'a symbol',
  ].filter(Boolean);
}

const joinRules = (rules) => (rules.length > 1 ? `${rules.slice(0, -1).join(', ')} & ${rules.at(-1)}` : rules[0]);

export const passwordRequirements = `${PASSWORD_MIN_LENGTH}+ characters with A–Z, 0–9 & a symbol.`;

export const registrationFieldMessages = Object.freeze({
  fullName: 'Remove numbers or symbols from your name.',
  email: 'Enter a valid email address.',
  mobile: 'Enter a 10-digit number starting with 6, 7, 8 or 9.',
  password: `Use ${passwordRequirements}`,
  consents: 'Accept the Terms of Service and Privacy Notice to continue.',
});

const registrationRules = {
  fullName: (value) => {
    const name = value.trim();
    if (!name) return 'Enter your full name.';
    if (name.length < 2) return 'Your name must be at least 2 characters.';
    if (!NAME_PATTERN.test(name)) return registrationFieldMessages.fullName;
    return undefined;
  },
  email: (value) => {
    if (!value.trim()) return 'Enter your email address.';
    return EMAIL_PATTERN.test(value.trim()) ? undefined : registrationFieldMessages.email;
  },
  mobile: (value) => {
    const digits = value.trim();
    if (!digits) return 'Enter your mobile number.';
    if (!/^[6-9]/.test(digits)) return 'Mobile number must start with 6, 7, 8 or 9.';
    return INDIAN_MOBILE_PATTERN.test(digits) ? undefined : 'Mobile number must be 10 digits.';
  },
  password: (value) => {
    if (!value.trim()) return 'Create a password.';
    if (value.length < PASSWORD_MIN_LENGTH) return `Password must be at least ${PASSWORD_MIN_LENGTH} characters.`;
    if (value.length > FIELD_LIMITS.password) return `Password must be ${FIELD_LIMITS.password} characters or fewer.`;
    const missing = missingPasswordRules(value);
    return missing.length ? `Include ${joinRules(missing)}.` : undefined;
  },
  confirmPassword: (value, draft) => {
    if (!value) return 'Re-enter your password.';
    return value === draft.password ? undefined : 'Passwords do not match.';
  },
};

export const validateRegistrationField = (name, value, draft = {}) => registrationRules[name]?.(value, draft);

const loginRules = {
  identifier: (value) => {
    const identifier = value.trim();
    if (!identifier) return 'Enter your email address or mobile number.';
    if (identifier.includes('@')) return EMAIL_PATTERN.test(identifier) ? undefined : 'Enter a valid email address.';
    return LOGIN_MOBILE_PATTERN.test(normalizeMobile(identifier)) ? undefined : 'Enter a valid email address or mobile number.';
  },
  password: (value) => (value.trim() ? undefined : 'Enter your password.'),
};

export const validateLoginField = (name, value) => loginRules[name]?.(value);
