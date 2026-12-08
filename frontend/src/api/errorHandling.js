export const ERROR_CATEGORIES = Object.freeze({ denied: 'denied', unavailable: 'unavailable', uncertain: 'uncertain', rateLimited: 'rateLimited', validation: 'validation', failure: 'failure' });
const sensitive = /token|secret|password|cookie|authorization|bank|kyc|stack|internal|credential|accountNumber/i;
export function redact(value) {
  if (value == null) return value;
  if (typeof value === 'string') return sensitive.test(value) ? '[REDACTED]' : value;
  if (Array.isArray(value)) return value.map(redact);
  if (typeof value === 'object') return Object.fromEntries(Object.entries(value).map(([k, v]) => [sensitive.test(k) ? k : k, sensitive.test(k) ? '[REDACTED]' : redact(v)]));
  return value;
}
export function normalizeError(error) {
  const status = error?.response?.status;
  const data = error?.response?.data || {};
  const timeout = status === 408 || ['ECONNABORTED', 'ETIMEDOUT'].includes(error?.code);
  const category = status === 401 || status === 403 ? ERROR_CATEGORIES.denied : status === 429 ? ERROR_CATEGORIES.rateLimited : timeout ? ERROR_CATEGORIES.uncertain : status >= 500 || !error?.response ? ERROR_CATEGORIES.unavailable : status === 400 || status === 422 ? ERROR_CATEGORIES.validation : ERROR_CATEGORIES.failure;
  const headers = error?.config?.headers || {};
  const correlation = headers['X-Correlation-Id'] || headers.get?.('X-Correlation-Id');
  const responseHeaders = error?.response?.headers;
  const retryAfter = responseHeaders?.get?.('Retry-After') || responseHeaders?.['retry-after'] || responseHeaders?.['Retry-After'];
  const message = data.code === 'SESSION_INVALID' ? 'Your session has expired. Sign in again.' : data.code === 'UNAUTHORIZED' ? 'Authentication is required.' : data.code === 'FORBIDDEN' ? 'Your account cannot access this content.' : data.code === 'AUTHENTICATION_UNAVAILABLE' ? 'We could not verify your session. Sign in again before continuing.' : data.code === 'TRADING_ACCOUNT_INELIGIBLE' ? 'Your account is not eligible to preview trades.' : data.code === 'STOCK_NOT_TRADABLE' ? 'This stock is not tradable right now.' : data.code === 'STOCK_NOT_FOUND' ? 'The requested stock could not be found.' : data.code === 'ELIGIBILITY_DEPENDENCY_UNAVAILABLE' ? 'Eligibility information is temporarily unavailable. Please retry.' : category === 'denied' ? 'You do not have access to this action.' : category === 'rateLimited' ? 'Too many attempts. Wait before trying again.' : category === 'uncertain' ? 'We could not confirm the request. Check status before retrying.' : category === 'unavailable' ? 'This service is temporarily unavailable. Please retry.' : category === 'validation' ? 'Check the highlighted fields.' : data.code === 'DUPLICATE_REGISTRATION' ? 'An account already exists for this email or mobile.' : 'Something went wrong. Please retry.';
  return { status, category, code: data.code, retryAfter, fieldErrors: Array.isArray(data.fieldErrors) ? data.fieldErrors.map(({ field, code: fieldCode, message: fieldMessage }) => ({ field, code: fieldCode, message: fieldMessage })) : [], message, correlationId: correlation || data.correlationId };
}
