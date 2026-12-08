const NETWORK_MESSAGE = "We couldn't connect to the server. Check your connection and try again.";
const SERVER_MESSAGE = 'Something went wrong on our side. Please try again.';
const FALLBACK_MESSAGE = 'Something went wrong. Please try again.';
const REVIEW_MESSAGE = 'Some details need another look. Check the highlighted fields.';
const REDACTED = '[REDACTED]';

const CODE_MESSAGES = Object.freeze({
  INVALID_CREDENTIALS: 'Your email, mobile number, or password is incorrect.',
  DUPLICATE_REGISTRATION: 'An account with this email or mobile number already exists. Try signing in instead.',
  AUTHENTICATION_UNAVAILABLE: 'Sign-in is temporarily unavailable. Please try again in a moment.',
  SESSION_INVALID: 'Your session has expired. Please sign in again.',
  UNAUTHORIZED: 'Your session has expired. Please sign in again.',
  FORBIDDEN: "This account can't sign in right now. Contact support if this continues.",
  VALIDATION_ERROR: REVIEW_MESSAGE,
  INVALID_REQUEST: REVIEW_MESSAGE,
  INTERNAL_ERROR: SERVER_MESSAGE,
});

const UNCERTAIN_MESSAGES = Object.freeze({
  registration: "We couldn't confirm whether your account was created. Check your status before trying again.",
  signIn: "We couldn't confirm your sign-in. Please try again.",
});

const formatWait = (seconds) => (seconds < 60
  ? `${seconds} second${seconds === 1 ? '' : 's'}`
  : `${Math.ceil(seconds / 60)} minute${Math.ceil(seconds / 60) === 1 ? '' : 's'}`);

function rateLimitedMessage(retryAfter) {
  const seconds = Number.parseInt(retryAfter, 10);
  return seconds > 0
    ? `Too many attempts. Please try again in ${formatWait(seconds)}.`
    : 'Too many attempts. Please wait a moment and try again.';
}

const isNetworkFailure = (error, status) => status == null
  && (error.category === 'unavailable' || error.code === 'ERR_NETWORK' || error.message === 'Network Error');

export function getReadableErrorMessage(error, { context } = {}) {
  if (!error) return FALLBACK_MESSAGE;
  const status = error.status ?? error.response?.status;
  const code = error.response?.data?.code ?? error.code;
  if (code === 'RATE_LIMITED' || status === 429 || error.category === 'rateLimited') return rateLimitedMessage(error.retryAfter);
  if (code === 'UNAUTHORIZED' && context === 'signIn') return CODE_MESSAGES.INVALID_CREDENTIALS;
  if (CODE_MESSAGES[code]) return CODE_MESSAGES[code];
  if (error.category === 'uncertain' || status === 408) return UNCERTAIN_MESSAGES[context] || 'The request took too long to confirm. Please try again.';
  if (isNetworkFailure(error, status)) return NETWORK_MESSAGE;
  if (status >= 500) return SERVER_MESSAGE;
  if (status === 401) return context === 'signIn' ? CODE_MESSAGES.INVALID_CREDENTIALS : CODE_MESSAGES.SESSION_INVALID;
  if (status === 403) return CODE_MESSAGES.FORBIDDEN;
  if (status === 400 || status === 409 || status === 422) return REVIEW_MESSAGE;
  return FALLBACK_MESSAGE;
}

export function getReadableFieldErrors(error, fieldMessages, { redactedField } = {}) {
  return Object.fromEntries((error?.fieldErrors || [])
    .map(({ field }) => (field === REDACTED ? redactedField : String(field || '').split(/[.[]/)[0]))
    .filter((field) => field && fieldMessages[field])
    .map((field) => [field, fieldMessages[field]]));
}
